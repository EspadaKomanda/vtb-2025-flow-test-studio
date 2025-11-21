package ru.vtb.apitest.run.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.*;
import ru.vtb.apitest.run.entity.BlockResultEntity;

import java.util.List;
import java.util.Map;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlockResultDto {
    private String blockId;
    private String blockName;
    private String blockType;
    private BlockResultEntity.BlockStatus status;
    private Integer statusCode;
    private String method;
    private String url;
    private Map<String, String> headers;
    private Map<String, Object> payload;
    private Map<String, Object> response;
    private String error;
    private ValidationResultDto validationResult;
    private Long executionTimeMs;

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ValidationResultDto {
        private Boolean isValid;
        private List<String> errors;
    }
}
