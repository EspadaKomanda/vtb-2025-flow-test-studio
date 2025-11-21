package ru.vtb.apitest.project.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.vtb.apitest.exception.ProjectNotFoundException;
import ru.vtb.apitest.project.dto.ProjectCreateDto;
import ru.vtb.apitest.project.dto.ProjectDto;
import ru.vtb.apitest.project.entity.ProjectEntity;
import ru.vtb.apitest.project.mapper.ProjectMapper;
import ru.vtb.apitest.project.repository.ProjectRepository;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ProjectMapper projectMapper;

    /**
     * Получить все проекты, отсортированные по дате создания
     */
    public List<ProjectDto> getAllProjects() {
        return projectRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(projectMapper::toDto)
                .collect(Collectors.toList());
    }

    /**
     * Получить проект по ID
     * @throws ProjectNotFoundException если проект не найден
     */
    public ProjectDto getProjectById(UUID id) {
        ProjectEntity project = projectRepository.findById(id)
                .orElseThrow(() -> new ProjectNotFoundException("Проект с ID " + id + " не найден"));
        return projectMapper.toDto(project);
    }

    /**
     * Создать новый проект
     * Проверяет уникальность имени
     */
    @Transactional
    public ProjectDto createProject(ProjectCreateDto dto) {
        // Проверка: существует ли проект с таким именем
        if (projectRepository.existsByName(dto.getName())) {
            throw new IllegalArgumentException("Проект с именем '" + dto.getName() + "' уже существует");
        }

        ProjectEntity project = projectMapper.toEntity(dto);
        ProjectEntity saved = projectRepository.save(project);
        return projectMapper.toDto(saved);
    }

    /**
     * Обновить существующий проект
     */
    @Transactional
    public ProjectDto updateProject(UUID id, ProjectCreateDto dto) {
        ProjectEntity project = projectRepository.findById(id)
                .orElseThrow(() -> new ProjectNotFoundException("Проект не найден"));

        // Проверка уникальности имени при изменении
        if (!project.getName().equals(dto.getName()) && projectRepository.existsByName(dto.getName())) {
            throw new IllegalArgumentException("Проект с именем '" + dto.getName() + "' уже существует");
        }

        project.setName(dto.getName());
        project.setDescription(dto.getDescription());
        project.setOpenapiSpec(dto.getOpenapiSpec());

        ProjectEntity updated = projectRepository.save(project);
        return projectMapper.toDto(updated);
    }

    /**
     * Удалить проект с каскадным удалением всех связанных данных
     * Удаляются: scenarios → runs → block_results
     * Настроено через JPA cascade = CascadeType.ALL, orphanRemoval = true
     */
    @Transactional
    public void deleteProject(UUID id) {
        if (!projectRepository.existsById(id)) {
            throw new ProjectNotFoundException("Проект не найден");
        }
        projectRepository.deleteById(id);
    }

    /**
     * Поиск проектов по имени или описанию
     */
    public List<ProjectDto> searchProjects(String query) {
        if (query == null || query.trim().isEmpty()) {
            return getAllProjects();
        }
        return projectRepository.searchProjects(query)
                .stream()
                .map(projectMapper::toDto)
                .collect(Collectors.toList());
    }

    /**
     * Импорт OpenAPI спецификации
     * Создает новый проект на основе спецификации
     */
    @Transactional
    public ProjectDto importOpenApiSpec(Object openapiSpec) {
        // Извлекаем имя из спецификации или создаем автоматически
        String projectName = "Imported Project " + System.currentTimeMillis();

        ProjectCreateDto dto = ProjectCreateDto.builder()
                .name(projectName)
                .description("Проект импортирован из OpenAPI спецификации")
                .openapiSpec(openapiSpec)
                .build();

        return createProject(dto);
    }
}
