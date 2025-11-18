# Упрощение: Validator блоки проверяют ТОЛЬКО код ответа

## Проблема

AI продолжала генерировать сложные validator rules с несуществующими полями, несмотря на инструкции:

```json
{
  "type": "validator",
  "rules": [
    "status_code:200",
    "contains:users",      // ❌ Галлюцинация
    "contains:page",       // ❌ Галлюцинация
    "contains:limit",      // ❌ Галлюцинация
    "schema_valid"
  ]
}
```

**Причины:**
- AI галлюцинирует стандартные REST API паттерны
- Сложно понять какие поля реально есть в API
- Даже с явными инструкциями AI продолжает добавлять лишние проверки

## Решение

**Упростили до минимума:** Validator блоки проверяют ТОЛЬКО HTTP код ответа.

```json
{
  "type": "validator",
  "rules": [
    "status_code:200"
  ]
}
```

## Преимущества упрощённого подхода

✅ **Надёжность** - AI не может ошибиться с несуществующими полями
✅ **Простота** - Одно правило вместо 3-5
✅ **Достаточность** - HTTP код уже показывает успешность операции
✅ **Согласованность** - Все validator блоки имеют одинаковую структуру

## Новая структура validator блоков

### Успешные операции

**GET запрос:**
```json
{
  "type": "request",
  "method": "GET",
  "url": "/api/v1/mock/users"
},
{
  "type": "validator",
  "name": "Проверить успешное получение списка",
  "rules": ["status_code:200"]
}
```

**POST запрос (создание):**
```json
{
  "type": "request",
  "method": "POST",
  "url": "/api/v1/mock/users",
  "payload": {...}
},
{
  "type": "validator",
  "name": "Проверить успешное создание",
  "rules": ["status_code:201"]
}
```

**PUT/PATCH запрос (обновление):**
```json
{
  "type": "request",
  "method": "PUT",
  "url": "/api/v1/mock/users/{id}",
  "payload": {...}
},
{
  "type": "validator",
  "name": "Проверить успешное обновление",
  "rules": ["status_code:200"]
}
```

**DELETE запрос:**
```json
{
  "type": "request",
  "method": "DELETE",
  "url": "/api/v1/mock/users/{id}"
},
{
  "type": "validator",
  "name": "Проверить успешное удаление",
  "rules": ["status_code:200"]
}
```

### Негативные сценарии

**Ресурс не найден:**
```json
{
  "type": "request",
  "method": "GET",
  "url": "/api/v1/mock/users/00000000-0000-0000-0000-000000000000"
},
{
  "type": "validator",
  "name": "Проверить что пользователь не найден",
  "rules": ["status_code:404"]
}
```

**Невалидные данные:**
```json
{
  "type": "request",
  "method": "POST",
  "url": "/api/v1/mock/users",
  "payload": {"email": "invalid-email"}
},
{
  "type": "validator",
  "name": "Проверить ошибку валидации",
  "rules": ["status_code:400"]
}
```

**Конфликт (дубликат):**
```json
{
  "type": "request",
  "method": "POST",
  "url": "/api/v1/mock/users",
  "payload": {"email": "existing@example.com"}
},
{
  "type": "validator",
  "name": "Проверить конфликт email",
  "rules": ["status_code:409"]
}
```

## Коды HTTP статусов

| Код | Значение | Когда используется |
|-----|----------|-------------------|
| 200 | OK | Успешный GET, PUT, PATCH, DELETE |
| 201 | Created | Успешный POST (создание ресурса) |
| 204 | No Content | Успешный DELETE (опционально) |
| 400 | Bad Request | Невалидные данные в запросе |
| 404 | Not Found | Ресурс не найден |
| 409 | Conflict | Конфликт (дубликат email, и т.д.) |
| 500 | Internal Server Error | Ошибка сервера |

## Изменения в промпте

### Было (сложно):
```
**Правила валидации (rules):**
- "status_code:XXX" - проверить код ответа
- "schema_valid" - проверить что ответ является валидным JSON
- "contains:field_name" - проверить что ответ содержит указанное поле

**⚠️ КРИТИЧЕСКИ ВАЖНО ДЛЯ contains ПРАВИЛ:**
- Используй ТОЛЬКО поля которые РЕАЛЬНО есть в responseSchema
- НЕ придумывай поля которых нет в документации
...множество инструкций...
```

### Стало (просто):
```
**⚠️ ИСПОЛЬЗУЙ ТОЛЬКО status_code:**
- Validator блоки должны проверять ТОЛЬКО HTTP код ответа
- НЕ добавляй правила contains, schema_valid и другие
- Одно правило на validator: ["status_code:XXX"]

**Формат правила:**
- "status_code:200" - для успешного GET/PUT/PATCH запроса
- "status_code:201" - для успешного POST запроса (создание)
- "status_code:400" - для запроса с невалидными данными
- "status_code:404" - для запроса несуществующего ресурса
- "status_code:409" - для конфликта
```

