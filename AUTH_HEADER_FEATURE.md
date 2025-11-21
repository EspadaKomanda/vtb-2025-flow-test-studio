# Функция: Authorization Header для AI генерации

## Проблема

При генерации тестовых сценариев для API, которые требуют авторизацию, приходилось вручную добавлять authorization headers ко всем request блокам после генерации.

## Решение

Добавлена возможность указать authorization header (название и значение) при AI генерации. Этот header будет автоматически добавлен ко всем request блокам в сгенерированных сценариях.

## Изменения

### Frontend: AIGenerationModal.js

#### 1. Добавлены состояния

```javascript
const [authHeader, setAuthHeader] = useState(''); // Значение header
const [authHeaderName, setAuthHeaderName] = useState('Authorization'); // Название header (по умолчанию "Authorization")
```

#### 2. Добавлен UI блок

```javascript
{/* Authorization Header */}
<div>
  <label>Authorization Header (опционально)</label>
  <p className="text-xs text-gray-500 mb-3">
    Если тестируемое API требует авторизацию, укажите header для аутентификации.
    Он будет добавлен ко всем запросам в сгенерированных сценариях.
  </p>

  {/* Название header */}
  <input
    type="text"
    value={authHeaderName}
    onChange={(e) => setAuthHeaderName(e.target.value)}
    placeholder="Authorization"
  />
  <p className="text-xs text-gray-500">
    Например: Authorization, X-API-Key, X-Auth-Token
  </p>

  {/* Значение header */}
  <input
    type="text"
    value={authHeader}
    onChange={(e) => setAuthHeader(e.target.value)}
    placeholder="Bearer YOUR_TOKEN_HERE"
  />
  <p className="text-xs text-gray-500">
    Например: Bearer eyJhbGc..., api_key_12345
  </p>
</div>
```

#### 3. Передача в API

```javascript
await aiService.generateScenarios({
  projectId: projectId,
  apiSpec: apiSpec,
  additionalInstructions: prompt || null,
  scenariosCount: parseInt(scenariosCount, 10),
  authHeaderName: authHeaderName || null,    // ← Новое поле
  authHeaderValue: authHeader || null,        // ← Новое поле
});
```

### Backend: GenerateScenarioRequestDto.java

Добавлены два новых поля:

```java
/**
 * Название header для авторизации (например: "Authorization", "X-API-Key")
 */
private String authHeaderName;

/**
 * Значение header для авторизации (например: "Bearer token")
 */
private String authHeaderValue;
```

### Backend: AiScenarioGeneratorService.java

#### 1. Передача параметров в метод генерации

```java
ScenarioDto scenario = generateScenarioForEndpointWithProgress(
    request.getProjectId(),
    endpoint,
    request.getAdditionalInstructions(),
    request.getAuthHeaderName(),      // ← Новый параметр
    request.getAuthHeaderValue(),     // ← Новый параметр
    taskId
);
```

#### 2. Автоматическое добавление header к блокам

После генерации блоков AI, код автоматически добавляет authorization header ко всем request блокам:

```java
// Добавляем authorization header ко всем request блокам, если он указан
if ("request".equalsIgnoreCase(block.getType()) &&
    authHeaderName != null && !authHeaderName.trim().isEmpty() &&
    authHeaderValue != null && !authHeaderValue.trim().isEmpty()) {

    // Создаём headers если их нет
    if (block.getHeaders() == null) {
        block.setHeaders(new HashMap<>());
    }

    // Добавляем authorization header
    block.getHeaders().put(authHeaderName, authHeaderValue);
    log.debug("Added auth header '{}' to block '{}'", authHeaderName, block.getId());
}
```

### Backend: PromptTemplateService.java

Обновлён метод `getGenerateScenarioPrompt` для принятия параметров авторизации:

