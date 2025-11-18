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
@Schema(description = "Успешный ответ API с данными")
public class ApiSuccessResponse<T> {

    @Schema(description = "Статус успешности операции", example = "true")
    private Boolean success;

    @Schema(description = "Данные ответа")
    private T data;

    @Schema(description = "Дополнительное сообщение", example = "Операция выполнена успешно")
    private String message;

    @Schema(description = "Общее количество элементов (для списков)", example = "10")
    private Integer total;
}
