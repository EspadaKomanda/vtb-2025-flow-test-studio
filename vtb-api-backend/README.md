# VTB API Test Backend

Backend для **Flow Test Studio** - платформы автоматизации API тестирования с визуальным редактором сценариев и AI-генерацией тестовых данных.

## 🚀 Технологический стек

- **Java 17**
- **Spring Boot 3.2.5**
- **Maven**
- **PostgreSQL 15**
- **Spring Data JPA** (с поддержкой JSONB)
- **Spring WebSocket** (STOMP)
- **WebFlux** для HTTP запросов
- **Lombok** для уменьшения boilerplate кода
- **MapStruct** для маппинга DTO
- **OpenAPI/Swagger** для документации API
- **ChatGPT API** для AI-генерации

## 📋 Требования

- Java 17+
- Maven 3.8+
- Docker & Docker Compose (для PostgreSQL)
- ChatGPT API Key (для AI функций)

## 🛠️ Установка и запуск

### 1. Клонирование репозитория

```bash
cd vtb-api-backend
```

### 2. Запуск PostgreSQL через Docker

```bash
docker-compose up -d
```

Это запустит:
- PostgreSQL на порту `5432`
- pgAdmin на порту `5050` (опционально, для управления БД)

**pgAdmin доступ:**
- URL: http://localhost:5050
- Email: admin@example.com
- Password: admin

### 3. Настройка переменных окружения

Создайте файл `.env` или экспортируйте переменные:

```bash
export DB_URL=jdbc:postgresql://localhost:5432/vtb_api_test
export DB_USER=postgres
export DB_PASSWORD=postgres
export CHATGPT_API_KEY=your-openai-api-key-here
export CORS_ORIGINS=http://localhost:3000
```

### 4. Сборка проекта

```bash
mvn clean install
```

### 5. Запуск приложения

```bash
mvn spring-boot:run
```

Или через JAR:

```bash
java -jar target/api-test-backend-0.0.1-SNAPSHOT.jar
```

Приложение запустится на **http://localhost:8080**

## 📚 API Документация

После запуска приложения документация доступна по адресам:

- **Swagger UI:** http://localhost:8080/swagger-ui.html
- **OpenAPI JSON:** http://localhost:8080/api-docs

## 🏗️ Архитектура проекта

```
src/main/java/ru/vtb/apitest/
├── VtbApiTestApplication.java       # Main класс
├── config/                          # Конфигурации
│   ├── WebConfig.java              # CORS, WebMVC
│   ├── WebSocketConfig.java        # WebSocket/STOMP
│   └── AsyncConfig.java            # Async execution
├── exception/                       # Глобальная обработка ошибок
│   ├── GlobalExceptionHandler.java
│   └── *Exception.java
├── util/                           # Утилиты
│   └── JsonUtil.java
├── project/                        # Project module
│   ├── controller/
│   ├── service/
│   ├── entity/
│   ├── dto/
│   ├── repository/
│   └── mapper/
├── scenario/                       # Scenario module
│   └── ...
├── run/                           # Run Engine module
│   ├── service/
│   │   ├── RunEngineService.java
│   │   └── HttpExecutorService.java
│   └── ...
├── validator/                     # Validator module
│   └── ...
└── ai/                           # AI Generator module
    ├── service/
    │   ├── AiGeneratorService.java
    │   ├── ChatGptService.java
    │   └── PromptTemplateService.java
    └── ...
```

## 📡 Основные API Endpoints

### Projects API (`/api/v1/projects`)

- `GET /api/v1/projects` - Получить все проекты
- `GET /api/v1/projects/{id}` - Получить проект по ID
- `POST /api/v1/projects` - Создать проект
- `PUT /api/v1/projects/{id}` - Обновить проект
- `DELETE /api/v1/projects/{id}` - Удалить проект
- `POST /api/v1/projects/import` - Импорт OpenAPI спецификации

### Scenarios API (`/api/v1/scenarios`)

- `GET /api/v1/scenarios` - Получить все сценарии (с фильтром по project_id)
- `GET /api/v1/scenarios/{id}` - Получить сценарий по ID
- `POST /api/v1/scenarios` - Создать сценарий
- `PUT /api/v1/scenarios/{id}` - Обновить сценарий
- `DELETE /api/v1/scenarios/{id}` - Удалить сценарий
- `POST /api/v1/scenarios/{id}/clone` - Клонировать сценарий
- `GET /api/v1/scenarios/{id}/export` - Экспорт в JSON
- `POST /api/v1/scenarios/import` - Импорт из JSON

### Run Engine API (`/api/v1/run`)

- `POST /api/v1/run/start` - Запустить выполнение сценария
- `GET /api/v1/run/{id}` - Получить статус выполнения
- `POST /api/v1/run/{id}/pause` - Приостановить выполнение
- `POST /api/v1/run/{id}/resume` - Возобновить выполнение
- `POST /api/v1/run/{id}/stop` - Остановить выполнение

### AI Generator API (`/api/v1/ai`)

- `POST /api/v1/ai/generate` - Сгенерировать тестовые данные
- `POST /api/v1/ai/regenerate/{blockId}` - Регенерировать для блока
- `POST /api/v1/ai/analyze` - Анализ OpenAPI спецификации
- `GET /api/v1/ai/suggestions` - Получить рекомендации