```java
public String getGenerateScenarioPrompt(String endpoint, String additionalInstructions,
                                       String authHeaderName, String authHeaderValue) {
    // Формируем инструкции по authorization header
    String authInstructions = "";
    if (authHeaderName != null && !authHeaderName.trim().isEmpty() &&
        authHeaderValue != null && !authHeaderValue.trim().isEmpty()) {
        authInstructions = String.format(
            "\n\n==== AUTHORIZATION HEADER ====\n" +
            "Добавь следующий header ко ВСЕМ request блокам:\n" +
            "\"%s\": \"%s\"\n\n" +
            "ВАЖНО: Этот header должен быть добавлен в поле \"headers\" КАЖДОГО request блока!",
            authHeaderName, authHeaderValue
        );
    }

    return fillTemplate("generate_scenario.txt", Map.of(
        "endpoint", endpoint != null ? endpoint : "{}",
        "additional_instructions", (additionalInstructions != null ? additionalInstructions : "Нет дополнительных инструкций") + authInstructions
    ));
}
```

### Backend: generate_scenario.txt

Добавлены инструкции и примеры по использованию authorization headers:

```
3. **Заголовки**:
   - Content-Type: application/json для POST/PUT/PATCH
   - Authorization headers: Если в дополнительных инструкциях указан authorization header - добавь его ко ВСЕМ request блокам
   - ВАЖНО: Authorization header должен быть в КАЖДОМ request блоке, если он указан в инструкциях

   **Пример с authorization header:**
   Если в инструкциях указано:
   - Header name: "Authorization"
   - Header value: "Bearer token123"

   То КАЖДЫЙ request блок должен выглядеть так:
   {
     "type": "request",
     "method": "POST",
     "url": "/api/v1/mock/users",
     "headers": {
       "Content-Type": "application/json",
       "Authorization": "Bearer token123"
     }
   }
```

## Использование

### 1. Открыть модальное окно AI генерации

В проекте нажать "Generate with AI"

### 2. Заполнить форму

- **Промпт**: "Создай сценарии для тестирования API"
- **Количество сценариев**: 5
- **Authorization Header (опционально)**:
  - **Название header**: `Authorization` (или `X-API-Key`, `X-Auth-Token`, и т.д.)
  - **Значение header**: `Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...`
- **Источник Swagger**: URL или Файл
- **Swagger URL/Файл**: указать источник API спецификации

### 3. Нажать "Сгенерировать"

AI сгенерирует сценарии, и authorization header будет автоматически добавлен ко всем request блокам.

## UI компонент

### Расположение в форме:

```
┌─────────────────────────────────────┐
│  Промпт для генерации *             │
│  [textarea]                         │
│                                     │
│  Количество сценариев *             │
│  [5] ▼                              │
│                                     │
│  Authorization Header (опционально) │ ← НОВОЕ
│  Если тестируемое API требует...   │
│                                     │
│  Название header                    │
│  [Authorization]                    │
│  Например: Authorization, X-API-Key │
│                                     │
│  Значение header                    │
│  [Bearer YOUR_TOKEN_HERE]           │
│  Например: Bearer eyJhbGc...        │
│                                     │
│  Источник Swagger спецификации *   │
│  [ URL ] [ Файл ]                   │
└─────────────────────────────────────┘
```

## Примеры использования

### Пример 1: Bearer Token

**Ввод:**
- Header name: `Authorization`
- Header value: `Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjM0NTY3ODkwIn0...`

**Результат в сгенерированном сценарии:**
```json
{
  "type": "request",
  "method": "POST",
  "url": "/api/v1/users",
  "headers": {
    "Content-Type": "application/json",
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjM0NTY3ODkwIn0..."
  },
  "payload": {...}
}
```

### Пример 2: API Key

**Ввод:**
- Header name: `X-API-Key`
- Header value: `secret_key_12345678`

**Результат:**
```json
{
  "type": "request",
  "method": "GET",
  "url": "/api/v1/users",
  "headers": {
    "X-API-Key": "secret_key_12345678"
  }
}
```

### Пример 3: Custom Auth Token

**Ввод:**
- Header name: `X-Auth-Token`
- Header value: `abc123def456ghi789`

**Результат:**
```json
{
  "type": "request",
  "method": "PUT",
  "url": "/api/v1/users/{id}",
  "headers": {
    "Content-Type": "application/json",
    "X-Auth-Token": "abc123def456ghi789"
  },
  "payload": {...}
}
```

## Механизм работы

### Двойная защита

Реализована двойная защита для гарантии добавления header:

1. **AI инструкции** - В промпте AI получает явные инструкции добавить header ко всем request блокам
2. **Backend постобработка** - После генерации, backend код автоматически добавляет header ко всем request блокам

Это гарантирует, что даже если AI "забудет" добавить header, backend код его добавит.

