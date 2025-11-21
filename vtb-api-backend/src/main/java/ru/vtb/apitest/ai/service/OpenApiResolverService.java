package ru.vtb.apitest.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.parser.OpenAPIV3Parser;
import io.swagger.v3.parser.core.models.ParseOptions;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Сервис для парсинга OpenAPI/Swagger спецификации и резолвинга всех $ref ссылок
 * Преобразует спецификацию в полностью развёрнутый JSON без внутренних ссылок
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class OpenApiResolverService {

    private final ObjectMapper objectMapper;

    /**
     * Парсит OpenAPI спецификацию и резолвит все $ref ссылки
     * @param apiSpecOrUrl OpenAPI спецификация в формате JSON/YAML или URL к спецификации
     * @return Полностью развёрнутая спецификация в JSON
     */
    public String parseAndResolveRefs(String apiSpecOrUrl) {
        try {
            log.info("Parsing OpenAPI specification...");

            // Парсим OpenAPI спецификацию
            ParseOptions options = new ParseOptions();
            options.setResolve(true); // Автоматический резолвинг $ref
            options.setResolveFully(true); // Полный резолвинг всех ссылок

            OpenAPI openAPI;

            // Проверяем является ли входные данные URL или контентом
            if (isUrl(apiSpecOrUrl)) {
                log.info("Input detected as URL: {}", apiSpecOrUrl);
                // Используем readLocation для загрузки по URL
                openAPI = new OpenAPIV3Parser().readLocation(apiSpecOrUrl, null, options).getOpenAPI();
            } else {
                log.info("Input detected as content");
                // Используем readContents для парсинга контента
                openAPI = new OpenAPIV3Parser().readContents(apiSpecOrUrl, null, options).getOpenAPI();
            }

            if (openAPI == null) {
                throw new RuntimeException("Не удалось распарсить OpenAPI спецификацию");
            }

            log.info("OpenAPI parsed successfully: {} paths found",
                    openAPI.getPaths() != null ? openAPI.getPaths().size() : 0);

            // Конвертируем в JSON с полностью развёрнутыми схемами
            String resolvedJson = objectMapper.writeValueAsString(openAPI);
            log.info("OpenAPI converted to JSON with resolved refs");

            return resolvedJson;

        } catch (Exception e) {
            log.error("Failed to parse and resolve OpenAPI specification", e);
            throw new RuntimeException("Ошибка парсинга OpenAPI: " + e.getMessage(), e);
        }
    }

    /**
     * Извлекает список эндпоинтов из OpenAPI спецификации с полностью развёрнутыми схемами
     * @param apiSpecOrUrl OpenAPI спецификация в формате JSON/YAML или URL к спецификации
     * @return Список эндпоинтов с развёрнутыми requestSchema и responseSchema
     */
    public List<Map<String, Object>> extractEndpointsWithResolvedSchemas(String apiSpecOrUrl) {
        try {
            log.info("Extracting endpoints with resolved schemas...");

            // Парсим с резолвингом
            ParseOptions options = new ParseOptions();
            options.setResolve(true);
            options.setResolveFully(true);

            OpenAPI openAPI;

            // Проверяем является ли входные данные URL или контентом
            if (isUrl(apiSpecOrUrl)) {
                log.info("Input detected as URL: {}", apiSpecOrUrl);
                // Используем readLocation для загрузки по URL
                openAPI = new OpenAPIV3Parser().readLocation(apiSpecOrUrl, null, options).getOpenAPI();
            } else {
                log.info("Input detected as content");
                // Используем readContents для парсинга контента
                openAPI = new OpenAPIV3Parser().readContents(apiSpecOrUrl, null, options).getOpenAPI();
            }

            if (openAPI == null || openAPI.getPaths() == null) {
                log.warn("No paths found in OpenAPI specification");
                return Collections.emptyList();
            }

            List<Map<String, Object>> endpoints = new ArrayList<>();

            // Проходим по всем путям и операциям
            for (Map.Entry<String, PathItem> pathEntry : openAPI.getPaths().entrySet()) {
                String path = pathEntry.getKey();
                PathItem pathItem = pathEntry.getValue();

                // Обрабатываем каждую HTTP операцию
                processOperation(path, "GET", pathItem.getGet(), endpoints);
                processOperation(path, "POST", pathItem.getPost(), endpoints);
                processOperation(path, "PUT", pathItem.getPut(), endpoints);
                processOperation(path, "PATCH", pathItem.getPatch(), endpoints);
                processOperation(path, "DELETE", pathItem.getDelete(), endpoints);
            }

            log.info("Extracted {} endpoints with resolved schemas", endpoints.size());
            return endpoints;

        } catch (Exception e) {
            log.error("Failed to extract endpoints", e);
            throw new RuntimeException("Ошибка извлечения эндпоинтов: " + e.getMessage(), e);
        }
    }

    /**
     * Обрабатывает одну HTTP операцию и добавляет её в список эндпоинтов
     */
    private void processOperation(String path, String method, Operation operation, List<Map<String, Object>> endpoints) {
        if (operation == null) {
            return;
        }

        try {
            Map<String, Object> endpoint = new HashMap<>();
            endpoint.put("path", path);
            endpoint.put("method", method);
            endpoint.put("description", operation.getSummary() != null ? operation.getSummary() : operation.getDescription());

            // Извлекаем requestSchema (полностью развёрнутый)
            Object requestSchema = extractRequestSchema(operation);
            if (requestSchema != null) {
                endpoint.put("requestSchema", requestSchema);
            }

            // Извлекаем responseSchema (полностью развёрнутый)
            Object responseSchema = extractResponseSchema(operation);
            if (responseSchema != null) {
                endpoint.put("responseSchema", responseSchema);
            }

            endpoints.add(endpoint);
            log.debug("Processed endpoint: {} {}", method, path);

        } catch (Exception e) {
            log.error("Failed to process operation {} {}", method, path, e);
        }
    }

    /**
     * Извлекает полностью развёрнутую request схему из операции
     */
    private Object extractRequestSchema(Operation operation) {
        try {
            RequestBody requestBody = operation.getRequestBody();
            if (requestBody == null || requestBody.getContent() == null) {
                return null;
            }

            Content content = requestBody.getContent();
            MediaType mediaType = content.get("application/json");
            if (mediaType == null) {
                mediaType = content.values().stream().findFirst().orElse(null);
            }

            if (mediaType == null || mediaType.getSchema() == null) {
                return null;
            }

            Schema<?> schema = mediaType.getSchema();

            // Конвертируем schema в JSON (уже без $ref, т.к. резолвинг включён)
            return convertSchemaToJson(schema);

        } catch (Exception e) {
            log.error("Failed to extract request schema", e);
            return null;
        }
    }

    /**
     * Извлекает полностью развёрнутую response схему из операции
     */
    private Object extractResponseSchema(Operation operation) {
        try {
            if (operation.getResponses() == null) {
                return null;
            }

            // Берём первый успешный ответ (200, 201, etc.)
            ApiResponse response = operation.getResponses().get("200");
            if (response == null) {
                response = operation.getResponses().get("201");
            }
            if (response == null) {
                response = operation.getResponses().values().stream().findFirst().orElse(null);
            }

            if (response == null || response.getContent() == null) {
                return null;
            }

            MediaType mediaType = response.getContent().get("application/json");
            if (mediaType == null) {
                mediaType = response.getContent().values().stream().findFirst().orElse(null);
            }

            if (mediaType == null || mediaType.getSchema() == null) {
                return null;
            }

            Schema<?> schema = mediaType.getSchema();

            // Конвертируем schema в JSON (уже без $ref)
            return convertSchemaToJson(schema);

        } catch (Exception e) {
            log.error("Failed to extract response schema", e);
            return null;
        }
    }

    /**
     * Конвертирует Swagger Schema объект в JSON Map
     * Все $ref уже развёрнуты благодаря ParseOptions.setResolveFully(true)
     */
    private Map<String, Object> convertSchemaToJson(Schema<?> schema) {
        try {
            // Используем Jackson для сериализации схемы в JSON
            String jsonString = objectMapper.writeValueAsString(schema);
            @SuppressWarnings("unchecked")
            Map<String, Object> result = objectMapper.readValue(jsonString, Map.class);

            // Очищаем от null полей и служебных атрибутов для компактности
            cleanSchema(result);

            return result;

        } catch (Exception e) {
            log.error("Failed to convert schema to JSON", e);
            return null;
        }
    }

    /**
     * Рекурсивно очищает схему от null полей и служебных атрибутов Swagger
     * Это делает схему гораздо компактнее и уменьшает размер JSON
     */
    @SuppressWarnings("unchecked")
    private void cleanSchema(Map<String, Object> schema) {
        if (schema == null) {
            return;
        }

        // Список служебных полей Swagger, которые не нужны AI
        List<String> fieldsToRemove = Arrays.asList(
            "exampleSetFlag", "$schema", "deprecated", "readOnly", "writeOnly",
            "xml", "externalDocs", "discriminator", "nullable",
            "title", "multipleOf", "maximum", "exclusiveMaximum",
            "minimum", "exclusiveMinimum", "maxLength", "minLength",
            "pattern", "maxItems", "minItems", "uniqueItems",
            "maxProperties", "minProperties", "additionalProperties"
        );

        // Удаляем служебные поля
        fieldsToRemove.forEach(schema::remove);

        // Удаляем все null значения
        schema.entrySet().removeIf(entry -> entry.getValue() == null);

        // Рекурсивно очищаем вложенные объекты
        for (Map.Entry<String, Object> entry : schema.entrySet()) {
            Object value = entry.getValue();

            if (value instanceof Map) {
                cleanSchema((Map<String, Object>) value);
            } else if (value instanceof List) {
                List<?> list = (List<?>) value;
                for (Object item : list) {
                    if (item instanceof Map) {
                        cleanSchema((Map<String, Object>) item);
                    }
                }
            }
        }
    }

    /**
     * Проверяет содержит ли JSON нерезолвленные $ref ссылки
     */
    public boolean containsUnresolvedRefs(String jsonString) {
        return jsonString != null && jsonString.contains("\"$ref\"");
    }

    /**
     * Логирует статистику по резолвингу
     */
    public void logResolutionStats(String before, String after) {
        try {
            int refsBefore = countRefs(before);
            int refsAfter = countRefs(after);

            log.info("Resolution stats: {} $ref links before, {} after (resolved: {})",
                    refsBefore, refsAfter, refsBefore - refsAfter);

        } catch (Exception e) {
            log.error("Failed to log resolution stats", e);
        }
    }

    /**
     * Подсчитывает количество $ref ссылок в JSON
     */
    private int countRefs(String jsonString) {
        if (jsonString == null) {
            return 0;
        }

        int count = 0;
        int index = 0;
        String searchString = "\"$ref\"";

        while ((index = jsonString.indexOf(searchString, index)) != -1) {
            count++;
            index += searchString.length();
        }

        return count;
    }

    /**
     * Проверяет является ли строка URL
     * @param input входная строка
     * @return true если это URL, false если это контент
     */
    private boolean isUrl(String input) {
        if (input == null || input.trim().isEmpty()) {
            return false;
        }

        String trimmed = input.trim();

        // Проверяем что строка начинается с http:// или https://
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return true;
        }

        // Проверяем что это не JSON (не начинается с { или [)
        // и не YAML (не начинается с openapi: или swagger:)
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            return false; // Это JSON
        }

        if (trimmed.startsWith("openapi:") || trimmed.startsWith("swagger:")) {
            return false; // Это YAML
        }

        // Если строка короткая и содержит пробелы - скорее всего не URL
        if (trimmed.length() < 200 && !trimmed.contains(" ") && !trimmed.contains("\n")) {
            // Может быть URL без протокола или относительный путь
            return trimmed.contains(".") && (trimmed.endsWith(".json") ||
                    trimmed.endsWith(".yaml") || trimmed.endsWith(".yml") ||
                    trimmed.contains("/api") || trimmed.contains("swagger") ||
                    trimmed.contains("openapi"));
        }

        return false;
    }
}
