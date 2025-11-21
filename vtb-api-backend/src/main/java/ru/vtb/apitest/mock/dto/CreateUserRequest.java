package ru.vtb.apitest.mock.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
@Schema(description = "Запрос на создание пользователя")
public class CreateUserRequest {

    @NotBlank(message = "Имя обязательно")
    @Schema(description = "Имя пользователя", example = "Иван", required = true)
    private String firstName;

    @NotBlank(message = "Фамилия обязательна")
    @Schema(description = "Фамилия пользователя", example = "Иванов", required = true)
    private String lastName;

    @NotBlank(message = "Email обязателен")
    @Email(message = "Некорректный email")
    @Schema(description = "Email пользователя", example = "ivan@example.com", required = true)
    private String email;

    @Min(value = 1, message = "Возраст должен быть больше 0")
    @Schema(description = "Возраст пользователя", example = "25", minimum = "1", maximum = "150")
    private Integer age;

    @Schema(description = "Город", example = "Москва")
    private String city;

    @Schema(description = "Активен ли пользователь (по умолчанию true)", example = "true")
    private Boolean active;
}
