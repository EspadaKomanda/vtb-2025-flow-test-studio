package ru.vtb.apitest.validator.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.vtb.apitest.run.dto.BlockResultDto;
import ru.vtb.apitest.validator.service.ValidatorService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/validator")
@RequiredArgsConstructor
@Tag(name = "Validator", description = "API для валидации ответов")
public class ValidatorController {

    private final ValidatorService validatorService;

    @PostMapping("/check")
    @Operation(summary = "Валидировать ответ относительно ожидаемого")
    public ResponseEntity<Map<String, Object>> validateResponse(@RequestBody Map<String, Object> request) {
        Object actualResponse = request.get("actualResponse");
        Object expectedResponse = request.get("expectedResponse");

        BlockResultDto.ValidationResultDto result = validatorService.validateResponse(
                actualResponse,
                expectedResponse
        );

        return ResponseEntity.ok(Map.of(
                "success", true,
                "data", result
        ));
    }

    @PostMapping("/schema")
    @Operation(summary = "Валидировать ответ по JSON Schema")
    public ResponseEntity<Map<String, Object>> validateSchema(@RequestBody Map<String, Object> request) {
        Object response = request.get("response");
        Object schema = request.get("schema");

        BlockResultDto.ValidationResultDto result = validatorService.validateAgainstSchema(
                response,
                schema
        );

        return ResponseEntity.ok(Map.of(
                "success", true,
                "data", result
        ));
    }

    @PostMapping("/rules")
    @Operation(summary = "Валидировать по правилам")
    public ResponseEntity<Map<String, Object>> validateByRules(@RequestBody Map<String, Object> request) {
        Object response = request.get("response");
        List<String> rules = (List<String>) request.get("rules");
        Integer statusCode = (Integer) request.get("statusCode");

        BlockResultDto.ValidationResultDto result = validatorService.validateByRules(
                response,
                rules,
                statusCode
        );

        return ResponseEntity.ok(Map.of(
                "success", true,
                "data", result
        ));
    }

    @GetMapping("/rules")
    @Operation(summary = "Получить список доступных правил валидации")
    public ResponseEntity<Map<String, Object>> getAvailableRules() {
        List<Map<String, String>> rules = List.of(
                Map.of(
                        "rule", "status_code:{code}",
                        "description", "Проверка HTTP статус кода",
                        "example", "status_code:200"
                ),
                Map.of(
                        "rule", "schema_valid",
                        "description", "Проверка что ответ является валидным JSON"
                ),
                Map.of(
                        "rule", "contains:{field}",
                        "description", "Проверка наличия поля в ответе",
                        "example", "contains:userId"
                )
        );

        return ResponseEntity.ok(Map.of(
                "success", true,
                "data", rules
        ));
    }
}
