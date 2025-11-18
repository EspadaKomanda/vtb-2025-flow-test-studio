# Новая функция: Блоки валидации

## ✅ Реализовано!

**Было:** AI генерировала только request блоки с встроенной валидацией через `expectedResponse`.

**Стало:** AI генерирует отдельные validator блоки для явной проверки критичных условий.

## Что добавлено

### 1. Поддержка блоков типа "validator" в RunEngineService

**Файл:** `/vtb-api-backend/src/main/java/ru/vtb/apitest/run/service/RunEngineService.java`

#### Изменения в методе `executeSequential()` (строка 237):

**Было:**
```java
for (int i = 0; i < blocks.size(); i++) {
    BlockDto block = blocks.get(i);

    // Выполняем блок только если это request
    if ("request".equalsIgnoreCase(block.getType())) {
        executeAndSaveBlock(runId, block, i + 1, blocks.size());
    }
    // ❌ Валидаторы игнорировались
}
```

**Стало:**
```java
// Хранилище последнего ответа для валидаторов
Object lastResponse = null;
Integer lastStatusCode = null;

for (int i = 0; i < blocks.size(); i++) {
    BlockDto block = blocks.get(i);

    // Выполняем блок в зависимости от типа
    if ("request".equalsIgnoreCase(block.getType())) {
        HttpExecutorService.ExecutionResult result = executeAndSaveBlock(runId, block, i + 1, blocks.size());
        // ✅ Сохраняем последний ответ для валидаторов
        lastResponse = result.getResponse();
        lastStatusCode = result.getStatusCode();
    } else if ("validator".equalsIgnoreCase(block.getType())) {
        // ✅ Выполняем валидацию
        executeValidatorBlock(runId, block, lastResponse, lastStatusCode);
    }
}
```

#### Новый метод `executeValidatorBlock()` (строка 339):

```java
/**
 * Выполнить блок валидации
 */
private void executeValidatorBlock(UUID runId, BlockDto block, Object lastResponse, Integer lastStatusCode) {
    log.info("Executing validator block: {}", block.getId());

    if (lastResponse == null) {
        log.warn("No previous response to validate for block: {}", block.getId());
        // Сохраняем результат с ошибкой
        BlockResultEntity blockResult = BlockResultEntity.builder()
                .runId(runId)
                .blockId(block.getId())
                .status(BlockResultEntity.BlockStatus.FAILED)
                .error("Нет предыдущего ответа для валидации")
                .build();
        blockResultRepository.save(blockResult);
        return;
    }

    // Выполняем валидацию по правилам
    BlockResultDto.ValidationResultDto validationResult = null;
    if (block.getRules() != null && !block.getRules().isEmpty()) {
        validationResult = validatorService.validateByRules(
                lastResponse,
                block.getRules(),
                lastStatusCode
        );
    }

    // Конвертируем ValidationResultDto в Map для Hibernate
    Map validationResultForDb = null;
    if (validationResult != null) {
        validationResultForDb = objectMapper.convertValue(validationResult, Map.class);
    }

    // Сохраняем результат валидации
    BlockResultEntity blockResult = BlockResultEntity.builder()
            .runId(runId)
            .blockId(block.getId())
            .status(validationResult != null && validationResult.isValid() ?
                    BlockResultEntity.BlockStatus.SUCCESS :
                    BlockResultEntity.BlockStatus.FAILED)
            .validationResult(validationResultForDb)
            .error(validationResult != null && !validationResult.isValid() ?
                    "Validation failed" : null)
            .build();

    blockResultRepository.save(blockResult);

    log.info("Validator block {} completed with status: {}", block.getId(), blockResult.getStatus());
}
```

### 2. Обновлён AI промпт

**Файл:** `/vtb-api-backend/src/main/resources/templates/generate_scenario.txt`

#### Добавлен пример validator блока (строки 72-81):

```json
{
  "id": "block-2",
  "type": "validator",
  "name": "Проверить что код ответа 201",
  "rules": [
    "status_code:201",
    "contains:id",
    "contains:email"
  ]
}
```

#### Добавлены подробные инструкции (строки 92-120):

