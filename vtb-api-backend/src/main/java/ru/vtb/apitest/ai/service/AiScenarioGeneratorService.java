package ru.vtb.apitest.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.vtb.apitest.ai.dto.AiProgressDto;
import ru.vtb.apitest.ai.dto.GenerateScenarioRequestDto;
import ru.vtb.apitest.ai.dto.GenerateScenarioResponseDto;
import ru.vtb.apitest.scenario.dto.BlockDto;
import ru.vtb.apitest.scenario.dto.FlowConfigDto;
import ru.vtb.apitest.scenario.dto.ScenarioCreateDto;
import ru.vtb.apitest.scenario.dto.ScenarioDto;
import ru.vtb.apitest.scenario.service.ScenarioService;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Сервис для автоматической генерации тестовых сценариев с помощью AI
 *
 * Flow генерации:
 * 1. Анализ API спецификации и создание карты API
 * 2. Выбор релевантных методов для тестирования
 * 3. Генерация валидных сценариев
 * 4. Генерация mock данных
 * 5. Создание и сохранение сценариев
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class AiScenarioGeneratorService {

    private final ChatGptService chatGptService;
    private final ScenarioService scenarioService;
    private final PromptTemplateService promptTemplateService;
    private final ObjectMapper objectMapper;
    private final SimpMessagingTemplate messagingTemplate;
    private final OpenApiResolverService openApiResolverService;

    /**
     * Сгенерировать тестовые сценарии на основе API спецификации (асинхронно)
     * С поддержкой прогресса через WebSocket
     * Этот метод запускается в отдельном потоке и не блокирует HTTP запрос
     */
    @Async
    public void generateScenariosAsync(GenerateScenarioRequestDto request) {
        try {
            generateScenarios(request);
        } catch (Exception e) {
            String taskId = request.getProjectId().toString();
            log.error("Async generation failed for project: {}", taskId, e);
            sendProgress(AiProgressDto.failed(
                taskId,
                "Критическая ошибка генерации",
                e.getMessage()
            ));
        }
    }

    /**
     * Сгенерировать тестовые сценарии на основе API спецификации (синхронно)
     * С поддержкой прогресса через WebSocket
     */
    @Transactional
    public GenerateScenarioResponseDto generateScenarios(GenerateScenarioRequestDto request) {
        String taskId = request.getProjectId().toString();
        log.info("Starting scenario generation for project: {}", taskId);

        try {
            // Начало процесса
            sendProgress(AiProgressDto.started(taskId, "Начинается генерация сценариев"));

            // Шаг 1: Создать карту API
            sendProgress(AiProgressDto.stepStarted(taskId, "API_MAP", "Анализ OpenAPI спецификации"));
            GenerateScenarioResponseDto.ApiMapDto apiMap = createApiMapWithProgress(request, taskId);
            log.info("API map created with {} endpoints", apiMap.getEndpoints().size());

            // Шаг 2: Выбрать методы для тестирования
            sendProgress(AiProgressDto.stepStarted(taskId, "SELECT_ENDPOINTS", "Выбор эндпоинтов для тестирования"));
            List<GenerateScenarioResponseDto.EndpointInfo> selectedEndpoints =
                selectEndpointsForTestingWithProgress(apiMap, request, taskId);
            log.info("Selected {} endpoints for testing", selectedEndpoints.size());

            // Шаг 3-5: Сгенерировать сценарии для каждого эндпоинта
            sendProgress(AiProgressDto.stepStarted(taskId, "GENERATE_SCENARIOS", "Генерация тестовых сценариев"));
            List<ScenarioDto> generatedScenarios = new ArrayList<>();
            int count = request.getScenariosCount() != null ? request.getScenariosCount() :
                        Math.min(selectedEndpoints.size(), 5);

            for (int i = 0; i < count && i < selectedEndpoints.size(); i++) {
                GenerateScenarioResponseDto.EndpointInfo endpoint = selectedEndpoints.get(i);

                // Прогресс для каждого сценария
                sendProgress(AiProgressDto.progress(
                    taskId,
                    "GENERATE_SCENARIOS",
                    i + 1,
                    count,
                    "Генерация сценария " + (i + 1) + "/" + count + ": " + endpoint.getPath()
                ));

                try {
                    ScenarioDto scenario = generateScenarioForEndpointWithProgress(
                        request.getProjectId(),
                        endpoint,
                        request.getAdditionalInstructions(),
                        request.getAuthHeaderName(),
                        request.getAuthHeaderValue(),
                        taskId
                    );
                    generatedScenarios.add(scenario);
                    log.info("Generated scenario: {}", scenario.getName());
                } catch (Exception e) {
                    log.error("Failed to generate scenario for endpoint {}: {}",
                             endpoint.getPath(), e.getMessage());
                    sendProgress(AiProgressDto.failed(
                        taskId,
                        "Ошибка генерации сценария для " + endpoint.getPath(),
                        e.getMessage()
                    ));
                }
            }

            // Завершение
            sendProgress(AiProgressDto.completed(
                taskId,
                "Генерация завершена! Создано сценариев: " + generatedScenarios.size()
            ));

            return GenerateScenarioResponseDto.builder()
                    .scenarios(generatedScenarios)
                    .apiMap(apiMap)
                    .status("SUCCESS")
                    .build();

        } catch (Exception e) {
            log.error("Error generating scenarios: {}", e.getMessage(), e);
            sendProgress(AiProgressDto.failed(
                taskId,
                "Критическая ошибка генерации",
                e.getMessage()
            ));

            return GenerateScenarioResponseDto.builder()
                    .status("ERROR")
                    .errorMessage(e.getMessage())
                    .scenarios(Collections.emptyList())
                    .build();
        }
    }

    /**
     * Отправить прогресс через WebSocket
     */
    private void sendProgress(AiProgressDto progress) {
        try {
            String topic = "/topic/ai-progress/" + progress.getTaskId();
            messagingTemplate.convertAndSend(topic, progress);
            log.debug("Progress sent to {}: {}", topic, progress.getMessage());
        } catch (Exception e) {
            log.error("Failed to send progress via WebSocket: {}", e.getMessage());
        }
    }

    /**
     * Шаг 1: Создать карту API из спецификации (с прогрессом и retry)
     * Резолвит все $ref ссылки перед отправкой в AI
     */
    private GenerateScenarioResponseDto.ApiMapDto createApiMapWithProgress(
            GenerateScenarioRequestDto request, String taskId) {
        String apiSpec = request.getApiSpec();

        // НОВОЕ: Резолвим все $ref ссылки и парсим OpenAPI напрямую
        // Это устраняет галлюцинации AI и гарантирует корректные схемы
        log.info("Resolving $ref links in OpenAPI specification...");
        sendProgress(AiProgressDto.stepStarted(taskId, "RESOLVE_REFS", "Парсинг и резолвинг OpenAPI спецификации"));

        // Парсим OpenAPI и извлекаем эндпоинты с полностью развёрнутыми схемами
        List<Map<String, Object>> endpointsData = openApiResolverService.extractEndpointsWithResolvedSchemas(apiSpec);

        if (endpointsData.isEmpty()) {
            log.warn("No endpoints found in OpenAPI specification");
            throw new RuntimeException("В OpenAPI спецификации не найдено эндпоинтов");
        }

        // Конвертируем в EndpointInfo объекты
        List<GenerateScenarioResponseDto.EndpointInfo> endpoints = endpointsData.stream()
            .map(ep -> {
                try {
                    return GenerateScenarioResponseDto.EndpointInfo.builder()
                        .path((String) ep.get("path"))
                        .method((String) ep.get("method"))
                        .description((String) ep.get("description"))
                        .requestSchema(ep.get("requestSchema"))
                        .responseSchema(ep.get("responseSchema"))
                        .build();
                } catch (Exception e) {
                    log.error("Failed to convert endpoint: {} {}", ep.get("method"), ep.get("path"), e);
                    return null;
                }
            })
            .filter(Objects::nonNull)
            .collect(Collectors.toList());

        log.info("Extracted {} endpoints with fully resolved schemas", endpoints.size());

        // Проверяем что схемы действительно развёрнуты (без $ref)
        for (GenerateScenarioResponseDto.EndpointInfo endpoint : endpoints) {
            try {
                String endpointJson = objectMapper.writeValueAsString(endpoint);
                if (openApiResolverService.containsUnresolvedRefs(endpointJson)) {
                    log.warn("Endpoint {} {} still contains $ref links", endpoint.getMethod(), endpoint.getPath());
                }
            } catch (Exception e) {
                log.error("Failed to check endpoint for refs", e);
            }
        }

        return GenerateScenarioResponseDto.ApiMapDto.builder()
                .description("API с " + endpoints.size() + " эндпоинтами")
                .endpoints(endpoints)
                .build();
    }

    /**
     * Шаг 2: Выбрать эндпоинты для тестирования (с прогрессом и retry)
     */
    private List<GenerateScenarioResponseDto.EndpointInfo> selectEndpointsForTestingWithProgress(
            GenerateScenarioResponseDto.ApiMapDto apiMap,
            GenerateScenarioRequestDto request,
            String taskId) {

        // ВАЖНО: Отправляем AI только базовую информацию БЕЗ схем
        // Схемы огромные после резолвинга $ref и вызывают truncation
        List<Map<String, String>> simplifiedEndpoints = apiMap.getEndpoints().stream()
            .map(ep -> {
                Map<String, String> simplified = new HashMap<>();
                simplified.put("path", ep.getPath());
                simplified.put("method", ep.getMethod());
                simplified.put("description", ep.getDescription());
                return simplified;
            })
            .collect(Collectors.toList());

        String endpointsJson;
        try {
            endpointsJson = objectMapper.writeValueAsString(simplifiedEndpoints);
        } catch (Exception e) {
            throw new RuntimeException("Ошибка сериализации эндпоинтов", e);
        }

        int scenariosCount = request.getScenariosCount() != null ? request.getScenariosCount() : 5;

        // Используем шаблон из PromptTemplateService
        String prompt = promptTemplateService.getSelectEndpointsPrompt(
            endpointsJson,
            request.getAdditionalInstructions(),
            scenariosCount
        );

        // Отправляем запрос с retry и обработкой прогресса
        String aiResponse = chatGptService.sendRequestWithRetry(prompt, retryInfo -> {
            sendProgress(AiProgressDto.retryAttempt(
                taskId,
                "SELECT_ENDPOINTS_REQUEST",
                retryInfo.getAttempt(),
                retryInfo.getMaxAttempts(),
                retryInfo.getReason()
            ));
        });

        // Парсим с умной эскалацией (Fix → Retry → Fix → Retry)
        Object parsed = chatGptService.parseJsonResponseWithSmartRetry(
            aiResponse,
            prompt,
            retryInfo -> {
                // Определяем тип retry для правильного сообщения
                String stepName = retryInfo.getReason().contains("Fix") || retryInfo.getReason().contains("исправляет") ?
                    "SELECT_ENDPOINTS_FIX" : "SELECT_ENDPOINTS_RETRY";

                sendProgress(AiProgressDto.retryAttempt(
                    taskId,
                    stepName,
                    retryInfo.getAttempt(),
                    retryInfo.getMaxAttempts(),
                    retryInfo.getReason()
                ));
            }
        );

        try {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> selectedData = (List<Map<String, Object>>) parsed;

            // AI вернула только path, method, description
            // Нужно найти полные endpoints с схемами из apiMap
            return selectedData.stream()
                .map(selected -> {
                    String path = (String) selected.get("path");
                    String method = (String) selected.get("method");

                    // Ищем полный endpoint с схемами в apiMap
                    return apiMap.getEndpoints().stream()
                        .filter(ep -> ep.getPath().equals(path) && ep.getMethod().equalsIgnoreCase(method))
                        .findFirst()
                        .orElse(null);
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        } catch (Exception e) {
            log.error("Failed to parse selected endpoints, using all endpoints", e);
            return apiMap.getEndpoints();
        }
    }

    /**
     * Шаги 3-5: Сгенерировать сценарий для конкретного эндпоинта (с прогрессом и retry)
     */
    private ScenarioDto generateScenarioForEndpointWithProgress(
            UUID projectId,
            GenerateScenarioResponseDto.EndpointInfo endpoint,
            String additionalInstructions,
            String authHeaderName,
            String authHeaderValue,
            String taskId) {

        String endpointJson;
        try {
            endpointJson = objectMapper.writeValueAsString(endpoint);
        } catch (Exception e) {
            throw new RuntimeException("Ошибка сериализации эндпоинта", e);
        }

        // Используем шаблон из PromptTemplateService
        String prompt = promptTemplateService.getGenerateScenarioPrompt(
            endpointJson,
            additionalInstructions,
            authHeaderName,
            authHeaderValue
        );

        // Отправляем запрос с retry и обработкой прогресса
        String aiResponse = chatGptService.sendRequestWithRetry(prompt, retryInfo -> {
            sendProgress(AiProgressDto.retryAttempt(
                taskId,
                "GENERATE_SCENARIO_REQUEST",
                retryInfo.getAttempt(),
                retryInfo.getMaxAttempts(),
                "Повторная попытка генерации для " + endpoint.getPath() + ": " + retryInfo.getReason()
            ));
        });

        // Парсим с умной эскалацией (Fix → Retry → Fix → Retry)
        Object parsed = chatGptService.parseJsonResponseWithSmartRetry(
            aiResponse,
            prompt,
            retryInfo -> {
                // Определяем тип retry для правильного сообщения
                String stepName = retryInfo.getReason().contains("Fix") || retryInfo.getReason().contains("исправляет") ?
                    "GENERATE_SCENARIO_FIX" : "GENERATE_SCENARIO_RETRY";

                sendProgress(AiProgressDto.retryAttempt(
                    taskId,
                    stepName,
                    retryInfo.getAttempt(),
                    retryInfo.getMaxAttempts(),
                    retryInfo.getReason() + " для " + endpoint.getPath()
                ));
            }
        );

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> scenarioData = (Map<String, Object>) parsed;

            String name = (String) scenarioData.get("name");
            String description = (String) scenarioData.get("description");

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> blocksData =
                (List<Map<String, Object>>) scenarioData.get("blocks");

            List<BlockDto> blocks = blocksData.stream()
                .map(blockData -> {
                    BlockDto block = new BlockDto();
                    block.setId((String) blockData.get("id"));
                    block.setType((String) blockData.get("type"));
                    block.setName((String) blockData.get("name"));
                    block.setMethod((String) blockData.get("method"));
                    block.setUrl((String) blockData.get("url"));
                    block.setPayload(blockData.get("payload"));

                    @SuppressWarnings("unchecked")
                    Map<String, String> headers = (Map<String, String>) blockData.get("headers");
                    block.setHeaders(headers);

                    block.setExpectedResponse(blockData.get("expectedResponse"));

                    // Для validator блоков - читаем правила валидации
                    @SuppressWarnings("unchecked")
                    List<String> rules = (List<String>) blockData.get("rules");
                    block.setRules(rules);

                    // Добавляем authorization header ко всем request блокам, если он указан
                    if ("request".equalsIgnoreCase(block.getType()) &&
                        authHeaderName != null && !authHeaderName.trim().isEmpty() &&
                        authHeaderValue != null && !authHeaderValue.trim().isEmpty()) {

                        // Создаём headers если их нет
                        if (block.getHeaders() == null) {
                            block.setHeaders(new HashMap<>());
                        }

                        // Добавляем authorization header
                        block.getHeaders().put(authHeaderName, authHeaderValue);
                        log.debug("Added auth header '{}' to block '{}'", authHeaderName, block.getId());
                    }

                    return block;
                })
                .filter(block -> {
                    // Удаляем validator блоки без rules
                    if ("validator".equalsIgnoreCase(block.getType())) {
                        if (block.getRules() == null || block.getRules().isEmpty()) {
                            log.warn("Removing validator block '{}' (id: {}) - no rules specified",
                                    block.getName(), block.getId());
                            return false;
                        }
                    }
                    return true;
                })
                .collect(Collectors.toList());

            FlowConfigDto flowConfig = FlowConfigDto.builder()
                    .blocks(blocks)
                    .build();

            ScenarioCreateDto createDto = ScenarioCreateDto.builder()
                    .projectId(projectId)
                    .name(name)
                    .description(description)
                    .flowConfig(flowConfig)
                    .build();

            return scenarioService.createScenario(createDto);

        } catch (Exception e) {
            log.error("Failed to parse and create scenario", e);
            throw new RuntimeException("Не удалось создать сценарий: " + e.getMessage(), e);
        }
    }
}
