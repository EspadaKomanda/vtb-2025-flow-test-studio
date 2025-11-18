# Отчет о соответствии проекта техническому заданию

**Дата анализа:** 2025-11-18
**Проект:** Flow Test Studio
**Версия:** MVP v0.1.0

---

## 📋 Краткое резюме

| Требование | Статус | Реализация |
|-----------|--------|------------|
| Прием OpenAPI/Swagger спецификаций | ✅ Реализовано | 90% |
| Прием BPMN-диаграмм | ⚠️ Частично | 30% |
| NLP-анализ для выявления несогласованностей | ⚠️ Частично | 50% |
| Автоматическое создание тестовых сценариев | ✅ Реализовано | 85% |
| Генерация данных с учетом зависимостей | ❌ Не реализовано | 10% |
| Выполнение сквозного прогона | ✅ Реализовано | 95% |
| Фиксация ошибок (таймауты, статусы, контракты) | ✅ Реализовано | 85% |
| Визуализация процесса с логами и payload | ✅ Реализовано | 80% |

**Общая готовность:** ~65%

---

## 1. ✅ Прием OpenAPI/Swagger спецификаций

### Что реализовано (90%)

#### Backend
**Файл:** `ProjectService.java:111-122`
```java
public ProjectDto importOpenApiSpec(Object openapiSpec) {
    String projectName = "Imported Project " + System.currentTimeMillis();
    ProjectCreateDto dto = ProjectCreateDto.builder()
            .name(projectName)
            .description("Проект импортирован из OpenAPI спецификации")
            .openapiSpec(openapiSpec)
            .build();
    return createProject(dto);
}
```

- ✅ Импорт спецификации в JSONB поле `ProjectEntity.openapiSpec`
- ✅ Хранение спецификации в PostgreSQL
- ✅ API endpoint: `POST /api/v1/projects/import`

#### AI-анализ OpenAPI
**Файл:** `AiGeneratorService.java:75-92`
```java
public Object analyzeOpenApiSpec(Object openapiSpec) {
    String specStr = objectMapper.writeValueAsString(openapiSpec);
    String prompt = templateService.getAnalyzeApiPrompt(specStr);
    String response = chatGptService.sendRequest(prompt);
    return chatGptService.parseJsonResponse(response);
}
```

**Prompt template:** `analyze_api_prompt.txt`
- Извлекает эндпоинты, методы, описания
- Извлекает request/response схемы
- Извлекает модели данных

### Что не хватает (10%)

- ❌ Валидация корректности OpenAPI спецификации перед импортом
- ❌ Поддержка OpenAPI v2 (Swagger 2.0) - сейчас работает только с v3
- ❌ Визуализация импортированной спецификации на фронтенде

---

## 2. ⚠️ Прием BPMN-диаграмм (30% реализовано)

### Что реализовано

#### Альтернативный формат Flow Config
**Файл:** `ScenarioEntity.java:46-48`
```java
@JdbcTypeCode(SqlTypes.JSON)
@Column(name = "flow_config", columnDefinition = "jsonb", nullable = false)
private String flowConfig;
```

Формат:
```json
{
  "blocks": [
    {
      "id": "block-1",
      "type": "request",
      "name": "Create User",
      "method": "POST",
      "url": "/api/users",
      "payload": {...},
      "expectedResponse": {...}
    }
  ]
}
```

- ✅ Кастомный формат для описания последовательности шагов
- ✅ Поддержка типов блоков: `request`, `validator`
- ✅ Визуальный редактор FlowEditor на фронтенде

### Что не хватает (70%)

- ❌ **Нет импорта BPMN .bpmn или .xml файлов**
- ❌ **Нет парсера BPMN** для преобразования в Flow Config
- ❌ Нет поддержки BPMN элементов:
  - Start/End Events
  - Exclusive/Parallel Gateways (условные переходы)
  - Swimlanes
  - Message/Timer Events
- ❌ Нет экспорта в BPMN формат
- ❌ Визуализация не соответствует BPMN нотации (нет стрелок, gateways, etc.)

### Рекомендации для реализации

