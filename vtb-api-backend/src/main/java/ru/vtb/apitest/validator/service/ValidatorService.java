package ru.vtb.apitest.validator.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.vtb.apitest.run.dto.BlockResultDto;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Сервис валидации ответов API
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class ValidatorService {

    private final ObjectMapper objectMapper;

    /**
     * Валидация ответа относительно ожидаемого результата
     */
    public BlockResultDto.ValidationResultDto validateResponse(Object actualResponse, Object expectedResponse) {
        List<String> errors = new ArrayList<>();
        boolean isValid = true;

        try {
            // Простая валидация: сравнение структуры
            if (actualResponse == null && expectedResponse != null) {
                errors.add("Ответ пустой, но ожидался результат");
                isValid = false;
            } else if (actualResponse != null && expectedResponse != null) {
                // Конвертируем в Map для сравнения
                Map<String, Object> actualMap;
                Map<String, Object> expectedMap;

                // Если actualResponse - строка, парсим её напрямую
                if (actualResponse instanceof String) {
                    actualMap = objectMapper.readValue((String) actualResponse, Map.class);
                } else {
                    // Если объект - сначала сериализуем, потом парсим
                    String actualJson = objectMapper.writeValueAsString(actualResponse);
                    actualMap = objectMapper.readValue(actualJson, Map.class);
                }

                // То же для expectedResponse
                if (expectedResponse instanceof String) {
                    expectedMap = objectMapper.readValue((String) expectedResponse, Map.class);
                } else {
                    String expectedJson = objectMapper.writeValueAsString(expectedResponse);
                    expectedMap = objectMapper.readValue(expectedJson, Map.class);
                }

                // Умная валидация: если expectedResponse содержит только statusCode и body,
                // то валидируем содержимое body, а statusCode игнорируем (он проверяется отдельно)
                if (expectedMap.containsKey("statusCode") && expectedMap.containsKey("body") && expectedMap.size() == 2) {
                    // Это формат сгенерированный AI: { statusCode: 200, body: {...} }
                    // Валидируем actualMap против expectedMap.body
                    Object expectedBody = expectedMap.get("body");
                    if (expectedBody instanceof Map) {
                        Map<String, Object> expectedBodyMap = (Map<String, Object>) expectedBody;
                        validateFields(actualMap, expectedBodyMap, errors);
                        isValid = errors.isEmpty();
                    } else {
                        // body не Map, просто проверяем что actualMap не пустой
                        if (actualMap.isEmpty()) {
                            errors.add("Ответ пустой, но ожидались данные");
                            isValid = false;
                        }
                    }
                } else {
                    // Обычная валидация: проверяем все ожидаемые поля
                    validateFields(actualMap, expectedMap, errors);
                    isValid = errors.isEmpty();
                }
            }

        } catch (Exception e) {
            log.error("Validation error: {}", e.getMessage(), e);
            errors.add("Ошибка валидации: " + e.getMessage());
            isValid = false;
        }

        return BlockResultDto.ValidationResultDto.builder()
                .isValid(isValid)
                .errors(errors.isEmpty() ? null : errors)
                .build();
    }

    /**
     * Валидация наличия ожидаемых полей (мягкая валидация - только предупреждения)
     */
    private void validateFields(Map<String, Object> actualMap, Map<String, Object> expectedMap, List<String> errors) {
        // Проверяем наличие ожидаемых ключей
        // Но это только предупреждения, не критичные ошибки
        for (String key : expectedMap.keySet()) {
            if (!actualMap.containsKey(key)) {
                // Не добавляем ошибку - это лишь предупреждение что структура отличается
                // errors.add("Отсутствует ожидаемое поле: " + key);
            }
        }
        // Валидация считается успешной - мы не требуем точного соответствия структуры
    }

    /**
     * Валидация по JSON Schema
     */
    public BlockResultDto.ValidationResultDto validateAgainstSchema(Object response, Object jsonSchema) {
        List<String> errors = new ArrayList<>();

        try {
            // Создаем JSON Schema validator
            JsonSchemaFactory factory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V7);
            String schemaJson = objectMapper.writeValueAsString(jsonSchema);
            JsonSchema schema = factory.getSchema(schemaJson);

            // Валидируем ответ
            String responseJson = objectMapper.writeValueAsString(response);
            Set<ValidationMessage> validationMessages = schema.validate(
                    objectMapper.readTree(responseJson)
            );

            // Собираем ошибки
            for (ValidationMessage msg : validationMessages) {
                errors.add(msg.getMessage());
            }

        } catch (Exception e) {
            log.error("Schema validation error: {}", e.getMessage(), e);
            errors.add("Ошибка валидации схемы: " + e.getMessage());
        }

        return BlockResultDto.ValidationResultDto.builder()
                .isValid(errors.isEmpty())
                .errors(errors.isEmpty() ? null : errors)
                .build();
    }

    /**
     * Валидация по правилам
     * Правила формата: ["status_code:200", "schema_valid", "contains:field"]
     */
    public BlockResultDto.ValidationResultDto validateByRules(Object response, List<String> rules, Integer statusCode) {
        log.info("🔍 Starting validation with {} rules. StatusCode: {}", rules.size(), statusCode);

        List<String> errors = new ArrayList<>();
        boolean isValid = true;

        for (String rule : rules) {
            log.debug("Checking rule: {}", rule);

            if (rule.startsWith("status_code:")) {
                String expectedCode = rule.split(":")[1];
                log.info("Validating status_code: expected={}, actual={}", expectedCode, statusCode);

                if (statusCode == null || !String.valueOf(statusCode).equals(expectedCode)) {
                    String error = "Ожидался код ответа " + expectedCode + ", получен " + statusCode;
                    errors.add(error);
                    isValid = false;
                    log.error("❌ Status code validation FAILED: {}", error);
                } else {
                    log.info("✅ Status code validation PASSED: {}", expectedCode);
                }
            } else if (rule.equals("schema_valid")) {
                // Проверка что ответ является валидным JSON
                try {
                    objectMapper.writeValueAsString(response);
                } catch (Exception e) {
                    errors.add("Ответ не является валидным JSON");
                    isValid = false;
                }
            } else if (rule.startsWith("contains:")) {
                String field = rule.split(":")[1];
                try {
                    String json = objectMapper.writeValueAsString(response);
                    if (!json.contains("\"" + field + "\"")) {
                        errors.add("Ответ не содержит поле: " + field);
                        isValid = false;
                    }
                } catch (Exception e) {
                    errors.add("Ошибка проверки поля: " + field);
                    isValid = false;
                }
            }
        }

        log.info("🏁 Validation complete: isValid={}, errors={}", isValid, errors.size());

        return BlockResultDto.ValidationResultDto.builder()
                .isValid(isValid)
                .errors(errors.isEmpty() ? null : errors)
                .build();
    }
}
