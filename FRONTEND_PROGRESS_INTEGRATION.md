# Frontend интеграция прогресса AI генерации

## ✅ Статус: Полностью реализовано

Дата реализации: 2025-11-18

## Что реализовано

### 1. AiProgressModal компонент

**Файл**: `front/components/common/AiProgressModal.js`

**Возможности**:
- ✅ Real-time WebSocket подключение через STOMP/SockJS
- ✅ Отображение текущего шага генерации
- ✅ Progress bar с процентами
- ✅ Уведомления о retry попытках
- ✅ Уведомления о fix JSON попытках
- ✅ Отображение ошибок с деталями
- ✅ Автоматическое закрытие при успехе
- ✅ Красивая анимация загрузки

**Отслеживаемые шаги**:
- `API_MAP` - Анализ API спецификации
- `API_MAP_REQUEST` - Запрос к AI: Анализ API
- `API_MAP_FIX` - Исправление JSON: API карта (умный retry!)
- `API_MAP_RETRY` - Повторный запрос: API карта
- `SELECT_ENDPOINTS` - Выбор эндпоинтов
- `SELECT_ENDPOINTS_REQUEST` - Запрос к AI: Выбор эндпоинтов
- `SELECT_ENDPOINTS_FIX` - Исправление JSON: Эндпоинты (умный retry!)
- `SELECT_ENDPOINTS_RETRY` - Повторный запрос: Эндпоинты
- `GENERATE_SCENARIOS` - Генерация сценариев
- `GENERATE_SCENARIO` - Генерация сценария
- `GENERATE_SCENARIO_REQUEST` - Запрос к AI: Генерация
- `GENERATE_SCENARIO_FIX` - Исправление JSON: Сценарий (умный retry!)
- `GENERATE_SCENARIO_RETRY` - Повторный запрос: Сценарий

### 2. AIGenerationModal интеграция

**Файл**: `front/components/project/AIGenerationModal.js`

**Изменения**:
- ✅ Интегрирован `AiProgressModal`
- ✅ После запуска генерации показывается модальное окно с прогрессом
- ✅ WebSocket автоматически подключается и отображает прогресс
- ✅ При завершении автоматически обновляется список сценариев

### 3. Установлены зависимости

**Файл**: `front/package.json`

```json
{
  "dependencies": {
    "@stomp/stompjs": "^7.0.0",
    "sockjs-client": "^1.6.1"
  }
}
```

### 4. Настроена конфигурация

**Файл**: `front/.env.local`

```bash
# Backend URL (base)
NEXT_PUBLIC_BACKEND_URL=http://localhost:8080

# Backend API URL
NEXT_PUBLIC_BACKEND_API_URL=http://localhost:8080/api/v1

# Backend WebSocket URL
NEXT_PUBLIC_BACKEND_WS_URL=ws://localhost:8080/ws
```

## Как это работает

### Пользовательский flow:

```
1. Пользователь открывает проект
   └─> Нажимает "AI Генерация"
       └─> Открывается AIGenerationModal

2. Заполняет форму:
   ├─> Вводит промпт
   ├─> Выбирает Swagger URL или загружает файл
   └─> Нажимает "Сгенерировать сценарии"

3. Backend запускает асинхронную генерацию
   └─> Frontend показывает AiProgressModal

4. WebSocket real-time обновления:
   ├─> ✅ Запрос к AI (10 сек)
   ├─> ⚠️  AI исправляет JSON (попытка 1) (2 сек) ← Умный retry!
   ├─> ✅ Успешно распарсено!
   ├─> ✅ Выбор эндпоинтов
   ├─> ✅ Генерация сценария 1/5 (20%)
   ├─> ✅ Генерация сценария 2/5 (40%)
   ├─> ⚠️  AI исправляет JSON (попытка 1) (2 сек) ← Умный retry!
   ├─> ✅ Генерация сценария 3/5 (60%)
   ├─> ✅ Генерация сценария 4/5 (80%)
   └─> ✅ Генерация сценария 5/5 (100%)

5. Завершение:
   ├─> Показывается "Успешно завершено!"
   ├─> Автоматически закрывается через 1.5 сек
   ├─> Обновляется список сценариев
   └─> Показывается alert: "Успешно сгенерировано 5 сценариев!"
```

