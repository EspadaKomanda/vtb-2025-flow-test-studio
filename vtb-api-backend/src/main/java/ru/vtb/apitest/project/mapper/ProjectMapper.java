package ru.vtb.apitest.project.mapper;

import org.mapstruct.*;
import ru.vtb.apitest.project.dto.ProjectCreateDto;
import ru.vtb.apitest.project.dto.ProjectDto;
import ru.vtb.apitest.project.entity.ProjectEntity;

@Mapper(
        unmappedTargetPolicy = ReportingPolicy.IGNORE,
        componentModel = MappingConstants.ComponentModel.SPRING
)
public interface ProjectMapper {

    ProjectDto toDto(ProjectEntity entity);

    ProjectEntity toEntity(ProjectCreateDto dto);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEntityFromDto(ProjectCreateDto dto, @MappingTarget ProjectEntity entity);
}