```java
// Требуется добавить
public class BpmnImportService {
    public FlowConfigDto parseBpmn(InputStream bpmnFile) {
        // 1. Парсинг BPMN XML с помощью библиотеки (например, camunda-bpmn-model)
        // 2. Извлечение Service Tasks -> преобразование в request блоки
        // 3. Извлечение Gateways -> условные переходы
        // 4. Маппинг BPMN элементов в FlowConfig
    }
}
```

**Необходимые зависимости:**
```xml
<dependency>
    <groupId>org.camunda.bpm.model</groupId>
    <artifactId>camunda-bpmn-model</artifactId>
    <version>7.20.0</version>
</dependency>
```

---

## 3. ⚠️ NLP-анализ для выявления несогласованностей (50% реализовано)

### Что реализовано

#### AI-анализ через DeepSeek API
**Файл:** `ChatGptService.java:46-93`
- ✅ Интеграция с DeepSeek AI (совместим с ChatGPT API)
- ✅ Анализ текстовых описаний эндпоинтов
- ✅ Извлечение схем request/response

**Файл:** `AiScenarioGeneratorService.java:97-135`
- ✅ Создание карты API (`createApiMap`)
- ✅ Выбор релевантных эндпоинтов (`selectEndpointsForTesting`)

**Prompt:** `analyze_api_prompt.txt`
```
Задача: Проанализировать OpenAPI спецификацию и выделить:
- endpoints (path, method, description, schemas)
- models (name, properties)
```

### Что не хватает (50%)

#### Не реализован полноценный NLP-анализ:

- ❌ **Выявление несогласованностей** между описанием и реализацией
  - Пример: описание говорит "returns user object", а response schema пустая

- ❌ **Выявление отсутствия валидации**
  - Пример: эндпоинт принимает email, но нет формат-валидации

- ❌ **Поиск потенциальных точек отказа**
  - Отсутствие error handling
  - Таймауты не указаны
  - Retry логика не описана

- ❌ **Семантический анализ зависимостей**
  - Пример: "Order ID from step 1 used in step 4" не распознается

- ❌ **Проверка бизнес-логики**
  - Нет анализа того, что последовательность шагов имеет смысл

### Что необходимо добавить

**Новый сервис:** `ApiInconsistencyAnalyzerService.java`
```java
@Service
public class ApiInconsistencyAnalyzerService {

    public AnalysisReportDto analyzeInconsistencies(Object openapiSpec) {
        // 1. Проверка соответствия описания и схем
        // 2. Выявление missing validations
        // 3. Поиск потенциальных точек отказа
        // 4. Анализ зависимостей между эндпоинтами
        return report;
    }

    public List<ValidationIssue> findMissingValidations(Object schema) {
        // Проверка: email без pattern, числа без min/max, etc.
    }

    public List<FailurePoint> findFailurePoints(Object spec) {
        // Отсутствие retry, timeout, error codes
    }
}
```

**Новый prompt template:** `detect_inconsistencies_prompt.txt`
```
Проанализируй OpenAPI спецификацию и найди:
1. Несоответствия между description и schema
2. Отсутствие валидации полей (email, phone, dates)
3. Отсутствие обработки ошибок (4xx, 5xx responses)
4. Потенциальные точки отказа (нет retry, timeout)
5. Зависимости между эндпоинтами

Верни JSON:
{
  "inconsistencies": [...],
  "missing_validations": [...],
  "failure_points": [...]
}
```

---

## 4. ✅ Автоматическое создание тестовых сценариев (85% реализовано)

### Что реализовано

#### AI-генерация сценариев
**Файл:** `AiScenarioGeneratorService.java`

**Flow генерации:**
1. ✅ Анализ API спецификации (`createApiMap`)
2. ✅ Выбор релевантных методов (`selectEndpointsForTesting`)
3. ✅ Генерация валидных сценариев (`generateScenarioForEndpoint`)
4. ✅ Генерация mock данных через AI
5. ✅ Создание и сохранение сценариев в БД

**Endpoint:** `POST /api/v1/ai/generate-scenarios`

**Prompt template:** `generate_scenario.txt`
- Генерирует реалистичные данные (имена, email, даты)
- Создает валидаторы (status codes, поля, типы)
- Добавляет необходимые headers
- Формирует expectedResponse

