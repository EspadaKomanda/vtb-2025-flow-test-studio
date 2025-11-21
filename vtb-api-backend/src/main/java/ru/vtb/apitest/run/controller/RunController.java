package ru.vtb.apitest.run.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.vtb.apitest.run.dto.RunDto;
import ru.vtb.apitest.run.dto.RunStartDto;
import ru.vtb.apitest.run.service.RunEngineService;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/run")
@RequiredArgsConstructor
@Tag(name = "Run Engine", description = "API для выполнения тестовых сценариев")
public class RunController {

    private final RunEngineService runEngineService;

    @GetMapping
    @Operation(summary = "Получить все запуски")
    public ResponseEntity<Map<String, Object>> getAllRuns(
            @RequestParam(required = false) UUID scenarioId) {
        List<RunDto> runs = scenarioId != null ?
                runEngineService.getRunsByScenario(scenarioId) :
                runEngineService.getAllRuns();
        return ResponseEntity.ok(Map.of(
                "success", true,
                "data", runs
        ));
    }

    @PostMapping("/start")
    @Operation(summary = "Запустить выполнение сценария")
    public ResponseEntity<Map<String, Object>> startRun(@Valid @RequestBody RunStartDto dto) {
        RunDto run = runEngineService.startRun(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "success", true,
                "data", run,
                "message", "Выполнение запущено"
        ));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Получить статус выполнения")
    public ResponseEntity<Map<String, Object>> getRunStatus(@PathVariable UUID id) {
        RunDto run = runEngineService.getRunStatus(id);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "data", run
        ));
    }

    @PostMapping("/{id}/pause")
    @Operation(summary = "Приостановить выполнение")
    public ResponseEntity<Map<String, Object>> pauseRun(@PathVariable UUID id) {
        runEngineService.pauseRun(id);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Выполнение приостановлено"
        ));
    }

    @PostMapping("/{id}/resume")
    @Operation(summary = "Возобновить выполнение")
    public ResponseEntity<Map<String, Object>> resumeRun(@PathVariable UUID id) {
        runEngineService.resumeRun(id);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Выполнение возобновлено"
        ));
    }

    @PostMapping("/{id}/stop")
    @Operation(summary = "Остановить выполнение")
    public ResponseEntity<Map<String, Object>> stopRun(@PathVariable UUID id) {
        runEngineService.stopRun(id);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Выполнение остановлено"
        ));
    }
}
