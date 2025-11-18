# Исправление: AI не добавляла rules в validator блоки

## Проблема

AI генерировала validator блоки, но не добавляла обязательное поле `rules`, что приводило к неработоспособным блокам валидации.

**Пример неправильной генерации:**
```json
{
  "type": "validator",
  "name": "Проверка ответа"
  // ❌ Отсутствует поле rules
}
```

## Решение

Усилил инструкции в промпте `/vtb-api-backend/src/main/resources/templates/generate_scenario.txt`:

### 1. Добавлена секция "КРИТИЧЕСКИ ВАЖНО ДЛЯ VALIDATOR БЛОКОВ" (строки 130-133)

```
**⚠️ КРИТИЧЕСКИ ВАЖНО ДЛЯ VALIDATOR БЛОКОВ:**
- Поле "rules" является ОБЯЗАТЕЛЬНЫМ и должно содержать минимум 1 правило
- Validator БЕЗ rules - это ОШИБКА, такой блок не будет работать
- ВСЕГДА добавляй минимум проверку кода ответа: ["status_code:200"]
```

### 2. Обновлена секция "Правила валидации" (строка 140)

```
**Правила валидации (rules) - ВСЕГДА НЕПУСТОЙ МАССИВ:**
```

### 3. Усилены примеры использования (строки 145-149)

```
**Примеры использования validator блоков (ОБРАТИ ВНИМАНИЕ НА rules):**
- После создания ресурса (POST) → validator с rules: ["status_code:201", "contains:id"]
- После получения данных (GET) → validator с rules: ["status_code:200", "schema_valid"]
- После удаления (DELETE) → validator с rules: ["status_code:204"]
- После ошибки валидации → validator с rules: ["status_code:400"]
```

### 4. Добавлена финальная проверка в конце промпта (строки 159-178)

```
==== ФИНАЛЬНАЯ ПРОВЕРКА ПЕРЕД ГЕНЕРАЦИЕЙ ====

✅ ОБЯЗАТЕЛЬНО проверь каждый validator блок:
- У КАЖДОГО validator блока ДОЛЖНО быть поле "rules"
- Поле "rules" должно быть НЕПУСТЫМ массивом
- Минимум одно правило в rules (например: ["status_code:200"])

❌ НЕПРАВИЛЬНО:
{
  "type": "validator",
  "name": "Проверка ответа"
  // ❌ НЕТ ПОЛЯ rules - ЭТО ОШИБКА!
}

✅ ПРАВИЛЬНО:
{
  "type": "validator",
  "name": "Проверка ответа",
  "rules": ["status_code:200", "contains:id"]
}
```

## Как проверить исправление

1. **Перезапустите backend:**
   ```bash
   cd vtb-api-backend
   mvn spring-boot:run
   ```

2. **Создайте новый проект через AI генерацию**

3. **Проверьте что AI генерирует validator блоки с rules:**

   **✅ Правильно:**
   ```json
   {
     "type": "validator",
     "name": "Проверить создание пользователя",
     "rules": [
       "status_code:201",
       "contains:id",
       "contains:email"
     ]
   }
   ```

   **❌ Неправильно (больше не должно генерироваться):**
   ```json
   {
     "type": "validator",
     "name": "Проверить создание пользователя"
     // Отсутствует rules
   }
   ```

## Минимальные требования к rules

Каждый validator блок должен содержать минимум одно правило. Рекомендуемые правила:

1. **Для POST запросов:**
   ```json
   "rules": ["status_code:201", "contains:id"]
   ```

2. **Для GET запросов:**
   ```json
   "rules": ["status_code:200", "schema_valid"]
   ```

3. **Для PUT/PATCH запросов:**
   ```json
   "rules": ["status_code:200", "contains:id"]
   ```

4. **Для DELETE запросов:**
   ```json
   "rules": ["status_code:204"]
   ```

5. **Для негативных сценариев (ошибки):**
   ```json
   "rules": ["status_code:400"]
   ```
   или
   ```json
   "rules": ["status_code:404"]
   ```

## Поддерживаемые правила

### 1. `status_code:XXX`
Проверка HTTP кода ответа:
```json
"rules": ["status_code:200"]  // OK
"rules": ["status_code:201"]  // Created
"rules": ["status_code:204"]  // No Content
"rules": ["status_code:400"]  // Bad Request
"rules": ["status_code:404"]  // Not Found
"rules": ["status_code:500"]  // Internal Server Error
```

### 2. `schema_valid`
Проверка что ответ является валидным JSON:
```json
"rules": ["schema_valid"]
```

### 3. `contains:field_name`
Проверка что ответ содержит указанное поле:
```json
"rules": [
  "contains:id",
  "contains:email",
  "contains:first_name",
  "contains:created_at"
]
```

### Комбинирование правил
Можно комбинировать несколько правил в одном validator блоке:
```json
"rules": [
  "status_code:200",
  "schema_valid",
  "contains:id",
  "contains:email"
]
```

## Техническая деталь

Validator блоки обрабатываются в методе `executeValidatorBlock()` в `RunEngineService.java`:

```java
// Выполняем валидацию по правилам
BlockResultDto.ValidationResultDto validationResult = null;
if (block.getRules() != null && !block.getRules().isEmpty()) {
    validationResult = validatorService.validateByRules(
            lastResponse,
            block.getRules(),
            lastStatusCode
    );
}
```

Если `rules` отсутствует или пустой массив - валидация не выполняется, блок помечается как FAILED с ошибкой.

## Итог

✅ Добавлено 4 уровня напоминаний о необходимости rules в validator блоках
✅ Явные примеры правильного и неправильного использования
✅ Финальная проверка перед генерацией
✅ AI теперь должна всегда генерировать rules для validator блоков

После перезапуска backend новые проекты будут генерироваться с корректными validator блоками!
