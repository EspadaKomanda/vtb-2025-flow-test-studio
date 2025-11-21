# Изменения: Гибкая валидация через скрипты

## Что изменилось

### Backend

#### 1. BlockDto.java
Добавлены новые поля для validator блоков:
- `script` (String) - код скрипта валидации
- `scriptType` (String) - тип скрипта ("javascript" или "python")

#### 2. ScriptExecutorService.java (новый файл)
Сервис для выполнения JavaScript и Python скриптов:
- `executeScript()` - главный метод выполнения
- `executeJavaScript()` - выполнение JS через javax.script.ScriptEngine
- `executePython()` - выполнение Python через ProcessBuilder
- Поддержка переменных: `response`, `statusCode`, `context`
- Возврат результата: boolean или {isValid, errors}

#### 3. RunEngineService.java
Обновлён метод `executeValidatorBlock()`:
- Добавлен параметр `ExecutionContext`
- Проверка наличия script - если есть, используется ScriptExecutorService
- Если script нет - используется старая валидация по rules
- Передача контекста в скрипт для доступа к переменным

#### 4. generate_scenario.txt (промпт для AI)
Добавлена секция с описанием двух способов валидации:
- Простая валидация через rules
- Гибкая валидация через скрипты
- Примеры JavaScript и Python кода
- Пример полного сценария с использованием скриптов

## Как это работает

### 1. Validator блок с простой валидацией (как раньше)
```json
{
  "type": "validator",
  "name": "Проверить код ответа",
  "rules": ["status_code:200"]
}
```

### 2. Validator блок со скриптом (новое)
```json
{
  "type": "validator",
  "name": "Проверить данные пользователя",
  "scriptType": "javascript",
  "script": "var data = response.data; data && data.id && data.email === context.email"
}
```

### 3. Выполнение
1. `RunEngineService.executeSequential()` выполняет request блок
2. Извлекает переменные в `ExecutionContext` (id, email, и т.д.)
3. Вызывает `executeValidatorBlock()` с контекстом
4. Если есть script - вызывает `ScriptExecutorService.executeScript()`
5. Скрипт получает доступ к `response`, `statusCode`, `context`
6. Скрипт возвращает boolean или {isValid, errors}
7. Результат сохраняется в BlockResultEntity
8. Если isValid=false - выполнение прерывается (fail-fast)

## Примеры использования

### JavaScript: Проверка email
```javascript
var data = response.data;
var expectedEmail = context.email;

({
    isValid: data.email === expectedEmail,
    errors: data.email === expectedEmail ? [] : ["Email не совпадает"]
});
```

### JavaScript: Поиск в списке
```javascript
var users = response.data;
var userId = context.id;
var found = users.find(function(u) { return u.id === userId; });

({
    isValid: !!found,
    errors: found ? [] : ["Пользователь не найден в списке"]
});
```

### Python: Проверка email
```python
data = response.get('data', {})
expected_email = context.get('email')

result = {
    'isValid': data.get('email') == expected_email,
    'errors': [] if data.get('email') == expected_email else ["Email не совпадает"]
}
```

### Python: Поиск в списке
```python
users = response.get('data', [])
user_id = context.get('id')
found = any(u.get('id') == user_id for u in users)

result = {
    'isValid': found,
    'errors': [] if found else ["Пользователь не найден"]
}
```

## Преимущества

✅ **Гибкость** - любая логика валидации
✅ **Доступ к контексту** - использование данных из предыдущих запросов
✅ **Поиск в массивах** - проверка что элемент есть в списке
✅ **Множественные проверки** - детальные ошибки
✅ **Два языка** - JavaScript (быстрый) и Python (удобный)
✅ **Обратная совместимость** - старые rules продолжают работать

## Требования

### JavaScript
- Встроен в Java (javax.script.ScriptEngine)
- Не требует дополнительных зависимостей

### Python
- Требуется установленный `python3` в системе
- Должен быть доступен в PATH

Проверка наличия Python:
```bash
python3 --version
```

Если Python не установлен:
```bash
# macOS
brew install python3

# Ubuntu/Debian
sudo apt-get install python3

# Windows
# Скачать с python.org
```

## Тестирование

### 1. Компиляция
```bash
cd /Users/doroshkom/my/vtb_api/vtb-api-backend
mvn clean compile
```

### 2. Запуск
```bash
mvn spring-boot:run
```

### 3. Тестовый сценарий
Создать сценарий с validator блоком:
```json
{
  "name": "Тест валидации",
  "description": "Проверка работы скриптов",
  "flowConfig": {
    "blocks": [
      {
        "id": "block-1",
        "type": "request",
        "method": "POST",
        "url": "/api/v1/mock/users",
        "payload": {"first_name": "Test", "email": "test@example.com"}
      },
      {
        "id": "block-2",
        "type": "validator",
        "scriptType": "javascript",
        "script": "var data = response.data; data && data.id != null"
      }
    ]
  }
}
```

### 4. Проверка логов
Backend будет писать:
```
🔍 Executing javascript script for validation
Script validation returned: isValid=true
✅ Validator block PASSED - continuing execution
```

## Следующие шаги

1. ✅ Backend реализован
2. ⏳ Frontend - добавить UI для редактирования скриптов
3. ⏳ AI промпт - протестировать генерацию скриптов
4. ⏳ Документация - добавить больше примеров

## Безопасность

⚠️ **Важно для production**:
- Скрипты выполняются без sandboxing
- Ограничить доступ к созданию validator блоков
- Рассмотреть использование sandboxed execution (GraalVM sandbox, docker container)
- Добавить timeout для выполнения скриптов
- Валидировать скрипты перед выполнением
