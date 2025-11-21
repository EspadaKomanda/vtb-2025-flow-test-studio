package ru.vtb.apitest.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.vtb.apitest.scenario.dto.BlockDto;

import java.util.List;
import java.util.Map;

/**
 * Сервис для AI-генерации тестовых данных
 * Использует ChatGPT для генерации payloads и анализа API
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class AiGeneratorService {

    private final ChatGptService chatGptService;
    private final PromptTemplateService templateService;
    private final ObjectMapper objectMapper;

    /**
     * Генерация тестового payload для блока
     * @param method HTTP метод (GET, POST, etc.)
     * @param url URL эндпоинта
     * @param schema OpenAPI schema (опционально)
     * @return сгенерированный payload
     */
    public Object generatePayload(String method, String url, Object schema) {
        log.info("Generating payload for {} {}", method, url);

        try {
            // Конвертируем schema в строку
            String schemaStr = schema != null ? objectMapper.writeValueAsString(schema) : null;

            // Получаем промпт из шаблона
            String prompt = templateService.getGeneratePayloadPrompt(method, url, schemaStr);

            // Отправляем в ChatGPT
            String response = chatGptService.sendRequest(prompt);

            // Парсим ответ
            Object payload = chatGptService.parseJsonResponse(response);

            log.info("Successfully generated payload");
            return payload;

        } catch (Exception e) {
            log.error("Failed to generate payload: {}", e.getMessage(), e);
            // Возвращаем базовый пустой объект в случае ошибки
            return Map.of("generated", false, "error", e.getMessage());
        }
    }

    /**
     * Регенерация payload для конкретного блока
     */
    public Object regenerateBlockPayload(BlockDto block) {
        log.info("Regenerating payload for block: {}", block.getId());

        return generatePayload(
                block.getMethod(),
                block.getUrl(),
                block.getExpectedResponse()
        );
    }

    /**
     * Анализ OpenAPI спецификации
     * Извлекает эндпоинты и модели для генерации тестов
     */
    public Object analyzeOpenApiSpec(Object openapiSpec) {
        log.info("Analyzing OpenAPI specification");

        try {
            String specStr = objectMapper.writeValueAsString(openapiSpec);
            String prompt = templateService.getAnalyzeApiPrompt(specStr);

            String response = chatGptService.sendRequest(prompt);
            Object analysis = chatGptService.parseJsonResponse(response);

            log.info("Successfully analyzed OpenAPI spec");
            return analysis;

        } catch (Exception e) {
            log.error("Failed to analyze OpenAPI spec: {}", e.getMessage(), e);
            return Map.of("error", "Ошибка анализа спецификации: " + e.getMessage());
        }
    }

    /**
     * Предложения по улучшению сценария
     * Анализирует сценарий и результаты выполнения, предлагает улучшения
     */
    public List<Map<String, Object>> suggestImprovements(Object scenario, Object executionResults) {
        log.info("Generating improvement suggestions");

        try {
            String scenarioStr = objectMapper.writeValueAsString(scenario);
            String resultsStr = executionResults != null ?
                    objectMapper.writeValueAsString(executionResults) : "{}";

            String prompt = templateService.getSuggestImprovementsPrompt(scenarioStr, resultsStr);

            String response = chatGptService.sendRequest(prompt);
            Object suggestions = chatGptService.parseJsonResponse(response);

            // Пытаемся привести к List
            if (suggestions instanceof List) {
                return (List<Map<String, Object>>) suggestions;
            }

            // Если не список - оборачиваем
            return List.of(Map.of("suggestion", suggestions));

        } catch (Exception e) {
            log.error("Failed to generate suggestions: {}", e.getMessage(), e);
            return List.of(Map.of("error", "Ошибка генерации предложений: " + e.getMessage()));
        }
    }

    /**
     * Генерация тестовых данных на основе типа поля
     * Fallback метод без AI
     */
    public Object generateMockData(String fieldType) {
        return switch (fieldType.toLowerCase()) {
            case "string" -> "Test String " + System.currentTimeMillis();
            case "email" -> "test" + System.currentTimeMillis() + "@example.com";
            case "integer", "number" -> (int) (Math.random() * 1000);
            case "boolean" -> Math.random() > 0.5;
            case "date" -> java.time.LocalDate.now().toString();
            case "datetime" -> java.time.LocalDateTime.now().toString();
            default -> "generated_value";
        };
    }
}
