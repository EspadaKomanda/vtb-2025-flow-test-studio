# Flow Test Studio

**Платформа для автоматизации API тестирования с визуальным редактором сценариев и AI-генерацией тестовых данных.**

---

## 📦 Структура проекта

```
vtb_api/
├── front/                    # Frontend (Next.js 14)
├── vtb-api-backend/         # Backend (Java 17 + Spring Boot)
├── FULL_STACK_SETUP.md      # Подробная инструкция по запуску
├── start-full-stack.sh      # Скрипт автоматического запуска
└── stop-all.sh              # Скрипт остановки всех сервисов
```

---

## 🚀 Быстрый старт

### Автоматический запуск (рекомендуется)

```bash
# Сделать скрипт исполняемым (один раз)
chmod +x start-full-stack.sh stop-all.sh

# Запустить весь стек
./start-full-stack.sh

# Остановить все сервисы
./stop-all.sh
```

### Ручной запуск

**Терминал 1 - Backend:**
```bash
cd vtb-api-backend
docker-compose up -d postgres
mvn spring-boot:run
```

**Терминал 2 - Frontend:**
```bash
cd front
npm install
npm run dev
```

---

## 🌐 Доступ к приложению

После запуска:

- **Frontend**: http://localhost:3000
- **Backend API**: http://localhost:8080
- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **pgAdmin**: http://localhost:5050 (admin@example.com / admin)

---

## 📋 Требования

- **Java 17+**
- **Maven 3.8+**
- **Node.js 18+**
- **Docker & Docker Compose**
- **ChatGPT API Key** (опционально, для AI функций)

---

## 📚 Документация

- **[Полная инструкция по запуску](FULL_STACK_SETUP.md)** - детальная настройка и troubleshooting
- **[Backend README](vtb-api-backend/README.md)** - документация Backend API
- **[Frontend CLAUDE.md](front/CLAUDE.md)** - архитектура Frontend

---

## 🎯 Основные возможности

### ✨ Frontend (Next.js)
- Визуальный редактор сценариев (Flow Editor)
- Dashboard с статистикой
- Управление проектами и сценариями
- Real-time мониторинг выполнения тестов
- AI-генерация тестовых данных
- Import/Export сценариев
- Responsive дизайн (TailwindCSS)

### ⚙️ Backend (Spring Boot)
- RESTful API для всех операций
- WebSocket для real-time обновлений
- Асинхронное выполнение тестов
- Sequential/Parallel execution modes
- HTTP запросы через WebClient
- Валидация ответов (JSON Schema, custom rules)
- ChatGPT интеграция для AI-генерации
- PostgreSQL с JSONB поддержкой
- OpenAPI/Swagger документация

---

## 🔧 Конфигурация

### Backend Environment (.env)

```bash
DB_URL=jdbc:postgresql://localhost:5432/vtb_api_test
DB_USER=postgres
DB_PASSWORD=postgres
CHATGPT_API_KEY=your-api-key-here
CORS_ORIGINS=http://localhost:3000
```

### Frontend Environment (.env.local)

```bash
NEXT_PUBLIC_API_MODE=real
NEXT_PUBLIC_BACKEND_API_URL=http://localhost:8080/api/v1
NEXT_PUBLIC_BACKEND_WS_URL=ws://localhost:8080/ws
```

---

## 🎮 Как использовать

### 1. Создать проект
1. Откройте http://localhost:3000/projects/new
2. Введите название и описание
3. (Опционально) Загрузите OpenAPI спецификацию

### 2. Создать сценарий
1. Выберите проект
2. Создайте новый сценарий
3. Добавьте блоки:
   - **Request** - HTTP запросы
   - **Validator** - Проверки ответов
4. Настройте параметры каждого блока

### 3. Запустить тест
1. Откройте сценарий
2. Нажмите "Run Test"
3. Наблюдайте выполнение в реальном времени
4. Просмотрите результаты

### 4. AI генерация
- Используйте "Generate with AI" для автоматического создания payload
- AI анализирует OpenAPI схемы и генерирует реалистичные данные

---

## 🏗️ Технологический стек

### Frontend
- Next.js 14 (App Router)
- React 18
- TailwindCSS
- Zustand (state management)
- Axios
- SockJS/STOMP (WebSocket)

### Backend
- Java 17
- Spring Boot 3.2.5
- Spring Data JPA
- Spring WebSocket
- PostgreSQL 15
- Lombok
- MapStruct
- WebFlux (HTTP client)
- ChatGPT API

---

## 🐛 Troubleshooting

### Backend не запускается
```bash
# Проверить PostgreSQL
docker-compose ps

# Перезапустить БД
cd vtb-api-backend
docker-compose restart postgres
```

### Frontend не подключается
```bash
# Проверить Backend
curl http://localhost:8080/actuator/health

# Проверить режим API
cat front/.env.local | grep API_MODE
# Должно быть: NEXT_PUBLIC_API_MODE=real
```

### Полная очистка и перезапуск
```bash
# Остановить все
./stop-all.sh

# Очистить Docker
cd vtb-api-backend
docker-compose down -v

# Очистить сборку
mvn clean
cd ../front
rm -rf .next node_modules
npm install

# Запустить заново
cd ..
./start-full-stack.sh
```

Подробнее: [FULL_STACK_SETUP.md](FULL_STACK_SETUP.md)

---

## 📊 API Endpoints

### Projects
- `GET /api/v1/projects` - Список проектов
- `POST /api/v1/projects` - Создать проект
- `PUT /api/v1/projects/{id}` - Обновить
- `DELETE /api/v1/projects/{id}` - Удалить

### Scenarios
- `GET /api/v1/scenarios` - Список сценариев
- `POST /api/v1/scenarios` - Создать сценарий
- `POST /api/v1/scenarios/{id}/clone` - Клонировать

### Runs
- `GET /api/v1/run` - История запусков
- `POST /api/v1/run/start` - Запустить тест
- `POST /api/v1/run/{id}/pause` - Пауза
- `POST /api/v1/run/{id}/stop` - Остановить

### AI
- `POST /api/v1/ai/generate` - Генерация данных
- `POST /api/v1/ai/analyze` - Анализ OpenAPI

Полная документация: http://localhost:8080/swagger-ui.html

---

## 🔐 Security

MVP версия **без** authentication/authorization.

Для production необходимо добавить:
- Spring Security + JWT
- Rate limiting для AI endpoints
- HTTPS
- API keys

---

## 📄 Лицензия

MIT

---

## 👨‍💻 Разработка

### Backend
```bash
cd vtb-api-backend
mvn clean install
mvn spring-boot:run
```

### Frontend
```bash
cd front
npm run dev
```

---

## ✨ Готово к использованию!

После запуска откройте http://localhost:3000 и начните создавать тесты!

**Полная документация:** [FULL_STACK_SETUP.md](FULL_STACK_SETUP.md)
