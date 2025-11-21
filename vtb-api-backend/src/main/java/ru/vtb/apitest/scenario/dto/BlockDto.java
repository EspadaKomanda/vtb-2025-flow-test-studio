package ru.vtb.apitest.scenario.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.*;

import java.util.List;
import java.util.Map;

/**
 * DTO для блока в сценарии
 * Может быть request, validator или condition
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlockDto {
    private String id;
    private String type; // 'request' | 'validator' | 'condition'
    private String name;
    private Integer orderIndex;
    private Boolean isLocked;

    // Для блоков типа 'request'
    private String method; // GET, POST, PUT, PATCH, DELETE
    private String url;
    private Object payload;
    private Map<String, String> headers;
    private Object expectedResponse;

    // Для блоков типа 'validator'
    private List<String> rules; // ['status_code:200', 'schema_valid'] - простая валидация
    private String script; // JavaScript или Python код для гибкой валидации
    private String scriptType; // 'javascript' или 'python'
}