## Примеры в промпте

### Было:
```json
{
  "type": "validator",
  "rules": [
    "status_code:201",
    "contains:success",
    "contains:data"
  ]
}
```

### Стало:
```json
{
  "type": "validator",
  "rules": [
    "status_code:201"
  ]
}
```

## Примеры правильных и неправильных validator блоков

### ✅ Правильно
```json
// Простой и понятный
{
  "type": "validator",
  "rules": ["status_code:200"]
}

// Проверка создания
{
  "type": "validator",
  "rules": ["status_code:201"]
}

// Проверка ошибки
{
  "type": "validator",
  "rules": ["status_code:404"]
}
```

### ❌ Неправильно
```json
// Слишком много проверок
{
  "type": "validator",
  "rules": [
    "status_code:200",
    "contains:data",
    "contains:total",
    "schema_valid"
  ]
}

// Несуществующие поля
{
  "type": "validator",
  "rules": [
    "status_code:200",
    "contains:users",
    "contains:page"
  ]
}

// Без status_code
{
  "type": "validator",
  "rules": [
    "contains:data"
  ]
}
```

## Полный пример сценария

```json
{
  "name": "CRUD операции с пользователями",
  "description": "Проверка создания, получения, обновления и удаления пользователя",
  "blocks": [
    {
      "id": "block-1",
      "type": "request",
      "name": "Создать пользователя",
      "method": "POST",
      "url": "/api/v1/mock/users",
      "payload": {
        "first_name": "Иван",
        "last_name": "Иванов",
        "email": "ivan.test@example.com",
        "age": 25,
        "city": "Москва"
      },
      "headers": {
        "Content-Type": "application/json"
      }
    },
    {
      "id": "block-2",
      "type": "validator",
      "name": "Проверить успешное создание",
      "rules": ["status_code:201"]
    },
    {
      "id": "block-3",
      "type": "request",
      "name": "Получить список пользователей",
      "method": "GET",
      "url": "/api/v1/mock/users",
      "headers": {}
    },
    {
      "id": "block-4",
      "type": "validator",
      "name": "Проверить успешное получение",
      "rules": ["status_code:200"]
    },
    {
      "id": "block-5",
      "type": "request",
      "name": "Попытка создать дубликат",
      "method": "POST",
      "url": "/api/v1/mock/users",
      "payload": {
        "first_name": "Иван",
        "last_name": "Иванов",
        "email": "ivan.test@example.com",
        "age": 25
      },
      "headers": {
        "Content-Type": "application/json"
      }
    },
    {
      "id": "block-6",
      "type": "validator",
      "name": "Проверить конфликт (дубликат email)",
      "rules": ["status_code:409"]
    },
    {
      "id": "block-7",
      "type": "request",
      "name": "Получить несуществующего пользователя",
      "method": "GET",
      "url": "/api/v1/mock/users/00000000-0000-0000-0000-000000000000",
      "headers": {}
    },
    {
      "id": "block-8",
      "type": "validator",
      "name": "Проверить что пользователь не найден",
      "rules": ["status_code:404"]
    }
  ]
}
```

## Результат на frontend

### Request блок:
```
┌────────────────────────────────────────┐
│ Block #1  block-1                      │
│ Создать пользователя                   │
│                                        │
│ HTTP 201                    120ms     │
│                                        │
│ Response: {...}                        │
└────────────────────────────────────────┘
```

### Validator блок:
```
┌────────────────────────────────────────┐
│ Block #2  block-2  [Validator]         │
│ Проверить успешное создание            │
│                                        │
│ ✅ Success                    5ms      │
│                                        │
│ Validation Rules: ✅                   │
│ ┌────────────────────────────────────┐ │
│ │ ✅ status_code:201                 │ │
│ └────────────────────────────────────┘ │
└────────────────────────────────────────┘
```

## Для применения

### Перезапустить backend:
```bash
cd /Users/doroshkom/my/vtb_api/vtb-api-backend
mvn spring-boot:run
```

### Создать новый проект через AI генерацию

### Проверить validator блоки:
Все validator блоки должны иметь формат:
```json
{
  "type": "validator",
  "rules": ["status_code:XXX"]
}
```

## Итоги

✅ Упрощена структура validator блоков - только status_code
✅ Убраны все contains, schema_valid и другие правила
✅ Обновлены все примеры в промпте
✅ AI больше не может галлюцинировать несуществующие поля
✅ Validator блоки стали простыми и надёжными
✅ HTTP код достаточно для определения успешности операции

**Результат:** AI генерирует простые и правильные validator блоки без галлюцинаций!
