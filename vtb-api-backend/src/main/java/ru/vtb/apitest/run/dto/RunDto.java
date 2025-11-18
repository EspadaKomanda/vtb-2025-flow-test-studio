package ru.vtb.apitest.run.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.*;
import ru.vtb.apitest.run.entity.RunEntity;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RunDto {
    private UUID id;
    private UUID scenarioId;
    private String scenarioName;  // Добавлено для UI
    private RunEntity.RunStatus status;
    private RunEntity.RunMode mode;
    private Object config;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    private RunProgressDto progress;
    private List<BlockResultDto> results;
}