```
**Типы блоков:**
1. **type="request"** - HTTP запрос (обязательные поля: method, url, headers)
2. **type="validator"** - валидация предыдущего ответа (обязательное поле: rules)

**Когда использовать validator блоки:**
- Добавляй validator блок ПОСЛЕ request блока для проверки критичных условий
- Используй для проверки: кодов ответа, наличия обязательных полей, валидации данных
- Валидатор проверяет ответ от ПРЕДЫДУЩЕГО request блока

**Правила валидации (rules):**
- "status_code:XXX" - проверить код ответа (например: "status_code:200", "status_code:201", "status_code:404")
- "schema_valid" - проверить что ответ является валидным JSON
- "contains:field_name" - проверить что ответ содержит указанное поле (например: "contains:id", "contains:email")

**Примеры использования validator блоков:**
- После создания ресурса (POST) → validator с "status_code:201" и "contains:id"
- После получения данных (GET) → validator с "status_code:200" и "schema_valid"
- После удаления (DELETE) → validator с "status_code:204"
- После ошибки валидации → validator с "status_code:400"
```

## Как это работает

### Пример сценария с validator блоком:

```json
{
  "name": "Создание и проверка пользователя",
  "description": "Создаём пользователя и проверяем что он создан корректно",
  "blocks": [
    {
      "id": "block-1",
      "type": "request",
      "name": "Создать пользователя",
      "method": "POST",
      "url": "/api/v1/mock/users",
      "headers": {
        "Content-Type": "application/json"
      },
      "payload": {
        "first_name": "Иван",
        "last_name": "Петров",
        "email": "ivan.petrov@example.com"
      }
    },
    {
      "id": "block-2",
      "type": "validator",
      "name": "Проверить успешное создание",
      "rules": [
        "status_code:201",
        "contains:id",
        "contains:email",
        "contains:first_name"
      ]
    }
  ]
}
```

### Последовательность выполнения:

```
1. Выполняется block-1 (request):
   POST /api/v1/mock/users
   ↓
   Ответ: {"success": true, "data": {"id": "abc-123", "email": "ivan.petrov@example.com", ...}}
   ↓
   Сохраняется: lastResponse, lastStatusCode (201)

2. Выполняется block-2 (validator):
   Проверяет lastResponse по правилам:
   ✅ status_code:201 → statusCode == 201? → ДА
   ✅ contains:id → ответ содержит "id"? → ДА
   ✅ contains:email → ответ содержит "email"? → ДА
   ✅ contains:first_name → ответ содержит "first_name"? → ДА
   ↓
   Результат: SUCCESS ✅
```

### Результаты на frontend:

```
┌────────────────────────────────────────┐
│ Block #1  block-1                      │
│ Создать пользователя                   │
│                                        │
│ ✅ Success                   120ms     │
│                                        │
│ Response:                              │
│ {                                      │
│   "success": true,                     │
│   "data": {                            │
│     "id": "abc-123",                   │
│     "email": "ivan.petrov@example.com" │
│   }                                    │
│ }                                      │
└────────────────────────────────────────┘

┌────────────────────────────────────────┐
│ Block #2  block-2                      │
│ Проверить успешное создание            │
│                                        │
│ ✅ Success                    5ms      │
│                                        │
│ Validation: ✅                        │
│ ┌────────────────────────────────────┐ │
│ │ ✅ Valid                           │ │
│ │ All checks passed:                 │ │
│ │ • status_code:201 ✅               │ │
│ │ • contains:id ✅                   │ │
│ │ • contains:email ✅                │ │
│ │ • contains:first_name ✅           │ │
│ └────────────────────────────────────┘ │
└────────────────────────────────────────┘
```

## Преимущества validator блоков

### 1. Явная валидация
**Было:**
```json
{
  "type": "request",
  "expectedResponse": {
    "success": true,
    "data": { ... }
  }
}
```
→ Неявная валидация, непонятно что именно проверяется

**Стало:**
```json
{
  "type": "request",
  ...
},
{
  "type": "validator",
  "rules": [
    "status_code:201",
    "contains:id"
  ]
}
```
→ Явно видно что проверяем код 201 и наличие id

### 2. Переиспользование
Один request блок → несколько validator блоков с разными проверками:
```json
[
  {"type": "request", "method": "POST", ...},
  {"type": "validator", "rules": ["status_code:201"]},
  {"type": "validator", "rules": ["contains:id", "contains:email"]},
  {"type": "validator", "rules": ["schema_valid"]}
]
```

