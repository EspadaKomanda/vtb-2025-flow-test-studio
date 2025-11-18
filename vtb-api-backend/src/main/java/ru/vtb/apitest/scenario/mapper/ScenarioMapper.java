package ru.vtb.apitest.scenario.mapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.mapstruct.*;
import ru.vtb.apitest.scenario.dto.FlowConfigDto;
import ru.vtb.apitest.scenario.dto.ScenarioCreateDto;
import ru.vtb.apitest.scenario.dto.ScenarioDto;
import ru.vtb.apitest.scenario.entity.ScenarioEntity;

@Mapper(
        unmappedTargetPolicy = ReportingPolicy.IGNORE,
        componentModel = MappingConstants.ComponentModel.SPRING
)
public interface ScenarioMapper {

    @Mapping(target = "flowConfig", expression = "java(convertToFlowConfigDto(entity.getFlowConfig()))")
    ScenarioDto toDto(ScenarioEntity entity);

    @Mapping(target = "flowConfig", expression = "java(convertToObject(dto.getFlowConfig()))")
    ScenarioEntity toEntity(ScenarioCreateDto dto);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEntityFromDto(ScenarioCreateDto dto, @MappingTarget ScenarioEntity entity);

    /**
     * Конвертация JSON String (из JSONB) в FlowConfigDto
     */
    default FlowConfigDto convertToFlowConfigDto(String flowConfig) {
        if (flowConfig == null) {
            return null;
        }
        ObjectMapper mapper = new ObjectMapper();
        try {
            return mapper.readValue(flowConfig, FlowConfigDto.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to deserialize flowConfig", e);
        }
    }

    /**
     * Конвертация FlowConfigDto в JSON String (для JSONB)
     */
    default String convertToObject(FlowConfigDto flowConfigDto) {
        if (flowConfigDto == null) {
            return null;
        }
        ObjectMapper mapper = new ObjectMapper();
        try {
            return mapper.writeValueAsString(flowConfigDto);
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize flowConfigDto", e);
        }
    }
}
