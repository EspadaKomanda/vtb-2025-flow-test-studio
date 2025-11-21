package ru.vtb.apitest.project.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.vtb.apitest.project.dto.ProjectCreateDto;
import ru.vtb.apitest.project.dto.ProjectDto;
import ru.vtb.apitest.project.service.ProjectService;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/projects")
@RequiredArgsConstructor
@Tag(name = "Projects", description = "API для управления проектами")
public class ProjectController {

    private final ProjectService projectService;

    @GetMapping
    @Operation(summary = "Получить все проекты")
    public ResponseEntity<Map<String, Object>> getAllProjects() {
        List<ProjectDto> projects = projectService.getAllProjects();
        return ResponseEntity.ok(Map.of(
                "success", true,
                "data", projects
        ));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Получить проект по ID")
    public ResponseEntity<Map<String, Object>> getProjectById(@PathVariable UUID id) {
        ProjectDto project = projectService.getProjectById(id);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "data", project
        ));
    }

    @PostMapping
    @Operation(summary = "Создать новый проект")
    public ResponseEntity<Map<String, Object>> createProject(@Valid @RequestBody ProjectCreateDto dto) {
        ProjectDto created = projectService.createProject(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "success", true,
                "data", created,
                "message", "Проект успешно создан"
        ));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Обновить проект")
    public ResponseEntity<Map<String, Object>> updateProject(
            @PathVariable UUID id,
            @Valid @RequestBody ProjectCreateDto dto) {
        ProjectDto updated = projectService.updateProject(id, dto);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "data", updated,
                "message", "Проект обновлен"
        ));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Удалить проект")
    public ResponseEntity<Map<String, Object>> deleteProject(@PathVariable UUID id) {
        projectService.deleteProject(id);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Проект удален"
        ));
    }

    @GetMapping("/search")
    @Operation(summary = "Поиск проектов")
    public ResponseEntity<Map<String, Object>> searchProjects(@RequestParam(required = false) String query) {
        List<ProjectDto> results = projectService.searchProjects(query);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "data", results
        ));
    }

    @PostMapping("/import")
    @Operation(summary = "Импорт OpenAPI спецификации")
    public ResponseEntity<Map<String, Object>> importOpenApiSpec(@RequestBody Object openapiSpec) {
        ProjectDto imported = projectService.importOpenApiSpec(openapiSpec);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "success", true,
                "data", imported,
                "message", "OpenAPI спецификация импортирована"
        ));
    }
}
