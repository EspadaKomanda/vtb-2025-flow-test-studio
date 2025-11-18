# Изменение: Validator-Driven Execution (Выполнение управляемое валидаторами)

## Концепция

**Новая модель выполнения:** Request блоки всегда выполняются независимо от HTTP статуса, а валидацию выполняют специальные validator блоки.

## Проблема (старая модель)

**Было:**
- Request блоки проверялись автоматически на успешность (HTTP 2xx)
- HTTP 4xx/5xx приводили к провалу блока и прерыванию выполнения
- Невозможно было тестировать негативные сценарии (ожидаемые ошибки)

**Пример проблемы:**
```
Сценарий: Проверить что API возвращает 400 для невалидного email

1. POST /api/users {email: "invalid"}
   → HTTP 400 Bad Request
   → result.isSuccess() = false ❌
   → Выполнение прерывается
   → Невозможно проверить что ошибка правильная!
```

## Решение (новая модель)

**Стало:**
- Request блоки ВСЕГДА выполняются (HTTP 200, 400, 500 - всё равно)
- Request блоки НЕ прерывают выполнение
- Validator блоки проверяют код ответа и данные
- Только validator блоки могут прервать выполнение

**Пример решения:**
```
Сценарий: Проверить что API возвращает 400 для невалидного email

1. POST /api/users {email: "invalid"}
   → HTTP 400 Bad Request
   → Блок выполнился ✅

2. Validator: ["status_code:400"]
   → Проверяет: statusCode == 400
   → Результат: SUCCESS ✅
   → Сценарий прошёл!
```

## Изменения в backend

### 1. RunEngineService.java (строки 260-279)

**Было:**
```java
if ("request".equalsIgnoreCase(block.getType())) {
    HttpExecutorService.ExecutionResult result = executeAndSaveBlock(...);
    blockSuccess = result.isSuccess();

    if (!blockSuccess) {
        throw new RunEngineException("Блок провалился");  // ❌ Прерывали выполнение
    }
}
```

**Стало:**
```java
if ("request".equalsIgnoreCase(block.getType())) {
    HttpExecutorService.ExecutionResult result = executeAndSaveBlock(...);
    lastResponse = result.getResponse();
    lastStatusCode = result.getStatusCode();
    // Request блоки больше не прерывают выполнение ✅

} else if ("validator".equalsIgnoreCase(block.getType())) {
    boolean validatorSuccess = executeValidatorBlock(...);

    if (!validatorSuccess) {
        throw new RunEngineException("Валидация провалилась");  // ✅ Только validator прерывает
    }
}
```

### 2. BlockResultEntity.java (строка 41-42)

Добавлено поле `statusCode`:
```java
@Column(name = "status_code")
private Integer statusCode;
```

### 3. BlockResultDto.java (строка 18)

Добавлено поле `statusCode`:
```java
private Integer statusCode;
```

### 4. SQL миграция

```sql
ALTER TABLE block_results ADD COLUMN IF NOT EXISTS status_code INTEGER;
```

## Изменения в промпте

### generate_scenario.txt

**Добавлены критические инструкции (строки 130-149):**

```
⚠️ КРИТИЧЕСКИ ВАЖНО:
- HTTP запросы НЕ валидируются автоматически
- Request блоки ВСЕГДА выполняются даже если вернулся HTTP 4xx или 5xx
- Для проверки кода ответа ОБЯЗАТЕЛЬНО используй validator блок

🔴 ОБЯЗАТЕЛЬНОЕ ПРАВИЛО - VALIDATOR ПОСЛЕ КАЖДОГО REQUEST:
- ПОСЛЕ КАЖДОГО request блока ДОЛЖЕН идти validator блок
- Validator проверяет код HTTP ответа и структуру данных
- Без validator блока невозможно определить успешность request блока
- Минимум validator должен проверять status_code
```

**Обновлены примеры (строки 158-171):**

```
✅ ПРАВИЛЬНАЯ СТРУКТУРА БЛОКОВ:
request (POST) → validator ["status_code:201", "contains:id"]
request (GET)  → validator ["status_code:200", "schema_valid"]
request (DELETE) → validator ["status_code:204"]
request (POST с невалидными данными) → validator ["status_code:400"]

❌ НЕПРАВИЛЬНО (отсутствуют validator блоки):
request (POST)
request (GET)   ← НЕТ validator после POST
request (DELETE) ← НЕТ validator после GET
```

## Изменения в frontend

### RunResults.js

**Добавлено отображение HTTP статуса для request блоков:**

```javascript
// Для request блоков определяем успешность по HTTP статусу
const isRequestBlock = !isValidatorBlock;
const isHttpSuccess = statusCode >= 200 && statusCode < 300;

// Для request блоков показываем HTTP статус
{isRequestBlock && statusCode && (
  <span className={clsx(
    'px-2 py-1 text-xs font-medium rounded',
    isHttpSuccess
      ? 'bg-green-100 text-green-800'      // 2xx - зелёный
      : statusCode >= 400 && statusCode < 500
        ? 'bg-yellow-100 text-yellow-800'  // 4xx - жёлтый
        : 'bg-red-100 text-red-800'        // 5xx - красный
  )}>
    HTTP {statusCode}
  </span>
)}
```