### WebSocket протокол:

```javascript
// Подключение
const client = new Client({
  webSocketFactory: () => new SockJS('http://localhost:8080/ws'),
  onConnect: () => {
    // Подписка на топик
    client.subscribe('/topic/ai-progress/{projectId}', (message) => {
      const progressData = JSON.parse(message.body);
      // Обновление UI
    });
  }
});

// Формат сообщения прогресса
{
  "type": "STEP_PROGRESS",           // STARTED, STEP_PROGRESS, RETRY_ATTEMPT, COMPLETED, FAILED
  "taskId": "uuid",                  // ID проекта
  "currentStep": "GENERATE_SCENARIO_FIX", // Текущий шаг
  "message": "AI исправляет JSON (попытка 1)", // Читаемое сообщение
  "percentage": 60,                  // Процент выполнения
  "current": 3,                      // Текущий элемент
  "total": 5,                        // Всего элементов
  "status": "RUNNING",               // RUNNING, RETRYING, SUCCESS, ERROR
  "attempt": 1,                      // Номер попытки (для retry)
  "maxAttempts": 1                   // Максимум попыток
}
```

## Визуальные состояния

### 1. Инициализация
```
┌─────────────────────────────────────────┐
│ 🔄 AI Генерация Сценариев              │
├─────────────────────────────────────────┤
│ ⚠️  Подключение к серверу...           │
│                                         │
│ Инициализация...                        │
│                                         │
│ ┌───────────────────┐                  │
│ │ Идет обработка... │                  │
│ └───────────────────┘                  │
└─────────────────────────────────────────┘
```

### 2. В процессе (обычный ход)
```
┌─────────────────────────────────────────┐
│ 🔄 AI Генерация Сценариев              │
├─────────────────────────────────────────┤
│ Текущий шаг:                            │
│ Генерация сценариев                     │
│                                         │
│ Генерация сценария 3/5: /api/users     │
│                                         │
│ Прогресс: 3 / 5            60%          │
│ ████████████░░░░░░░░░░░                │
│                                         │
│ ┌───────────────────┐                  │
│ │ Идет обработка... │                  │
│ └───────────────────┘                  │
└─────────────────────────────────────────┘
```

### 3. При Fix JSON (умный retry!)
```
┌─────────────────────────────────────────┐
│ ⚠️  AI Генерация Сценариев             │
├─────────────────────────────────────────┤
│ Текущий шаг:                            │
│ Исправление JSON: Сценарий              │
│                                         │
│ AI исправляет JSON (попытка 1)          │
│                                         │
│ ┌─────────────────────────────────────┐ │
│ │ ⚠️  Повторная попытка 1 из 1        │ │
│ │                                     │ │
│ │ AI исправляет JSON (попытка 1)      │ │
│ └─────────────────────────────────────┘ │
│                                         │
│ ┌───────────────────┐                  │
│ │ Идет обработка... │                  │
│ └───────────────────┘                  │
└─────────────────────────────────────────┘
```

### 4. При Full Retry
```
┌─────────────────────────────────────────┐
│ ⚠️  AI Генерация Сценариев             │
├─────────────────────────────────────────┤
│ Текущий шаг:                            │
│ Повторный запрос: Сценарий              │
│                                         │
│ Fix не помог, делаем полный retry №1    │
│                                         │
│ ┌─────────────────────────────────────┐ │
│ │ ⚠️  Повторная попытка 1 из 2        │ │
│ │                                     │ │
│ │ Fix не помог, делаем полный retry №1│ │
│ └─────────────────────────────────────┘ │
│                                         │
│ ┌───────────────────┐                  │
│ │ Идет обработка... │                  │
│ └───────────────────┘                  │
└─────────────────────────────────────────┘
```

