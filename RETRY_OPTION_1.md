# Вариант 1: Retry при ошибке парсинга

## Изменения в ChatGptService.java

```java
/**
 * Парсить JSON ответ из текста с retry при ошибках
 */
public Object parseJsonResponseWithRetry(String response, String originalPrompt, Consumer<RetryInfo> onRetry) {
    int maxAttempts = 3;
    int attempt = 0;

    while (attempt < maxAttempts) {
        attempt++;

        try {
            // Пытаемся распарсить текущий ответ
            return parseJsonResponse(response);

        } catch (AiValidationException e) {
            log.warn("JSON parsing failed on attempt {}: {}", attempt, e.getMessage());

            if (attempt >= maxAttempts) {
                throw new RuntimeException(
                    "Не удалось распарсить JSON после " + maxAttempts + " попыток", e
                );
            }

            // Уведомляем о retry
            if (onRetry != null) {
                onRetry.accept(new RetryInfo(
                    attempt,
                    maxAttempts,
                    "Ошибка парсинга JSON: " + e.getMessage()
                ));
            }

            // Делаем полный retry - новый запрос к AI
            log.info("Retrying full AI request due to JSON parsing error...");
            response = sendRequestWithRetry(originalPrompt, onRetry);
        }
    }

    throw new RuntimeException("Не удалось распарсить JSON");
}

/**
 * Улучшенный метод парсинга с валидацией
 */
private Object parseJsonResponse(String response) throws AiValidationException {
    try {
        // Убираем markdown оборачивание
        String cleaned = cleanMarkdown(response);

        // Пытаемся распарсить
        Object parsed = objectMapper.readValue(cleaned, Object.class);

        if (parsed == null) {
            throw new AiValidationException("Parsed JSON is null");
        }

        // Дополнительная валидация структуры
        validateJsonStructure(parsed);

        return parsed;

    } catch (Exception e) {
        throw new AiValidationException(
            "Невозможно распарсить JSON: " + e.getMessage() +
            "\nОтвет: " + response.substring(0, Math.min(200, response.length())),
            e
        );
    }
}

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

    // Парсим с retry при ошибках парсинга
    Object parsed = chatGptService.parseJsonResponseWithRetry(
        aiResponse,
        prompt,  // передаем оригинальный prompt для retry
        retryInfo -> {
            sendProgress(AiProgressDto.retryAttempt(
                taskId, "API_MAP_PARSE",
                retryInfo.getAttempt(), retryInfo.getMaxAttempts(),
                "Ошибка парсинга JSON, повторный запрос к AI"
            ));
        }
    );

    // ... дальше обработка
}
```

## Плюсы варианта 1

- ✅ Простая реализация (расширение текущего retry)
- ✅ Каждый retry = свежая попытка AI
- ✅ Может помочь при случайных глюках AI

## Минусы варианта 1

- ❌ Дорого (каждый retry = 1000 токенов)
- ❌ Медленно (каждый retry = 5-10 секунд)
- ❌ Не решает проблему если AI систематически плохо форматирует

## Когда использовать

- AI редко ошибается в форматировании
- Токены не критичны по цене
- Простота важнее оптимизации
