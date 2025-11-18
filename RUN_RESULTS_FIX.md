# Исправление: Отображение результатов тестирования

## ✅ Проблема решена!

**Было:**
- Блоки с `status: "SUCCESS"` отображались как "Failed"
- Не было галочки SUCCESS в блоках
- Валидационные ошибки (`isValid: false`) интерпретировались как проваленный тест

**Стало:**
- Статус блока определяется по полю `status` (SUCCESS/FAILED)
- Галочка SUCCESS отображается для успешных запросов
- Валидационные предупреждения показываются отдельно с жёлтым цветом
- Поддержка camelCase и snake_case форматов данных

## Корень проблемы

Backend возвращает данные в **camelCase** формате:
```json
{
  "blockId": "block-1",
  "status": "SUCCESS",
  "validationResult": {
    "isValid": false,
    "errors": ["Отсутствует ожидаемое поле: body"]
  }
}
```

Frontend компоненты ожидали **snake_case** формат:
```json
{
  "block_id": "block-1",
  "status": "success",
  "validation_result": {
    "is_valid": false,
    "errors": ["..."]
  }
}
```

## Что было исправлено

### 1. `/front/components/run/RunResults.js`

**Главные изменения:**

#### a) Добавлена функция для извлечения полей с поддержкой обоих форматов:
```javascript
const getField = (obj, camelKey, snakeKey) => {
  return obj?.[camelKey] ?? obj?.[snakeKey];
};
```

#### b) Извлечение данных с поддержкой camelCase и snake_case:
```javascript
const blockId = getField(result, 'blockId', 'block_id');
const status = getField(result, 'status', 'status')?.toUpperCase();
const validationResult = getField(result, 'validationResult', 'validation_result');
```

#### c) Правильная логика определения статуса:
```javascript
// Статус блока основан на поле status, а не на validation
const isSuccess = status === 'SUCCESS';
```

**Было (строка 34):**
```javascript
{result.status === 'success' ? (  // ❌ Не работает с 'SUCCESS'
```

**Стало (строка 51):**
```javascript
{isSuccess ? (  // ✅ Работает с 'SUCCESS' и 'success'
```

#### d) Валидация отображается как предупреждение, а не ошибка:
```javascript
{validationResult && (
  <div>
    <div className="flex items-center gap-2 mb-2">
      <p className="text-sm font-medium text-gray-700">Validation:</p>
      {getField(validationResult, 'isValid', 'is_valid') ? (
        <FiCheck className="text-green-600" />
      ) : (
        <FiAlertTriangle className="text-yellow-600" />  // ⚠️ Жёлтый
      )}
    </div>
    <div className={clsx(
      'p-3 rounded-lg border',
      getField(validationResult, 'isValid', 'is_valid')
        ? 'bg-green-50 border-green-200'
        : 'bg-yellow-50 border-yellow-200'  // ⚠️ Жёлтый фон
    )}>
      <p>
        {getField(validationResult, 'isValid', 'is_valid')
          ? 'Valid'
          : 'Has Validation Warnings'}  // ⚠️ Предупреждение, не ошибка
      </p>
    </div>
  </div>
)}
```

#### e) Response отображает полный объект ответа:
```javascript
<pre className="text-xs text-gray-700 overflow-x-auto max-h-96">
  {JSON.stringify(response, null, 2)}
</pre>
```

### 2. `/front/components/run/RunProgress.js`

**Изменения:**

#### a) Нормализация статуса (поддержка UPPERCASE):
```javascript
// Нормализуем статус (поддержка UPPERCASE и lowercase)
const normalizedStatus = status?.toLowerCase() || '';

const getStatusIcon = () => {
  switch (normalizedStatus) {  // ✅ Использует нормализованный статус
    case 'running': return <FiLoader className="animate-spin" />;
    case 'completed': return <FiCheck />;
    case 'failed': return <FiX />;
    case 'paused': return <FiClock />;
    default: return <FiLoader />;
  }
};
```

**Было:**
```javascript
status === 'completed'  // ❌ Не работает с 'COMPLETED'
```

