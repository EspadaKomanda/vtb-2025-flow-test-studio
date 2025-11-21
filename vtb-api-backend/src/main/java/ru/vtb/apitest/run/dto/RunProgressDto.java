package ru.vtb.apitest.run.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.*;

import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RunProgressDto {
    private Integer totalBlocks;
    private Integer completedBlocks;
    private UUID currentBlockId;
    private Integer percentage;
}
