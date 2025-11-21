package ru.vtb.apitest.ai.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Сервис для работы с шаблонами промптов
 * Загружает шаблоны из resources/templates и подставляет переменные
 */
@Service
@Slf4j
public class PromptTemplateService {

    /**
     * Загрузить и заполнить шаблон
     * @param templateName имя файла шаблона (например, "generate_payload_prompt.txt")
     * @param variables переменные для подстановки (например, {{method}} -> "POST")
     */
    public String fillTemplate(String templateName, Map<String, String> variables) {
        try {
            // Загружаем шаблон из resources
            ClassPathResource resource = new ClassPathResource("templates/" + templateName);
            String template = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

            // Подставляем переменные
            for (Map.Entry<String, String> entry : variables.entrySet()) {
                String placeholder = "{{" + entry.getKey() + "}}";
                template = template.replace(placeholder, entry.getValue());
            }

            return template;

        } catch (IOException e) {
            log.error("Failed to load template: {}", templateName, e);
            throw new RuntimeException("Ошибка загрузки шаблона: " + templateName, e);
        }
    }

    /**
     * Шаблон для генерации payload
     */
    public String getGeneratePayloadPrompt(String method, String url, String schema) {
        return fillTemplate("generate_payload_prompt.txt", Map.of(
                "method", method != null ? method : "POST",
                "url", url != null ? url : "/api/endpoint",
                "schema", schema != null ? schema : "Схема не предоставлена"
        ));
    }

    /**
     * Шаблон для анализа API
     */
    public String getAnalyzeApiPrompt(String openapiSpec) {
        return fillTemplate("analyze_api_prompt.txt", Map.of(
                "openapi_spec", openapiSpec != null ? openapiSpec : "{}"
        ));
    }

    /**
     * Шаблон для предложений по улучшению
     */
    public String getSuggestImprovementsPrompt(String scenario, String executionResults) {
        return fillTemplate("suggest_improvements_prompt.txt", Map.of(
                "scenario", scenario != null ? scenario : "{}",
                "execution_results", executionResults != null ? executionResults : "{}"
        ));
    }

    /**
     * Шаблон для создания карты API из OpenAPI спецификации
     * @param apiSpec OpenAPI/Swagger спецификация в формате YAML или JSON
     * @return промпт для AI с инструкциями по созданию карты API
     */
    public String getCreateApiMapPrompt(String apiSpec) {
        return fillTemplate("create_api_map.txt", Map.of(
                "api_spec", apiSpec != null ? apiSpec : "{}"
        ));
    }

    /**
     * Шаблон для выбора приоритетных эндпоинтов для тестирования
     * @param endpoints JSON-строка с массивом эндпоинтов
     * @param additionalInstructions дополнительные инструкции от пользователя
     * @param scenariosCount количество сценариев для генерации
     * @return промпт для AI с инструкциями по выбору эндпоинтов
     */
    public String getSelectEndpointsPrompt(String endpoints, String additionalInstructions, int scenariosCount) {
        return fillTemplate("select_endpoints.txt", Map.of(
                "endpoints", endpoints != null ? endpoints : "[]",
                "additional_instructions", additionalInstructions != null ? additionalInstructions : "Нет дополнительных инструкций",
                "scenarios_count", String.valueOf(scenariosCount)
        ));
    }

    /**
     * Шаблон для генерации тестового сценария для конкретного эндпоинта
     * @param endpoint JSON-строка с описанием эндпоинта
     * @param additionalInstructions дополнительные инструкции от пользователя
     * @param authHeaderName название header для авторизации (опционально)
     * @param authHeaderValue значение header для авторизации (опционально)
     * @return промпт для AI с инструкциями по генерации сценария
     */
    public String getGenerateScenarioPrompt(String endpoint, String additionalInstructions,
                                           String authHeaderName, String authHeaderValue) {
        // Формируем инструкции по authorization header
        String authInstructions = "";
        if (authHeaderName != null && !authHeaderName.trim().isEmpty() &&
            authHeaderValue != null && !authHeaderValue.trim().isEmpty()) {
            authInstructions = String.format(
                "\n\n==== AUTHORIZATION HEADER ====\n" +
                "Добавь следующий header ко ВСЕМ request блокам:\n" +
                "\"%s\": \"%s\"\n\n" +
                "ВАЖНО: Этот header должен быть добавлен в поле \"headers\" КАЖДОГО request блока!",
                authHeaderName, authHeaderValue
            );
        }

        return fillTemplate("generate_scenario.txt", Map.of(
                "endpoint", endpoint != null ? endpoint : "{}",
                "additional_instructions", (additionalInstructions != null ? additionalInstructions : "Нет дополнительных инструкций") + authInstructions
        ));
    }
}
