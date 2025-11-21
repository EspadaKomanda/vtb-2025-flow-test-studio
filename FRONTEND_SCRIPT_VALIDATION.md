# Frontend: Поддержка скриптов валидации

## Что изменилось

### 1. BlockConfigModal.js
Добавлен UI для создания и редактирования validator блоков со скриптами:

**Новые поля в formData:**
- `script` - код скрипта валидации
- `scriptType` - тип скрипта ('javascript' или 'python')
- `validationMode` - режим валидации ('rules' или 'script')

**Новый UI:**
- Переключатель между "Правила (Rules)" и "Скрипт (Script)"
- Выбор типа скрипта: JavaScript / Python
- Текстовая область для редактирования кода скрипта (264 строки высотой)
- Placeholder с примером кода для каждого языка
- Подсказка о доступных переменных

**Режим Rules (как раньше):**
```json
{
  "type": "validator",
  "rules": ["status_code:200"]
}
```

**Режим Script (новое):**
```json
{
  "type": "validator",
  "scriptType": "javascript",
  "script": "var data = response.data; data && data.id != null"
}
```

### 2. FlowEditor.js
Обновлена панель свойств для отображения информации о скриптах:

**Было:**
```
Правила: 3 правил валидации
```

**Стало:**
```
Тип: Скрипт (javascript)
Скрипт: var data = response.data; data && data.id...
```

### 3. FlowBlock.js
Обновлено отображение validator блоков в рабочей области:

**Было:**
```
3 rules
```

**Стало:**
```
javascript скрипт  // для скриптов
3 правил           // для rules
```

### 4. RunResults.js
Уже готов к отображению ошибок из скриптов валидации:
- Показывает список ошибок из `validationResult.errors`
- Поддерживает массив строк с детальными сообщениями
- Отображает статус SUCCESS/FAILED для validator блоков

## Как использовать

### 1. Создать validator блок со скриптом

1. Открыть сценарий в редакторе
2. Нажать "Блок валидатора"
3. Нажать "Настроить детали блока"
4. Переключиться на "Скрипт (Script)"
5. Выбрать тип: JavaScript или Python
6. Написать код валидации
7. Сохранить

### 2. Редактировать существующий validator блок

1. Кликнуть на validator блок
2. Нажать "Настроить детали блока"
3. Переключиться между "Правила" и "Скрипт"
4. Внести изменения
5. Сохранить

### 3. Просмотр результатов

После запуска сценария:
- Request блоки показывают HTTP статус и response
- Validator блоки показывают SUCCESS/FAILED
- Ошибки валидации отображаются списком под блоком
- Детальные сообщения из `errors` массива

## Примеры скриптов

### JavaScript - простая проверка
```javascript
// Проверить что ID существует
var data = response.data;
data && data.id != null
```

### JavaScript - с детальными ошибками
```javascript
var data = response.data;
var errors = [];

if (!data) {
    errors.push("Данные отсутствуют");
} else {
    if (!data.id) errors.push("ID отсутствует");
    if (!data.email) errors.push("Email отсутствует");
}

({
    isValid: errors.length === 0,
    errors: errors
});
```

### JavaScript - с использованием контекста
```javascript
// Проверить что email совпадает с ожидаемым
var userData = response.data;
var expectedEmail = context.email;

({
    isValid: userData.email === expectedEmail,
    errors: userData.email === expectedEmail ? [] : ["Email не совпадает"]
});
```

### Python - простая проверка
```python
# Проверить наличие данных
data = response.get('data', {})
result = data and data.get('id') is not None
```

### Python - с детальными ошибками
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

result = {
    'isValid': len(errors) == 0,
    'errors': errors if errors else None
}
```

## Доступные переменные в скриптах

### JavaScript
- `response` - ответ от API (объект)
- `statusCode` - HTTP код ответа (число)
- `context` - переменные из предыдущих запросов (объект)

### Python
- `response` - ответ от API (dict)
- `status_code` - HTTP код ответа (int)
- `context` - переменные из предыдущих запросов (dict)

## UI компоненты

### Переключатель типа валидации
```jsx
<Button variant={validationMode === 'rules' ? 'primary' : 'outline'}>
  Правила (Rules)
</Button>
<Button variant={validationMode === 'script' ? 'primary' : 'outline'}>
  Скрипт (Script)
</Button>
```

### Редактор скрипта
```jsx
<textarea
  value={formData.script}
  onChange={(e) => setFormData(prev => ({ ...prev, script: e.target.value }))}
  className="w-full h-64 px-4 py-2 border rounded-lg font-mono text-sm"
  placeholder={/* примеры кода */}
/>
```

### Выбор типа скрипта
```jsx
<select value={formData.scriptType}>
  <option value="javascript">JavaScript</option>
  <option value="python">Python</option>
</select>
```

## Отображение в UI

### Рабочая область (FlowEditor)
```
┌────────────────────────────┐
│ #2  Проверить создание     │
│ [CheckCircle icon]         │
│ javascript скрипт          │  ← Показывает тип скрипта
└────────────────────────────┘
```

### Панель свойств
```
Тип: Скрипт (javascript)
Скрипт: var data = response.data; data && data...
```

### Результаты выполнения
```
┌──────────────────────────────────┐
│ Block #2  block-2  [Validator]   │
│ ✓ Success                         │
│                                   │
│ Validation Rules: ✅              │
│ All checks passed ✅              │
└──────────────────────────────────┘
```

При ошибках:
```
┌──────────────────────────────────┐
│ Block #2  block-2  [Validator]   │
│ ✗ Failed                          │
│                                   │
│ Validation Rules: ❌              │
│ Validation failed ❌              │
│ • ID отсутствует                 │
│ • Email не совпадает             │
└──────────────────────────────────┘
```

## Преимущества

✅ **Визуальное различие** - скрипты и rules отображаются по-разному
✅ **Удобное редактирование** - большая текстовая область с подсказками
✅ **Переключение типа** - можно легко переключаться между rules и script
✅ **Placeholder с примерами** - помогает начать писать скрипт
✅ **Выбор языка** - JavaScript или Python по предпочтению
✅ **Детальные ошибки** - массив ошибок отображается списком
✅ **Обратная совместимость** - старые блоки с rules продолжают работать

## Следующие шаги (опционально)

### Будущие улучшения:
1. **Редактор кода** - Monaco Editor для подсветки синтаксиса
2. **Автодополнение** - IntelliSense для доступных переменных
3. **Валидация синтаксиса** - проверка перед сохранением
4. **Шаблоны скриптов** - готовые примеры для частых задач
5. **Дебаггер** - возможность тестировать скрипт на реальных данных
6. **История изменений** - версионирование скриптов
