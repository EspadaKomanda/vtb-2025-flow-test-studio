package ru.vtb.apitest.ai.dto;

import lombok.*;

import java.util.UUID;

/**
 * DTO запроса на генерацию сценариев с помощью AI
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GenerateScenarioRequestDto {

    /**
     * ID проекта для которого генерируются сценарии
     */
    private UUID projectId;

    /**
     * OpenAPI/Swagger спецификация в JSON/YAML
     */
    private String apiSpec;

    /**
     * URL к Swagger документации (альтернатива apiSpec)
     */
    private String swaggerUrl;

    /**
     * Количество сценариев для генерации
     */
    private Integer scenariosCount;

    /**
     * Дополнительные инструкции для AI
     */
    private String additionalInstructions;

    /**
     * Название header для авторизации (например: "Authorization", "X-API-Key")
     */
    private String authHeaderName;

    /**
     * Значение header для авторизации (например: "Bearer token")
     */
    private String authHeaderValue;
}