**Отображение:**
- **Request блоки:** показывают HTTP статус (HTTP 200, HTTP 404, и т.д.) с цветовой кодировкой
- **Validator блоки:** показывают SUCCESS/FAILED как раньше

## Примеры использования

### Пример 1: Позитивный сценарий

```json
{
  "blocks": [
    {
      "id": "block-1",
      "type": "request",
      "method": "POST",
      "url": "/api/users",
      "payload": {"name": "Иван", "email": "ivan@example.com"}
    },
    {
      "id": "block-2",
      "type": "validator",
      "rules": ["status_code:201", "contains:id", "contains:email"]
    }
  ]
}
```

**Результат:**
- Block 1: HTTP 201 (зелёный бейдж)
- Block 2: SUCCESS ✅
- Run: COMPLETED

### Пример 2: Негативный сценарий (ожидаемая ошибка)

```json
{
  "blocks": [
    {
      "id": "block-1",
      "type": "request",
      "method": "POST",
      "url": "/api/users",
      "payload": {"email": "invalid-email"}
    },
    {
      "id": "block-2",
      "type": "validator",
      "rules": ["status_code:400"]
    }
  ]
}
```

**Результат:**
- Block 1: HTTP 400 (жёлтый бейдж) - блок выполнился!
- Block 2: SUCCESS ✅ - валидация прошла, мы ожидали 400!
- Run: COMPLETED

**Раньше это было невозможно:** Block 1 бы провалился и прервал выполнение.

### Пример 3: Неправильная валидация (провал)

```json
{
  "blocks": [
    {
      "id": "block-1",
      "type": "request",
      "method": "GET",
      "url": "/api/users"
    },
    {
      "id": "block-2",
      "type": "validator",
      "rules": ["status_code:404"]  // ❌ Ожидаем 404, но придёт 200
    }
  ]
}
```

**Результат:**
- Block 1: HTTP 200 (зелёный бейдж)
- Block 2: FAILED ❌ - ожидали 404, получили 200
- Run: FAILED

### Пример 4: Цепочка запросов

```json
{
  "blocks": [
    {
      "id": "block-1",
      "type": "request",
      "method": "POST",
      "url": "/api/users",
      "payload": {"name": "Иван"}
    },
    {
      "id": "block-2",
      "type": "validator",
      "rules": ["status_code:201", "contains:id"]
    },
    {
      "id": "block-3",
      "type": "request",
      "method": "GET",
      "url": "/api/users"
    },
    {
      "id": "block-4",
      "type": "validator",
      "rules": ["status_code:200", "contains:data"]
    }
  ]
}
```

**Результат:**
- Block 1: HTTP 201 ✅
- Block 2: SUCCESS ✅
- Block 3: HTTP 200 ✅
- Block 4: SUCCESS ✅
- Run: COMPLETED

## Преимущества новой модели

✅ **Тестирование негативных сценариев:** Можно проверять что API правильно возвращает ошибки
✅ **Гибкость:** Любой HTTP статус можно проверить validator блоком
✅ **Явность:** Чётко видно какие проверки выполняются
✅ **Независимость:** Request блоки выполняются независимо от результата
✅ **Управляемость:** Только validator блоки управляют flow выполнения

## Цветовая кодировка HTTP статусов на frontend

| HTTP код | Цвет | Значение |
|----------|------|----------|
| 200-299 | Зелёный | Успешный запрос |
| 400-499 | Жёлтый | Клиентская ошибка |
| 500-599 | Красный | Серверная ошибка |

## Для применения изменений

### 1. Применить SQL миграцию:

```bash
psql -U your_user -d your_database -f ADD_STATUS_CODE_COLUMN.sql
```

### 2. Перезапустить backend:

```bash
cd /Users/doroshkom/my/vtb_api/vtb-api-backend
mvn clean install  # Важно: clean чтобы Lombok обновил Builders
mvn spring-boot:run
```

### 3. Перезапустить frontend:

```bash
cd /Users/doroshkom/my/vtb_api/front
npm run dev
```

## Проверка

1. **Создайте сценарий с негативным тестом:**
   ```json
   {
     "blocks": [
       {"type": "request", "method": "POST", "url": "/api/users", "payload": {"email": "invalid"}},
       {"type": "validator", "rules": ["status_code:400"]}
     ]
   }
   ```

2. **Запустите сценарий**

3. **Проверьте результаты:**
   - Request блок должен показать "HTTP 400" (жёлтый бейдж)
   - Validator блок должен показать "SUCCESS"
   - Run должен быть COMPLETED

4. **Создайте новый проект через AI генерацию**

5. **Проверьте что:**
   - После каждого request блока идёт validator блок
   - У каждого validator блока есть rules
   - Минимум проверяется status_code

## Итоги

✅ Request блоки больше не прерывают выполнение
✅ Validator блоки управляют flow
✅ Возможно тестирование негативных сценариев
✅ HTTP статусы отображаются с цветовой кодировкой
✅ AI генерирует validator блоки после каждого request
✅ Промпт обновлён с явными инструкциями
✅ Frontend обновлён для отображения HTTP статусов
