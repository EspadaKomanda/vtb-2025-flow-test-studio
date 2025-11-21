package ru.vtb.apitest.ai.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.vtb.apitest.ai.dto.GenerateRequestDto;
import ru.vtb.apitest.ai.dto.GenerateScenarioRequestDto;
import ru.vtb.apitest.ai.dto.GenerateScenarioResponseDto;
import ru.vtb.apitest.ai.dto.RegenerateBlockRequestDto;
import ru.vtb.apitest.ai.service.AiGeneratorService;
import ru.vtb.apitest.ai.service.AiScenarioGeneratorService;
import ru.vtb.apitest.ai.service.AiBlockRegeneratorService;
import ru.vtb.apitest.scenario.dto.BlockDto;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
@Tag(name = "AI Generator", description = "API для AI-генерации тестовых данных")
public class AiController {

    private final AiGeneratorService aiGeneratorService;
    private final AiScenarioGeneratorService aiScenarioGeneratorService;
    private final AiBlockRegeneratorService aiBlockRegeneratorService;

    @PostMapping("/generate")
    @Operation(summary = "Сгенерировать тестовые данные")
    public ResponseEntity<Map<String, Object>> generatePayload(@RequestBody GenerateRequestDto request) {
        Object payload = aiGeneratorService.generatePayload(
                request.getMethod(),
                request.getUrl(),
                request.getSchema()
        );

        return ResponseEntity.ok(Map.of(
                "success", true,
                "data", payload
        ));
    }

    @PostMapping("/regenerate/{blockId}")
    @Operation(summary = "Регенерировать данные для конкретного блока")
    public ResponseEntity<Map<String, Object>> regenerateBlock(
            @PathVariable UUID blockId,
            @RequestBody BlockDto block) {

        Object payload = aiGeneratorService.regenerateBlockPayload(block);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "data", payload,
                "blockId", blockId
        ));
    }

    @PostMapping("/analyze")
    @Operation(summary = "Анализ OpenAPI спецификации")
    public ResponseEntity<Map<String, Object>> analyzeOpenApi(@RequestBody Object openapiSpec) {
        Object analysis = aiGeneratorService.analyzeOpenApiSpec(openapiSpec);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "data", analysis
        ));
    }

    @GetMapping("/suggestions")
    @Operation(summary = "Получить рекомендации по улучшению")
    public ResponseEntity<Map<String, Object>> getSuggestions(
            @RequestParam(required = false) Object scenario,
            @RequestParam(required = false) Object executionResults) {

        var suggestions = aiGeneratorService.suggestImprovements(scenario, executionResults);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "data", suggestions
        ));
    }

    @PostMapping("/generate-scenarios")
    @Operation(summary = "Сгенерировать тестовые сценарии на основе API спецификации (асинхронно)")
    public ResponseEntity<Map<String, Object>> generateScenarios(
            @Valid @RequestBody GenerateScenarioRequestDto request) {

        // Запускаем генерацию асинхронно в фоне
        // Прогресс будет отправляться через WebSocket
        aiScenarioGeneratorService.generateScenariosAsync(request);

        // Сразу возвращаем ответ что генерация запущена
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Генерация сценариев запущена. Прогресс будет отправлен через WebSocket на топик /topic/ai-progress/" + request.getProjectId(),
                "taskId", request.getProjectId().toString()
        ));
    }

    @PostMapping("/regenerate-block/{blockId}")
    @Operation(summary = "Регенерировать блок и все последующие блоки с учетом комментария")
    public ResponseEntity<Map<String, Object>> regenerateBlockWithComment(
            @PathVariable String blockId,
            @Valid @RequestBody RegenerateBlockRequestDto request) {

        BlockDto updatedBlock = aiBlockRegeneratorService.regenerateBlockAndFollowing(blockId, request.getComment());

        return ResponseEntity.ok(Map.of(
                "success", true,
                "data", Map.of(
                        "payload", updatedBlock.getPayload(),
                        "blockId", blockId
                ),
                "message", "Блок и последующие блоки успешно перегенерированы"
        ));
    }
}
