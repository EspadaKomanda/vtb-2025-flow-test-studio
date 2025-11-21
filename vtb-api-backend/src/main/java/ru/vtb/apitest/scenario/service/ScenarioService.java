package ru.vtb.apitest.scenario.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.vtb.apitest.exception.ProjectNotFoundException;
import ru.vtb.apitest.exception.ScenarioException;
import ru.vtb.apitest.project.repository.ProjectRepository;
import ru.vtb.apitest.scenario.dto.ScenarioCreateDto;
import ru.vtb.apitest.scenario.dto.ScenarioDto;
import ru.vtb.apitest.scenario.entity.ScenarioEntity;
import ru.vtb.apitest.scenario.mapper.ScenarioMapper;
import ru.vtb.apitest.scenario.repository.ScenarioRepository;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ScenarioService {

    private final ScenarioRepository scenarioRepository;
    private final ProjectRepository projectRepository;
    private final ScenarioMapper scenarioMapper;
    private final ObjectMapper objectMapper;

    /**
     * Получить все сценарии
     * Если указан projectId - фильтрует по проекту
     */
    public List<ScenarioDto> getAllScenarios(UUID projectId) {
        List<ScenarioEntity> scenarios;

        if (projectId != null) {
            scenarios = scenarioRepository.findByProjectIdOrderByCreatedAtDesc(projectId);
        } else {
            scenarios = scenarioRepository.findAllByOrderByCreatedAtDesc();
        }

        return scenarios.stream()
                .map(scenarioMapper::toDto)
                .collect(Collectors.toList());
    }

    /**
     * Получить сценарий по ID
     */
    public ScenarioDto getScenarioById(UUID id) {
        ScenarioEntity scenario = scenarioRepository.findById(id)
                .orElseThrow(() -> new ScenarioException(
                        "Сценарий с ID " + id + " не найден",
                        ScenarioException.Status.NOT_FOUND
                ));
        return scenarioMapper.toDto(scenario);
    }

    /**
     * Создать новый сценарий
     */
    @Transactional
    public ScenarioDto createScenario(ScenarioCreateDto dto) {
        // Проверка существования проекта
        if (!projectRepository.existsById(dto.getProjectId())) {
            throw new ProjectNotFoundException("Проект с ID " + dto.getProjectId() + " не найден");
        }

        // Проверка уникальности имени в проекте
        if (scenarioRepository.existsByProjectIdAndName(dto.getProjectId(), dto.getName())) {
            throw new IllegalArgumentException(
                    "Сценарий с именем '" + dto.getName() + "' уже существует в этом проекте"
            );
        }

        // Валидация flow config
        validateFlowConfig(dto.getFlowConfig());

        ScenarioEntity scenario = scenarioMapper.toEntity(dto);
        ScenarioEntity saved = scenarioRepository.save(scenario);
        return scenarioMapper.toDto(saved);
    }

    /**
     * Обновить сценарий
     */
    @Transactional
    public ScenarioDto updateScenario(UUID id, ScenarioCreateDto dto) {
        ScenarioEntity scenario = scenarioRepository.findById(id)
                .orElseThrow(() -> new ScenarioException(
                        "Сценарий не найден",
                        ScenarioException.Status.NOT_FOUND
                ));

        // Проверка уникальности имени при изменении
        if (!scenario.getName().equals(dto.getName()) &&
                scenarioRepository.existsByProjectIdAndName(dto.getProjectId(), dto.getName())) {
            throw new IllegalArgumentException(
                    "Сценарий с именем '" + dto.getName() + "' уже существует в этом проекте"
            );
        }

        // Валидация flow config
        validateFlowConfig(dto.getFlowConfig());

        scenario.setName(dto.getName());
        scenario.setDescription(dto.getDescription());
        scenario.setFlowConfig(scenarioMapper.convertToObject(dto.getFlowConfig()));

        ScenarioEntity updated = scenarioRepository.save(scenario);
        return scenarioMapper.toDto(updated);
    }

    /**
     * Удалить сценарий
     */
    @Transactional
    public void deleteScenario(UUID id) {
        if (!scenarioRepository.existsById(id)) {
            throw new ScenarioException(
                    "Сценарий не найден",
                    ScenarioException.Status.NOT_FOUND
            );
        }
        scenarioRepository.deleteById(id);
    }

    /**
     * Клонировать сценарий
     */
    @Transactional
    public ScenarioDto cloneScenario(UUID id) {
        ScenarioEntity original = scenarioRepository.findById(id)
                .orElseThrow(() -> new ScenarioException(
                        "Сценарий не найден",
                        ScenarioException.Status.NOT_FOUND
                ));

        // Создаем копию с новым именем
        String clonedName = original.getName() + " (копия)";
        int counter = 1;

        // Проверка уникальности имени клона
        while (scenarioRepository.existsByProjectIdAndName(original.getProjectId(), clonedName)) {
            counter++;
            clonedName = original.getName() + " (копия " + counter + ")";
        }

        ScenarioEntity cloned = ScenarioEntity.builder()
                .projectId(original.getProjectId())
                .name(clonedName)
                .description(original.getDescription())
                .flowConfig(original.getFlowConfig())
                .build();

        ScenarioEntity saved = scenarioRepository.save(cloned);
        return scenarioMapper.toDto(saved);
    }

    /**
     * Создать версию сценария с изменёнными блоками
     * Используется для версионирования при изменениях
     */
    @Transactional
    public ScenarioDto createVersion(UUID originalId, ScenarioCreateDto dto) {
        ScenarioEntity original = scenarioRepository.findById(originalId)
                .orElseThrow(() -> new ScenarioException(
                        "Оригинальный сценарий не найден",
                        ScenarioException.Status.NOT_FOUND
                ));

        // Создаём новое имя с версией
        String versionName = dto.getName() != null ? dto.getName() : original.getName();
        String baseName = versionName;
        int version = 2;

        // Ищем свободное имя версии
        while (scenarioRepository.existsByProjectIdAndName(original.getProjectId(), versionName)) {
            versionName = baseName + " v" + version;
            version++;
        }

        // Валидация flow config
        validateFlowConfig(dto.getFlowConfig());

        // Создаём новую версию
        ScenarioEntity newVersion = ScenarioEntity.builder()
                .projectId(dto.getProjectId() != null ? dto.getProjectId() : original.getProjectId())
                .name(versionName)
                .description(dto.getDescription() != null ? dto.getDescription() : original.getDescription())
                .flowConfig(scenarioMapper.convertToObject(dto.getFlowConfig()))
                .build();

        ScenarioEntity saved = scenarioRepository.save(newVersion);
        return scenarioMapper.toDto(saved);
    }

    /**
     * Экспорт сценария в JSON
     */
    public String exportScenario(UUID id) {
        ScenarioDto scenario = getScenarioById(id);
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(scenario);
        } catch (Exception e) {
            throw new ScenarioException(
                    "Ошибка экспорта сценария",
                    ScenarioException.Status.EXECUTION_ERROR,
                    e
            );
        }
    }

    /**
     * Импорт сценария из JSON
     */
    @Transactional
    public ScenarioDto importScenario(String json) {
        try {
            ScenarioCreateDto dto = objectMapper.readValue(json, ScenarioCreateDto.class);
            return createScenario(dto);
        } catch (Exception e) {
            throw new ScenarioException(
                    "Ошибка импорта сценария",
                    ScenarioException.Status.INVALID_FLOW_CONFIG,
                    e
            );
        }
    }

    /**
     * Валидация конфигурации flow
     * Проверяет наличие blocks и их структуру
     */
    private void validateFlowConfig(Object flowConfig) {
        if (flowConfig == null) {
            throw new ScenarioException(
                    "Flow config не может быть пустым",
                    ScenarioException.Status.INVALID_FLOW_CONFIG
            );
        }
        // Дополнительные проверки структуры можно добавить здесь
    }
}