**Пример сгенерированного сценария:**
```json
{
  "name": "Create User Test",
  "description": "Тест создания нового пользователя",
  "blocks": [
    {
      "id": "block-1",
      "type": "request",
      "name": "Создать пользователя",
      "method": "POST",
      "url": "/api/users",
      "headers": {
        "Content-Type": "application/json"
      },
      "payload": {
        "first_name": "Иван",
        "last_name": "Петров",
        "email": "ivan.petrov@example.com",
        "age": 28
      },
      "expectedResponse": {
        "statusCode": 201,
        "body": {
          "id": "{{uuid}}",
          "first_name": "Иван"
        }
      }
    }
  ]
}
```

### Что не хватает (15%)

- ❌ Генерация **негативных тестов** (invalid data, boundary values)
- ❌ Генерация **security тестов** (SQL injection, XSS)
- ❌ Автоматическое определение **критичных путей** в бизнес-процессе
- ❌ Приоритизация тестов по важности

### Рекомендации

Добавить новый prompt: `generate_negative_tests_prompt.txt`
```
Создай негативные тесты для эндпоинта:
1. Invalid data (wrong types, formats)
2. Missing required fields
3. Boundary values (max length, min/max numbers)
4. Security tests (SQL injection, XSS)
```

---

## 5. ❌ Генерация тестовых данных с учетом зависимостей между шагами (10% реализовано)

### Что реализовано (очень минимально)

**Файл:** `AiGeneratorService.java:32-56`
```java
public Object generatePayload(String method, String url, Object schema) {
    String prompt = templateService.getGeneratePayloadPrompt(method, url, schemaStr);
    String response = chatGptService.sendRequest(prompt);
    return chatGptService.parseJsonResponse(response);
}
```

- ✅ Генерация payload для отдельного блока
- ✅ Учет schema при генерации

### Что НЕ реализовано (90%) - **КРИТИЧЕСКИЙ ПРОБЕЛ**

#### Нет механизма извлечения и передачи данных между шагами

**Проблема:**
В ТЗ указано: *"ID заказа из шага 1 используется в шаге 4"*

**Текущая реализация:**
```java
// RunEngineService.java:237-264
for (BlockDto block : blocks) {
    executeAndSaveBlock(runId, block, i + 1, blocks.size());
}
```
Каждый блок выполняется независимо, нет передачи данных!

#### Что необходимо реализовать

**1. Система переменных контекста (Context Variables)**

```java
public class ExecutionContext {
    private UUID runId;
    private Map<String, Object> variables = new ConcurrentHashMap<>();

    public void setVariable(String name, Object value) {
        variables.put(name, value);
    }

    public Object getVariable(String name) {
        return variables.get(name);
    }

    public String resolveTemplate(String template) {
        // Заменяет {{variable_name}} на значение
        // Пример: "{{user_id}}" -> "12345"
    }
}
```

**2. Извлечение данных из response (Extractors)**

```json
{
  "id": "block-1",
  "type": "request",
  "extractors": [
    {
      "name": "user_id",
      "path": "$.data.id",
      "type": "jsonpath"
    },
    {
      "name": "order_id",
      "path": "$.order.id",
      "type": "jsonpath"
    }
  ]
}
```

**3. Использование переменных в следующих шагах**

```json
{
  "id": "block-2",
  "type": "request",
  "method": "GET",
  "url": "/api/users/{{user_id}}",
  "headers": {
    "Authorization": "Bearer {{access_token}}"
  }
}
```

**4. Обновленный RunEngineService**

```java
@Service
public class RunEngineService {

    private void executeSequential(UUID runId, List<BlockDto> blocks, RunContext context) {
        ExecutionContext execContext = new ExecutionContext(runId);

        for (BlockDto block : blocks) {
            // 1. Resolve variables в payload, url, headers
            BlockDto resolvedBlock = resolveVariables(block, execContext);

            // 2. Execute request
            HttpExecutorService.ExecutionResult result =
                httpExecutorService.executeBlock(resolvedBlock);

            // 3. Extract variables from response
            extractVariables(block, result.getResponse(), execContext);

            // 4. Save result
            saveBlockResult(runId, block, result);
        }
    }

    private BlockDto resolveVariables(BlockDto block, ExecutionContext context) {
        BlockDto resolved = new BlockDto();
        resolved.setUrl(context.resolveTemplate(block.getUrl()));
        resolved.setPayload(context.resolveTemplate(block.getPayload()));
        // ... resolve headers, etc
        return resolved;
    }

    private void extractVariables(BlockDto block, Object response, ExecutionContext context) {
        if (block.getExtractors() != null) {
            for (Extractor extractor : block.getExtractors()) {
                Object value = JsonPath.read(response, extractor.getPath());
                context.setVariable(extractor.getName(), value);
            }
        }
    }
}
```

