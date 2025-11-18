# 🚀 Полный запуск Flow Test Studio (Frontend + Backend)

Эта инструкция поможет вам запустить полный стек приложения Flow Test Studio.

## 📋 Требования

### Общие
- **Docker & Docker Compose** (для PostgreSQL)
- **Git**

### Backend
- **Java 17+**
- **Maven 3.8+**

### Frontend
- **Node.js 18+**
- **npm или yarn**

### Опционально
- **ChatGPT API Key** (для AI-функций)

---

## 🎯 Быстрый старт (5 минут)

### Шаг 1: Запуск Backend

```bash
# 1. Перейти в директорию backend
cd vtb-api-backend

# 2. Создать .env файл
cp .env.example .env

# 3. Отредактировать .env (добавить ChatGPT API key - опционально)
# nano .env или использовать любой редактор

# 4. Запустить PostgreSQL
docker-compose up -d postgres

# 5. Дождаться запуска БД (5-10 секунд)
sleep 10

# 6. Запустить Spring Boot приложение
mvn spring-boot:run
```

Backend будет доступен на **http://localhost:8080**

Swagger UI: **http://localhost:8080/swagger-ui.html**

---

### Шаг 2: Запуск Frontend

```bash
# 1. Открыть новый терминал и перейти в директорию frontend
cd front

# 2. Установить зависимости (только первый раз)
npm install

# 3. Проверить что API_MODE=real в .env.local
cat .env.local
# Должно быть: NEXT_PUBLIC_API_MODE=real

# 4. Запустить Next.js приложение
npm run dev
```

Frontend будет доступен на **http://localhost:3000**

---

## ✅ Проверка работы

### 1. Проверить Backend

Откройте в браузере:
- Swagger UI: http://localhost:8080/swagger-ui.html
- Health Check: http://localhost:8080/actuator/health

Или через curl:
```bash
curl http://localhost:8080/actuator/health
```

### 2. Проверить Frontend

Откройте в браузере:
- Homepage: http://localhost:3000
- Dashboard: http://localhost:3000/dashboard

В консоли браузера (F12) должно быть:
```
[API Config] Mode: real
[API Config] Base URL: http://localhost:8080/api/v1
[API Config] WebSocket URL: ws://localhost:8080/ws
```

### 3. Проверить интеграцию

**Создайте первый проект:**

1. Откройте http://localhost:3000/projects/new
2. Заполните форму:
   - Name: "My First Project"
   - Description: "Test project"
3. Нажмите "Create Project"
4. Проект должен появиться в списке

**Или через API:**

```bash
curl -X POST http://localhost:8080/api/v1/projects \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Test Project",
    "description": "My test project"
  }'
```

---

## 🗄️ База данных

### Доступ к PostgreSQL

**Через pgAdmin:**
- URL: http://localhost:5050
- Email: admin@example.com
- Password: admin

**Добавить сервер в pgAdmin:**
1. Add New Server
2. Name: VTB API
3. Connection:
   - Host: postgres (если в Docker) или localhost
   - Port: 5432
   - Database: vtb_api_test
   - Username: postgres
   - Password: postgres

**Через psql:**
```bash
docker exec -it vtb-api-postgres psql -U postgres -d vtb_api_test
```

**Команды:**
```sql
-- Посмотреть таблицы
\dt

-- Посмотреть проекты
SELECT * FROM projects;

-- Посмотреть сценарии
SELECT * FROM scenarios;

-- Очистить все данные (осторожно!)
TRUNCATE TABLE block_results, runs, scenarios, projects CASCADE;
```

---

## 🔧 Конфигурация

### Backend (.env)

```bash
# Database
DB_URL=jdbc:postgresql://localhost:5432/vtb_api_test
DB_USER=postgres
DB_PASSWORD=postgres

# ChatGPT API (для AI функций)
CHATGPT_API_KEY=sk-your-api-key-here
CHATGPT_MODEL=gpt-4
CHATGPT_MAX_TOKENS=2000
CHATGPT_TEMPERATURE=0.7

# CORS
CORS_ORIGINS=http://localhost:3000
```

### Frontend (.env.local)

```bash
# API Mode
NEXT_PUBLIC_API_MODE=real

# Backend URLs
NEXT_PUBLIC_BACKEND_API_URL=http://localhost:8080/api/v1
NEXT_PUBLIC_BACKEND_WS_URL=ws://localhost:8080/ws
```

---

## 🎮 Использование приложения

### 1. Создание проекта

1. Dashboard → "New Project"
2. Введите название и описание
3. (Опционально) Загрузите OpenAPI спецификацию
4. Сохраните

### 2. Создание сценария

1. Откройте проект
2. "New Scenario"
3. Добавьте блоки:
   - **Request Block**: HTTP запрос к API
   - **Validator Block**: Проверка ответа
4. Настройте каждый блок:
   - Метод (GET, POST, PUT, etc.)
   - URL
   - Headers
   - Payload (используйте AI генерацию!)
5. Сохраните сценарий

### 3. Запуск теста

1. Откройте сценарий
2. Нажмите "Run Test"
3. Выберите режим:
   - **Sequential** (последовательно) - рекомендуется
   - **Parallel** (параллельно) - в разработке
4. Наблюдайте за выполнением в реальном времени
5. Просмотрите результаты

### 4. AI генерация данных

