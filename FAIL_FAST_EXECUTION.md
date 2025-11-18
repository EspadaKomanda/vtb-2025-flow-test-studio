# Изменение: Прерывание выполнения при провале блока

## Проблема

**Было:** При провале request или validator блока выполнение продолжалось, выполнялись все последующие блоки. Run завершался со статусом COMPLETED даже если некоторые блоки провалились.

**Пример:**
```
Block 1 (request): SUCCESS ✅
Block 2 (validator): FAILED ❌
Block 3 (request): SUCCESS ✅  ← продолжал выполняться
Block 4 (request): SUCCESS ✅  ← продолжал выполняться
→ Run status: COMPLETED ❌ (неправильно)
```

## Решение

**Стало:** При провале любого блока выполнение цепочки прерывается, Run завершается со статусом FAILED.

**Пример:**
```
Block 1 (request): SUCCESS ✅
Block 2 (validator): FAILED ❌
→ Run status: FAILED ✅ (правильно)
→ Block 3 и Block 4 не выполняются
```

## Изменения в коде

### 1. Изменён метод `executeSequential()` (строки 237-294)

Добавлена проверка результатов выполнения блоков:

```java
// Выполняем блок в зависимости от типа
boolean blockSuccess = false;

if ("request".equalsIgnoreCase(block.getType())) {
    HttpExecutorService.ExecutionResult result = executeAndSaveBlock(runId, block, i + 1, blocks.size());
    lastResponse = result.getResponse();
    lastStatusCode = result.getStatusCode();
    blockSuccess = result.isSuccess();

    // Если request блок провалился - прерываем выполнение
    if (!blockSuccess) {
        log.error("Request block {} failed, stopping execution", block.getId());
        throw new RunEngineException(
                "Блок '" + block.getName() + "' (id: " + block.getId() + ") провалился",
                RunEngineException.Status.EXECUTION_FAILED
        );
    }
} else if ("validator".equalsIgnoreCase(block.getType())) {
    blockSuccess = executeValidatorBlock(runId, block, lastResponse, lastStatusCode);

    // Если validator блок провалился - прерываем выполнение
    if (!blockSuccess) {
        log.error("Validator block {} failed, stopping execution", block.getId());
        throw new RunEngineException(
                "Валидация '" + block.getName() + "' (id: " + block.getId() + ") провалилась",
                RunEngineException.Status.EXECUTION_FAILED
        );
    }
}
```

### 2. Изменён метод `executeValidatorBlock()` (строки 357-412)

Теперь возвращает `boolean` вместо `void`:

```java
/**
 * Выполнить блок валидации
 * @return true если валидация прошла успешно, false если провалилась
 */
private boolean executeValidatorBlock(UUID runId, BlockDto block, Object lastResponse, Integer lastStatusCode) {
    // ... код валидации ...

    // Определяем успешность валидации
    boolean isValid = validationResult != null && validationResult.getIsValid();

    // Сохраняем результат
    BlockResultEntity blockResult = BlockResultEntity.builder()
            .status(isValid ? BlockResultEntity.BlockStatus.SUCCESS : BlockResultEntity.BlockStatus.FAILED)
            .error(!isValid ? "Validation failed" : null)
            .build();

    blockResultRepository.save(blockResult);

    return isValid;  // ← возвращаем результат
}
```

## Сценарии прерывания

### Сценарий 1: Request блок провалился (HTTP ошибка)

```
1. POST /api/users (payload: invalid data)
   → HTTP 400 Bad Request
   → result.isSuccess() = false
   → throw RunEngineException("Блок 'Создать пользователя' провалился")
   → Run status: FAILED
```

### Сценарий 2: Validator блок провалился (неверный код ответа)

```
1. GET /api/users
   → HTTP 200 OK
   → result.isSuccess() = true ✅

2. Validator: ["status_code:201"]
   → Ожидали: 201
   → Получили: 200
   → validationResult.isValid() = false
   → throw RunEngineException("Валидация 'Проверить код' провалилась")
   → Run status: FAILED
```

