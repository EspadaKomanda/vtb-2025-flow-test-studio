package ru.vtb.apitest.scenario.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.camunda.bpm.model.bpmn.Bpmn;
import org.camunda.bpm.model.bpmn.BpmnModelInstance;
import org.camunda.bpm.model.bpmn.instance.*;
import org.camunda.bpm.model.bpmn.instance.Process;
import org.camunda.bpm.model.xml.instance.ModelElementInstance;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.vtb.apitest.scenario.dto.BlockDto;
import ru.vtb.apitest.scenario.dto.FlowConfigDto;
import ru.vtb.apitest.scenario.dto.ScenarioCreateDto;
import ru.vtb.apitest.scenario.dto.ScenarioDto;
import ru.vtb.apitest.scenario.exception.BpmnImportException;

import java.io.ByteArrayInputStream;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Сервис импорта BPMN 2.0 диаграмм в тестовые сценарии
 *
 * Поддерживаемые BPMN элементы:
 * - Service Task → Request блок (API вызовы)
 * - Script Task → Validator блок (JavaScript/Python скрипты)
 * - Exclusive/Parallel Gateway → Создание нескольких сценариев (по ветке на сценарий)
 *
 * Использует custom namespace: xmlns:vtb="http://vtb.ru/bpmn/extensions"
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BpmnImportService {

    private static final String VTB_NAMESPACE = "http://vtb.ru/bpmn/extensions";

    private final ScenarioService scenarioService;
    private final ObjectMapper objectMapper;

    /**
     * Импортировать BPMN диаграмму и преобразовать в сценарии
     *
     * @param bpmnXml XML содержимое BPMN файла
     * @param projectId ID проекта для создания сценариев
     * @return Список созданных сценариев (может быть несколько при ветвлениях)
     */
    @Transactional
    public List<ScenarioDto> importBpmn(String bpmnXml, UUID projectId) {
        try {
            log.info("Starting BPMN import for project: {}", projectId);
            log.debug("Received BPMN XML length: {} characters", bpmnXml != null ? bpmnXml.length() : 0);

            // Логируем первые символы для отладки
            if (bpmnXml != null && bpmnXml.length() > 0) {
                String preview = bpmnXml.substring(0, Math.min(100, bpmnXml.length()));
                log.info("BPMN XML preview (first 100 chars): {}", preview);
                log.info("First char code: {}", (int) bpmnXml.charAt(0));
            }

            // Декодирование JSON-строки если она пришла в экранированном виде
            String cleanedXml = bpmnXml.trim();

            // Проверяем, если строка начинается с кавычки - это JSON string, нужно декодировать
            if (cleanedXml.startsWith("\"") && cleanedXml.endsWith("\"")) {
                log.info("Detected JSON-escaped string, decoding...");
                // Убираем кавычки в начале и конце
                cleanedXml = cleanedXml.substring(1, cleanedXml.length() - 1);
                // Декодируем escape-последовательности
                cleanedXml = cleanedXml
                    .replace("\\n", "\n")
                    .replace("\\r", "\r")
                    .replace("\\t", "\t")
                    .replace("\\\"", "\"")
                    .replace("\\\\", "\\");
                log.info("Decoded XML preview: {}", cleanedXml.substring(0, Math.min(100, cleanedXml.length())));
            }

            // Очистка BOM (Byte Order Mark)
            if (cleanedXml.startsWith("\uFEFF")) {
                cleanedXml = cleanedXml.substring(1);
                log.info("Removed UTF-8 BOM from BPMN XML");
            }

            // Парсинг BPMN XML с явным указанием UTF-8
            BpmnModelInstance modelInstance = Bpmn.readModelFromStream(
                new ByteArrayInputStream(cleanedXml.getBytes(java.nio.charset.StandardCharsets.UTF_8))
            );

            // Получение процесса
            Collection<Process> processes = modelInstance.getModelElementsByType(Process.class);
            if (processes.isEmpty()) {
                throw new BpmnImportException("BPMN файл не содержит ни одного процесса");
            }

            if (processes.size() > 1) {
                log.warn("BPMN файл содержит несколько процессов, будет импортирован только первый");
            }

            Process process = processes.iterator().next();
            String baseName = process.getName() != null ? process.getName() : "Импортированный сценарий";

            // Проверка наличия гейтвеев (ветвлений)
            Collection<Gateway> gateways = process.getChildElementsByType(Gateway.class);

            if (gateways.isEmpty()) {
                // Простой линейный сценарий без ветвлений
                log.info("BPMN процесс без ветвлений, создается один сценарий");
                ScenarioDto scenario = createSingleScenario(modelInstance, process, projectId, baseName);
                return List.of(scenario);
            } else {
                // Сценарий с ветвлениями - создаем несколько сценариев
                log.info("BPMN процесс с ветвлениями, создается несколько сценариев");
                return createMultipleScenarios(modelInstance, process, projectId, baseName);
            }

        } catch (BpmnImportException e) {
            throw e;
        } catch (Exception e) {
            log.error("Ошибка импорта BPMN", e);
            throw new BpmnImportException("Не удалось импортировать BPMN: " + e.getMessage(), e);
        }
    }

    /**
     * Создание одного сценария без ветвлений
     */
    private ScenarioDto createSingleScenario(
        BpmnModelInstance modelInstance,
        Process process,
        UUID projectId,
        String name
    ) {
        List<BlockDto> blocks = extractBlocks(modelInstance, process, null);

        FlowConfigDto flowConfig = FlowConfigDto.builder()
            .blocks(blocks)
            .build();

        ScenarioCreateDto createDto = ScenarioCreateDto.builder()
            .projectId(projectId)
            .name(name)
            .description("Импортировано из BPMN 2.0")
            .flowConfig(flowConfig)
            .build();

        return scenarioService.createScenario(createDto);
    }

    /**
     * Создание нескольких сценариев при наличии ветвлений
     * Каждая ветка после гейтвея становится отдельным сценарием
     */
    private List<ScenarioDto> createMultipleScenarios(
        BpmnModelInstance modelInstance,
        Process process,
        UUID projectId,
        String baseName
    ) {
        List<ScenarioDto> scenarios = new ArrayList<>();

        // Находим первый гейтвей
        Collection<Gateway> gateways = process.getChildElementsByType(Gateway.class);
        Gateway firstGateway = gateways.iterator().next();

        // Получаем блоки до гейтвея (общие для всех сценариев)
        List<BlockDto> commonBlocks = extractBlocksBeforeGateway(modelInstance, process, firstGateway);

        // Получаем исходящие потоки от гейтвея
        Collection<SequenceFlow> outgoingFlows = firstGateway.getOutgoing();

        int branchIndex = 1;
        for (SequenceFlow outgoing : outgoingFlows) {
            String branchName = outgoing.getName() != null
                ? baseName + " - " + outgoing.getName()
                : baseName + " - Ветка " + branchIndex;

            // Получаем блоки для конкретной ветки
            List<BlockDto> branchBlocks = extractBlocksFromBranch(modelInstance, outgoing);

            // Объединяем общие блоки и блоки ветки
            List<BlockDto> allBlocks = new ArrayList<>(commonBlocks);
            allBlocks.addAll(branchBlocks);

            // Переиндексация блоков
            for (int i = 0; i < allBlocks.size(); i++) {
                allBlocks.get(i).setOrderIndex(i);
            }

            FlowConfigDto flowConfig = FlowConfigDto.builder()
                .blocks(allBlocks)
                .build();

            ScenarioCreateDto createDto = ScenarioCreateDto.builder()
                .projectId(projectId)
                .name(branchName)
                .description("Импортировано из BPMN 2.0 (ветка " + branchIndex + ")")
                .flowConfig(flowConfig)
                .build();

            scenarios.add(scenarioService.createScenario(createDto));
            branchIndex++;
        }

        log.info("Создано {} сценариев из BPMN с ветвлениями", scenarios.size());
        return scenarios;
    }

    /**
     * Извлечение всех блоков из процесса (для линейного сценария)
     */
    private List<BlockDto> extractBlocks(
        BpmnModelInstance modelInstance,
        Process process,
        FlowNode stopAtNode
    ) {
        List<BlockDto> blocks = new ArrayList<>();

        // Получаем стартовое событие
        Collection<StartEvent> startEvents = process.getChildElementsByType(StartEvent.class);
        if (startEvents.isEmpty()) {
            throw new BpmnImportException("BPMN процесс не содержит стартового события");
        }

        StartEvent startEvent = startEvents.iterator().next();

        // Обходим процесс по sequence flows
        FlowNode currentNode = startEvent;
        Set<String> visitedNodes = new HashSet<>();
        int orderIndex = 0;

        while (currentNode != null) {
            // Защита от циклов
            if (visitedNodes.contains(currentNode.getId())) {
                log.warn("Обнаружен цикл в BPMN процессе, прерываем обход");
                break;
            }
            visitedNodes.add(currentNode.getId());

            // Если достигли узла остановки - прекращаем
            if (stopAtNode != null && currentNode.getId().equals(stopAtNode.getId())) {
                break;
            }

            // Конвертируем узел в блок (если это не start/end event)
            if (currentNode instanceof ServiceTask) {
                blocks.add(convertServiceTaskToBlock((ServiceTask) currentNode, orderIndex++));
            } else if (currentNode instanceof ScriptTask) {
                blocks.add(convertScriptTaskToBlock((ScriptTask) currentNode, orderIndex++));
            } else if (currentNode instanceof Gateway) {
                // Гейтвей не конвертируется в блок, просто останавливаемся
                break;
            }

            // Переходим к следующему узлу
            Collection<SequenceFlow> outgoing = currentNode.getOutgoing();
            if (outgoing.isEmpty()) {
                break;
            }

            SequenceFlow nextFlow = outgoing.iterator().next();
            currentNode = nextFlow.getTarget();
        }

        return blocks;
    }

    /**
     * Извлечение блоков до первого гейтвея
     */
    private List<BlockDto> extractBlocksBeforeGateway(
        BpmnModelInstance modelInstance,
        Process process,
        Gateway gateway
    ) {
        return extractBlocks(modelInstance, process, gateway);
    }

    /**
     * Извлечение блоков из конкретной ветки после гейтвея
     */
    private List<BlockDto> extractBlocksFromBranch(
        BpmnModelInstance modelInstance,
        SequenceFlow startFlow
    ) {
        List<BlockDto> blocks = new ArrayList<>();

        FlowNode currentNode = startFlow.getTarget();
        Set<String> visitedNodes = new HashSet<>();
        int orderIndex = 0;

        while (currentNode != null) {
            if (visitedNodes.contains(currentNode.getId())) {
                break;
            }
            visitedNodes.add(currentNode.getId());

            if (currentNode instanceof ServiceTask) {
                blocks.add(convertServiceTaskToBlock((ServiceTask) currentNode, orderIndex++));
            } else if (currentNode instanceof ScriptTask) {
                blocks.add(convertScriptTaskToBlock((ScriptTask) currentNode, orderIndex++));
            } else if (currentNode instanceof EndEvent) {
                break;
            }

            Collection<SequenceFlow> outgoing = currentNode.getOutgoing();
            if (outgoing.isEmpty()) {
                break;
            }

            currentNode = outgoing.iterator().next().getTarget();
        }

        return blocks;
    }

    /**
     * Конвертация Service Task в Request блок
     */
    private BlockDto convertServiceTaskToBlock(ServiceTask task, int orderIndex) {
        BlockDto.BlockDtoBuilder builder = BlockDto.builder()
            .id(task.getId())
            .type("request")
            .name(task.getName() != null ? task.getName() : "API Call")
            .orderIndex(orderIndex)
            .isLocked(false);

        // Извлечение custom extensions
        ExtensionElements extensions = task.getExtensionElements();
        if (extensions != null) {
            builder.method(extractExtension(extensions, "httpMethod", "GET"));
            builder.url(extractExtension(extensions, "url", ""));
            builder.payload(extractJsonExtension(extensions, "payload"));
            builder.headers(extractHeadersExtension(extensions));
            builder.expectedResponse(extractJsonExtension(extensions, "expectedResponse"));
        } else {
            // Значения по умолчанию
            builder.method("GET");
            builder.url("");
        }

        return builder.build();
    }

    /**
     * Конвертация Script Task в Validator блок
     */
    private BlockDto convertScriptTaskToBlock(ScriptTask task, int orderIndex) {
        BlockDto.BlockDtoBuilder builder = BlockDto.builder()
            .id(task.getId())
            .type("validator")
            .name(task.getName() != null ? task.getName() : "Validation")
            .orderIndex(orderIndex)
            .isLocked(false);

        // Извлечение custom extensions
        ExtensionElements extensions = task.getExtensionElements();
        if (extensions != null) {
            builder.script(extractExtension(extensions, "script", ""));
            builder.scriptType(extractExtension(extensions, "scriptType", "javascript"));
        }

        return builder.build();
    }

    /**
     * Извлечение простого текстового extension элемента
     */
    private String extractExtension(ExtensionElements extensions, String elementName, String defaultValue) {
        try {
            // Получаем все дочерние элементы ExtensionElements
            Collection<ModelElementInstance> children = extensions.getElements();

            for (ModelElementInstance child : children) {
                // Проверяем имя элемента (локальное имя без namespace prefix)
                if (elementName.equals(child.getElementType().getTypeName())) {
                    String text = child.getTextContent();
                    return text != null ? text.trim() : defaultValue;
                }
            }

            return defaultValue;
        } catch (Exception e) {
            log.warn("Не удалось извлечь extension {}: {}", elementName, e.getMessage());
            return defaultValue;
        }
    }

    /**
     * Извлечение JSON extension элемента (payload, expectedResponse)
     */
    private Object extractJsonExtension(ExtensionElements extensions, String elementName) {
        String jsonString = extractExtension(extensions, elementName, null);
        if (jsonString == null || jsonString.isEmpty()) {
            return null;
        }

        try {
            return objectMapper.readValue(jsonString, Object.class);
        } catch (Exception e) {
            log.warn("Не удалось распарсить JSON из {}: {}", elementName, e.getMessage());
            return null;
        }
    }

    /**
     * Извлечение headers из extension элементов
     */
    private Map<String, String> extractHeadersExtension(ExtensionElements extensions) {
        Map<String, String> headers = new HashMap<>();

        try {
            // Ищем элемент headers
            Collection<ModelElementInstance> children = extensions.getElements();
            ModelElementInstance headersElement = null;

            for (ModelElementInstance child : children) {
                if ("headers".equals(child.getElementType().getTypeName())) {
                    headersElement = child;
                    break;
                }
            }

            if (headersElement == null) {
                return headers;
            }

            // Получаем все header элементы
            Collection<ModelElementInstance> headerElements = headersElement.getChildElementsByType(ModelElementInstance.class);

            for (ModelElementInstance headerElement : headerElements) {
                if ("header".equals(headerElement.getElementType().getTypeName())) {
                    String key = headerElement.getAttributeValue("key");
                    String value = headerElement.getAttributeValue("value");

                    if (key != null && value != null) {
                        headers.put(key, value);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Не удалось извлечь headers: {}", e.getMessage());
        }

        return headers;
    }
}