**Автоматическая генерация payload:**
1. В блоке Request нажмите "Generate with AI"
2. AI создаст реалистичные тестовые данные
3. Отредактируйте при необходимости

**Анализ OpenAPI:**
1. При создании проекта загрузите OpenAPI spec
2. AI извлечет эндпоинты и схемы
3. Автоматически создаст блоки

---

## 🐛 Troubleshooting

### Backend не запускается

**Проблема:** "Could not connect to database"

```bash
# Проверить что PostgreSQL запущен
docker-compose ps

# Перезапустить PostgreSQL
docker-compose restart postgres

# Посмотреть логи
docker-compose logs postgres
```

**Проблема:** "Port 8080 already in use"

```bash
# Найти процесс
lsof -i :8080

# Убить процесс
kill -9 <PID>
```

### Frontend не подключается к Backend

**Проблема:** CORS ошибки в консоли

1. Проверить что Backend запущен: http://localhost:8080/actuator/health
2. Проверить CORS_ORIGINS в backend/.env
3. Перезапустить Backend

**Проблема:** "Network Error"

1. Проверить API_MODE в frontend/.env.local (должно быть `real`)
2. Проверить что backend URL правильный
3. Открыть DevTools (F12) → Network и посмотреть запросы

### AI не работает

**Проблема:** "Error calling ChatGPT API"

1. Проверить CHATGPT_API_KEY в backend/.env
2. Проверить баланс на OpenAI аккаунте
3. Проверить что ключ валидный

**Fallback:** Без API ключа приложение будет работать, но AI функции будут недоступны.

### WebSocket не подключается

**Проблема:** Real-time обновления не работают

1. Проверить BACKEND_WS_URL в frontend/.env.local
2. Проверить что WebSocket endpoint доступен:
   ```bash
   wscat -c ws://localhost:8080/ws
   ```
3. Посмотреть логи Backend на наличие WebSocket ошибок

---

## 🔄 Остановка приложений

### Backend

```bash
# Ctrl+C в терминале где запущен mvn spring-boot:run

# Остановить PostgreSQL
cd vtb-api-backend
docker-compose down
```

### Frontend

```bash
# Ctrl+C в терминале где запущен npm run dev
```

---

## 📦 Production Build

### Backend

```bash
cd vtb-api-backend

# Собрать JAR
mvn clean package -DskipTests

# Запустить JAR
java -jar target/api-test-backend-0.0.1-SNAPSHOT.jar
```

### Frontend

```bash
cd front

# Собрать production build
npm run build

# Запустить production сервер
npm start
```

---

## 🌐 Production Deployment

### Docker Compose для всего стека

Создайте `docker-compose.full.yml`:

```yaml
version: '3.8'

services:
  postgres:
    image: postgres:15-alpine
    environment:
      POSTGRES_DB: vtb_api_test
      POSTGRES_USER: postgres
      POSTGRES_PASSWORD: ${DB_PASSWORD}
    volumes:
      - postgres_data:/var/lib/postgresql/data
    networks:
      - app-network

  backend:
    build: ./vtb-api-backend
    ports:
      - "8080:8080"
    environment:
      DB_URL: jdbc:postgresql://postgres:5432/vtb_api_test
      DB_USER: postgres
      DB_PASSWORD: ${DB_PASSWORD}
      CHATGPT_API_KEY: ${CHATGPT_API_KEY}
    depends_on:
      - postgres
    networks:
      - app-network

  frontend:
    build: ./front
    ports:
      - "3000:3000"
    environment:
      NEXT_PUBLIC_API_MODE: real
      NEXT_PUBLIC_BACKEND_API_URL: http://localhost:8080/api/v1
      NEXT_PUBLIC_BACKEND_WS_URL: ws://localhost:8080/ws
    depends_on:
      - backend
    networks:
      - app-network

volumes:
  postgres_data:

networks:
  app-network:
```

Запуск:
```bash
docker-compose -f docker-compose.full.yml up -d
```

---

## 📊 Мониторинг

### Backend Metrics

- Actuator: http://localhost:8080/actuator
- Health: http://localhost:8080/actuator/health
- Metrics: http://localhost:8080/actuator/metrics

### Логи

**Backend:**
```bash
# В терминале где запущен mvn spring-boot:run
```

**Frontend:**
```bash
# В терминале где запущен npm run dev
```

**PostgreSQL:**
```bash
docker-compose logs -f postgres
```

---

## 🎓 Дополнительная информация

### Документация

- **Backend README**: `vtb-api-backend/README.md`
- **Frontend CLAUDE.md**: `front/CLAUDE.md`
- **API Setup**: `front/API_SETUP.md`

### Полезные ссылки

- Spring Boot Docs: https://spring.io/projects/spring-boot
- Next.js Docs: https://nextjs.org/docs
- PostgreSQL Docs: https://www.postgresql.org/docs/

### Поддержка

При возникновении проблем:
1. Проверьте логи Backend и Frontend
2. Проверьте что все сервисы запущены
3. Проверьте конфигурацию (.env файлы)
4. Очистите кеш браузера (Ctrl+Shift+R)

---

## ✨ Готово!

Теперь у вас запущен полный стек Flow Test Studio!

- Frontend: http://localhost:3000
- Backend API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html
- pgAdmin: http://localhost:5050

Создавайте проекты, сценарии и запускайте тесты! 🚀
