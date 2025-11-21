package ru.vtb.apitest.scenario.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ScenarioCreateDto {

    @NotNull(message = "ID проекта обязателен")
    private UUID projectId;

    @NotBlank(message = "Название сценария обязательно")
    @Size(max = 255, message = "Название не должно превышать 255 символов")
    private String name;

    private String description;

    @NotNull(message = "Конфигурация flow обязательна")
    private FlowConfigDto flowConfig;
}
