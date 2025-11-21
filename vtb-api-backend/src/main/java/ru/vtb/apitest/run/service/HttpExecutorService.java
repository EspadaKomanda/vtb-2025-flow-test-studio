package ru.vtb.apitest.run.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import ru.vtb.apitest.scenario.dto.BlockDto;

import java.time.Duration;
import java.util.Map;

/**
 * Сервис для выполнения HTTP запросов к тестируемым API
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class HttpExecutorService {

    @Value("${api.target.base-url}")
    private String targetBaseUrl;

    private final WebClient webClient = WebClient.builder()
            .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .build();

    private final ObjectMapper objectMapper;

    /**
     * Выполнить HTTP запрос блока
     * Возвращает объект с результатом выполнения
     */
    public ExecutionResult executeBlock(BlockDto block) {
        log.debug("Executing block: {} - {} {}", block.getId(), block.getMethod(), block.getUrl());

        try {
            ResponseWithStatus result = executeRequest(block);

            // Парсим ответ
            Object parsedResponse = parseResponse(result.body);

            return ExecutionResult.success(parsedResponse, result.statusCode);

        } catch (WebClientResponseException e) {
            // HTTP ошибка (4xx, 5xx)
            log.error("HTTP error for block {}: {} {}", block.getId(), e.getStatusCode(), e.getMessage());
            return ExecutionResult.failure(
                    e.getMessage(),
                    e.getStatusCode().value(),
                    e.getResponseBodyAsString()
            );

        } catch (Exception e) {
            // Другие ошибки (timeout, network, etc.)
            log.error("Execution error for block {}: {}", block.getId(), e.getMessage(), e);
            return ExecutionResult.failure(e.getMessage(), 0, null);
        }
    }

    /**
     * Выполнить HTTP запрос
     */
    private ResponseWithStatus executeRequest(BlockDto block) {
        WebClient.RequestHeadersUriSpec<?> requestSpec;

        // Выбираем метод запроса
        String method = block.getMethod().toUpperCase();
        String url = resolveUrl(block.getUrl());

        // Создаем базовый запрос в зависимости от метода
        switch (method) {
            case "GET":
                requestSpec = webClient.get();
                break;
            case "POST":
                requestSpec = webClient.post();
                break;
            case "PUT":
                requestSpec = webClient.put();
                break;
            case "PATCH":
                requestSpec = webClient.patch();
                break;
            case "DELETE":
                requestSpec = webClient.delete();
                break;
            default:
                throw new IllegalArgumentException("Unsupported HTTP method: " + method);
        }

        // Устанавливаем URI
        WebClient.RequestHeadersSpec<?> headersSpec = requestSpec.uri(url);

        // Добавляем headers
        if (block.getHeaders() != null && !block.getHeaders().isEmpty()) {
            for (Map.Entry<String, String> header : block.getHeaders().entrySet()) {
                headersSpec = headersSpec.header(header.getKey(), header.getValue());
            }
        }

        // Добавляем body для POST/PUT/PATCH
        if (block.getPayload() != null &&
                ("POST".equals(method) || "PUT".equals(method) || "PATCH".equals(method))) {
            var entity = ((WebClient.RequestBodySpec) headersSpec)
                    .bodyValue(block.getPayload())
                    .retrieve()
                    .toEntity(String.class)
                    .timeout(Duration.ofSeconds(30))
                    .block();

            return new ResponseWithStatus(entity.getBody(), entity.getStatusCode().value());
        } else {
            // Для GET и DELETE просто выполняем запрос
            var entity = headersSpec
                    .retrieve()
                    .toEntity(String.class)
                    .timeout(Duration.ofSeconds(30))
                    .block();

            return new ResponseWithStatus(entity.getBody(), entity.getStatusCode().value());
        }
    }

    /**
     * Разрешает относительные URL путем добавления базового URL
     */
    private String resolveUrl(String url) {
        if (url == null || url.isEmpty()) {
            throw new IllegalArgumentException("URL cannot be null or empty");
        }

        // Если URL относительный (начинается с /), добавляем базовый URL
        if (url.startsWith("/")) {
            String baseUrl = targetBaseUrl;
            // Убираем trailing slash из baseUrl если есть
            if (baseUrl.endsWith("/")) {
                baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
            }
            String fullUrl = baseUrl + url;
            log.debug("Resolved relative URL: {} -> {}", url, fullUrl);
            return fullUrl;
        }

        // Если URL абсолютный, возвращаем как есть
        return url;
    }

    /**
     * Парсит строку ответа в объект
     */
    private Object parseResponse(String responseBody) {
        if (responseBody == null || responseBody.trim().isEmpty()) {
            return null;
        }

        try {
            // Пытаемся распарсить как JSON
            return objectMapper.readValue(responseBody, Object.class);
        } catch (Exception e) {
            // Если не JSON - возвращаем как строку
            return responseBody;
        }
    }

    /**
     * Результат выполнения блока
     */
    @lombok.Data
    @lombok.Builder
    public static class ExecutionResult {
        private boolean success;
        private Object response;
        private String error;
        private Integer statusCode;

        public static ExecutionResult success(Object response, Integer statusCode) {
            return ExecutionResult.builder()
                    .success(true)
                    .response(response)
                    .statusCode(statusCode)
                    .build();
        }

        public static ExecutionResult failure(String error, Integer statusCode, String responseBody) {
            return ExecutionResult.builder()
                    .success(false)
                    .error(error)
                    .statusCode(statusCode)
                    .response(responseBody)
                    .build();
        }
    }

    /**
     * Обертка для ответа с телом и статус кодом
     */
    @lombok.Data
    @lombok.AllArgsConstructor
    private static class ResponseWithStatus {
        private String body;
        private int statusCode;
    }
}
