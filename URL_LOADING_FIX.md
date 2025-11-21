# Исправление: Загрузка OpenAPI по URL

## Проблема

При попытке загрузить OpenAPI спецификацию по URL (`http://localhost:8080/api-docs`) возникала ошибка:

```
java.lang.IllegalArgumentException: Cannot construct instance of `java.util.LinkedHashMap`
no String-argument constructor/factory method to deserialize from String value
('http://localhost:8080/api-docs')
```

**Причина:** `OpenAPIV3Parser.readContents()` ожидает JSON/YAML контент, а не URL.

## Решение

Обновлён `OpenApiResolverService` для поддержки двух режимов:

### 1. Автоопределение типа входных данных

```java
private boolean isUrl(String input) {
    String trimmed = input.trim();

    // Проверяем протокол
    if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
        return true;
    }

    // Проверяем что это НЕ JSON/YAML
    if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
        return false; // JSON
    }

    if (trimmed.startsWith("openapi:") || trimmed.startsWith("swagger:")) {
        return false; // YAML
    }

    return false;
}
```

### 2. Использование правильного метода парсинга

```java
OpenAPI openAPI;

if (isUrl(apiSpecOrUrl)) {
    log.info("Input detected as URL: {}", apiSpecOrUrl);
    // Используем readLocation для загрузки по URL
    openAPI = new OpenAPIV3Parser().readLocation(apiSpecOrUrl, null, options).getOpenAPI();
} else {
    log.info("Input detected as content");
    // Используем readContents для парсинга контента
    openAPI = new OpenAPIV3Parser().readContents(apiSpecOrUrl, null, options).getOpenAPI();
}
```

## Поддерживаемые форматы

### URL (через readLocation):
- ✅ `http://localhost:8080/api-docs`
- ✅ `https://api.example.com/swagger.json`
- ✅ `http://example.com/openapi.yaml`

### Контент (через readContents):
- ✅ JSON: `{"openapi": "3.0.0", ...}`
- ✅ YAML: `openapi: 3.0.0\n...`

## Логи

### При загрузке по URL:
```
Input detected as URL: http://localhost:8080/api-docs
OpenAPI parsed successfully: 8 paths found
```

### При загрузке контента:
```
Input detected as content
OpenAPI parsed successfully: 8 paths found
```

## Измененные файлы

- `/Users/doroshkom/my/vtb_api/vtb-api-backend/src/main/java/ru/vtb/apitest/ai/service/OpenApiResolverService.java`
  - Обновлён `parseAndResolveRefs()` - автоопределение и загрузка по URL
  - Обновлён `extractEndpointsWithResolvedSchemas()` - поддержка URL
  - Добавлен `isUrl()` - определение типа входных данных

## Тестирование

### 1. Перезапустить backend
```bash
cd /Users/doroshkom/my/vtb_api/vtb-api-backend
mvn clean install
mvn spring-boot:run
```

### 2. Проверить загрузку по URL
- Открыть frontend
- Выбрать "URL" как источник Swagger
- Ввести `http://localhost:8080/api-docs`
- Нажать "Сгенерировать"

### 3. Проверить логи
```bash
tail -f backend.log | grep -E "(Input detected|OpenAPI parsed)"
```

**Ожидаемый вывод:**
```
Input detected as URL: http://localhost:8080/api-docs
OpenAPI parsed successfully: 8 paths found
```

## Результат

✅ Поддержка загрузки OpenAPI по URL
✅ Поддержка загрузки контента (JSON/YAML)
✅ Автоматическое определение типа входных данных
✅ Корректная обработка обоих форматов
