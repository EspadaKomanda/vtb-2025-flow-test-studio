# Вариант 2: Дообработка через AI (Fix Prompt)

## Изменения в ChatGptService.java

```java
/**
 * Парсить JSON ответ с автоматическим исправлением через AI
 */
public Object parseJsonResponseWithFix(
        String response,
        String originalPrompt,
        Consumer<RetryInfo> onRetry) {

    int maxAttempts = 3;
    int attempt = 0;
    String currentResponse = response;

    while (attempt < maxAttempts) {
        attempt++;

        try {
            // Пытаемся распарсить
            return parseJsonResponse(currentResponse);

        } catch (AiValidationException e) {
            log.warn("JSON parsing failed on attempt {}: {}", attempt, e.getMessage());

            if (attempt >= maxAttempts) {
                throw new RuntimeException(
                    "Не удалось распарсить JSON после " + maxAttempts + " попыток:\n" +
                    "Последняя ошибка: " + e.getMessage() + "\n" +
                    "Ответ: " + currentResponse.substring(0, Math.min(500, currentResponse.length())),
                    e
                );
            }

            // Уведомляем о попытке исправления
            if (onRetry != null) {
                onRetry.accept(new RetryInfo(
                    attempt,
                    maxAttempts,
                    "Запрос исправления формата JSON"
                ));
            }

            // КЛЮЧЕВОЕ ОТЛИЧИЕ: Просим AI исправить формат
            log.info("Attempting to fix JSON format via AI...");
            currentResponse = fixJsonFormat(currentResponse, e.getMessage());
        }
    }

    throw new RuntimeException("Не удалось распарсить JSON");
}

/**
 * Попросить AI исправить формат JSON
 */
private String fixJsonFormat(String brokenJson, String errorMessage) {
    String fixPrompt = buildFixPrompt(brokenJson, errorMessage);

    log.debug("Sending fix request to AI");

    try {
        // Отправляем короткий запрос на исправление
        String fixedResponse = executeSingleRequest(fixPrompt);

        log.info("Received fixed JSON from AI: {} chars", fixedResponse.length());
        return fixedResponse;

    } catch (Exception e) {
        log.error("Failed to fix JSON via AI: {}", e.getMessage());
        // Если fix не удался, возвращаем оригинал для следующей попытки retry
        return brokenJson;
    }
}

/**
 * Создать prompt для исправления JSON
 */
private String buildFixPrompt(String brokenJson, String errorMessage) {
    return String.format("""
        The previous JSON response has formatting errors.

        ERROR: %s

        BROKEN JSON:
        %s

        INSTRUCTIONS:
        1. Fix all JSON formatting issues
        2. Remove any markdown formatting (```, ```json)
        3. Remove any comments
        4. Ensure all quotes are proper JSON quotes
        5. Ensure proper nesting and closing of brackets
        6. Return ONLY the fixed JSON, nothing else

        FIXED JSON:
        """,
        errorMessage,
        brokenJson.substring(0, Math.min(3000, brokenJson.length()))
    );
}

/**
 * Улучшенный парсинг с детальной валидацией
 */
private Object parseJsonResponse(String response) throws AiValidationException {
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

    } catch (JsonProcessingException e) {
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
    } catch (Exception e) {
        throw new AiValidationException(
            "Unexpected error during JSON parsing: " + e.getMessage(),
            e
        );
    }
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
```

## Использование в AiScenarioGeneratorService

```java
private GenerateScenarioResponseDto.ApiMapDto createApiMapWithProgress(
        GenerateScenarioRequestDto request, String taskId) {

    String apiSpec = request.getApiSpec();
    String prompt = promptTemplateService.getCreateApiMapPrompt(apiSpec);

    // Отправляем запрос с retry
    String aiResponse = chatGptService.sendRequestWithRetry(prompt, retryInfo -> {
        sendProgress(AiProgressDto.retryAttempt(
            taskId, "API_MAP",
            retryInfo.getAttempt(), retryInfo.getMaxAttempts(),
            retryInfo.getReason()
        ));
    });

    // Парсим с автоматическим исправлением через AI
    Object parsed = chatGptService.parseJsonResponseWithFix(
        aiResponse,
        prompt,
        retryInfo -> {
            sendProgress(AiProgressDto.retryAttempt(
                taskId, "API_MAP_FIX",
                retryInfo.getAttempt(), retryInfo.getMaxAttempts(),
                "AI исправляет формат JSON"
            ));
        }
    );

    // ... дальше обработка
}
```

## Новый prompt template

Создать файл `src/main/resources/templates/fix_json_prompt.txt`:

```text
The previous JSON response has formatting errors and cannot be parsed.

ERROR MESSAGE:
{{error_message}}

BROKEN JSON:
{{broken_json}}

TASK:
Fix this JSON to make it valid and parseable. Follow these rules strictly:

1. Remove ALL markdown formatting (```, ```json, etc.)
2. Remove ALL comments (// and /* */)
3. Ensure ALL strings use double quotes (not single quotes)
4. Remove trailing commas before closing brackets
5. Ensure proper bracket nesting: { [ ] }
6. Escape special characters in strings properly
7. Ensure all keys are strings with double quotes

IMPORTANT:
- Return ONLY the fixed JSON
- Do NOT add any explanation or text
- Do NOT wrap in markdown
- Do NOT add comments

FIXED JSON:
```

## Плюсы варианта 2

- ✅ Быстро (fix запрос = 1-2 секунды)
- ✅ Дешево (fix = ~100 токенов vs 1000)
- ✅ AI понимает контекст проблемы
- ✅ Работает для большинства ошибок форматирования
- ✅ Экономия до 70% токенов

## Минусы варианта 2

- ❌ Сложнее реализация
- ❌ Может не помочь при совсем сломанном ответе
- ❌ Дополнительный prompt нужно поддерживать

## Когда использовать

- AI часто ошибается в форматировании
- Токены дорогие
- Скорость важна
- Ошибки обычно простые (markdown, комментарии, trailing commas)

## Статистика экономии

```
Сценарий: Генерация 5 сценариев, 2 ошибки парсинга

Вариант 1 (Full Retry):
- 5 основных запросов: 5000 токенов
- 2 retry: 2000 токенов
ИТОГО: 7000 токенов, ~$0.14

Вариант 2 (Fix Prompt):
- 5 основных запросов: 5000 токенов
- 2 fix: 200 токенов
ИТОГО: 5200 токенов, ~$0.10
ЭКОНОМИЯ: 26% ($0.04)
```

## Fallback стратегия

Если fix не помог после 2 попыток, можно сделать fallback на полный retry:

```java
public Object parseJsonResponseWithFixAndFallback(
        String response,
        String originalPrompt,
        Consumer<RetryInfo> onRetry) {

    // Попытка 1: Fix
    try {
        return parseJsonResponseWithFix(response, originalPrompt, onRetry);
    } catch (RuntimeException e) {
        log.warn("Fix attempts failed, falling back to full retry");

        if (onRetry != null) {
            onRetry.accept(new RetryInfo(1, 1, "Fix не помог, полный retry"));
        }

        // Попытка 2: Полный retry
        String newResponse = sendRequestWithRetry(originalPrompt, onRetry);
        return parseJsonResponse(newResponse);
    }
}
```
