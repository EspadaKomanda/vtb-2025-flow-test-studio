package ru.vtb.apitest.validator.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.vtb.apitest.run.dto.BlockResultDto;
import ru.vtb.apitest.run.service.ExecutionContext;

import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import javax.script.ScriptException;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Сервис для выполнения скриптов валидации (JavaScript и Python)
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class ScriptExecutorService {

    private final ObjectMapper objectMapper;

    /**
     * Выполнить скрипт валидации
     *
     * @param script          Код скрипта
     * @param scriptType      'javascript' или 'python'
     * @param response        Ответ от API для валидации
     * @param statusCode      HTTP код ответа
     * @param context         Контекст выполнения с переменными
     * @return результат валидации
     */
    public BlockResultDto.ValidationResultDto executeScript(
            String script,
            String scriptType,
            Object response,
            Integer statusCode,
            ExecutionContext context
    ) {
        log.info("Executing {} script for validation", scriptType);

        if (script == null || script.trim().isEmpty()) {
            return BlockResultDto.ValidationResultDto.builder()
                    .isValid(false)
                    .errors(List.of("Скрипт валидации пустой"))
                    .build();
        }

        try {
            if ("javascript".equalsIgnoreCase(scriptType) || "js".equalsIgnoreCase(scriptType)) {
                return executeJavaScript(script, response, statusCode, context);
            } else if ("python".equalsIgnoreCase(scriptType) || "py".equalsIgnoreCase(scriptType)) {
                return executePython(script, response, statusCode, context);
            } else {
                return BlockResultDto.ValidationResultDto.builder()
                        .isValid(false)
                        .errors(List.of("Неизвестный тип скрипта: " + scriptType))
                        .build();
            }
        } catch (Exception e) {
            log.error("Script execution failed: {}", e.getMessage(), e);
            return BlockResultDto.ValidationResultDto.builder()
                    .isValid(false)
                    .errors(List.of("Ошибка выполнения скрипта: " + e.getMessage()))
                    .build();
        }
    }

    /**
     * Выполнить JavaScript скрипт
     */
    private BlockResultDto.ValidationResultDto executeJavaScript(
            String script,
            Object response,
            Integer statusCode,
            ExecutionContext context
    ) throws ScriptException {
        log.debug("Executing JavaScript validation script");

        ScriptEngineManager manager = new ScriptEngineManager();
        ScriptEngine engine = manager.getEngineByName("javascript");

        if (engine == null) {
            throw new RuntimeException("JavaScript engine not available");
        }

        // Подготавливаем контекст для скрипта
        engine.put("response", response);
        engine.put("statusCode", statusCode);
        engine.put("context", context.getAllVariables());

        // Добавляем вспомогательные функции
        String helperFunctions = """
            function get(obj, path) {
                var parts = path.split('.');
                var current = obj;
                for (var i = 0; i < parts.length; i++) {
                    if (current === null || current === undefined) return null;
                    current = current[parts[i]];
                }
                return current;
            }
            """;

        // Выполняем скрипт
        Object result = engine.eval(helperFunctions + "\n" + script);

        return parseScriptResult(result);
    }

    /**
     * Выполнить Python скрипт
     */
    private BlockResultDto.ValidationResultDto executePython(
            String script,
            Object response,
            Integer statusCode,
            ExecutionContext context
    ) throws Exception {
        log.debug("Executing Python validation script");

        // Преобразуем данные в JSON для передачи в Python
        String responseJson = objectMapper.writeValueAsString(response);
        String contextJson = objectMapper.writeValueAsString(context.getAllVariables());

        // Создаём Python скрипт с контекстом
        String fullScript = String.format("""
            import json
            import sys

            # Загружаем данные из переменных окружения
            response = json.loads('''%s''')
            status_code = %d
            context = json.loads('''%s''')

            # Вспомогательная функция для получения вложенных полей
            def get(obj, path):
                parts = path.split('.')
                current = obj
                for part in parts:
                    if isinstance(current, dict):
                        current = current.get(part)
                    else:
                        return None
                    if current is None:
                        return None
                return current

            # Выполняем пользовательский скрипт
            %s

            # Результат должен быть в переменной result
            if isinstance(result, bool):
                print(json.dumps({"isValid": result}))
            elif isinstance(result, dict):
                print(json.dumps(result))
            else:
                print(json.dumps({"isValid": False, "errors": ["Неверный формат результата"]}))
            """,
                escapeJsonString(responseJson),
                statusCode != null ? statusCode : 0,
                escapeJsonString(contextJson),
                script
        );

        // Выполняем Python через ProcessBuilder
        ProcessBuilder pb = new ProcessBuilder("python3", "-c", fullScript);
        pb.redirectErrorStream(true);
        Process process = pb.start();

        // Читаем вывод
        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line);
            }
        }

        int exitCode = process.waitFor();
        if (exitCode != 0) {
            throw new RuntimeException("Python script failed with exit code " + exitCode + ": " + output);
        }

        // Парсим результат
        String resultJson = output.toString().trim();
        @SuppressWarnings("unchecked")
        Map<String, Object> resultMap = objectMapper.readValue(resultJson, Map.class);

        return parseScriptResult(resultMap);
    }

    /**
     * Парсинг результата скрипта в ValidationResultDto
     */
    private BlockResultDto.ValidationResultDto parseScriptResult(Object result) {
        if (result == null) {
            return BlockResultDto.ValidationResultDto.builder()
                    .isValid(false)
                    .errors(List.of("Скрипт не вернул результат"))
                    .build();
        }

        // Если результат - boolean
        if (result instanceof Boolean) {
            return BlockResultDto.ValidationResultDto.builder()
                    .isValid((Boolean) result)
                    .errors((Boolean) result ? null : List.of("Валидация провалилась"))
                    .build();
        }

        // Если результат - Map
        if (result instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> resultMap = (Map<String, Object>) result;

            Boolean isValid = (Boolean) resultMap.get("isValid");
            if (isValid == null) {
                isValid = false;
            }

            List<String> errors = null;
            Object errorsObj = resultMap.get("errors");
            if (errorsObj instanceof List) {
                errors = new ArrayList<>();
                for (Object error : (List<?>) errorsObj) {
                    errors.add(error.toString());
                }
            } else if (errorsObj instanceof String) {
                errors = List.of((String) errorsObj);
            }

            return BlockResultDto.ValidationResultDto.builder()
                    .isValid(isValid)
                    .errors(errors)
                    .build();
        }

        // Неизвестный формат результата
        return BlockResultDto.ValidationResultDto.builder()
                .isValid(false)
                .errors(List.of("Неизвестный формат результата скрипта: " + result.getClass().getSimpleName()))
                .build();
    }

    /**
     * Экранирование строки для безопасной вставки в Python скрипт
     */
    private String escapeJsonString(String str) {
        return str.replace("\\", "\\\\")
                .replace("'", "\\'")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }
}
