package ru.vtb.apitest.run.dto;

import jakarta.validation.constraints.NotNull;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.*;
import ru.vtb.apitest.run.entity.RunEntity;

import java.util.Map;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class RunStartDto {

    @NotNull(message = "ID сценария обязателен")
    private UUID scenarioId;

    @NotNull(message = "Режим выполнения обязателен")
    private RunEntity.RunMode mode;

    private Map<String, Object> config;
}