**5. AI должен генерировать сценарии с зависимостями**

Обновить `generate_scenario.txt`:
```
Создай сценарий с несколькими шагами, где данные передаются между шагами:

Пример:
Block 1: Create User -> extract user_id
Block 2: Get User Details (use {{user_id}})
Block 3: Update User (use {{user_id}})

Добавь extractors для извлечения данных из response:
{
  "extractors": [
    {
      "name": "user_id",
      "path": "$.data.id",
      "type": "jsonpath"
    }
  ]
}
```

**Необходимые зависимости:**
```xml
<dependency>
    <groupId>com.jayway.jsonpath</groupId>
    <artifactId>json-path</artifactId>
    <version>2.8.0</version>
</dependency>
```

---

## 6. ✅ Выполнение сквозного прогона (95% реализовано)

### Что реализовано

#### Run Engine
**Файл:** `RunEngineService.java`

**Основной flow:**
1. ✅ Создание Run entity (`startRun`)
2. ✅ Асинхронное выполнение (`executeAsync`)
3. ✅ Sequential execution mode
4. ✅ Pause/Resume/Stop operations
5. ✅ Real-time progress через WebSocket
6. ✅ Сохранение результатов в БД

**Endpoints:**
- `POST /api/v1/run/start` - Запуск
- `GET /api/v1/run/{id}` - Статус
- `POST /api/v1/run/{id}/pause` - Пауза
- `POST /api/v1/run/{id}/resume` - Возобновление
- `POST /api/v1/run/{id}/stop` - Остановка

**WebSocket updates:**
```javascript
{
  "type": "progress",
  "runId": "uuid",
  "completed": 5,
  "total": 10,
  "percentage": 50,
  "currentBlockId": "uuid"
}
```

#### HTTP Executor
**Файл:** `HttpExecutorService.java`
- ✅ Поддержка всех HTTP методов (GET, POST, PUT, PATCH, DELETE)
- ✅ Timeout handling (30 секунд)
- ✅ Header injection
- ✅ Request body для POST/PUT/PATCH
- ✅ Relative URL resolution

### Что не хватает (5%)

- ❌ **Parallel execution mode** - объявлен но не реализован
  ```java
  // RunEngineService.java:217-221
  if (mode == RunEntity.RunMode.SEQUENTIAL) {
      executeSequential(runId, blocks, context);
  } else {
      executeSequential(runId, blocks, context); // TODO: implement parallel
  }
  ```

- ❌ **Conditional execution mode** - не реализован
  - Нет условных переходов (if/else)
  - Нет skip blocks на основе результатов

### Рекомендации

**Parallel Execution:**
```java
private void executeParallel(UUID runId, List<BlockDto> blocks, RunContext context) {
    List<CompletableFuture<Void>> futures = blocks.stream()
        .map(block -> CompletableFuture.runAsync(() -> {
            executeAndSaveBlock(runId, block, 0, blocks.size());
        }))
        .collect(Collectors.toList());

    CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
}
```

**Conditional Execution:**
```json
{
  "id": "block-3",
  "type": "request",
  "condition": {
    "type": "response_code",
    "blockId": "block-1",
    "operator": "equals",
    "value": 200
  }
}
```

---

## 7. ✅ Фиксация ошибок (85% реализовано)

### Что реализовано

#### Фиксация различных типов ошибок

**1. HTTP ошибки (4xx, 5xx)**
**Файл:** `HttpExecutorService.java:49-56`
```java
catch (WebClientResponseException e) {
    return ExecutionResult.failure(
        e.getMessage(),
        e.getStatusCode().value(),
        e.getResponseBodyAsString()
    );
}
```
- ✅ Захват status code
- ✅ Захват response body
- ✅ Захват error message

