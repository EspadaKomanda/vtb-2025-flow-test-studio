# Руководство по отладке Frontend прогресса

## Проблема: Данные приходят, но не отображаются

### Что было исправлено:

1. ✅ **Синтаксическая ошибка** в AiProgressModal.js (строка 263)
2. ✅ **Z-index конфликт** - AiProgressModal теперь имеет z-[100]
3. ✅ **Логика отображения** - AIGenerationModal скрывается когда показывается прогресс
4. ✅ **Добавлены отладочные логи** - с emoji для лучшей читаемости

## Пошаговая отладка

### Шаг 1: Откройте консоль браузера (F12)

Убедитесь, что вы видите следующие логи:

#### При монтировании компонента:
```
🚀 AiProgressModal mounted with taskId: abc-123-456-...
🔌 Connecting to WebSocket: http://localhost:8080/ws
🎯 Task ID: abc-123-456-...
📍 Subscribing to topic: /topic/ai-progress/abc-123-456-...
```

#### При подключении WebSocket:
```
STOMP: Opening Web Socket...
STOMP: Web Socket Opened...
STOMP: >>> CONNECT
STOMP: <<< CONNECTED
✅ STOMP connected for AI progress
✅ Subscribed to progress topic: [Subscription object]
```

#### При получении сообщений:
```
📨 Received WebSocket message: {frame: ...}
📊 Progress update: {type: "STEP_PROGRESS", status: "RUNNING", ...}
Current state: {
  type: "STEP_PROGRESS",
  status: "RUNNING",
  currentStep: "API_MAP",
  message: "Анализ OpenAPI спецификации",
  percentage: 0
}
```

#### При каждом рендере:
```
🔄 Rendering AiProgressModal, taskId: abc-123-456-...
📡 Connection status: true
📋 Current progress: {type: "STEP_PROGRESS", status: "RUNNING", ...}
```

### Шаг 2: Проверьте Backend

#### В логах backend должно быть:

```bash
2025-11-18 10:15:00 - Starting scenario generation for project: abc-123-456-...
2025-11-18 10:15:00 - Progress sent to /topic/ai-progress/abc-123-456-...: Начинается генерация сценариев
2025-11-18 10:15:05 - Progress sent to /topic/ai-progress/abc-123-456-...: Анализ OpenAPI спецификации
2025-11-18 10:15:10 - Progress sent to /topic/ai-progress/abc-123-456-...: Генерация сценария 1/5
```

#### Проверьте что backend запущен:

```bash
curl http://localhost:8080/actuator/health
# Должен вернуть: {"status":"UP"}
```

#### Проверьте WebSocket endpoint:

```bash
curl http://localhost:8080/ws
# Должен вернуть HTML страницу с iframe (это нормально для SockJS)
```

### Шаг 3: Проверьте модальное окно

#### Откройте DevTools → Elements

Найдите элемент с классом `z-[100]`:

```html
<div class="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-[100]">
  <div class="bg-white rounded-lg shadow-xl max-w-lg w-full mx-4 p-6">
    <div class="flex items-center justify-between mb-6">
      <h3 class="text-lg font-semibold flex items-center gap-2">
        <!-- Иконка spinner -->
        <span>AI Генерация Сценариев</span>
      </h3>
    </div>

    <!-- Текущий шаг -->
    <div class="mb-4">
      <div class="text-sm font-medium text-gray-500 mb-1">Текущий шаг:</div>
      <div class="text-base font-semibold text-gray-900">
        Инициализация
      </div>
    </div>

    <!-- Сообщение -->
    <div class="mb-4">
      <p class="text-gray-700">Подключение к серверу и инициализация...</p>
    </div>
  </div>
</div>
```

### Шаг 4: Проверьте Network

#### В DevTools → Network → WS (WebSocket)

Должны видеть:

1. **Подключение к** `ws/xxx/websocket`
2. **STOMP frames:**
   - `CONNECT` (отправлено)
   - `CONNECTED` (получено)
   - `SUBSCRIBE` к `/topic/ai-progress/...` (отправлено)
   - `MESSAGE` frames с прогрессом (получены)

