package ru.vtb.apitest.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.vtb.apitest.scenario.dto.BlockDto;
import ru.vtb.apitest.scenario.dto.FlowConfigDto;
import ru.vtb.apitest.scenario.dto.ScenarioDto;
import ru.vtb.apitest.scenario.service.ScenarioService;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Сервис для регенерации блоков с учетом комментария пользователя
 * Регенерирует текущий блок и все последующие блоки для их согласованности
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class AiBlockRegeneratorService {

    private final ScenarioService scenarioService;
    private final ChatGptService chatGptService;
    private final ObjectMapper objectMapper;

    /**
     * Регенерировать блок и все последующие блоки с учетом комментария
     * ВСЕГДА создаёт новую версию сценария
     *
     * @param blockId ID блока для регенерации
     * @param comment комментарий пользователя о том, что нужно изменить
     * @return Map с обновленным блоком и ID нового сценария
     */
    @Transactional
    public Map<String, Object> regenerateBlockAndFollowing(String blockId, String comment) {
        log.info("Regenerating block {} with comment: {}", blockId, comment);

        // 1. Найти сценарий содержащий этот блок
        ScenarioDto scenario = findScenarioByBlockId(blockId);
        if (scenario == null) {
            throw new RuntimeException("Сценарий с блоком " + blockId + " не найден");
        }

        FlowConfigDto originalFlowConfig = scenario.getFlowConfig();
        List<BlockDto> originalBlocks = originalFlowConfig.getBlocks();

        // ВАЖНО: Создаём глубокую копию блоков, чтобы не модифицировать оригинал
        List<BlockDto> blocksCopy = new ArrayList<>();
        for (BlockDto block : originalBlocks) {
            blocksCopy.add(copyBlock(block));
        }

        // 2. Найти индекс текущего блока
        int targetIndex = -1;
        for (int i = 0; i < blocksCopy.size(); i++) {
            if (blocksCopy.get(i).getId().equals(blockId)) {
                targetIndex = i;
                break;
            }
        }

        if (targetIndex == -1) {
            throw new RuntimeException("Блок " + blockId + " не найден в сценарии");
        }

        BlockDto targetBlock = blocksCopy.get(targetIndex);
        log.info("Found block at index {}: {}", targetIndex, targetBlock.getName());

        // 3. Регенерировать текущий блок
        BlockDto regeneratedBlock = regenerateBlock(targetBlock, comment, blocksCopy, targetIndex);
        blocksCopy.set(targetIndex, regeneratedBlock);

        // 4. Регенерировать все последующие блоки
        for (int i = targetIndex + 1; i < blocksCopy.size(); i++) {
            BlockDto followingBlock = blocksCopy.get(i);
            log.info("Regenerating following block {}: {}", i, followingBlock.getName());

            BlockDto updatedFollowingBlock = regenerateFollowingBlock(
                followingBlock,
                regeneratedBlock,
                blocksCopy,
                i,
                comment
            );
            blocksCopy.set(i, updatedFollowingBlock);
        }

        // 5. Создать новую версию сценария (версионирование)
        // Создаём новый FlowConfig с копией блоков
        FlowConfigDto newFlowConfig = FlowConfigDto.builder()
                .blocks(blocksCopy)
                .build();

        ru.vtb.apitest.scenario.dto.ScenarioCreateDto versionDto = ru.vtb.apitest.scenario.dto.ScenarioCreateDto.builder()
                .projectId(scenario.getProjectId())
                .name(scenario.getName())
                .description(scenario.getDescription() + " (AI-регенерация)")
                .flowConfig(newFlowConfig)
                .build();

        // Создаём новую версию вместо обновления
        ScenarioDto newVersion = scenarioService.createVersion(scenario.getId(), versionDto);

        log.info("Successfully created new scenario version {} with regenerated block {} and {} following blocks",
                newVersion.getId(), blockId, blocksCopy.size() - targetIndex - 1);

        return Map.of(
                "block", regeneratedBlock,
                "newScenarioId", newVersion.getId(),
                "newScenarioName", newVersion.getName()
        );
    }

    /**
     * Создать глубокую копию блока
     */
    private BlockDto copyBlock(BlockDto original) {
        return BlockDto.builder()
                .id(original.getId())
                .type(original.getType())
                .name(original.getName())
                .orderIndex(original.getOrderIndex())
                .isLocked(original.getIsLocked())
                .method(original.getMethod())
                .url(original.getUrl())
                .payload(original.getPayload() != null ? deepCopyObject(original.getPayload()) : null)
                .headers(original.getHeaders() != null ? new HashMap<>(original.getHeaders()) : null)
                .expectedResponse(original.getExpectedResponse() != null ? deepCopyObject(original.getExpectedResponse()) : null)
                .rules(original.getRules() != null ? new ArrayList<>(original.getRules()) : null)
                .script(original.getScript())
                .scriptType(original.getScriptType())
                .build();
    }

    /**
     * Глубокое копирование объекта через JSON сериализацию
     */
    private Object deepCopyObject(Object original) {
        try {
            String json = objectMapper.writeValueAsString(original);
            return objectMapper.readValue(json, Object.class);
        } catch (Exception e) {
            log.warn("Failed to deep copy object, returning original", e);
            return original;
        }
    }

    /**
     * Регенерировать конкретный блок с учетом комментария
     */
    private BlockDto regenerateBlock(BlockDto block, String comment, List<BlockDto> allBlocks, int blockIndex) {
        log.info("Regenerating block: {}", block.getName());

        // Получить предыдущие блоки для контекста
        List<BlockDto> previousBlocks = blockIndex > 0 ? allBlocks.subList(0, blockIndex) : Collections.emptyList();

        String prompt = buildRegenerateBlockPrompt(block, comment, previousBlocks);

        // Отправить запрос в AI
        String aiResponse = chatGptService.sendRequestWithRetry(prompt, null);

        // Парсить ответ
        Object parsed = chatGptService.parseJsonResponseWithSmartRetry(aiResponse, prompt, null);

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> blockData = (Map<String, Object>) parsed;

            // Обновить блок с новыми данными
            if (blockData.containsKey("payload")) {
                block.setPayload(blockData.get("payload"));
            }
            if (blockData.containsKey("url")) {
                block.setUrl((String) blockData.get("url"));
            }
            if (blockData.containsKey("method")) {
                block.setMethod((String) blockData.get("method"));
            }
            if (blockData.containsKey("headers")) {
                @SuppressWarnings("unchecked")
                Map<String, String> headers = (Map<String, String>) blockData.get("headers");
                block.setHeaders(headers);
            }

            return block;

        } catch (Exception e) {
            log.error("Failed to parse regenerated block", e);
            throw new RuntimeException("Не удалось распарсить обновленный блок: " + e.getMessage(), e);
        }
    }

    /**
     * Регенерировать последующий блок с учетом измененного предыдущего блока
     */
    private BlockDto regenerateFollowingBlock(
            BlockDto block,
            BlockDto changedBlock,
            List<BlockDto> allBlocks,
            int blockIndex,
            String originalComment) {

        log.info("Regenerating following block: {}", block.getName());

        // Получить все предыдущие блоки для контекста
        List<BlockDto> previousBlocks = allBlocks.subList(0, blockIndex);

        String prompt = buildRegenerateFollowingBlockPrompt(block, changedBlock, previousBlocks, originalComment);

        // Отправить запрос в AI
        String aiResponse = chatGptService.sendRequestWithRetry(prompt, null);

        // Парсить ответ
        Object parsed = chatGptService.parseJsonResponseWithSmartRetry(aiResponse, prompt, null);

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> blockData = (Map<String, Object>) parsed;

            // Обновить блок с новыми данными
            if (blockData.containsKey("payload")) {
                block.setPayload(blockData.get("payload"));
            }
            if (blockData.containsKey("url")) {
                block.setUrl((String) blockData.get("url"));
            }
            if (blockData.containsKey("method")) {
                block.setMethod((String) blockData.get("method"));
            }
            if (blockData.containsKey("headers")) {
                @SuppressWarnings("unchecked")
                Map<String, String> headers = (Map<String, String>) blockData.get("headers");
                block.setHeaders(headers);
            }
            if (blockData.containsKey("rules")) {
                @SuppressWarnings("unchecked")
                List<String> rules = (List<String>) blockData.get("rules");
                block.setRules(rules);
            }

            return block;

        } catch (Exception e) {
            log.error("Failed to parse regenerated following block", e);
            throw new RuntimeException("Не удалось распарсить обновленный блок: " + e.getMessage(), e);
        }
    }

    /**
     * Построить промпт для регенерации блока
     */
    private String buildRegenerateBlockPrompt(BlockDto block, String comment, List<BlockDto> previousBlocks) {
        StringBuilder prompt = new StringBuilder();

        prompt.append("Ты AI ассистент для генерации тестовых сценариев API.\n\n");
        prompt.append("ЗАДАЧА: Перегенерировать блок запроса с учетом комментария пользователя.\n\n");

        prompt.append("ТЕКУЩИЙ БЛОК:\n");
        try {
            prompt.append(objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(block)).append("\n\n");
        } catch (Exception e) {
            log.error("Failed to serialize block", e);
        }

        prompt.append("КОММЕНТАРИЙ ПОЛЬЗОВАТЕЛЯ:\n");
        prompt.append(comment).append("\n\n");

        if (!previousBlocks.isEmpty()) {
            prompt.append("ПРЕДЫДУЩИЕ БЛОКИ (для контекста):\n");
            for (BlockDto prev : previousBlocks) {
                prompt.append("- ").append(prev.getName()).append(" (").append(prev.getMethod()).append(" ").append(prev.getUrl()).append(")\n");
            }
            prompt.append("\n");
        }

        prompt.append("ИНСТРУКЦИИ:\n");
        prompt.append("1. Обнови блок согласно комментарию пользователя\n");
        prompt.append("2. Сохрани структуру блока (id, type, name не меняй)\n");
        prompt.append("3. Обнови только payload, url, method, headers если требуется\n");
        prompt.append("4. Убедись что данные валидны и согласованы\n\n");

        prompt.append("ФОРМАТ ОТВЕТА (JSON):\n");
        prompt.append("{\n");
        prompt.append("  \"payload\": { ... обновленный payload ... },\n");
        prompt.append("  \"url\": \"...\",\n");
        prompt.append("  \"method\": \"POST|GET|PUT|...\",\n");
        prompt.append("  \"headers\": { ... }\n");
        prompt.append("}\n");

        return prompt.toString();
    }

    /**
     * Построить промпт для регенерации последующего блока
     */
    private String buildRegenerateFollowingBlockPrompt(
            BlockDto block,
            BlockDto changedBlock,
            List<BlockDto> previousBlocks,
            String originalComment) {

        StringBuilder prompt = new StringBuilder();

        prompt.append("Ты AI ассистент для генерации тестовых сценариев API.\n\n");
        prompt.append("ЗАДАЧА: Обновить блок чтобы он соответствовал измененному предыдущему блоку.\n\n");

        prompt.append("ИСХОДНЫЙ КОММЕНТАРИЙ ПОЛЬЗОВАТЕЛЯ:\n");
        prompt.append(originalComment).append("\n\n");

        prompt.append("ИЗМЕНЕННЫЙ БЛОК:\n");
        prompt.append("Блок: ").append(changedBlock.getName()).append("\n");
        try {
            prompt.append(objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(changedBlock)).append("\n\n");
        } catch (Exception e) {
            log.error("Failed to serialize changed block", e);
        }

        prompt.append("ТЕКУЩИЙ БЛОК (требует обновления):\n");
        try {
            prompt.append(objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(block)).append("\n\n");
        } catch (Exception e) {
            log.error("Failed to serialize block", e);
        }

        if (!previousBlocks.isEmpty()) {
            prompt.append("КОНТЕКСТ (предыдущие блоки в цепочке):\n");
            for (BlockDto prev : previousBlocks) {
                prompt.append("- ").append(prev.getName()).append(" (").append(prev.getMethod()).append(" ").append(prev.getUrl()).append(")\n");
            }
            prompt.append("\n");
        }

        prompt.append("ИНСТРУКЦИИ:\n");
        prompt.append("1. Обнови текущий блок чтобы он соответствовал изменениям в предыдущем блоке\n");
        prompt.append("2. Используй данные из измененного блока где необходимо (например, ID созданного объекта)\n");
        prompt.append("3. Сохрани логику и назначение текущего блока\n");
        prompt.append("4. Обнови payload, url, method, headers, rules если требуется\n\n");

        prompt.append("ФОРМАТ ОТВЕТА (JSON):\n");
        prompt.append("{\n");
        prompt.append("  \"payload\": { ... обновленный payload ... },\n");
        prompt.append("  \"url\": \"...\",\n");
        prompt.append("  \"method\": \"POST|GET|PUT|...\",\n");
        prompt.append("  \"headers\": { ... },\n");
        prompt.append("  \"rules\": [\"...\"] // только для validator блоков\n");
        prompt.append("}\n");

        return prompt.toString();
    }

    /**
     * Найти сценарий содержащий блок с указанным ID
     */
    private ScenarioDto findScenarioByBlockId(String blockId) {
        // Получить все сценарии и найти нужный
        List<ScenarioDto> scenarios = scenarioService.getAllScenarios(null);

        for (ScenarioDto scenario : scenarios) {
            FlowConfigDto flowConfig = scenario.getFlowConfig();
            if (flowConfig != null && flowConfig.getBlocks() != null) {
                boolean found = flowConfig.getBlocks().stream()
                        .anyMatch(block -> block.getId().equals(blockId));
                if (found) {
                    return scenario;
                }
            }
        }

        return null;
    }
}
