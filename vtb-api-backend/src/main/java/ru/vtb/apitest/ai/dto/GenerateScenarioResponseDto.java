package ru.vtb.apitest.ai.dto;

import lombok.*;
import ru.vtb.apitest.scenario.dto.ScenarioDto;

import java.util.List;

/**
 * DTO ответа на генерацию сценариев
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GenerateScenarioResponseDto {

    /**
     * Список сгенерированных сценариев
     */
    private List<ScenarioDto> scenarios;

    /**
     * Карта API составленная AI
     */
    private ApiMapDto apiMap;

    /**
     * Статус генерации
     */
    private String status;

    /**
     * Сообщение об ошибке (если есть)
     */
    private String errorMessage;

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ApiMapDto {
        /**
         * Список найденных эндпоинтов
         */
        private List<EndpointInfo> endpoints;

        /**
         * Общее описание API
         */
        private String description;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EndpointInfo {
        private String path;
        private String method;
        private String description;
        private Object requestSchema;
        private Object responseSchema;
    }
}