### Логика добавления

```java
// Проверяем что:
// 1. Блок имеет тип "request"
// 2. Указано название header
// 3. Указано значение header
if ("request".equalsIgnoreCase(block.getType()) &&
    authHeaderName != null && !authHeaderName.trim().isEmpty() &&
    authHeaderValue != null && !authHeaderValue.trim().isEmpty()) {

    // Добавляем header
    block.getHeaders().put(authHeaderName, authHeaderValue);
}
```

## Преимущества

✅ **Автоматизация** - Не нужно вручную добавлять headers после генерации
✅ **Гибкость** - Поддержка любых типов authorization headers (Bearer, API Key, Custom)
✅ **Двойная гарантия** - AI + backend обработка = header точно будет добавлен
✅ **Опциональность** - Поля необязательные, можно не заполнять если авторизация не нужна
✅ **Удобство** - Простой UI с подсказками и примерами

## Кейсы использования

### Тестирование защищённых API

API требует Bearer Token для всех операций:
- Укажите `Authorization` / `Bearer <token>`
- Все сгенерированные запросы будут авторизованы

### Тестирование API с API ключами

API использует X-API-Key:
- Укажите `X-API-Key` / `your_api_key_here`
- Все запросы будут содержать ключ

### Тестирование корпоративных API

Корпоративный API с кастомным auth:
- Укажите `X-Auth-Token` / `company_token_123`
- Все запросы будут иметь корпоративный токен

## Ограничения

- Header добавляется ко ВСЕМ request блокам в сценарии
- Нельзя указать разные headers для разных блоков (для этого нужно редактировать после генерации)
- Значение header передаётся как есть (без дополнительного кодирования)

## Тестирование

### 1. Запустить backend

```bash
cd /Users/doroshkom/my/vtb_api/vtb-api-backend
mvn spring-boot:run
```

### 2. Запустить frontend

```bash
cd /Users/doroshkom/my/vtb_api/front
npm run dev
```

### 3. Открыть проект

http://localhost:3000/projects/{project-id}

### 4. Нажать "Generate with AI"

### 5. Заполнить форму с authorization header

- **Header name**: `Authorization`
- **Header value**: `Bearer test_token_12345`

### 6. Сгенерировать сценарии

### 7. Проверить сгенерированные блоки

Открыть любой сценарий → выбрать request блок → проверить что в headers есть:
```json
{
  "Content-Type": "application/json",
  "Authorization": "Bearer test_token_12345"
}
```

## Измененные файлы

### Frontend:
- `/Users/doroshkom/my/vtb_api/front/components/project/AIGenerationModal.js`
  - Добавлены состояния `authHeader` и `authHeaderName`
  - Добавлен UI блок для ввода header name и value
  - Обновлен вызов API для передачи auth параметров

### Backend:
- `/Users/doroshkom/my/vtb_api/vtb-api-backend/src/main/java/ru/vtb/apitest/ai/dto/GenerateScenarioRequestDto.java`
  - Добавлены поля `authHeaderName` и `authHeaderValue`

- `/Users/doroshkom/my/vtb_api/vtb-api-backend/src/main/java/ru/vtb/apitest/ai/service/AiScenarioGeneratorService.java`
  - Обновлён метод `generateScenarioForEndpointWithProgress` для принятия auth параметров
  - Добавлена логика автоматического добавления header к request блокам

- `/Users/doroshkom/my/vtb_api/vtb-api-backend/src/main/java/ru/vtb/apitest/ai/service/PromptTemplateService.java`
  - Обновлён метод `getGenerateScenarioPrompt` для формирования auth инструкций

- `/Users/doroshkom/my/vtb_api/vtb-api-backend/src/main/resources/templates/generate_scenario.txt`
  - Добавлены инструкции по использованию authorization headers
  - Добавлены примеры с Bearer Token и Custom API Key

## Итоги

✅ Frontend обновлён с полями для authorization header
✅ Backend принимает и обрабатывает auth параметры
✅ AI получает инструкции добавлять headers
✅ Backend гарантирует добавление headers ко всем request блокам
✅ Работает с любыми типами authorization (Bearer, API Key, Custom)
✅ Полностью опциональная функция

**Результат:** Автоматическое добавление authorization headers ко всем request блокам при AI генерации!