### Сценарий 3: Validator блок провалился (отсутствует поле)

```
1. POST /api/users
   → HTTP 200 OK
   → Response: {"success": true}
   → result.isSuccess() = true ✅

2. Validator: ["status_code:200", "contains:id"]
   → status_code:200 ✅
   → contains:id ❌ (поле отсутствует)
   → validationResult.isValid() = false
   → throw RunEngineException("Валидация 'Проверить наличие id' провалилась")
   → Run status: FAILED
```

### Сценарий 4: Нет предыдущего ответа для валидации

```
1. Validator: ["status_code:200"]  (нет предыдущего request блока)
   → lastResponse = null
   → return false
   → throw RunEngineException("Валидация провалилась")
   → Run status: FAILED
```

## Логирование

При провале блока в логах появятся записи:

```
2025-11-18 15:30:00 - Executing block 1/5: block-1
2025-11-18 15:30:01 - Block block-1 completed with status: SUCCESS
2025-11-18 15:30:01 - Executing validator block: block-2
2025-11-18 15:30:01 - Validator block block-2 completed with status: FAILED
2025-11-18 15:30:01 - ERROR: Validator block block-2 failed, stopping execution
2025-11-18 15:30:01 - Run abc-123 failed with error: Валидация 'Проверить код ответа' провалилась
```

## Обработка исключения

Исключение `RunEngineException` ловится в методе `executeAsync()`:

```java
try {
    executeSequential(runId, blocks, context);
    completeRun(runId, RunEntity.RunStatus.COMPLETED);
} catch (Exception e) {
    log.error("Run {} failed with error: {}", runId, e.getMessage(), e);
    completeRun(runId, RunEntity.RunStatus.FAILED);  // ← устанавливаем FAILED
} finally {
    activeRuns.remove(runId);
}
```

## Поведение на frontend

### До изменения:
```
Run Status: Completed
Progress: 100%
Results:
  Block 1: SUCCESS ✅
  Block 2: FAILED ❌
  Block 3: SUCCESS ✅
  Block 4: SUCCESS ✅
```

### После изменения:
```
Run Status: Failed
Progress: 50% (2/4 блоков выполнено)
Results:
  Block 1: SUCCESS ✅
  Block 2: FAILED ❌
  Block 3: NOT EXECUTED
  Block 4: NOT EXECUTED
```

## Особенности

1. **Fail-Fast стратегия:** Первая же ошибка прерывает выполнение
2. **Сохранение результатов:** Результаты успешных блоков сохраняются в БД
3. **Progress обновляется:** Прогресс показывает реальное количество выполненных блоков
4. **Информативные ошибки:** В сообщении исключения указывается имя и id провалившегося блока

## Преимущества

✅ **Экономия времени** - не выполняем блоки если предыдущие провалились
✅ **Правильный статус** - Run отмечается как FAILED при любой ошибке
✅ **Понятная диагностика** - видно на каком именно блоке произошёл провал
✅ **Логичное поведение** - если тест провалился, нет смысла продолжать

## Для применения

**Перезапустите backend:**
```bash
cd /Users/doroshkom/my/vtb_api/vtb-api-backend
mvn spring-boot:run
```

**Проверьте:** Создайте сценарий с validator блоком который провалится (например, проверка несуществующего поля). Run должен прерваться и получить статус FAILED.

## Пример теста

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
      "rules": ["status_code:404"]  // ← Намеренно неверная проверка
    },
    {
      "id": "block-3",
      "type": "request",
      "method": "POST",
      "url": "/api/users"
    }
  ]
}
```

**Результат:**
- Block 1: SUCCESS (GET вернул 200)
- Block 2: FAILED (ожидали 404, получили 200)
- Block 3: НЕ ВЫПОЛНЕН
- Run: FAILED

До изменения block-3 выполнился бы, и Run получил бы статус COMPLETED.