#### Пример MESSAGE frame:

```json
{
  "type": "STEP_PROGRESS",
  "taskId": "abc-123-456-...",
  "currentStep": "API_MAP",
  "message": "Анализ OpenAPI спецификации",
  "percentage": 0,
  "status": "RUNNING"
}
```

## Частые проблемы и решения

### ❌ Проблема: WebSocket не подключается

**Симптомы:**
```
🔌 Connecting to WebSocket: http://localhost:8080/ws
STOMP: Opening Web Socket...
❌ WebSocket connection failed
```

**Решения:**

1. **Backend не запущен:**
   ```bash
   cd vtb-api-backend
   mvn spring-boot:run
   ```

2. **Неправильный URL в .env.local:**
   ```bash
   # Проверьте /Users/doroshkom/my/vtb_api/front/.env.local
   NEXT_PUBLIC_BACKEND_URL=http://localhost:8080
   ```

3. **CORS проблема:**
   ```properties
   # В application.properties должно быть:
   cors.allowed-origins=http://localhost:3000
   spring.websocket.allowed-origins=http://localhost:3000
   ```

4. **Перезапустите frontend после изменения .env:**
   ```bash
   # Ctrl+C и затем
   npm run dev
   ```

### ❌ Проблема: WebSocket подключается, но сообщения не приходят

**Симптомы:**
```
✅ STOMP connected for AI progress
✅ Subscribed to progress topic: [Subscription]
# Но дальше ничего не происходит
```

**Решения:**

1. **Проверьте taskId:**
   ```javascript
   // В консоли должно быть:
   🎯 Task ID: abc-123-456-...
   📍 Subscribing to topic: /topic/ai-progress/abc-123-456-...
   ```

2. **Проверьте что backend отправляет на правильный топик:**
   ```java
   // В AiScenarioGeneratorService.java
   String taskId = request.getProjectId().toString();
   String topic = "/topic/ai-progress/" + taskId;
   messagingTemplate.convertAndSend(topic, progress);
   ```

3. **Проверьте логи backend:**
   ```bash
   # Должно быть:
   Progress sent to /topic/ai-progress/abc-123-456-...
   ```

4. **Убедитесь что генерация действительно запущена:**
   ```bash
   # Проверьте в логах backend:
   Starting scenario generation for project: abc-123-456-...
   ```

### ❌ Проблема: Модальное окно не видно

**Симптомы:**
- В консоли все работает
- В Elements есть модальное окно
- Но на экране его не видно

**Решения:**

1. **Проверьте z-index:**
   ```html
   <!-- Должно быть z-[100] -->
   <div class="... z-[100]">
   ```

2. **Проверьте что AIGenerationModal скрыт:**
   ```javascript
   // В AIGenerationModal.js должно быть:
   if (showProgress) {
     return <AiProgressModal ... />;
   }
   ```

3. **Проверьте CSS:**
   ```bash
   # Убедитесь что Tailwind CSS компилируется правильно
   # Перезапустите dev server:
   npm run dev
   ```

### ❌ Проблема: Сообщения приходят, но UI не обновляется

**Симптомы:**
```
📊 Progress update: {...}
🔄 Rendering AiProgressModal, taskId: ...
📋 Current progress: {type: "STARTED", status: "RUNNING", message: "Инициализация..."}
# progress.message НЕ обновляется с новыми данными
```

**Решения:**

1. **Проверьте формат сообщений:**
   ```javascript
   // В handleProgressUpdate должно быть:
   setProgress(progressData); // progressData должен быть объектом
   ```

2. **Проверьте что setProgress вызывается:**
   ```javascript
   const handleProgressUpdate = (progressData) => {
     console.log('📊 Progress update:', progressData);
     setProgress(progressData); // <-- Это должно вызываться!
   };
   ```

3. **Проверьте React Developer Tools:**
   - Откройте React DevTools
   - Найдите AiProgressModal
   - Посмотрите на state "progress"
   - Он должен обновляться при получении сообщений

