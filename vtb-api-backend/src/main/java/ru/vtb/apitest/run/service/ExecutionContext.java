package ru.vtb.apitest.run.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Контекст выполнения сценария для хранения и подстановки переменных
 * Позволяет использовать данные из предыдущих запросов в последующих
 */
@Slf4j
public class ExecutionContext {

    private final Map<String, Object> variables = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper = new ObjectMapper();

    // Паттерн для поиска переменных вида {variable_name} или {data.user_id}
    private static final Pattern VARIABLE_PATTERN = Pattern.compile("\\{([^}]+)\\}");

    /**
     * Сохранить переменную в контексте
     */
    public void setVariable(String name, Object value) {
        variables.put(name, value);
        log.debug("Variable set: {} = {}", name, value);
    }

    /**
     * Получить переменную из контекста
     */
    public Object getVariable(String name) {
        return variables.get(name);
    }

    /**
     * Извлечь переменные из ответа и сохранить в контексте
     * Поддерживает вложенные поля через точку (например: data.id)
     */
    public void extractVariablesFromResponse(Object response) {
        if (response == null) {
            return;
        }

        try {
            // Конвертируем ответ в Map для удобства работы
            @SuppressWarnings("unchecked")
            Map<String, Object> responseMap = objectMapper.convertValue(response, Map.class);

            // Сохраняем весь ответ
            setVariable("response", responseMap);

            // Извлекаем распространённые поля верхнего уровня
            if (responseMap.containsKey("data")) {
                Object data = responseMap.get("data");
                setVariable("data", data);

                // Если data - это объект, извлекаем его поля
                if (data instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> dataMap = (Map<String, Object>) data;

                    // Сохраняем распространённые поля из data
                    if (dataMap.containsKey("id")) {
                        setVariable("data.id", dataMap.get("id"));
                        setVariable("id", dataMap.get("id")); // Короткий alias
                    }
                    if (dataMap.containsKey("user_id")) {
                        setVariable("data.user_id", dataMap.get("user_id"));
                        setVariable("user_id", dataMap.get("user_id"));
                    }
                    if (dataMap.containsKey("email")) {
                        setVariable("data.email", dataMap.get("email"));
                        setVariable("email", dataMap.get("email"));
                    }
                }
            }

            // Извлекаем поля верхнего уровня
            if (responseMap.containsKey("id")) {
                setVariable("id", responseMap.get("id"));
            }
            if (responseMap.containsKey("token")) {
                setVariable("token", responseMap.get("token"));
            }

        } catch (Exception e) {
            log.warn("Failed to extract variables from response: {}", e.getMessage());
        }
    }

    /**
     * Подставить переменные в строку
     * Поддерживает формат {variable_name} и {data.field_name}
     */
    public String substituteVariables(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }

        Matcher matcher = VARIABLE_PATTERN.matcher(input);
        StringBuffer result = new StringBuffer();

        while (matcher.find()) {
            String variableName = matcher.group(1);
            Object value = resolveVariable(variableName);

            if (value != null) {
                matcher.appendReplacement(result, Matcher.quoteReplacement(value.toString()));
                log.debug("Substituted variable: {} = {}", variableName, value);
            } else {
                log.warn("Variable not found: {}", variableName);
                // Оставляем как есть если переменная не найдена
                matcher.appendReplacement(result, Matcher.quoteReplacement(matcher.group(0)));
            }
        }
        matcher.appendTail(result);

        return result.toString();
    }

    /**
     * Подставить переменные в объект (рекурсивно для Map и List)
     */
    public Object substituteVariablesInObject(Object obj) {
        if (obj == null) {
            return null;
        }

        if (obj instanceof String) {
            return substituteVariables((String) obj);
        }

        if (obj instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> map = (Map<String, Object>) obj;
            Map<String, Object> result = new ConcurrentHashMap<>();

            for (Map.Entry<String, Object> entry : map.entrySet()) {
                result.put(entry.getKey(), substituteVariablesInObject(entry.getValue()));
            }

            return result;
        }

        if (obj instanceof Iterable) {
            // Для массивов тоже обрабатываем
            java.util.List<Object> result = new java.util.ArrayList<>();
            for (Object item : (Iterable<?>) obj) {
                result.add(substituteVariablesInObject(item));
            }
            return result;
        }

        // Для других типов возвращаем как есть
        return obj;
    }

    /**
     * Разрешить переменную с поддержкой вложенных полей
     * Например: data.id, data.user.email
     */
    private Object resolveVariable(String variableName) {
        // Сначала пробуем найти как есть
        if (variables.containsKey(variableName)) {
            return variables.get(variableName);
        }

        // Если есть точка, пробуем разрешить как вложенное поле
        if (variableName.contains(".")) {
            String[] parts = variableName.split("\\.", 2);
            Object parent = variables.get(parts[0]);

            if (parent instanceof Map) {
                return resolveNestedField((Map<?, ?>) parent, parts[1]);
            }
        }

        return null;
    }

    /**
     * Разрешить вложенное поле в Map
     */
    private Object resolveNestedField(Map<?, ?> map, String fieldPath) {
        if (fieldPath.contains(".")) {
            String[] parts = fieldPath.split("\\.", 2);
            Object nested = map.get(parts[0]);

            if (nested instanceof Map) {
                return resolveNestedField((Map<?, ?>) nested, parts[1]);
            }

            return null;
        }

        return map.get(fieldPath);
    }

    /**
     * Очистить все переменные
     */
    public void clear() {
        variables.clear();
        log.debug("Execution context cleared");
    }

    /**
     * Получить все переменные (для отладки)
     */
    public Map<String, Object> getAllVariables() {
        return new ConcurrentHashMap<>(variables);
    }
}
