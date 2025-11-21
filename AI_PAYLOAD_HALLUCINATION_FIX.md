# Исправление: AI придумывает неправильные поля в payload

## Проблема

AI генерировала сценарии с неправильной структурой payload - придумывала поля, которых нет в API, и использовала логику вместо реальной схемы.

### Пример ошибки

**Сценарий:** "Создание и управление пользователем mock API"

**Что AI сгенерировала (НЕПРАВИЛЬНО):**
```json
{
  "name": "Анна Иванова",
  "role": "admin",
  "email": "anna.ivanova@example.com"
}
```

**Проблемы:**
- ❌ Поле `name` - его НЕТ в CreateUserRequest
- ❌ Поле `role` - его НЕТ в CreateUserRequest
- ❌ Отсутствует обязательное поле `first_name`
- ❌ Отсутствует обязательное поле `last_name`
- ❌ Отсутствует обязательное поле `age`

**Результат:** 500 Internal Server Error при попытке создать пользователя

### Что должно быть (ПРАВИЛЬНО):

```json
{
  "first_name": "Анна",
  "last_name": "Иванова",
  "email": "anna.ivanova@example.com",
  "age": 28,
  "city": "Москва",
  "active": true
}
```

## Причина

AI **не следовала схеме** из `endpoint.requestSchema` и придумала свою структуру на основе логики:
- Увидела имя "Анна Иванова" → решила использовать поле `name`
- Подумала что нужна роль → добавила поле `role`
- Игнорировала реальную схему API

## Решение

### 1. Обновлён промпт с критическими инструкциями

Добавлена новая секция в `generate_scenario.txt`:

```
3. **requestSchema - ЕДИНСТВЕННЫЙ ИСТОЧНИК СТРУКТУРЫ PAYLOAD:**
   - endpoint.requestSchema содержит ТОЧНУЮ структуру request body
   - Используй ТОЛЬКО поля из requestSchema
   - НЕ ПРИДУМЫВАЙ поля типа "name", "role", "username" если их НЕТ в requestSchema
   - Если requestSchema требует "first_name" и "last_name" - НЕ используй "name"
   - Если поле обязательное (required: true) - ОБЯЗАТЕЛЬНО включи его в payload
   - Соблюдай ТОЧНЫЕ имена полей из requestSchema (включая регистр и snake_case/camelCase)
```

### 2. Добавлены примеры ПРАВИЛЬНОГО и НЕПРАВИЛЬНОГО использования

**Пример requestSchema:**
```json
{
  "type": "object",
  "properties": {
    "first_name": {"type": "string"},
    "last_name": {"type": "string"},
    "email": {"type": "string"},
    "age": {"type": "integer"}
  },
  "required": ["first_name", "last_name", "email", "age"]
}
```

**ПРАВИЛЬНЫЙ payload:**
```json
{
  "first_name": "Иван",
  "last_name": "Петров",
  "email": "ivan@test.com",
  "age": 28
}
```

**НЕПРАВИЛЬНЫЙ payload (НЕ ДЕЛАЙ ТАК!):**
```json
{
  "name": "Иван Петров",    // ❌ Поля "name" НЕТ в requestSchema
  "role": "admin",          // ❌ Поля "role" НЕТ в requestSchema
  "email": "ivan@test.com"
  // ❌ Отсутствует обязательное поле "age"
}
```

### 3. Добавлена проверка payload в финальный чеклист

```
3. **Проверка payload (КРИТИЧЕСКИ ВАЖНО!):**
   - [ ] Открой {{endpoint}} и найди поле "requestSchema"
   - [ ] КАЖДОЕ поле в payload взято из requestSchema.properties
   - [ ] Имена полей ТОЧНО совпадают с requestSchema (first_name, НЕ name!)
   - [ ] ВСЕ обязательные поля (required) включены в payload
   - [ ] НЕ добавлены выдуманные поля типа "name", "role", "username"
```

### 4. Обновлён список запретов

```
❌ КАТЕГОРИЧЕСКИ ЗАПРЕЩЕНО:
- Придумывать поля в payload которых нет в requestSchema (name, role, username и т.д.)
- Использовать поле "name" вместо "first_name" + "last_name"
- Пропускать обязательные поля из requestSchema

✅ РАЗРЕШЕНО:
- Использовать ТОЛЬКО поля из requestSchema.properties
- Точно следовать именам полей из requestSchema
```

## Как исправить существующий сценарий

### Способ 1: Вручную через UI

1. Откройте сценарий в редакторе
2. Кликните на block-1 (request блок)
3. Нажмите "Настроить детали блока"
4. Замените payload на правильный:

```json
{
  "first_name": "Анна",
  "last_name": "Иванова",
  "email": "anna.ivanova@example.com",
  "age": 28,
  "city": "Москва"
}
```