## Тестирование

### Простой тест без backend:

Добавьте в `AiProgressModal.js` временный код для тестирования:

```javascript
useEffect(() => {
  // Для тестирования - имитируем прогресс
  if (process.env.NODE_ENV === 'development') {
    setTimeout(() => {
      console.log('🧪 Test: Updating progress to API_MAP');
      setProgress({
        type: 'STEP_PROGRESS',
        status: 'RUNNING',
        currentStep: 'API_MAP',
        message: 'Тестовое сообщение: Анализ API',
        percentage: 25,
        current: 1,
        total: 4
      });
    }, 2000);

    setTimeout(() => {
      console.log('🧪 Test: Updating progress to COMPLETED');
      setProgress({
        type: 'COMPLETED',
        status: 'SUCCESS',
        currentStep: 'GENERATE_SCENARIOS',
        message: 'Генерация завершена! Создано сценариев: 5',
        percentage: 100,
        current: 5,
        total: 5
      });
    }, 4000);
  }
}, []);
```

Если UI обновляется с этими тестовыми данными - проблема в WebSocket/backend.
Если не обновляется - проблема в React рендеринге.

### Проверка backend отправки:

Временно добавьте в `AiScenarioGeneratorService.java`:

```java
private void sendProgress(AiProgressDto progress) {
    try {
        String topic = "/topic/ai-progress/" + progress.getTaskId();

        // ОТЛАДКА: логируем все поля
        log.info("=== SENDING PROGRESS ===");
        log.info("Topic: {}", topic);
        log.info("Type: {}", progress.getType());
        log.info("Status: {}", progress.getStatus());
        log.info("Message: {}", progress.getMessage());
        log.info("CurrentStep: {}", progress.getCurrentStep());
        log.info("Percentage: {}", progress.getPercentage());
        log.info("=======================");

        messagingTemplate.convertAndSend(topic, progress);
        log.debug("Progress sent successfully");
    } catch (Exception e) {
        log.error("Failed to send progress via WebSocket: {}", e.getMessage(), e);
    }
}
```

## Итоговый чеклист

- [ ] Backend запущен на `http://localhost:8080`
- [ ] Frontend запущен на `http://localhost:3000`
- [ ] `.env.local` содержит правильный `NEXT_PUBLIC_BACKEND_URL`
- [ ] В консоли видно "🚀 AiProgressModal mounted"
- [ ] В консоли видно "✅ STOMP connected"
- [ ] В консоли видно "✅ Subscribed to progress topic"
- [ ] В Network → WS видны STOMP frames
- [ ] В логах backend видно "Progress sent to /topic/ai-progress/..."
- [ ] В Elements видно модальное окно с `z-[100]`
- [ ] Модальное окно видно на экране
- [ ] При получении сообщений UI обновляется

## Что делать если ничего не помогло

1. **Перезапустите всё:**
   ```bash
   # Backend
   cd vtb-api-backend
   mvn clean spring-boot:run

   # Frontend (в другом терминале)
   cd front
   rm -rf .next
   npm run dev
   ```

2. **Проверьте версии зависимостей:**
   ```bash
   cd front
   npm list @stomp/stompjs sockjs-client
   # Должно быть:
   # @stomp/stompjs@7.0.0
   # sockjs-client@1.6.1
   ```

3. **Попробуйте другой браузер:**
   - Chrome DevTools имеет лучшую поддержку WebSocket отладки

4. **Отправьте скриншоты:**
   - Console
   - Network → WS tab
   - Elements (модальное окно)
   - Backend логи

## Полезные команды

```bash
# Проверить что backend работает
curl http://localhost:8080/actuator/health

# Проверить WebSocket endpoint
curl http://localhost:8080/ws

# Посмотреть логи backend в реальном времени
tail -f vtb-api-backend/logs/application.log

# Очистить npm cache
cd front
npm cache clean --force
rm -rf node_modules package-lock.json
npm install
```

Удачи с отладкой! 🚀
