# Гибкая валидация через JavaScript и Python скрипты

## Обзор

Validator блоки теперь поддерживают два способа валидации:

1. **Простая валидация** - через `rules`: `["status_code:200"]`
2. **Гибкая валидация** - через JavaScript или Python скрипты

## Формат validator блока со скриптом

```json
{
  "id": "block-2",
  "type": "validator",
  "name": "Проверить что пользователь создан",
  "scriptType": "javascript",
  "script": "var data = response.data; data && data.id != null"
}
```

Поля:
- `scriptType` - тип скрипта: `"javascript"` (или `"js"`) / `"python"` (или `"py"`)
- `script` - код скрипта для валидации

## Доступные переменные в скрипте

Скрипт имеет доступ к:

- **`response`** - ответ от API (объект)
- **`statusCode`** - HTTP код ответа (число)
- **`context`** - объект с переменными из предыдущих запросов

## Формат результата

Скрипт должен вернуть:

1. **Boolean** - `true` (валидация успешна) / `false` (провалена)
2. **Объект** - `{isValid: boolean, errors: [string]}`

## Примеры JavaScript

### Простая проверка

```javascript
// Проверить что ответ содержит данные
var data = response.data;
data && data.length > 0;
```

### Проверка с использованием контекста

```javascript
// Проверить что email из ответа совпадает с ожидаемым
var userData = response.data;
var expectedEmail = context.email;
userData.email === expectedEmail;
```

### Детальная валидация с ошибками

```javascript
var data = response.data;
var errors = [];

if (!data) {
    errors.push("Данные отсутствуют");
} else {
    if (!data.id) errors.push("ID отсутствует");
    if (!data.email) errors.push("Email отсутствует");
    if (data.email !== context.email) errors.push("Email не совпадает");
}

({
    isValid: errors.length === 0,
    errors: errors
});
```

### Поиск в массиве

```javascript
// Проверить что созданный пользователь есть в списке
var users = response.data;
var createdUserId = context.id;

var found = users.find(function(u) {
    return u.id === createdUserId;
});

({
    isValid: !!found,
    errors: found ? [] : ["Пользователь не найден в списке"]
});
```

### Проверка HTTP кода и данных

```javascript
// Комбинированная проверка
var isValidStatus = statusCode === 200;
var hasData = response.data && response.data.length > 0;

({
    isValid: isValidStatus && hasData,
    errors: !isValidStatus ? ["Неверный статус код"] :
            !hasData ? ["Данные отсутствуют"] : []
});
```

## Примеры Python

### Простая проверка

```python
# Проверить что ответ содержит данные
data = response.get('data', [])
result = len(data) > 0
```

### Проверка с использованием контекста

```python
# Проверить что email совпадает
user_data = response.get('data', {})
expected_email = context.get('email')
result = user_data.get('email') == expected_email
```

### Детальная валидация с ошибками

```python
data = response.get('data', {})
errors = []

if not data:
    errors.append("Данные отсутствуют")
else:
    if not data.get('id'):
        errors.append("ID отсутствует")
    if not data.get('email'):
        errors.append("Email отсутствует")
    if data.get('email') != context.get('email'):
        errors.append("Email не совпадает")

result = {
    'isValid': len(errors) == 0,
    'errors': errors if errors else None
}
```

### Поиск в массиве

```python
# Проверить что пользователь есть в списке
users = response.get('data', [])
created_user_id = context.get('id')

found = any(u.get('id') == created_user_id for u in users)

result = {
    'isValid': found,
    'errors': [] if found else ["Пользователь не найден в списке"]
}
```

### Вспомогательная функция get()

Для доступа к вложенным полям доступна функция `get()`:

**JavaScript:**
```javascript
// Получить вложенное поле
var userId = get(response, 'data.user.id');
var isValid = userId != null;
```

**Python:**
```python
# Получить вложенное поле
user_id = get(response, 'data.user.id')
result = user_id is not None
```

## Полный пример сценария

```json
{
  "name": "Регистрация с проверкой данных",
  "description": "Создание пользователя и проверка что он появился в списке",
  "blocks": [
    {
      "id": "block-1",
      "type": "request",
      "name": "Создать пользователя",
      "method": "POST",
      "url": "/api/v1/mock/users",
      "payload": {
        "first_name": "Иван",
        "email": "ivan@test.com",
        "age": 25
      }
    },
    {
      "id": "block-2",
      "type": "validator",
      "name": "Проверить успешное создание",
      "scriptType": "javascript",
      "script": "var data = response.data; var isValid = statusCode === 201 && data && data.email === 'ivan@test.com' && data.id; ({isValid: isValid, errors: isValid ? [] : ['Создание провалилось']});"
    },
    {
      "id": "block-3",
      "type": "request",
      "name": "Получить список пользователей",
      "method": "GET",
      "url": "/api/v1/mock/users"
    },
    {
      "id": "block-4",
      "type": "validator",
      "name": "Проверить что пользователь в списке",
      "scriptType": "javascript",
      "script": "var users = response.data; var userId = context.id; var found = users.find(function(u) { return u.id === userId; }); ({isValid: !!found, errors: found ? [] : ['Пользователь не найден']});"
    },
    {
      "id": "block-5",
      "type": "request",
      "name": "Обновить пользователя",
      "method": "PUT",
      "url": "/api/v1/mock/users/{id}",
      "payload": {
        "first_name": "Иван",
        "last_name": "Обновлённый"
      }
    },
    {
      "id": "block-6",
      "type": "validator",
      "name": "Проверить обновление",
      "rules": ["status_code:200"]
    }
  ]
}
```

## Рекомендации

### Когда использовать простую валидацию (rules)

- Проверка только HTTP кода
- Простые сценарии без сложной логики
- Быстрая разработка

```json
{
  "type": "validator",
  "rules": ["status_code:200"]
}
```

### Когда использовать скрипты

- Проверка содержимого ответа
- Сравнение с данными из контекста
- Поиск в массивах
- Сложная бизнес-логика
- Множественные проверки с детальными ошибками

```json
{
  "type": "validator",
  "scriptType": "javascript",
  "script": "..."
}
```

## Отладка

Скрипты логируются в консоль backend:

```
🔍 Executing javascript script for validation
Script validation returned: isValid=true
✅ Validator block PASSED
```

При ошибках выполнения:

```
❌ Script execution failed: JavaScript error message
Validator block FAILED - STOPPING execution chain
```

## Требования

- **JavaScript**: Встроенный движок (javax.script.ScriptEngine)
- **Python**: Требуется установленный `python3` в PATH

## Безопасность

⚠️ **Важно**: Скрипты выполняются на сервере без изоляции. Не используйте недоверенный код в production.