### Validator API (`/api/v1/validator`)

- `POST /api/v1/validator/check` - Валидировать ответ
- `POST /api/v1/validator/schema` - Валидация по JSON Schema
- `POST /api/v1/validator/rules` - Валидация по правилам
- `GET /api/v1/validator/rules` - Список доступных правил

## 🔌 WebSocket

Real-time обновления статуса выполнения через WebSocket:

**Подключение:**
```javascript
const socket = new SockJS('http://localhost:8080/ws');
const stompClient = Stomp.over(socket);

stompClient.connect({}, () => {
  stompClient.subscribe('/topic/run/{runId}', (message) => {
    console.log('Status update:', JSON.parse(message.body));
  });
});
```

**Формат сообщений:**
```json
{
  "type": "progress",
  "runId": "uuid",
  "completed": 5,
  "total": 10,
  "percentage": 50,
  "currentBlockId": "uuid"
}
```

## 🤖 AI Integration

Приложение интегрировано с ChatGPT API для:

1. **Генерации тестовых данных** - автоматическое создание реалистичных JSON payloads
2. **Анализа OpenAPI спецификаций** - извлечение эндпоинтов и моделей
3. **Предложений по улучшению** - анализ сценариев и рекомендации

### Шаблоны промптов

Шаблоны находятся в `src/main/resources/templates/`:
- `generate_payload_prompt.txt` - генерация payload
- `analyze_api_prompt.txt` - анализ OpenAPI
- `suggest_improvements_prompt.txt` - рекомендации

## 🗄️ Модель данных

### Projects
```sql
CREATE TABLE projects (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    openapi_spec JSONB,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP
);
```

### Scenarios
```sql
CREATE TABLE scenarios (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    flow_config JSONB NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE
);
```

### Runs
```sql
CREATE TABLE runs (
    id UUID PRIMARY KEY,
    scenario_id UUID NOT NULL,
    status VARCHAR(50) NOT NULL,
    mode VARCHAR(50) NOT NULL,
    config JSONB,
    started_at TIMESTAMP NOT NULL,
    completed_at TIMESTAMP,
    progress JSONB,
    FOREIGN KEY (scenario_id) REFERENCES scenarios(id)
);
```

### Block Results
```sql
CREATE TABLE block_results (
    id UUID PRIMARY KEY,
    run_id UUID NOT NULL,
    block_id UUID NOT NULL,
    status VARCHAR(50) NOT NULL,
    response JSONB,
    error TEXT,
    validation_result JSONB,
    FOREIGN KEY (run_id) REFERENCES runs(id) ON DELETE CASCADE
);
```

## ⚙️ Конфигурация

Основные параметры в `application.properties`:

```properties
# Database
spring.datasource.url=${DB_URL}
spring.datasource.username=${DB_USER}
spring.datasource.password=${DB_PASSWORD}

# ChatGPT
chatgpt.api-key=${CHATGPT_API_KEY}
chatgpt.model=gpt-4
chatgpt.max-tokens=2000

# CORS
cors.allowed-origins=${CORS_ORIGINS}

# Async
spring.task.execution.pool.core-size=5
spring.task.execution.pool.max-size=10
```

## 🚦 Примеры использования

### Создание проекта

```bash
curl -X POST http://localhost:8080/api/v1/projects \
  -H "Content-Type: application/json" \
  -d '{
    "name": "My API Project",
    "description": "Test project for API testing"
  }'
```

### Создание сценария

```bash
curl -X POST http://localhost:8080/api/v1/scenarios \
  -H "Content-Type: application/json" \
  -d '{
    "projectId": "project-uuid",
    "name": "User Registration Test",
    "description": "Test user registration flow",
    "flowConfig": {
      "blocks": [
        {
          "id": "block-1",
          "type": "request",
          "name": "Create User",
          "method": "POST",
          "url": "https://api.example.com/users",
          "payload": {
            "name": "Test User",
            "email": "test@example.com"
          }
        }
      ]
    }
  }'
```

### Запуск сценария

```bash
curl -X POST http://localhost:8080/api/v1/run/start \
  -H "Content-Type: application/json" \
  -d '{
    "scenarioId": "scenario-uuid",
    "mode": "SEQUENTIAL"
  }'
```

## 🐛 Troubleshooting

### База данных не подключается

Убедитесь что PostgreSQL запущен:
```bash
docker-compose ps
```

Проверьте логи:
```bash
docker-compose logs postgres
```

### Ошибки компиляции MapStruct

Выполните полную пересборку:
```bash
mvn clean install -U
```

### ChatGPT API не работает

Проверьте что API ключ установлен:
```bash
echo $CHATGPT_API_KEY
```

## 📝 TODO для Production

- [ ] Добавить Spring Security + JWT
- [ ] Добавить Rate Limiting для AI запросов
- [ ] Реализовать Parallel execution mode
- [ ] Добавить метрики (Prometheus/Grafana)
- [ ] Добавить логирование (ELK Stack)
- [ ] Написать Unit и Integration тесты
- [ ] Добавить CI/CD pipeline
- [ ] Добавить Kubernetes манифесты

## 📄 Лицензия

MIT

## 👨‍💻 Автор

Разработано для VTB