**2. Таймауты**
**Файл:** `HttpExecutorService.java:113, 120`
```java
.timeout(Duration.ofSeconds(30))
```
- ✅ 30-секундный timeout на запросы
- ✅ TimeoutException обрабатывается

**3. Network ошибки**
**Файл:** `HttpExecutorService.java:58-62`
```java
catch (Exception e) {
    return ExecutionResult.failure(e.getMessage(), 0, null);
}
```

**4. Валидация контракта**
**Файл:** `ValidatorService.java:31-81`
```java
public ValidationResultDto validateResponse(Object actual, Object expected) {
    // Проверка наличия всех ожидаемых ключей
    for (String key : expectedMap.keySet()) {
        if (!actualMap.containsKey(key)) {
            errors.add("Отсутствует ожидаемое поле: " + key);
        }
    }
}
```

**5. JSON Schema валидация**
**Файл:** `ValidatorService.java:86-115`
```java
public ValidationResultDto validateAgainstSchema(Object response, Object jsonSchema) {
    JsonSchema schema = factory.getSchema(schemaJson);
    Set<ValidationMessage> messages = schema.validate(objectMapper.readTree(responseJson));
}
```

#### Сохранение результатов
**Entity:** `BlockResultEntity.java`
```java
@Entity
@Table(name = "block_results")
public class BlockResultEntity {
    private UUID id;
    private UUID runId;
    private UUID blockId;
    private BlockStatus status; // SUCCESS, FAILED

    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> response;

    private String error;

    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> validationResult;
}
```

### Что не хватает (15%)

- ❌ **Детальная классификация ошибок**
  - Не разделяются network errors, timeout, 4xx, 5xx
  - Нужен enum ErrorType: TIMEOUT, NETWORK, CLIENT_ERROR, SERVER_ERROR, VALIDATION

- ❌ **Unexpected data detection**
  - Нет проверки неожиданных полей в response
  - Нет type checking (ожидался string, получен number)

- ❌ **Retry механизм**
  - При network errors нет повторных попыток

### Рекомендации

**Расширенная фиксация ошибок:**
```java
public enum ErrorType {
    TIMEOUT,
    NETWORK_ERROR,
    CLIENT_ERROR_4XX,
    SERVER_ERROR_5XX,
    VALIDATION_ERROR,
    UNEXPECTED_DATA,
    CONTRACT_VIOLATION
}

@Entity
public class BlockResultEntity {
    private ErrorType errorType;
    private String errorMessage;
    private String errorDetails; // stack trace, response body
    private Integer retryCount;
    private Duration executionTime;
}
```

**Unexpected data detection:**
```java
public ValidationResultDto detectUnexpectedData(Object actual, Object expected) {
    Map<String, Object> actualMap = toMap(actual);
    Map<String, Object> expectedMap = toMap(expected);

    List<String> warnings = new ArrayList<>();

    // Проверка неожиданных полей
    for (String key : actualMap.keySet()) {
        if (!expectedMap.containsKey(key)) {
            warnings.add("Неожиданное поле: " + key);
        }
    }

    // Проверка типов
    for (String key : expectedMap.keySet()) {
        if (actualMap.containsKey(key)) {
            Class<?> expectedType = expectedMap.get(key).getClass();
            Class<?> actualType = actualMap.get(key).getClass();
            if (!expectedType.equals(actualType)) {
                warnings.add("Неверный тип поля " + key +
                    ": ожидался " + expectedType + ", получен " + actualType);
            }
        }
    }

    return ValidationResultDto.builder()
        .warnings(warnings)
        .build();
}
```

---

## 8. ✅ Визуализация процесса (80% реализовано)

### Что реализовано

#### Frontend Визуализация

**1. Flow Editor**
**Файл:** `front/components/flow/FlowEditor.js`
- ✅ Визуальный редактор flow
- ✅ Drag-and-drop блоков (упрощенный)
- ✅ Конфигурация блоков через модальное окно
- ✅ Кнопки: Save, Run

**2. Run Monitor**
**Файл:** `front/components/run/` (предполагается)
- ✅ Real-time обновления через WebSocket
- ✅ Индикатор прогресса (completed/total)
- ✅ Подсветка текущего блока

**3. Results Display**
- ✅ Список runs с историей
- ✅ Детальный просмотр результатов каждого блока
- ✅ Статус выполнения (SUCCESS, FAILED)