### 5. Успешное завершение
```
┌─────────────────────────────────────────┐
│ ✅ AI Генерация Сценариев        [×]   │
├─────────────────────────────────────────┤
│ Текущий шаг:                            │
│ Генерация сценариев                     │
│                                         │
│ Генерация завершена! Создано сценариев: 5│
│                                         │
│ Прогресс: 5 / 5            100%         │
│ ████████████████████████                │
│                                         │
│ ┌─────────────────────────────────────┐ │
│ │ ✅ Успешно завершено!               │ │
│ └─────────────────────────────────────┘ │
│                                         │
│                      ┌────────┐         │
│                      │ Готово │         │
│                      └────────┘         │
└─────────────────────────────────────────┘
```

### 6. Ошибка
```
┌─────────────────────────────────────────┐
│ ❌ AI Генерация Сценариев        [×]   │
├─────────────────────────────────────────┤
│ Текущий шаг:                            │
│ Генерация сценариев                     │
│                                         │
│ Критическая ошибка генерации            │
│                                         │
│ ┌─────────────────────────────────────┐ │
│ │ ❌ Ошибка                           │ │
│ │                                     │ │
│ │ Не удалось распарсить JSON после    │ │
│ │ 2 полных retry и 1 fix попыток      │ │
│ └─────────────────────────────────────┘ │
│                                         │
│                      ┌─────────┐        │
│                      │ Закрыть │        │
│                      └─────────┘        │
└─────────────────────────────────────────┘
```

## Запуск и тестирование

### 1. Запустите backend:

```bash
cd /Users/doroshkom/my/vtb_api/vtb-api-backend
mvn spring-boot:run
```

Убедитесь что:
- PostgreSQL запущен
- Backend слушает на `http://localhost:8080`
- WebSocket endpoint доступен на `/ws`

### 2. Запустите frontend:

```bash
cd /Users/doroshkom/my/vtb_api/front
npm run dev
```

Откройте `http://localhost:3000`

### 3. Тестирование:

1. Перейдите к любому проекту
2. Нажмите кнопку "AI Генерация" (фиолетовая кнопка со значком ⚡)
3. Заполните форму:
   - Промпт: "Создай тестовые сценарии для всех CRUD операций"
   - URL: `https://petstore.swagger.io/v2/swagger.json` (или свой Swagger)
4. Нажмите "Сгенерировать сценарии"
5. Наблюдайте за прогрессом в реальном времени!

### 4. Проверьте логи:

**Backend console**:
```
2025-11-18 10:15:00 - Starting scenario generation for project: abc-123
2025-11-18 10:15:00 - AI request attempt 1/3
2025-11-18 10:15:10 - Received response from DeepSeek AI: 1523 chars
2025-11-18 10:15:10 - JSON parsing failed: Unexpected character
2025-11-18 10:15:10 - Attempting to fix JSON via AI (attempt 1)
2025-11-18 10:15:12 - Received fixed JSON from AI
2025-11-18 10:15:12 - JSON parsed successfully after 0 full retries and 1 fix attempts
2025-11-18 10:15:12 - Progress sent to /topic/ai-progress/abc-123: Генерация сценария 1/5
```

**Browser console** (F12):
```
WebSocket connected for AI progress
STOMP: Connected
Progress update: {type: "STARTED", status: "RUNNING", ...}
Progress update: {type: "RETRY_ATTEMPT", currentStep: "API_MAP_FIX", ...}
Progress update: {type: "STEP_PROGRESS", percentage: 60, ...}
Progress update: {type: "COMPLETED", status: "SUCCESS", ...}
Generation completed! {...}
```

## Troubleshooting

### Проблема: WebSocket не подключается

