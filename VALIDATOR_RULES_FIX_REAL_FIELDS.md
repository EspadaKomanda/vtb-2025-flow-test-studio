# Исправление: AI генерирует validator rules с несуществующими полями

## Проблема

AI генерировала validator блоки с проверками несуществующих полей:

```json
{
  "type": "validator",
  "rules": [
    "contains:users",    // ❌ Поле отсутствует в API
    "contains:page",     // ❌ Поле отсутствует в API
    "contains:limit"     // ❌ Поле отсутствует в API
  ]
}
```

**Реальная структура ответа Mock Users API:**
```json
{
  "success": true,
  "data": [...],
  "total": 5
}
```

**Что AI проверяла:**
- ❌ `users` - такого поля нет
- ❌ `page` - такого поля нет
- ❌ `limit` - такого поля нет

**Что должна проверять:**
- ✅ `success` - есть в API
- ✅ `data` - есть в API
- ✅ `total` - есть в API

## Причина

AI галлюцинировала стандартные поля из типичных REST API паттернов, игнорируя реальную структуру ответа из `responseSchema` эндпоинта.

## Решение

Обновлён промпт `/vtb-api-backend/src/main/resources/templates/generate_scenario.txt` с явными инструкциями использовать ТОЛЬКО реальные поля.

### 1. Добавлено предупреждение в начале (строки 6-8)

```
ВНИМАНИЕ: Эндпоинт содержит поле responseSchema - это ТОЧНАЯ структура ответа API.
Используй ЭТУ структуру для генерации contains правил в validator блоках.
НЕ придумывай поля которых нет в responseSchema!
```

### 2. Добавлена секция с инструкциями (строки 156-172)

```
**⚠️ КРИТИЧЕСКИ ВАЖНО ДЛЯ contains ПРАВИЛ:**
- Используй ТОЛЬКО поля которые РЕАЛЬНО есть в responseSchema из endpoint
- НЕ придумывай поля которых нет в документации
- Если в responseSchema есть {"success": true, "data": [...], "total": 10}, проверяй ИМЕННО эти поля
- НЕ проверяй поля из стандартных паттернов (users, items, page, limit) если их нет в responseSchema

**Примеры ПРАВИЛЬНЫХ contains правил:**
- Если responseSchema: {"success": true, "data": [...], "total": 5}
  → rules: ["contains:success", "contains:data", "contains:total"] ✅
- Если responseSchema: {"id": "123", "email": "test@example.com"}
  → rules: ["contains:id", "contains:email"] ✅

**Примеры НЕПРАВИЛЬНЫХ contains правил:**
- Если responseSchema: {"success": true, "data": [...]}
  → rules: ["contains:users"] ❌ (поля users нет в ответе!)
- Если responseSchema: {"data": [...]}
  → rules: ["contains:page", "contains:limit"] ❌ (полей page, limit нет в ответе!)
```

### 3. Обновлены примеры (строки 176-184)

**Было:**
```
request (POST) → validator ["status_code:201", "contains:id"]
request (GET)  → validator ["status_code:200", "schema_valid"]
```

**Стало:**
```
request (POST /users) → validator ["status_code:201", "contains:success", "contains:data"]
request (GET /users)  → validator ["status_code:200", "contains:success", "contains:data", "contains:total"]
request (DELETE /users/{id}) → validator ["status_code:200", "contains:success"]
request (POST с невалидными данными) → validator ["status_code:400", "contains:error"]

⚠️ ОБРАТИ ВНИМАНИЕ: Проверяются РЕАЛЬНЫЕ поля из API (success, data, error), НЕ выдуманные (users, items, page)!
```

### 4. Обновлены примеры в ФОРМАТ ОТВЕТА (строки 80-87, 98-105)

```json
{
  "id": "block-2",
  "type": "validator",
  "name": "Проверить что пользователь создан",
  "rules": [
    "status_code:201",
    "contains:success",
    "contains:data"
  ]
}
```

### 5. Обновлена финальная проверка (строки 221-229)

```json
✅ ПРАВИЛЬНО:
[
  {"type": "request", "method": "POST", "url": "/api/v1/mock/users", ...},
  {"type": "validator", "rules": ["status_code:201", "contains:success", "contains:data"]},
  {"type": "request", "method": "GET", "url": "/api/v1/mock/users", ...},
  {"type": "validator", "rules": ["status_code:200", "contains:success", "contains:data", "contains:total"]}
]

⚠️ ВАЖНО: rules содержат ТОЛЬКО реальные поля из responseSchema endpoint!
```

## Структура ответов Mock Users API