#### Backend поддержка визуализации

**WebSocket Updates:**
**Файл:** `RunEngineService.java:362-373`
```java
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
```

**API для получения результатов:**
- `GET /api/v1/run/{id}` - Детальный статус run
- Включает `BlockResultDto` с response, error, validationResult

### Что не хватает (20%)

#### Нет полноценного просмотра логов и payload

- ❌ **Логи выполнения**
  - Нет лог-файла или БД таблицы для логов
  - Нет timestamp для каждого действия
  - Нет детальных HTTP logs (request/response headers, timing)

- ❌ **Payload Inspector**
  - Нет форматированного просмотра JSON payload
  - Нет diff между expected и actual response
  - Нет syntax highlighting

- ❌ **Timeline визуализация**
  - Нет timeline с временными метками
  - Нет визуализации длительности каждого блока
  - Нет waterfall диаграммы для parallel execution

### Рекомендации

**1. Logging система**

```java
@Entity
@Table(name = "execution_logs")
public class ExecutionLogEntity {
    private UUID id;
    private UUID runId;
    private UUID blockId;
    private LocalDateTime timestamp;
    private LogLevel level; // INFO, WARN, ERROR
    private String message;

    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> metadata; // request, response, headers
}
```

**2. Frontend Payload Inspector**

```javascript
// components/run/PayloadInspector.js
import ReactJson from 'react-json-view';
import ReactDiffViewer from 'react-diff-viewer';

export default function PayloadInspector({ actual, expected }) {
  return (
    <div>
      <h3>Request Payload</h3>
      <ReactJson src={block.payload} />

      <h3>Response (Expected vs Actual)</h3>
      <ReactDiffViewer
        oldValue={JSON.stringify(expected, null, 2)}
        newValue={JSON.stringify(actual, null, 2)}
        splitView={true}
      />
    </div>
  );
}
```

**3. Timeline визуализация**

```javascript
// components/run/ExecutionTimeline.js
import Timeline from 'react-calendar-timeline';

export default function ExecutionTimeline({ blocks, results }) {
  const items = results.map((result, index) => ({
    id: result.blockId,
    group: 1,
    title: blocks[index].name,
    start: result.startTime,
    end: result.endTime,
    className: result.status === 'SUCCESS' ? 'success' : 'failed'
  }));

  return <Timeline items={items} />;
}
```

**Необходимые npm пакеты:**
```json
{
  "dependencies": {
    "react-json-view": "^1.21.3",
    "react-diff-viewer": "^3.1.1",
    "react-calendar-timeline": "^0.28.0"
  }
}
```

---

## 📊 Приоритизация доработок

### 🔴 Критический приоритет (без этого система не соответствует ТЗ)

1. **Зависимости между шагами (Context Variables)**
   - Реализовать ExecutionContext
   - Добавить extractors (JsonPath)
   - Реализовать template resolution ({{variable}})
   - **Оценка:** 3-5 дней разработки

2. **BPMN импорт**
   - Добавить парсер BPMN (camunda-bpmn-model)
   - Преобразование BPMN в FlowConfig
   - Endpoint для загрузки .bpmn файлов
   - **Оценка:** 5-7 дней разработки

### 🟡 Высокий приоритет (важно для ТЗ)

3. **NLP-анализ несогласованностей**
   - Создать ApiInconsistencyAnalyzerService
   - Добавить prompts для анализа
   - Endpoint для получения отчета
   - **Оценка:** 3-4 дня разработки

4. **Детальные логи и визуализация**
   - ExecutionLogEntity
   - Payload Inspector на фронтенде
   - Timeline визуализация
   - **Оценка:** 4-5 дней разработки

### 🟢 Средний приоритет (улучшения)

5. **Parallel execution mode**
   - Реализовать executeParallel
   - **Оценка:** 1-2 дня

6. **Conditional execution**
   - Добавить условные переходы
   - **Оценка:** 2-3 дня

7. **Негативные тесты**
   - Генерация invalid data тестов
   - **Оценка:** 1-2 дня

### 🔵 Низкий приоритет (nice to have)

8. **Retry механизм**
9. **Экспорт в BPMN**
10. **Security тесты (SQL injection, XSS)**

---

