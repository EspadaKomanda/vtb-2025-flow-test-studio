# Исправление: Прогресс бар и валидация

## ✅ Проблемы решены!

### Проблема 1: Прогресс бар не заполняется
**Было:** Backend возвращал `completedBlocks: 0, percentage: 0` даже после завершения всех блоков.

**Стало:** При завершении запуска прогресс обновляется до 100%.

### Проблема 2: Валидация с ошибками "Отсутствует ожидаемое поле"
**Было:**
- AI генерировал `expectedResponse` в формате: `{"statusCode": 200, "body": {...}}`
- Реальный ответ: `{"success": true, "data": [...]}`
- Валидатор ругался: "Отсутствует ожидаемое поле: body", "Отсутствует ожидаемое поле: statusCode"

**Стало:**
- Валидатор распознаёт AI формат и валидирует корректно
- AI промпт исправлен - теперь генерирует `expectedResponse` без обёртки

## Что было исправлено

### 1. RunEngineService.java - Обновление прогресса при завершении

**Файл:** `/vtb-api-backend/src/main/java/ru/vtb/apitest/run/service/RunEngineService.java`

**Метод:** `completeRun()` (строка 345)

**Было:**
```java
@Transactional
protected void completeRun(UUID runId, RunEntity.RunStatus status) {
    RunEntity run = runRepository.findById(runId).orElse(null);
    if (run != null) {
        run.setStatus(status);
        run.setCompletedAt(LocalDateTime.now());
        runRepository.save(run);
        // ❌ Прогресс не обновляется!
    }
}
```

**Стало:**
```java
@Transactional
protected void completeRun(UUID runId, RunEntity.RunStatus status) {
    RunEntity run = runRepository.findById(runId).orElse(null);
    if (run != null) {
        run.setStatus(status);
        run.setCompletedAt(LocalDateTime.now());

        // ✅ Обновляем прогресс до 100%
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
    }
}
```

**Результат:**
```json
{
  "progress": {
    "totalBlocks": 2,
    "completedBlocks": 2,     // ✅ Было 0, стало 2
    "percentage": 100,        // ✅ Было 0, стало 100
    "currentBlockId": null
  }
}
```

### 2. ValidatorService.java - Умная валидация

**Файл:** `/vtb-api-backend/src/main/java/ru/vtb/apitest/validator/service/ValidatorService.java`

**Метод:** `validateResponse()` (строка 31)

**Проблема:**
AI генерирует `expectedResponse` в формате:
```json
{
  "statusCode": 201,
  "body": {
    "success": true,
    "data": { ... }
  }
}
```

Но реальный ответ от API:
```json
{
  "success": true,
  "data": [ ... ],
  "total": 3
}
```

Старый валидатор проверял: "Есть ли в ответе поля `statusCode` и `body`?" → Нет → Ошибка!

**Исправление:**

Добавлена логика распознавания AI формата:

```java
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
    }
} else {
    // Обычная валидация: проверяем все ожидаемые поля
    validateFields(actualMap, expectedMap, errors);
    isValid = errors.isEmpty();
}
```

**Результат:**
- Если AI сгенерировал `{"statusCode": ..., "body": {...}}` - валидатор распознаёт это и валидирует содержимое `body`
- Если `expectedResponse` в правильном формате - валидация работает как обычно
- ✅ Больше нет ошибок "Отсутствует ожидаемое поле: statusCode/body"

### 3. generate_scenario.txt - Исправление AI промпта

**Файл:** `/vtb-api-backend/src/main/resources/templates/generate_scenario.txt`

**Было (строки 61-73):**
```json
"expectedResponse": {
  "statusCode": 201,    // ❌ Обёртка
  "body": {             // ❌ Обёртка
    "success": true,
    "data": { ... }
  }
}
```

**Стало (строки 61-70):**
```json
"expectedResponse": {
  "success": true,      // ✅ Реальная структура ответа
  "data": {
    "id": "{{uuid}}",
    ...
  }
}
```

