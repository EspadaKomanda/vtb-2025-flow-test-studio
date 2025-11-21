package ru.vtb.apitest.run.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.vtb.apitest.exception.RunEngineException;
import ru.vtb.apitest.run.dto.*;
import ru.vtb.apitest.run.entity.BlockResultEntity;
import ru.vtb.apitest.run.entity.RunEntity;
import ru.vtb.apitest.run.repository.BlockResultRepository;
import ru.vtb.apitest.run.repository.RunRepository;
import ru.vtb.apitest.scenario.dto.BlockDto;
import ru.vtb.apitest.scenario.dto.FlowConfigDto;
import ru.vtb.apitest.scenario.dto.ScenarioDto;
import ru.vtb.apitest.scenario.service.ScenarioService;
import ru.vtb.apitest.validator.service.ValidatorService;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Движок выполнения тестовых сценариев
 * Управляет запуском, паузой, остановкой и мониторингом выполнения
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class RunEngineService {

    private final RunRepository runRepository;
    private final BlockResultRepository blockResultRepository;
    private final ScenarioService scenarioService;
    private final HttpExecutorService httpExecutorService;
    private final ValidatorService validatorService;
    private final ru.vtb.apitest.validator.service.ScriptExecutorService scriptExecutorService;
    private final SimpMessagingTemplate messagingTemplate;
    private final ObjectMapper objectMapper;

    // Хранилище состояний активных запусков (для паузы/возобновления)
    private final Map<UUID, RunContext> activeRuns = new ConcurrentHashMap<>();

    /**
     * Запустить выполнение сценария
     */
    @Transactional
    public RunDto startRun(RunStartDto dto) {
        log.info("Starting run for scenario: {}", dto.getScenarioId());

        // Получаем сценарий
        ScenarioDto scenario = scenarioService.getScenarioById(dto.getScenarioId());

        // Создаем запись о запуске
        RunEntity run = RunEntity.builder()
                .scenarioId(dto.getScenarioId())
                .status(RunEntity.RunStatus.RUNNING)
                .mode(dto.getMode())
                .config(dto.getConfig())
                .progress(createInitialProgressObject(scenario.getFlowConfig()))
                .build();

        RunEntity savedRun = runRepository.save(run);

        // Запускаем асинхронное выполнение
        executeAsync(savedRun.getId(), scenario, dto.getMode());

        return convertToDto(savedRun);
    }

    /**
     * Получить все запуски
     */
    public List<RunDto> getAllRuns() {
        return runRepository.findAllByOrderByStartedAtDesc()
                .stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    /**
     * Получить запуски по сценарию
     */
    public List<RunDto> getRunsByScenario(UUID scenarioId) {
        return runRepository.findByScenarioIdOrderByStartedAtDesc(scenarioId)
                .stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    /**
     * Получить статус выполнения
     */
    public RunDto getRunStatus(UUID runId) {
        RunEntity run = runRepository.findById(runId)
                .orElseThrow(() -> new RunEngineException(
                        "Запуск не найден",
                        RunEngineException.Status.RUN_NOT_FOUND
                ));

        return convertToDto(run);
    }

    /**
     * Приостановить выполнение
     */
    @Transactional
    public void pauseRun(UUID runId) {
        RunEntity run = runRepository.findById(runId)
                .orElseThrow(() -> new RunEngineException(
                        "Запуск не найден",
                        RunEngineException.Status.RUN_NOT_FOUND
                ));

        if (run.getStatus() != RunEntity.RunStatus.RUNNING) {
            throw new RunEngineException(
                    "Невозможно приостановить: запуск не выполняется",
                    RunEngineException.Status.CANNOT_PAUSE
            );
        }

        run.setStatus(RunEntity.RunStatus.PAUSED);
        runRepository.save(run);

        // Помечаем контекст как приостановленный
        RunContext context = activeRuns.get(runId);
        if (context != null) {
            context.setPaused(true);
        }

        log.info("Run {} paused", runId);
    }

    /**
     * Возобновить выполнение
     */
    @Transactional
    public void resumeRun(UUID runId) {
        RunEntity run = runRepository.findById(runId)
                .orElseThrow(() -> new RunEngineException(
                        "Запуск не найден",
                        RunEngineException.Status.RUN_NOT_FOUND
                ));

        if (run.getStatus() != RunEntity.RunStatus.PAUSED) {
            throw new RunEngineException(
                    "Невозможно возобновить: запуск не приостановлен",
                    RunEngineException.Status.CANNOT_RESUME
            );
        }

        run.setStatus(RunEntity.RunStatus.RUNNING);
        runRepository.save(run);

        // Снимаем паузу с контекста
        RunContext context = activeRuns.get(runId);
        if (context != null) {
            synchronized (context) {
                context.setPaused(false);
                context.notifyAll(); // Будим поток выполнения
            }
        }

        log.info("Run {} resumed", runId);
    }

    /**
     * Остановить выполнение
     */
    @Transactional
    public void stopRun(UUID runId) {
        RunEntity run = runRepository.findById(runId)
                .orElseThrow(() -> new RunEngineException(
                        "Запуск не найден",
                        RunEngineException.Status.RUN_NOT_FOUND
                ));

        if (run.getStatus() == RunEntity.RunStatus.COMPLETED ||
                run.getStatus() == RunEntity.RunStatus.FAILED) {
            throw new RunEngineException(
                    "Запуск уже завершен",
                    RunEngineException.Status.EXECUTION_FAILED
            );
        }

        run.setStatus(RunEntity.RunStatus.FAILED);
        run.setCompletedAt(LocalDateTime.now());
        runRepository.save(run);

        // Помечаем контекст как остановленный
        RunContext context = activeRuns.get(runId);
        if (context != null) {
            context.setStopped(true);
            activeRuns.remove(runId);
        }

        log.info("Run {} stopped", runId);
    }

    /**
     * Асинхронное выполнение сценария
     */
    @Async
    protected void executeAsync(UUID runId, ScenarioDto scenario, RunEntity.RunMode mode) {
        log.info("Starting async execution for run: {}", runId);

        RunContext context = new RunContext(runId);
        activeRuns.put(runId, context);

        try {
            FlowConfigDto flowConfig = scenario.getFlowConfig();
            List<BlockDto> blocks = flowConfig.getBlocks();

            if (mode == RunEntity.RunMode.SEQUENTIAL) {
                executeSequential(runId, blocks, context);
            } else {
                executeSequential(runId, blocks, context);
            }

            // Завершаем успешно
            completeRun(runId, RunEntity.RunStatus.COMPLETED);

        } catch (Exception e) {
            log.error("Run {} failed with error: {}", runId, e.getMessage(), e);
            completeRun(runId, RunEntity.RunStatus.FAILED);
        } finally {
            activeRuns.remove(runId);
        }
    }

    /**
     * Последовательное выполнение блоков
     */
    private void executeSequential(UUID runId, List<BlockDto> blocks, RunContext context) {
        log.info("Executing {} blocks sequentially for run {}", blocks.size(), runId);

        // Хранилище последнего ответа для валидаторов
        Object lastResponse = null;
        Integer lastStatusCode = null;

        // Контекст для хранения переменных между запросами
        ExecutionContext executionContext = new ExecutionContext();

        for (int i = 0; i < blocks.size(); i++) {
            // Проверка на остановку
            if (context.isStopped()) {
                log.info("Run {} stopped by user", runId);
                break;
            }

            // Проверка на паузу
            if (context.isPaused()) {
                log.info("Run {} paused, waiting...", runId);
                waitForResume(context);
            }

            BlockDto block = blocks.get(i);
            log.debug("Executing block {}/{}: {}", i + 1, blocks.size(), block.getId());

            // Выполняем блок в зависимости от типа
            if ("request".equalsIgnoreCase(block.getType())) {
                // Подставляем переменные в URL и payload
                String originalUrl = block.getUrl();
                Object originalPayload = block.getPayload();

                if (originalUrl != null) {
                    block.setUrl(executionContext.substituteVariables(originalUrl));
                    log.debug("URL after substitution: {} -> {}", originalUrl, block.getUrl());
                }

                if (originalPayload != null) {
                    block.setPayload(executionContext.substituteVariablesInObject(originalPayload));
                    log.debug("Payload after substitution: {}", block.getPayload());
                }

                // Выполняем запрос
                HttpExecutorService.ExecutionResult result = executeAndSaveBlock(runId, block, i + 1, blocks.size());

                // Восстанавливаем оригинальные значения (чтобы не портить блок для повторных запусков)
                block.setUrl(originalUrl);
                block.setPayload(originalPayload);

                // Сохраняем последний ответ для валидаторов
                lastResponse = result.getResponse();
                lastStatusCode = result.getStatusCode();

                // Извлекаем переменные из ответа для использования в следующих блоках
                executionContext.extractVariablesFromResponse(result.getResponse());
                log.info("Extracted variables from response: {}", executionContext.getAllVariables().keySet());

                // Request блоки больше не прерывают выполнение - валидацию делает validator блок

            } else if ("validator".equalsIgnoreCase(block.getType())) {
                log.info("Executing validator block: {} with rules: {}, script type: {}",
                        block.getId(), block.getRules(), block.getScriptType());
                log.info("Last status code for validation: {}", lastStatusCode);

                boolean validatorSuccess = executeValidatorBlock(runId, block, lastResponse, lastStatusCode, executionContext);

                log.info("Validator block {} result: {}", block.getId(), validatorSuccess ? "SUCCESS" : "FAILED");

                // Если validator блок провалился - прерываем выполнение
                if (!validatorSuccess) {
                    log.error("❌ Validator block {} FAILED - STOPPING execution chain", block.getId());
                    throw new RunEngineException(
                            "Валидация '" + block.getName() + "' (id: " + block.getId() + ") провалилась",
                            RunEngineException.Status.EXECUTION_FAILED
                    );
                }

                log.info("✅ Validator block {} PASSED - continuing execution", block.getId());
            }

            // Отправляем прогресс через WebSocket
            sendProgress(runId, i + 1, blocks.size(), block.getId());
        }
    }

    /**
     * Выполнить блок и сохранить результат
     */
    private HttpExecutorService.ExecutionResult executeAndSaveBlock(UUID runId, BlockDto block, int current, int total) {
        // Засекаем время начала
        long startTime = System.currentTimeMillis();

        // Выполняем HTTP запрос
        HttpExecutorService.ExecutionResult result = httpExecutorService.executeBlock(block);

        // Засекаем время окончания
        long executionTimeMs = System.currentTimeMillis() - startTime;

        // Валидируем ответ, если есть expected_response
        BlockResultDto.ValidationResultDto validationResult = null;
        if (block.getExpectedResponse() != null) {
            validationResult = validatorService.validateResponse(
                    result.getResponse(),
                    block.getExpectedResponse()
            );
        }

        // Сохраняем результат в БД
        // Hibernate с @JdbcTypeCode(SqlTypes.JSON) требует явного преобразования в Map
        Map responseForDb = null;
        if (result.getResponse() != null) {
            try {
                // Если response - строка (например, при HTTP ошибке), парсим как JSON
                if (result.getResponse() instanceof String) {
                    String responseStr = (String) result.getResponse();
                    if (responseStr != null && !responseStr.trim().isEmpty()) {
                        responseForDb = objectMapper.readValue(responseStr, Map.class);
                    }
                } else {
                    // Если response - объект, конвертируем в Map
                    responseForDb = objectMapper.convertValue(result.getResponse(), Map.class);
                }
            } catch (Exception e) {
                log.warn("Failed to convert response to Map, storing as null: {}", e.getMessage());
                responseForDb = null;
            }
        }

        // Конвертируем ValidationResultDto в Map для правильной сериализации Hibernate
        Map validationResultForDb = null;
        if (validationResult != null) {
            validationResultForDb = objectMapper.convertValue(validationResult, Map.class);
        }

        // Конвертируем payload для сохранения в БД
        Map<String, Object> payloadForDb = null;
        if (block.getPayload() != null) {
            try {
                // Конвертируем payload в Map для JSONB
                if (block.getPayload() instanceof Map) {
                    payloadForDb = objectMapper.convertValue(block.getPayload(), Map.class);
                } else {
                    // Если payload - не Map, сериализуем через JSON
                    String json = objectMapper.writeValueAsString(block.getPayload());
                    payloadForDb = objectMapper.readValue(json, Map.class);
                }
            } catch (Exception e) {
                log.warn("Failed to convert payload for DB: {}", e.getMessage());
            }
        }

        BlockResultEntity blockResult = BlockResultEntity.builder()
                .runId(runId)
                .blockId(block.getId())
                .blockName(block.getName())
                .blockType(block.getType())
                .status(result.isSuccess() ?
                        BlockResultEntity.BlockStatus.SUCCESS :
                        BlockResultEntity.BlockStatus.FAILED)
                .statusCode(result.getStatusCode())
                .method(block.getMethod())
                .url(block.getUrl())
                .headers(block.getHeaders())
                .payload(payloadForDb)
                .response(responseForDb)
                .error(result.getError())
                .validationResult(validationResultForDb)
                .executionTimeMs(executionTimeMs)
                .build();

        blockResultRepository.save(blockResult);

        log.info("Block {} completed with status: {} in {}ms", block.getId(), blockResult.getStatus(), executionTimeMs);

        return result;
    }

    /**
     * Выполнить блок валидации
     * @return true если валидация прошла успешно, false если провалилась
     */
    private boolean executeValidatorBlock(UUID runId, BlockDto block, Object lastResponse, Integer lastStatusCode, ExecutionContext executionContext) {
        log.info("📋 Executing validator block: {} ({})", block.getId(), block.getName());
        log.info("Rules: {}, Script type: {}", block.getRules(), block.getScriptType());

        // Засекаем время начала
        long startTime = System.currentTimeMillis();

        if (lastResponse == null) {
            log.error("❌ No previous response to validate for block: {}", block.getId());
            BlockResultEntity blockResult = BlockResultEntity.builder()
                    .runId(runId)
                    .blockId(block.getId())
                    .blockName(block.getName())
                    .blockType(block.getType())
                    .status(BlockResultEntity.BlockStatus.FAILED)
                    .error("Нет предыдущего ответа для валидации")
                    .executionTimeMs(System.currentTimeMillis() - startTime)
                    .build();
            blockResultRepository.save(blockResult);
            return false;
        }

        BlockResultDto.ValidationResultDto validationResult = null;

        // Проверяем есть ли скрипт валидации
        if (block.getScript() != null && !block.getScript().trim().isEmpty()) {
            // Используем скрипт для валидации
            log.info("Using script-based validation ({})", block.getScriptType());
            validationResult = scriptExecutorService.executeScript(
                    block.getScript(),
                    block.getScriptType(),
                    lastResponse,
                    lastStatusCode,
                    executionContext
            );
            log.info("Script validation returned: isValid={}", validationResult.getIsValid());
        } else if (block.getRules() != null && !block.getRules().isEmpty()) {
            // Используем простую валидацию по правилам
            log.info("Using rules-based validation with {} rules", block.getRules().size());
            validationResult = validatorService.validateByRules(
                    lastResponse,
                    block.getRules(),
                    lastStatusCode
            );
            log.info("Rules validation returned: isValid={}", validationResult.getIsValid());
        } else {
            log.warn("⚠️ Validator block {} has neither rules nor script!", block.getId());
            validationResult = BlockResultDto.ValidationResultDto.builder()
                    .isValid(false)
                    .errors(List.of("Валидатор не содержит ни правил, ни скрипта"))
                    .build();
        }

        // Конвертируем ValidationResultDto в Map для Hibernate
        Map validationResultForDb = null;
        if (validationResult != null) {
            validationResultForDb = objectMapper.convertValue(validationResult, Map.class);
        }

        // Определяем успешность валидации
        boolean isValid = validationResult != null && validationResult.getIsValid();

        // Засекаем время окончания
        long executionTimeMs = System.currentTimeMillis() - startTime;

        log.info("Final validation result for block {}: isValid={}", block.getId(), isValid);

        // Сохраняем результат валидации
        BlockResultEntity blockResult = BlockResultEntity.builder()
                .runId(runId)
                .blockId(block.getId())
                .blockName(block.getName())
                .blockType(block.getType())
                .status(isValid ?
                        BlockResultEntity.BlockStatus.SUCCESS :
                        BlockResultEntity.BlockStatus.FAILED)
                .validationResult(validationResultForDb)
                .error(!isValid ? "Validation failed" : null)
                .executionTimeMs(executionTimeMs)
                .build();

        blockResultRepository.save(blockResult);

        log.info("Validator block {} saved to DB with status: {} in {}ms", block.getId(), blockResult.getStatus(), executionTimeMs);

        return isValid;
    }

    /**
     * Ожидание возобновления после паузы
     */
    private void waitForResume(RunContext context) {
        synchronized (context) {
            while (context.isPaused() && !context.isStopped()) {
                try {
                    context.wait();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("Interrupted while paused", e);
                }
            }
        }
    }

    /**
     * Завершить выполнение
     */
    @Transactional
    protected void completeRun(UUID runId, RunEntity.RunStatus status) {
        RunEntity run = runRepository.findById(runId).orElse(null);
        if (run != null) {
            run.setStatus(status);
            run.setCompletedAt(LocalDateTime.now());

            // Обновляем прогресс до 100%
            Map<String, Object> progress = run.getProgress();
            if (progress != null) {
                Integer totalBlocks = (Integer) progress.get("totalBlocks");
                if (totalBlocks != null) {
                    progress.put("completedBlocks", totalBlocks);
                    progress.put("percentage", 100);
                    progress.put("currentBlockId", null);
                    run.setProgress(progress);
                }
            }

            runRepository.save(run);

            log.info("Run {} completed with status: {}", runId, status);

            // Отправляем финальное уведомление через WebSocket
            sendCompletionNotification(runId, status);
        }
    }

    /**
     * Отправить прогресс через WebSocket
     */
    private void sendProgress(UUID runId, int completed, int total, String currentBlockId) {
        Map<String, Object> message = Map.of(
                "type", "progress",
                "runId", runId.toString(),
                "completed", completed,
                "total", total,
                "percentage", (completed * 100) / total,
                "currentBlockId", currentBlockId
        );

        messagingTemplate.convertAndSend("/topic/run/" + runId, message);
    }

    /**
     * Отправить уведомление о завершении
     */
    private void sendCompletionNotification(UUID runId, RunEntity.RunStatus status) {
        Map<String, Object> message = Map.of(
                "type", "completed",
                "runId", runId.toString(),
                "status", status.toString()
        );

        messagingTemplate.convertAndSend("/topic/run/" + runId, message);
    }

    /**
     * Создать начальный прогресс
     */
    private Map createInitialProgressObject(FlowConfigDto flowConfig) {
        int totalBlocks = flowConfig.getBlocks().size();
        RunProgressDto progress = RunProgressDto.builder()
                .totalBlocks(totalBlocks)
                .completedBlocks(0)
                .percentage(0)
                .build();
        // Hibernate will automatically serialize this to JSON when saving
        return objectMapper.convertValue(progress, Map.class);
    }

    /**
     * Конвертация Entity в DTO
     */
    private RunDto convertToDto(RunEntity run) {
        // Получаем результаты блоков
        List<BlockResultEntity> blockResults = blockResultRepository.findByRunIdOrderByBlockIdAsc(run.getId());

        // Конвертируем progress из Map в RunProgressDto
        RunProgressDto progress = null;
        if (run.getProgress() != null) {
            progress = objectMapper.convertValue(run.getProgress(), RunProgressDto.class);
        }

        // Получаем имя сценария
        String scenarioName = null;
        try {
            ScenarioDto scenario = scenarioService.getScenarioById(run.getScenarioId());
            scenarioName = scenario.getName();
        } catch (Exception e) {
            log.warn("Failed to load scenario name for run {}: {}", run.getId(), e.getMessage());
            scenarioName = "Unknown Scenario";
        }

        // config is already an Object (Map) loaded by Hibernate
        Object config = run.getConfig();

        return RunDto.builder()
                .id(run.getId())
                .scenarioId(run.getScenarioId())
                .scenarioName(scenarioName)
                .status(run.getStatus())
                .mode(run.getMode())
                .config(config)
                .startedAt(run.getStartedAt())
                .completedAt(run.getCompletedAt())
                .progress(progress)
                .results(blockResults.stream()
                        .map(this::convertBlockResultToDto)
                        .collect(Collectors.toList()))
                .build();

    }

    /**
     * Конвертация BlockResultEntity в DTO
     */
    private BlockResultDto convertBlockResultToDto(BlockResultEntity entity) {
        BlockResultDto.ValidationResultDto validationDto = null;
        if (entity.getValidationResult() != null) {
            validationDto = objectMapper.convertValue(
                    entity.getValidationResult(),
                    BlockResultDto.ValidationResultDto.class
            );
        }

        return BlockResultDto.builder()
                .blockId(entity.getBlockId())
                .blockName(entity.getBlockName())
                .blockType(entity.getBlockType())
                .status(entity.getStatus())
                .statusCode(entity.getStatusCode())
                .method(entity.getMethod())
                .url(entity.getUrl())
                .headers(entity.getHeaders())
                .payload(entity.getPayload())
                .response(entity.getResponse())
                .error(entity.getError())
                .validationResult(validationDto)
                .executionTimeMs(entity.getExecutionTimeMs())
                .build();
    }

    /**
     * Сериализация объекта в JSON строку
     */
    private String serializeToJson(Object obj) {
        if (obj == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            log.error("Failed to serialize object to JSON", e);
            throw new RuntimeException("Failed to serialize object to JSON", e);
        }
    }

    /**
     * Десериализация JSON строки в объект
     */
    private <T> T deserializeFromJson(String json, Class<T> valueType) {
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readValue(json, valueType);
        } catch (Exception e) {
            log.error("Failed to deserialize JSON to object", e);
            throw new RuntimeException("Failed to deserialize JSON to object", e);
        }
    }

    /**
     * Контекст выполнения (для управления паузой/остановкой)
     */
    @lombok.Data
    private static class RunContext {
        private final UUID runId;
        private volatile boolean paused = false;
        private volatile boolean stopped = false;
    }
}
