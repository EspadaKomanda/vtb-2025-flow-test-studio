package ru.vtb.apitest.run.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.*;
import ru.vtb.apitest.run.entity.BlockResultEntity;

import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlockResultDto {
    private String blockId;
    private BlockResultEntity.BlockStatus status;
    private Integer statusCode;
    private Object response;
    private String error;
    private ValidationResultDto validationResult;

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