**Стало:**
```javascript
normalizedStatus === 'completed'  // ✅ Работает с 'COMPLETED' и 'completed'
```

#### b) Поддержка camelCase и snake_case для progress:
```javascript
{progress?.completedBlocks ?? progress?.completed_blocks ?? 0} /
{progress?.totalBlocks ?? progress?.total_blocks ?? 0}
```

### 3. `/front/app/runs/[id]/page.js`

**Изменения:**

#### a) Нормализация статуса в условиях:
```javascript
const status = currentRun.status?.toLowerCase();
if (status === 'completed' || status === 'failed' || status === 'stopped') {
  return;
}
```

#### b) Обновление условий для кнопок управления:
```javascript
{currentRun.status?.toLowerCase() === 'running' && (
  // Кнопки Pause и Stop
)}

{currentRun.status?.toLowerCase() === 'paused' && (
  // Кнопка Resume
)}
```

#### c) Поддержка обоих форматов в информации о запуске:
```javascript
<dd className="text-gray-900">
  {currentRun.scenarioName || currentRun.scenario_name ||
   currentRun.scenarioId || currentRun.scenario_id}
</dd>

<dd className="text-gray-900">
  {new Date(currentRun.startedAt || currentRun.started_at).toLocaleString()}
</dd>
```

## Семантика статусов

### Статус блока (`result.status`):
- **SUCCESS** ✅ - HTTP запрос выполнен успешно (код 2xx)
- **FAILED** ❌ - HTTP запрос провалился (код 4xx/5xx) или произошла ошибка

### Валидация (`validationResult.isValid`):
- **true** ✅ - Ответ соответствует ожидаемой схеме
- **false** ⚠️ - Ответ не соответствует ожидаемой схеме (предупреждение)

### Комбинации:

| status | isValid | Интерпретация | Отображение |
|--------|---------|---------------|-------------|
| SUCCESS | true | Запрос выполнен, схема валидна | ✅ Success (зелёный) + ✅ Validation (зелёный) |
| SUCCESS | false | Запрос выполнен, но схема отличается | ✅ Success (зелёный) + ⚠️ Validation Warnings (жёлтый) |
| FAILED | N/A | Запрос провалился | ❌ Failed (красный) + ошибка |

## Пример отображения

### Успешный блок с валидационным предупреждением:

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
│ Validation: ⚠️                        │
│ ┌────────────────────────────────────┐ │
│ │ ⚠️ Has Validation Warnings         │ │
│ │ • Отсутствует ожидаемое поле: body │ │
│ │ • Отсутствует ожидаемое поле:      │ │
│ │   statusCode                       │ │
│ └────────────────────────────────────┘ │
└────────────────────────────────────────┘
```

Теперь пользователь видит:
- ✅ **Запрос выполнен успешно** (зелёная галочка)
- ⚠️ **Есть предупреждения валидации** (жёлтый треугольник)
- Полный ответ сервера в разделе Response
- Конкретные предупреждения валидации

## Обратная совместимость

Компоненты поддерживают оба формата:
- **camelCase** (реальный backend): `blockId`, `isValid`, `scenarioName`
- **snake_case** (mock API): `block_id`, `is_valid`, `scenario_name`

Это обеспечивает плавный переход и работу с обоими источниками данных.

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

4. Создайте проект и сценарий

5. Запустите сценарий и перейдите к результатам

6. Проверьте:
   - ✅ Блоки с `status: "SUCCESS"` отображаются с зелёной галочкой
   - ⚠️ Валидационные предупреждения отображаются жёлтым цветом
   - 📊 Полный ответ виден в секции Response
   - 🎯 Статус запуска (completed/running) отображается правильно

## Итоги

✅ Исправлена логика определения статуса блока (теперь по полю `status`)
✅ Добавлена поддержка camelCase формата (от backend)
✅ Добавлена поддержка UPPERCASE статусов (SUCCESS, COMPLETED, FAILED)
✅ Валидационные ошибки теперь - предупреждения (жёлтый), а не ошибки (красный)
✅ Обратная совместимость с snake_case (для mock API)
✅ Успешные запросы теперь показывают зелёную галочку ✅

Попробуйте сейчас! 🚀
