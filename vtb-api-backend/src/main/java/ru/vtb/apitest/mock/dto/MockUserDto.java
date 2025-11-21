package ru.vtb.apitest.mock.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
@Schema(description = "Пользователь")
public class MockUserDto {

    @Schema(description = "ID пользователя", example = "123e4567-e89b-12d3-a456-426614174000")
    private UUID id;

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

    @Schema(description = "Возраст пользователя", example = "25")
    private Integer age;

    @Schema(description = "Город", example = "Москва")
    private String city;

    @Schema(description = "Активен ли пользователь", example = "true")
    private Boolean active;

    @Schema(description = "Дата создания", example = "2025-11-15T10:30:00")
    private LocalDateTime createdAt;

    @Schema(description = "Дата обновления", example = "2025-11-15T10:30:00")
    private LocalDateTime updatedAt;
}
