package ru.vtb.apitest.scenario.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.vtb.apitest.scenario.dto.ScenarioCreateDto;
import ru.vtb.apitest.scenario.dto.ScenarioDto;
import ru.vtb.apitest.scenario.service.BpmnImportService;
import ru.vtb.apitest.scenario.service.ScenarioService;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/scenarios")
@RequiredArgsConstructor
@Tag(name = "Scenarios", description = "API для управления сценариями тестирования")
@Slf4j
public class ScenarioController {

    private final ScenarioService scenarioService;
    private final BpmnImportService bpmnImportService;

    @GetMapping
    @Operation(summary = "Получить все сценарии (с фильтром по project_id)")
    public ResponseEntity<Map<String, Object>> getAllScenarios(
            @RequestParam(required = false) UUID projectId) {
        List<ScenarioDto> scenarios = scenarioService.getAllScenarios(projectId);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "data", scenarios
        ));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Получить сценарий по ID")
    public ResponseEntity<Map<String, Object>> getScenarioById(@PathVariable UUID id) {
        ScenarioDto scenario = scenarioService.getScenarioById(id);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "data", scenario
        ));
    }

    @PostMapping
    @Operation(summary = "Создать новый сценарий")
    public ResponseEntity<Map<String, Object>> createScenario(@Valid @RequestBody ScenarioCreateDto dto) {
        ScenarioDto created = scenarioService.createScenario(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "success", true,
                "data", created,
                "message", "Сценарий успешно создан"
        ));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Обновить сценарий")
    public ResponseEntity<Map<String, Object>> updateScenario(
            @PathVariable UUID id,
            @Valid @RequestBody ScenarioCreateDto dto) {
        ScenarioDto updated = scenarioService.updateScenario(id, dto);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "data", updated,
                "message", "Сценарий обновлен"
        ));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Удалить сценарий")
    public ResponseEntity<Map<String, Object>> deleteScenario(@PathVariable UUID id) {
        scenarioService.deleteScenario(id);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Сценарий удален"
        ));
    }

    @PostMapping("/{id}/clone")
    @Operation(summary = "Клонировать сценарий")
    public ResponseEntity<Map<String, Object>> cloneScenario(@PathVariable UUID id) {
        ScenarioDto cloned = scenarioService.cloneScenario(id);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "success", true,
                "data", cloned,
                "message", "Сценарий клонирован"
        ));
    }

    @PostMapping("/{id}/create-version")
    @Operation(summary = "Создать версию сценария с изменёнными блоками")
    public ResponseEntity<Map<String, Object>> createVersion(
            @PathVariable UUID id,
            @Valid @RequestBody ScenarioCreateDto dto) {
        ScenarioDto version = scenarioService.createVersion(id, dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "success", true,
                "data", version,
                "message", "Создана новая версия сценария: " + version.getName()
        ));
    }

    @GetMapping(value = "/{id}/export", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Экспорт сценария в JSON")
    public ResponseEntity<String> exportScenario(@PathVariable UUID id) {
        String json = scenarioService.exportScenario(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(json);
    }

    @PostMapping("/import")
    @Operation(summary = "Импорт сценария из JSON")
    public ResponseEntity<Map<String, Object>> importScenario(@RequestBody String json) {
        ScenarioDto imported = scenarioService.importScenario(json);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "success", true,
                "data", imported,
                "message", "Сценарий импортирован"
        ));
    }

    @PostMapping("/import-bpmn")
    @Operation(
        summary = "Импорт сценария(ев) из BPMN 2.0 диаграммы",
        description = "Импортирует BPMN диаграмму и создает один или несколько сценариев. " +
                      "При наличии ветвлений (Gateway) создается несколько сценариев - по одному на каждую ветку. " +
                      "Поддерживаются: Service Task (Request блоки), Script Task (Validator блоки), Gateways (ветвления)."
    )
    public ResponseEntity<Map<String, Object>> importBpmnScenario(
            @RequestBody String bpmnXml,
            @RequestParam UUID projectId) {
        log.info("BPMN import request received for project: {}", projectId);
        log.info("BPMN XML length: {} characters", bpmnXml != null ? bpmnXml.length() : 0);

        if (bpmnXml != null && bpmnXml.length() > 0) {
            log.info("First 200 chars: {}", bpmnXml.substring(0, Math.min(200, bpmnXml.length())));
            log.info("First char code: {}", (int) bpmnXml.charAt(0));
        }

        List<ScenarioDto> imported = bpmnImportService.importBpmn(bpmnXml, projectId);

        String message = imported.size() == 1
            ? "Сценарий импортирован из BPMN"
            : "Импортировано " + imported.size() + " сценариев из BPMN (с ветвлениями)";

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "success", true,
                "data", imported,
                "count", imported.size(),
                "message", message
        ));
    }
}