5. Сохраните изменения
6. Запустите сценарий снова

### Способ 2: Перегенерировать сценарий

1. Удалите старый сценарий
2. Перезапустите backend (чтобы загрузить обновлённый промпт)
3. Сгенерируйте новый сценарий через AI
4. Проверьте что payload теперь правильный

## Типичные ошибки AI в payload

### Ошибка #1: Объединение полей

**Неправильно:**
```json
{
  "name": "Иван Петров"  // ❌ Объединила first_name и last_name
}
```

**Правильно:**
```json
{
  "first_name": "Иван",
  "last_name": "Петров"
}
```

### Ошибка #2: Добавление выдуманных полей

**Неправильно:**
```json
{
  "username": "ivan123",  // ❌ Этого поля нет в API
  "role": "admin",        // ❌ Этого поля нет в API
  "status": "active"      // ❌ Вместо "active": true
}
```

**Правильно:**
```json
{
  "email": "ivan@test.com",
  "active": true
}
```

### Ошибка #3: Пропуск обязательных полей

**Неправильно:**
```json
{
  "email": "ivan@test.com"
  // ❌ Отсутствуют обязательные: first_name, last_name, age
}
```

**Правильно:**
```json
{
  "first_name": "Иван",
  "last_name": "Петров",
  "email": "ivan@test.com",
  "age": 28
}
```

### Ошибка #4: Неправильный case

**Неправильно:**
```json
{
  "firstName": "Иван",     // ❌ camelCase вместо snake_case
  "lastName": "Петров",    // ❌ camelCase
  "Email": "ivan@test.com" // ❌ Заглавная буква
}
```

**Правильно:**
```json
{
  "first_name": "Иван",    // ✅ snake_case
  "last_name": "Петров",   // ✅ snake_case
  "email": "ivan@test.com" // ✅ lowercase
}
```

## Проверка после исправления

### 1. Перезапустить backend

```bash
cd /Users/doroshkom/my/vtb_api/vtb-api-backend
mvn spring-boot:run
```

### 2. Создать новый тестовый сценарий через AI

### 3. Проверить сгенерированный payload

Открыть сценарий → block-1 → проверить что payload содержит:
- ✅ `first_name`, `last_name` (НЕ `name`)
- ✅ `email`
- ✅ `age`
- ✅ Опционально: `city`, `active`
- ❌ НЕТ выдуманных полей: `role`, `username`, `status`

### 4. Запустить сценарий

Проверить что:
- ✅ block-1 возвращает 201 Created
- ✅ block-2 validator проходит (status_code:201)
- ✅ Сценарий завершается SUCCESS

## Почему 500 ошибка при неправильном payload

1. **Jackson десериализация** - не может преобразовать неправильный JSON в CreateUserRequest
2. **Validation ошибка** - @NotBlank, @Email, @Min валидация не проходит
3. **NullPointerException** - обязательные поля отсутствуют
4. **GlobalExceptionHandler** - перехватывает Exception и возвращает общий 500 ответ

**Решение:** Используйте ТОЛЬКО поля из requestSchema!

## Измененные файлы

- `/Users/doroshkom/my/vtb_api/vtb-api-backend/src/main/resources/templates/generate_scenario.txt`
  - Добавлена критическая секция о requestSchema (строки 19-59)
  - Добавлены примеры правильного и неправильного payload
  - Добавлена проверка payload в финальный чеклист (строки 641-651)
  - Обновлён список запретов и разрешений (строки 657-670)

## Ключевые правила для AI

### 🔴 Что AI должна делать:
1. Читать `requestSchema` из {{endpoint}}
2. Использовать ТОЛЬКО поля из `requestSchema.properties`
3. Точно копировать имена полей (включая case)
4. Включать ВСЕ обязательные поля (required)
5. Не добавлять выдуманные поля

### ❌ Что AI НЕ должна делать:
1. Придумывать поля на основе логики (`name`, `role`, `username`)
2. Объединять поля (`name` вместо `first_name` + `last_name`)
3. Менять case полей (`firstName` → `first_name`)
4. Пропускать обязательные поля
5. Добавлять поля которых нет в requestSchema

## Итоги

✅ Промпт значительно усилен с критическими инструкциями по requestSchema
✅ Добавлены примеры ПРАВИЛЬНОГО и НЕПРАВИЛЬНОГО payload
✅ Добавлена проверка payload в финальный чеклист
✅ Чёткие правила что РАЗРЕШЕНО и что ЗАПРЕЩЕНО
✅ AI теперь должна генерировать только валидные payloads на основе requestSchema

**Результат:** AI больше не должна придумывать несуществующие поля в payload!
