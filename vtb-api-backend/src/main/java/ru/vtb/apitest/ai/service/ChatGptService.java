package ru.vtb.apitest.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Сервис для работы с DeepSeek AI API (совместим с ChatGPT API)
 * Включает механизм retry с валидацией ответов
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class ChatGptService {

    @Value("${chatgpt.api-key}")
    private String apiKey;

    @Value("${chatgpt.api-url}")
    private String apiUrl;

    @Value("${chatgpt.model:gpt-4}")
    private String model;

    @Value("${chatgpt.max-tokens:2000}")
    private Integer maxTokens;

    @Value("${chatgpt.temperature:0.7}")
    private Double temperature;

    @Value("${chatgpt.retry.max-attempts:3}")
    private Integer maxRetryAttempts;

    @Value("${chatgpt.retry.delay-ms:1000}")
    private Long retryDelayMs;

    @Value("${chatgpt.parse.max-full-retries:2}")
    private Integer maxParseFullRetries;

    @Value("${chatgpt.parse.max-fix-attempts:1}")
    private Integer maxFixAttempts;

    @Value("${chatgpt.parse.enable-fix:true}")
    private Boolean enableFix;

    private final ObjectMapper objectMapper;

    /**
     * Отправить запрос к DeepSeek AI API (базовый метод без retry)
     * @param prompt текст запроса
     * @return ответ от AI
     */
    public String sendRequest(String prompt) {
        return sendRequestWithRetry(prompt, null);
    }

    /**
     * Отправить запрос к DeepSeek AI API с retry механизмом и прогресс-трекингом
     * @param prompt текст запроса
     * @param onRetry callback для уведомления о retry попытках
     * @return ответ от AI
     */
    public String sendRequestWithRetry(String prompt, Consumer<RetryInfo> onRetry) {
        log.debug("Sending request to DeepSeek AI API with retry support");

        int attempt = 0;
        Exception lastException = null;

        while (attempt < maxRetryAttempts) {
            attempt++;

            try {
                log.info("AI request attempt {}/{}", attempt, maxRetryAttempts);

                String response = executeSingleRequest(prompt);

                // Валидация: проверяем что ответ не пустой
                if (response == null || response.trim().isEmpty()) {
                    throw new AiValidationException("AI вернула пустой ответ");
                }

                // Успешный ответ
                log.info("AI request successful on attempt {}", attempt);
                return response;

            } catch (WebClientResponseException.TooManyRequests e) {
                // Rate limit - ждем дольше
                lastException = e;
                log.warn("Rate limit hit on attempt {}, waiting longer...", attempt);
                if (onRetry != null) {
                    onRetry.accept(new RetryInfo(attempt, maxRetryAttempts, "Rate limit exceeded"));
                }
                sleepWithBackoff(attempt, retryDelayMs * 3);

            } catch (WebClientResponseException e) {
                // HTTP ошибка
                lastException = e;
                log.warn("HTTP error {} on attempt {}: {}", e.getStatusCode(), attempt, e.getMessage());
                if (onRetry != null) {
                    onRetry.accept(new RetryInfo(attempt, maxRetryAttempts,
                            "HTTP ошибка: " + e.getStatusCode()));
                }
                sleepWithBackoff(attempt, retryDelayMs);

            } catch (AiValidationException e) {
                // Валидация не прошла
                lastException = e;
                log.warn("Validation failed on attempt {}: {}", attempt, e.getMessage());
                if (onRetry != null) {
                    onRetry.accept(new RetryInfo(attempt, maxRetryAttempts,
                            "Невалидный ответ AI: " + e.getMessage()));
                }
                sleepWithBackoff(attempt, retryDelayMs);

            } catch (Exception e) {
                // Другие ошибки
                lastException = e;
                log.error("Error on attempt {}: {}", attempt, e.getMessage());
                if (onRetry != null) {
                    onRetry.accept(new RetryInfo(attempt, maxRetryAttempts,
                            "Ошибка: " + e.getMessage()));
                }
                sleepWithBackoff(attempt, retryDelayMs);
            }
        }

        // Все попытки исчерпаны
        log.error("All {} retry attempts failed", maxRetryAttempts);
        throw new RuntimeException(
                "Не удалось получить ответ от AI после " + maxRetryAttempts + " попыток. " +
                        "Последняя ошибка: " + (lastException != null ? lastException.getMessage() : "unknown"),
                lastException
        );
    }

    /**
     * Выполнить один запрос к AI API
     */
    private String executeSingleRequest(String prompt) throws Exception {
        WebClient webClient = WebClient.builder()
                .baseUrl(apiUrl)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();

        // Формируем запрос (формат совместим с DeepSeek API)
        Map<String, Object> requestBody = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of("role", "system", "content", "You are a helpful assistant specialized in API testing and test data generation. Always return valid JSON without markdown formatting."),
                        Map.of("role", "user", "content", prompt)
                ),
                "max_tokens", maxTokens,
                "temperature", temperature,
                "stream", false
        );

        // Отправляем запрос
        String response = webClient.post()
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(120))
                .block();

        // Парсим ответ
        Map<String, Object> responseMap = objectMapper.readValue(response, Map.class);
        List<Map<String, Object>> choices = (List<Map<String, Object>>) responseMap.get("choices");

        if (choices == null || choices.isEmpty()) {
            throw new AiValidationException("AI response doesn't contain choices");
        }

        Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
        if (message == null) {
            throw new AiValidationException("AI response doesn't contain message");
        }

        String content = (String) message.get("content");
        if (content == null) {
            throw new AiValidationException("AI response doesn't contain content");
        }

        log.debug("Received response from DeepSeek AI: {} chars", content.length());
        return content.trim();
    }

    /**
     * Ожидание с exponential backoff
     */
    private void sleepWithBackoff(int attempt, long baseDelay) {
        if (attempt >= maxRetryAttempts) {
            return; // Последняя попытка, не ждем
        }

        try {
            // Exponential backoff: baseDelay * 2^(attempt-1)
            long delay = baseDelay * (long) Math.pow(2, attempt - 1);
            log.info("Waiting {} ms before retry...", delay);
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Sleep interrupted");
        }
    }

    /**
     * Парсить JSON ответ с умной эскалацией: Fix → Retry → Fix → Retry
     * Это гибридный подход, обеспечивающий лучшее соотношение надежности и стоимости
     *
     * @param response исходный ответ от AI
     * @param originalPrompt оригинальный prompt для возможности полного retry
     * @param onRetry callback для уведомления о retry/fix попытках
     * @return распарсенный JSON объект
     */
    public Object parseJsonResponseWithSmartRetry(
            String response,
            String originalPrompt,
            Consumer<RetryInfo> onRetry) {

        String currentResponse = response;
        int fullRetryCount = 0;

        while (true) {
            // Попытка парсинга с fix
            ParseResult result = tryParseWithFix(
                currentResponse,
                maxFixAttempts,
                onRetry
            );

            if (result.success) {
                log.info("JSON parsed successfully after {} full retries and {} fix attempts",
                    fullRetryCount, result.fixAttempts);
                return result.parsed;
            }

            // Если fix не помог и достигли лимита retry
            if (fullRetryCount >= maxParseFullRetries) {
                throw new RuntimeException(
                    String.format(
                        "Не удалось распарсить JSON после %d полных retry и %d fix попыток.\n" +
                        "Последняя ошибка: %s\n" +
                        "Последний ответ: %s",
                        fullRetryCount,
                        result.fixAttempts,
                        result.lastError,
                        currentResponse.substring(0, Math.min(500, currentResponse.length()))
                    )
                );
            }

            // Делаем полный retry
            fullRetryCount++;

            if (onRetry != null) {
                onRetry.accept(new RetryInfo(
                    fullRetryCount,
                    maxParseFullRetries,
                    "Fix не помог, делаем полный retry №" + fullRetryCount
                ));
            }

            log.info("Fix attempts failed, performing full retry #{}", fullRetryCount);

            // Улучшаем prompt при повторных попытках
            String improvedPrompt = improvePromptForRetry(originalPrompt, fullRetryCount, result.lastError);

            currentResponse = sendRequestWithRetry(improvedPrompt, onRetry);
        }
    }

    /**
     * Попытка парсинга с возможностью fix через AI
     *
     * @param response ответ для парсинга
     * @param maxFixAttempts максимальное количество fix попыток
     * @param onRetry callback для уведомлений
     * @return результат парсинга
     */
    private ParseResult tryParseWithFix(
            String response,
            int maxFixAttempts,
            Consumer<RetryInfo> onRetry) {

        String currentResponse = response;
        int fixAttempt = 0;

        while (fixAttempt <= maxFixAttempts) {
            try {
                // Пытаемся распарсить
                Object parsed = parseJsonResponse(currentResponse);

                return new ParseResult(true, parsed, fixAttempt, null);

            } catch (AiValidationException e) {
                String errorMsg = e.getMessage();
                log.warn("JSON parsing failed: {}", errorMsg);

                // Если это последняя попытка fix - возвращаем неудачу
                if (fixAttempt >= maxFixAttempts || !enableFix) {
                    return new ParseResult(false, null, fixAttempt, errorMsg);
                }

                // Пытаемся исправить через AI
                fixAttempt++;

                if (onRetry != null) {
                    onRetry.accept(new RetryInfo(
                        fixAttempt,
                        maxFixAttempts,
                        "AI исправляет JSON (попытка " + fixAttempt + ")"
                    ));
                }

                log.info("Attempting to fix JSON via AI (attempt {})", fixAttempt);
                currentResponse = fixJsonFormat(currentResponse, errorMsg);
            }
        }

        return new ParseResult(false, null, fixAttempt, "Max fix attempts reached");
    }

    /**
     * Попросить AI исправить формат JSON
     *
     * @param brokenJson некорректный JSON
     * @param errorMessage сообщение об ошибке
     * @return исправленный JSON (или оригинал если fix не удался)
     */
    private String fixJsonFormat(String brokenJson, String errorMessage) {
        String fixPrompt = String.format("""
            The JSON has formatting errors and cannot be parsed.

            ERROR: %s

            BROKEN JSON:
            %s

            INSTRUCTIONS:
            1. Fix ALL JSON formatting issues
            2. Remove markdown (```, ```json)
            3. Remove comments
            4. Use double quotes for strings
            5. Remove trailing commas
            6. Fix bracket nesting
            7. Return ONLY the fixed JSON

            FIXED JSON:
            """,
            errorMessage,
            brokenJson.substring(0, Math.min(3000, brokenJson.length()))
        );

        try {
            String fixedResponse = executeSingleRequest(fixPrompt);
            log.info("Received fixed JSON from AI");
            return fixedResponse;

        } catch (Exception e) {
            log.error("Failed to fix JSON via AI: {}", e.getMessage());
            // Если fix не удался, возвращаем оригинал
            return brokenJson;
        }
    }

    /**
     * Улучшить prompt для повторной попытки
     *
     * @param originalPrompt оригинальный prompt
     * @param retryNumber номер retry попытки
     * @param lastError последняя ошибка
     * @return улучшенный prompt
     */
    private String improvePromptForRetry(String originalPrompt, int retryNumber, String lastError) {
        // При первом retry добавляем строгие инструкции по форматированию
        if (retryNumber == 1) {
            return originalPrompt + "\n\n" + """
                CRITICAL: The previous attempt failed to parse JSON due to formatting errors.
                You MUST follow these rules STRICTLY:

                1. Return ONLY valid JSON, nothing else
                2. Do NOT use markdown formatting (no ```, no ```json)
                3. Do NOT add any comments or explanations
                4. Ensure all strings use double quotes, not single quotes
                5. Do NOT use trailing commas
                6. Ensure proper bracket nesting

                Previous error was: """ + lastError;
        }

        // При втором retry еще более строгие инструкции
        if (retryNumber == 2) {
            return """
                EMERGENCY MODE: You have failed twice to produce valid JSON.

                I need ONLY valid JSON that can be parsed by a standard JSON parser.

                Rules (NO EXCEPTIONS):
                - Start with { or [
                - End with } or ]
                - No markdown, no comments, no text before or after JSON
                - Double quotes for all strings and keys
                - No trailing commas

                Here is the original task again:

                """ + originalPrompt + "\n\nPrevious error: " + lastError;
        }

        return originalPrompt;
    }

    /**
     * Парсить JSON ответ из текста с валидацией
     * Улучшенная версия с автоматической очисткой
     *
     * @param response ответ от AI
     * @return распарсенный объект
     * @throws AiValidationException если парсинг не удался
     */
    public Object parseJsonResponse(String response) throws AiValidationException {
        try {
            String cleaned = cleanMarkdown(response);

            // Дополнительная очистка
            cleaned = removeComments(cleaned);
            cleaned = fixCommonIssues(cleaned);

            Object parsed = objectMapper.readValue(cleaned, Object.class);

            if (parsed == null) {
                throw new AiValidationException("Parsed JSON is null");
            }

            validateJsonStructure(parsed);

            return parsed;

        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            // Детальная информация об ошибке парсинга
            throw new AiValidationException(
                String.format(
                    "JSON parsing error at line %d, column %d: %s",
                    e.getLocation() != null ? e.getLocation().getLineNr() : -1,
                    e.getLocation() != null ? e.getLocation().getColumnNr() : -1,
                    e.getOriginalMessage()
                ),
                e
            );
        } catch (AiValidationException e) {
            throw e;
        } catch (Exception e) {
            throw new AiValidationException(
                "Unexpected error during JSON parsing: " + e.getMessage(),
                e
            );
        }
    }

    /**
     * Убрать markdown обёртку из JSON
     */
    private String cleanMarkdown(String response) {
        String cleaned = response;

        if (response.contains("```json")) {
            int start = response.indexOf("```json") + 7;
            int end = response.indexOf("```", start);
            if (end > start) {
                cleaned = response.substring(start, end);
            }
        } else if (response.contains("```")) {
            int start = response.indexOf("```") + 3;
            int end = response.indexOf("```", start);
            if (end > start) {
                cleaned = response.substring(start, end);
            }
        }

        return cleaned.trim();
    }

    /**
     * Удалить комментарии из JSON
     */
    private String removeComments(String json) {
        // Убираем однострочные комментарии // ...
        json = json.replaceAll("//.*?\\n", "\n");

        // Убираем многострочные комментарии /* ... */
        json = json.replaceAll("/\\*.*?\\*/", "");

        return json;
    }

    /**
     * Исправить частые ошибки форматирования
     */
    private String fixCommonIssues(String json) {
        // Убираем trailing commas (запятые перед закрывающими скобками)
        json = json.replaceAll(",\\s*([\\]\\}])", "$1");

        // Убираем лишние пробелы
        json = json.trim();

        // Проверяем баланс скобок
        if (!isBalanced(json)) {
            log.warn("JSON has unbalanced brackets, might fail to parse");
        }

        return json;
    }

    /**
     * Проверить баланс скобок
     */
    private boolean isBalanced(String json) {
        int curly = 0;
        int square = 0;

        for (char c : json.toCharArray()) {
            if (c == '{') curly++;
            else if (c == '}') curly--;
            else if (c == '[') square++;
            else if (c == ']') square--;
        }

        return curly == 0 && square == 0;
    }

    /**
     * Проверить структуру распарсенного JSON
     */
    private void validateJsonStructure(Object parsed) throws AiValidationException {
        // Проверяем что это Map или List (не примитив)
        if (!(parsed instanceof Map) && !(parsed instanceof List)) {
            throw new AiValidationException(
                "Expected Map or List, got: " + parsed.getClass().getSimpleName()
            );
        }

        // Для Map проверяем что не пустой
        if (parsed instanceof Map && ((Map<?, ?>) parsed).isEmpty()) {
            throw new AiValidationException("Parsed JSON is empty Map");
        }

        // Для List проверяем что не пустой
        if (parsed instanceof List && ((List<?>) parsed).isEmpty()) {
            throw new AiValidationException("Parsed JSON is empty List");
        }
    }

    /**
     * Результат попытки парсинга
     */
    @lombok.Data
    @lombok.AllArgsConstructor
    private static class ParseResult {
        boolean success;
        Object parsed;
        int fixAttempts;
        String lastError;
    }

    /**
     * Информация о retry попытке
     */
    @lombok.Data
    @lombok.AllArgsConstructor
    public static class RetryInfo {
        private int attempt;
        private int maxAttempts;
        private String reason;
    }

    /**
     * Исключение для валидации AI ответов
     */
    public static class AiValidationException extends RuntimeException {
        public AiValidationException(String message) {
            super(message);
        }

        public AiValidationException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