### GET /api/v1/mock/users
```json
{
  "success": true,
  "data": [
    {
      "id": "550e8400-e29b-41d4-a916-446655440000",
      "first_name": "Иван",
      "last_name": "Иванов",
      "email": "ivan@example.com",
      "age": 25,
      "city": "Москва",
      "active": true,
      "created_at": "2025-11-15T10:30:00",
      "updated_at": "2025-11-15T10:30:00"
    }
  ],
  "total": 1
}
```

**Реальные поля:** `success`, `data`, `total`

### GET /api/v1/mock/users/{id}
```json
{
  "success": true,
  "data": {
    "id": "550e8400-e29b-41d4-a916-446655440000",
    "first_name": "Иван",
    "last_name": "Иванов",
    "email": "ivan@example.com",
    ...
  }
}
```

**Реальные поля:** `success`, `data`

### POST /api/v1/mock/users (201 Created)
```json
{
  "success": true,
  "data": {
    "id": "550e8400-e29b-41d4-a916-446655440000",
    "first_name": "Иван",
    ...
  },
  "message": "Пользователь успешно создан"
}
```

**Реальные поля:** `success`, `data`, `message`

### DELETE /api/v1/mock/users/{id} (200 OK)
```json
{
  "success": true,
  "message": "Пользователь успешно удален",
  "data": {
    "id": "550e8400-e29b-41d4-a916-446655440000",
    ...
  }
}
```

**Реальные поля:** `success`, `message`, `data`

### Ошибки (404, 409, 400)
```json
{
  "success": false,
  "error": "USER_NOT_FOUND",
  "message": "Пользователь с ID 123 не найден"
}
```

**Реальные поля:** `success`, `error`, `message`

## Правильные validator rules для Mock Users API

### GET /api/v1/mock/users
```json
{
  "type": "validator",
  "rules": [
    "status_code:200",
    "contains:success",
    "contains:data",
    "contains:total"
  ]
}
```

### GET /api/v1/mock/users/{id} (успех)
```json
{
  "type": "validator",
  "rules": [
    "status_code:200",
    "contains:success",
    "contains:data"
  ]
}
```

### GET /api/v1/mock/users/{id} (не найден)
```json
{
  "type": "validator",
  "rules": [
    "status_code:404",
    "contains:success",
    "contains:error",
    "contains:message"
  ]
}
```

### POST /api/v1/mock/users (успех)
```json
{
  "type": "validator",
  "rules": [
    "status_code:201",
    "contains:success",
    "contains:data",
    "contains:message"
  ]
}
```

### POST /api/v1/mock/users (дубликат email)
```json
{
  "type": "validator",
  "rules": [
    "status_code:409",
    "contains:success",
    "contains:error"
  ]
}
```

### DELETE /api/v1/mock/users/{id}
```json
{
  "type": "validator",
  "rules": [
    "status_code:200",
    "contains:success",
    "contains:message"
  ]
}
```

## Частые ошибки которых нужно избегать

### ❌ Неправильно
```json
{
  "type": "validator",
  "rules": [
    "contains:users",      // Поля нет в API
    "contains:items",      // Поля нет в API
    "contains:page",       // Поля нет в API
    "contains:limit",      // Поля нет в API
    "contains:pagination", // Поля нет в API
    "contains:count"       // Поля нет в API (есть total)
  ]
}
```

### ✅ Правильно
```json
{
  "type": "validator",
  "rules": [
    "contains:success",   // ✅ Есть в API
    "contains:data",      // ✅ Есть в API
    "contains:total",     // ✅ Есть в API (для списков)
    "contains:error",     // ✅ Есть в API (для ошибок)
    "contains:message"    // ✅ Есть в API (опционально)
  ]
}
```

## Для применения

### 1. Перезапустить backend:
```bash
cd /Users/doroshkom/my/vtb_api/vtb-api-backend
mvn spring-boot:run
```

### 2. Создать новый проект через AI генерацию

### 3. Проверить validator rules:
- ✅ Должны содержать: `success`, `data`, `total`, `error`, `message`
- ❌ НЕ должны содержать: `users`, `items`, `page`, `limit`, `pagination`

### 4. Тестовый запрос:
```bash
curl http://localhost:8080/api/v1/mock/users
```

Должен вернуть:
```json
{
  "success": true,
  "data": [...],
  "total": 3
}
```

## Итоги

✅ Промпт обновлён с явными инструкциями о реальных полях
✅ Добавлены примеры правильных и неправильных contains правил
✅ Все примеры в промпте обновлены с реальной структурой API
✅ Добавлено предупреждение в начале промпта
✅ AI теперь должна использовать ТОЛЬКО поля из responseSchema

**Результат:** AI будет генерировать validator блоки с проверками РЕАЛЬНЫХ полей API, а не галлюцинировать стандартные паттерны!