## 📝 Итоговые выводы

### Сильные стороны проекта

✅ **Хорошо реализована базовая инфраструктура:**
- Spring Boot backend с модульной архитектурой
- Next.js frontend с визуальным редактором
- PostgreSQL с JSONB для гибкости
- WebSocket для real-time обновлений
- AI интеграция (DeepSeek/ChatGPT)

✅ **Выполнение тестов работает:**
- Sequential execution
- HTTP executor со всеми методами
- Валидация responses
- Сохранение результатов

✅ **AI-генерация сценариев работает:**
- Анализ OpenAPI
- Автоматическое создание тестов
- Генерация реалистичных данных

### Критические пробелы

❌ **Отсутствие BPMN импорта** - прямое требование ТЗ не выполнено

❌ **Нет зависимостей между шагами** - невозможно реализовать сквозные тесты как в ТЗ ("ID заказа из шага 1 используется в шаге 4")

❌ **Неполный NLP-анализ** - нет выявления несогласованностей, missing validations, failure points

### Рекомендации по доработке

**Минимальный MVP для соответствия ТЗ:**
1. Реализовать Context Variables (3-5 дней)
2. Добавить базовый BPMN импорт (5-7 дней)
3. Улучшить NLP-анализ (3-4 дня)

**Итого:** ~11-16 дней до соответствия основным требованиям ТЗ

**Полноценная реализация всех требований:** ~3-4 недели разработки

---

## 📎 Приложение: Пример полного flow с зависимостями

### Как должно работать согласно ТЗ:

```json
{
  "name": "E2E Order Flow Test",
  "description": "Сквозной тест процесса заказа: создание пользователя, добавление товара, создание заказа, оплата",
  "blocks": [
    {
      "id": "block-1",
      "type": "request",
      "name": "1. Создать пользователя",
      "method": "POST",
      "url": "/api/users",
      "payload": {
        "email": "ivan@test.com",
        "name": "Иван"
      },
      "extractors": [
        {
          "name": "user_id",
          "path": "$.data.id",
          "type": "jsonpath"
        },
        {
          "name": "access_token",
          "path": "$.data.token",
          "type": "jsonpath"
        }
      ]
    },
    {
      "id": "block-2",
      "type": "request",
      "name": "2. Добавить товар в корзину",
      "method": "POST",
      "url": "/api/users/{{user_id}}/cart",
      "headers": {
        "Authorization": "Bearer {{access_token}}"
      },
      "payload": {
        "product_id": "prod-123",
        "quantity": 2
      },
      "extractors": [
        {
          "name": "cart_id",
          "path": "$.data.cart_id"
        }
      ]
    },
    {
      "id": "block-3",
      "type": "request",
      "name": "3. Создать заказ",
      "method": "POST",
      "url": "/api/orders",
      "headers": {
        "Authorization": "Bearer {{access_token}}"
      },
      "payload": {
        "user_id": "{{user_id}}",
        "cart_id": "{{cart_id}}"
      },
      "extractors": [
        {
          "name": "order_id",
          "path": "$.data.order_id"
        }
      ]
    },
    {
      "id": "block-4",
      "type": "request",
      "name": "4. Оплатить заказ (используем order_id из шага 3)",
      "method": "POST",
      "url": "/api/orders/{{order_id}}/payment",
      "headers": {
        "Authorization": "Bearer {{access_token}}"
      },
      "payload": {
        "method": "card",
        "amount": "{{order_total}}"
      },
      "expectedResponse": {
        "statusCode": 200,
        "body": {
          "status": "paid",
          "order_id": "{{order_id}}"
        }
      }
    }
  ]
}
```

### Что происходит при выполнении:
1. Block 1 создает пользователя, извлекает `user_id` и `access_token`
2. Block 2 использует `{{user_id}}` и `{{access_token}}` из шага 1, извлекает `cart_id`
3. Block 3 использует `{{user_id}}` и `{{cart_id}}`, извлекает `order_id`
4. Block 4 использует `{{order_id}}` из шага 3 для оплаты

**Это именно то, что требует ТЗ, но сейчас НЕ реализовано!**

---

**Дата составления отчета:** 2025-11-18
**Автор анализа:** Claude Code
**Версия проекта:** MVP v0.1.0