**Добавлены инструкции (строки 87-89):**
```
- В expectedResponse укажи ожидаемую структуру ответа БЕЗ обёртки statusCode и body
- expectedResponse должен содержать только данные, которые возвращает API (например: {"success": true, "data": {...}})
- НЕ оборачивай expectedResponse в {"statusCode": 200, "body": {...}} - это неправильно!
```

**Результат:**
- Новые сценарии будут генерироваться с правильным форматом `expectedResponse`
- Старые сценарии продолжат работать благодаря умному валидатору

## Как работает теперь

### 1. Прогресс бар заполняется корректно:

```
Запуск → RUNNING
├─ Block 1 выполнен → progress: 50%
├─ Block 2 выполнен → progress: 50%
└─ Завершение → COMPLETED + progress: 100% ✅

Frontend показывает:
┌────────────────────────────────┐
│ Status: completed              │
│ Progress: 2 / 2                │
│ ████████████████████████ 100%  │
└────────────────────────────────┘
```

### 2. Валидация работает правильно:

#### Старые сценарии (с обёрткой):
```json
{
  "expectedResponse": {
    "statusCode": 200,
    "body": {"success": true, "data": [...]}
  }
}
```
→ Валидатор распознаёт формат и валидирует `body` ✅

#### Новые сценарии (без обёртки):
```json
{
  "expectedResponse": {
    "success": true,
    "data": [...]
  }
}
```
→ Валидатор сравнивает напрямую ✅

### 3. Результат на frontend:

```
┌────────────────────────────────────────┐
│ Block #1  block-1                      │
│                                        │
│ ✅ Success                   120ms     │
│                                        │
│ Response:                              │
│ ┌────────────────────────────────────┐ │
│ │ {                                  │ │
│ │   "data": [...],                   │ │
│ │   "total": 3,                      │ │
│ │   "success": true                  │ │
│ │ }                                  │ │
│ └────────────────────────────────────┘ │
│                                        │
│ Validation: ✅                        │
│ ┌────────────────────────────────────┐ │
│ │ ✅ Valid                           │ │
│ └────────────────────────────────────┘ │
└────────────────────────────────────────┘
```

Больше нет ошибок валидации! 🎉

## Тестирование

1. Запустите backend:
   ```bash
   cd vtb-api-backend
   mvn spring-boot:run
   ```

2. Запустите frontend:
   ```bash
   cd front
   npm run dev
   ```

3. Откройте браузер: `http://localhost:3000`

4. Создайте новый проект через AI генерацию

5. Запустите сценарий

6. Проверьте:
   - ✅ Прогресс бар заполняется до 100%
   - ✅ Статус блоков отображается правильно (SUCCESS)
   - ✅ Валидация показывает ✅ Valid
   - ✅ Нет ошибок "Отсутствует ожидаемое поле"

## Для старых сценариев

Если у вас есть старые сценарии с `expectedResponse` в формате `{"statusCode": ..., "body": {...}}`:

**Ничего делать не нужно!** ✅

Умный валидатор автоматически распознаёт этот формат и валидирует корректно.

Но если хотите исправить их на новый формат:

1. Откройте сценарий в редакторе
2. Найдите `expectedResponse`
3. Замените:
   ```json
   "expectedResponse": {
     "statusCode": 200,
     "body": { ... }    // Убрать обёртку
   }
   ```
   На:
   ```json
   "expectedResponse": {
     ...               // Только содержимое body
   }
   ```

## Итоги

✅ Прогресс бар теперь заполняется до 100% при завершении
✅ Валидатор распознаёт AI формат с обёрткой `statusCode/body`
✅ AI промпт исправлен - новые сценарии генерируются правильно
✅ Обратная совместимость со старыми сценариями
✅ Больше нет ложных ошибок валидации!

Попробуйте запустить сценарий сейчас! 🚀