### 3. Проверка негативных сценариев
```json
[
  {
    "type": "request",
    "method": "POST",
    "payload": {"email": "invalid-email"}
  },
  {
    "type": "validator",
    "name": "Проверить что вернулась ошибка валидации",
    "rules": ["status_code:400"]
  }
]
```

### 4. Чёткая структура в логах
```
2025-11-18 15:30:00 - Executing block 1/3: block-1 (request)
2025-11-18 15:30:01 - Block block-1 completed with status: SUCCESS
2025-11-18 15:30:01 - Executing validator block: block-2
2025-11-18 15:30:01 - Validator block block-2 completed with status: SUCCESS
```

## Поддерживаемые правила валидации

### 1. `status_code:XXX`
Проверяет код HTTP ответа:
```json
"rules": ["status_code:200"]  // OK
"rules": ["status_code:201"]  // Created
"rules": ["status_code:204"]  // No Content
"rules": ["status_code:400"]  // Bad Request
"rules": ["status_code:404"]  // Not Found
"rules": ["status_code:500"]  // Internal Server Error
```

### 2. `schema_valid`
Проверяет что ответ является валидным JSON:
```json
"rules": ["schema_valid"]
```

### 3. `contains:field_name`
Проверяет что ответ содержит указанное поле:
```json
"rules": [
  "contains:id",
  "contains:email",
  "contains:first_name",
  "contains:created_at"
]
```

## Примеры использования

### Пример 1: CRUD операции с валидацией

```json
{
  "name": "Полный CRUD цикл с валидацией",
  "blocks": [
    {
      "id": "create-user",
      "type": "request",
      "method": "POST",
      "url": "/api/users",
      "payload": {"name": "Иван"}
    },
    {
      "id": "validate-created",
      "type": "validator",
      "rules": ["status_code:201", "contains:id"]
    },
    {
      "id": "get-user",
      "type": "request",
      "method": "GET",
      "url": "/api/users/{{id}}"
    },
    {
      "id": "validate-retrieved",
      "type": "validator",
      "rules": ["status_code:200", "contains:name", "schema_valid"]
    },
    {
      "id": "delete-user",
      "type": "request",
      "method": "DELETE",
      "url": "/api/users/{{id}}"
    },
    {
      "id": "validate-deleted",
      "type": "validator",
      "rules": ["status_code:204"]
    }
  ]
}
```

### Пример 2: Негативный сценарий

```json
{
  "name": "Проверка валидации email",
  "blocks": [
    {
      "id": "invalid-email",
      "type": "request",
      "method": "POST",
      "url": "/api/users",
      "payload": {"email": "not-an-email"}
    },
    {
      "id": "expect-error",
      "type": "validator",
      "rules": ["status_code:400"]
    }
  ]
}
```

### Пример 3: Проверка списка

```json
{
  "name": "Получение списка с проверкой структуры",
  "blocks": [
    {
      "id": "get-list",
      "type": "request",
      "method": "GET",
      "url": "/api/users"
    },
    {
      "id": "validate-list",
      "type": "validator",
      "rules": [
        "status_code:200",
        "contains:data",
        "contains:total",
        "schema_valid"
      ]
    }
  ]
}
```

## Тестирование

1. Перезапустите backend:
   ```bash
   cd vtb-api-backend
   mvn spring-boot:run
   ```

2. Запустите frontend:
   ```bash
   cd front
   npm run dev
   ```

3. Сгенерируйте новый проект через AI

4. Проверьте что:
   - ✅ AI генерирует validator блоки после request блоков
   - ✅ Validator блоки выполняются и сохраняют результаты
   - ✅ Результаты отображаются на frontend
   - ✅ Видны правила валидации и их статус

## Итоги

✅ Добавлена поддержка блоков типа "validator" в движке выполнения
✅ AI генерирует validator блоки для критичных проверок
✅ Поддерживаются правила: status_code, schema_valid, contains
✅ Результаты валидации сохраняются в БД и отображаются на frontend
✅ Явная и понятная структура тестовых сценариев
✅ Возможность проверки негативных сценариев

Попробуйте сгенерировать новый проект! 🚀
