package ru.vtb.apitest.scenario.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ScenarioDto {
    private UUID id;
    private UUID projectId;
    private String name;
    private String description;
    private FlowConfigDto flowConfig;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