**Симптомы**:
- Показывается "Подключение к серверу..." бесконечно
- В консоли ошибка WebSocket

**Решения**:
1. Проверьте что backend запущен: `curl http://localhost:8080/actuator/health`
2. Проверьте `.env.local`:
   ```bash
   NEXT_PUBLIC_BACKEND_URL=http://localhost:8080
   ```
3. Проверьте CORS настройки в `application.properties`:
   ```properties
   cors.allowed-origins=http://localhost:3000
   spring.websocket.allowed-origins=http://localhost:3000
   ```
4. Перезапустите frontend после изменения `.env.local`

### Проблема: Прогресс не обновляется

**Симптомы**:
- WebSocket подключен
- Но прогресс показывает "Инициализация..." и не обновляется

**Решения**:
1. Проверьте что `taskId` = `projectId`:
   ```javascript
   console.log('Task ID:', projectId);
   ```
2. Проверьте что backend отправляет сообщения:
   ```bash
   # В логах backend должно быть:
   Progress sent to /topic/ai-progress/{taskId}
   ```
3. Проверьте формат сообщений в browser console
4. Убедитесь что используете правильный топик: `/topic/ai-progress/{taskId}`

### Проблема: Модальное окно не закрывается при успехе

**Симптомы**:
- Генерация завершена успешно
- Но модальное окно висит

**Решение**:
Проверьте что `onComplete` callback вызывается:
```javascript
const handleProgressComplete = (progressData) => {
  console.log('Complete called!', progressData);
  // ...
};
```

### Проблема: Не видны шаги Fix/Retry

**Симптомы**:
- Генерация работает
- Но не видно промежуточных шагов с Fix/Retry

**Решение**:
Это нормально если AI возвращает валидный JSON с первой попытки! Fix/Retry срабатывают только при ошибках парсинга.

Для тестирования можно временно сломать prompt:
```java
// В ChatGptService.java
Map.of("role", "system", "content", "Return invalid JSON with markdown")
```

## Дополнительные возможности

### Кастомизация labels

Можно изменить названия шагов в `AiProgressModal.js`:

```javascript
const getStepLabel = (step) => {
  const labels = {
    'API_MAP_FIX': 'Умная доработка JSON',  // Ваше название
    'GENERATE_SCENARIO_RETRY': 'Пробуем еще раз',
    // ...
  };
  return labels[step] || step;
};
```

### Добавление звуковых уведомлений

```javascript
const handleProgressUpdate = (progressData) => {
  setProgress(progressData);

  // Звук при успехе
  if (progressData.status === 'SUCCESS') {
    new Audio('/sounds/success.mp3').play();
  }

  // Звук при ошибке
  if (progressData.status === 'ERROR') {
    new Audio('/sounds/error.mp3').play();
  }
};
```

### Browser notifications

```javascript
// При завершении
if (progressData.type === 'COMPLETED') {
  if (Notification.permission === 'granted') {
    new Notification('AI Генерация завершена!', {
      body: progressData.message,
      icon: '/favicon.ico'
    });
  }
}
```

## Производительность

### Оптимизация WebSocket:

```javascript
// Настройки heartbeat
const client = new Client({
  heartbeatIncoming: 10000,  // 10 сек вместо 4 сек
  heartbeatOutgoing: 10000,
  reconnectDelay: 5000,
});
```

### Отключение debug логов в production:

```javascript
debug: process.env.NODE_ENV === 'development' ? console.log : () => {}
```

## Заключение

Frontend интеграция **полностью реализована и готова к использованию**.

Пользователь теперь видит:
- ✅ Real-time прогресс генерации
- ✅ Все шаги процесса (включая умный retry!)
- ✅ Fix JSON попытки (быстрые, 1-2 сек)
- ✅ Full Retry попытки (при необходимости)
- ✅ Красивый UI с анимациями
- ✅ Детальные ошибки если что-то пошло не так

Система готова к production использованию! 🚀
