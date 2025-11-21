package ru.vtb.apitest.mock.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
@Schema(description = "Ответ API с ошибкой")
public class ApiErrorResponse {

    @Schema(description = "Статус успешности операции", example = "false")
    private Boolean success;

    @Schema(description = "Код ошибки", example = "USER_NOT_FOUND")
    private String error;

    @Schema(description = "Описание ошибки", example = "Пользователь с ID 123 не найден")
    private String message;
}
