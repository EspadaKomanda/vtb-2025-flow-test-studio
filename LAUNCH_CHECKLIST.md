# ✅ Launch Checklist - Flow Test Studio

Используйте этот чеклист перед первым запуском.

---

## 🔧 Pre-Launch Setup

### 1. System Requirements
- [ ] Java 17+ установлена (`java -version`)
- [ ] Maven 3.8+ установлен (`mvn -version`)
- [ ] Node.js 18+ установлен (`node -v`)
- [ ] Docker установлен (`docker --version`)
- [ ] Docker Compose установлен (`docker-compose --version`)

### 2. Backend Configuration
- [ ] Перешли в `cd vtb-api-backend`
- [ ] Создали `.env` файл (`cp .env.example .env`)
- [ ] (Опционально) Добавили `CHATGPT_API_KEY` в `.env`
- [ ] Проверили настройки БД в `.env`

### 3. Frontend Configuration
- [ ] Перешли в `cd front`
- [ ] Проверили что в `.env.local` установлено `NEXT_PUBLIC_API_MODE=real`
- [ ] Проверили URL backend в `.env.local`

---

## 🚀 First Launch

### Option A: Automatic (Recommended)
```bash
chmod +x start-full-stack.sh
./start-full-stack.sh
```

- [ ] Скрипт запустил PostgreSQL
- [ ] Скрипт запустил Backend
- [ ] Скрипт запустил Frontend
- [ ] Увидели сообщение "Flow Test Studio is ready!"

### Option B: Manual

#### Terminal 1 - Backend
```bash
cd vtb-api-backend
docker-compose up -d postgres
sleep 10
mvn spring-boot:run
```

- [ ] PostgreSQL запущен
- [ ] Backend запустился без ошибок
- [ ] Увидели "Started VtbApiTestApplication"

#### Terminal 2 - Frontend
```bash
cd front
npm install
npm run dev
```

- [ ] Dependencies установились
- [ ] Frontend запустился
- [ ] Увидели "Ready in X ms"

---

## ✅ Verification

### 1. Backend Health Check
- [ ] Открыли http://localhost:8080/actuator/health
- [ ] Увидели `{"status":"UP"}`

### 2. Swagger UI
- [ ] Открыли http://localhost:8080/swagger-ui.html
- [ ] Увидели список API endpoints

### 3. Frontend
- [ ] Открыли http://localhost:3000
- [ ] Увидели Homepage
- [ ] Нажали F12 → Console
- [ ] Увидели `[API Config] Mode: real`

### 4. Database
- [ ] Открыли http://localhost:5050 (pgAdmin)
- [ ] Вошли (admin@example.com / admin)
- [ ] Подключились к серверу:
  - Host: localhost
  - Port: 5432
  - Database: vtb_api_test
  - Username: postgres
  - Password: postgres

---

## 🎯 First Test Run

### 1. Create Project
- [ ] Открыли http://localhost:3000/projects/new
- [ ] Заполнили:
  - Name: "Test Project"
  - Description: "My first test"
- [ ] Нажали "Create Project"
- [ ] Проект появился в списке

### 2. Create Scenario
- [ ] Открыли созданный проект
- [ ] Нажали "New Scenario"
- [ ] Заполнили:
  - Name: "Test Scenario"
  - Description: "Test JSONPlaceholder"
- [ ] Нажали "Save"

### 3. Add Request Block
- [ ] В Flow Editor нажали "Add Block"
- [ ] Выбрали "Request"
- [ ] Настроили:
  - Method: GET
  - URL: https://jsonplaceholder.typicode.com/posts/1
- [ ] Сохранили блок

### 4. Run Test
- [ ] Нажали "Run Test"
- [ ] Выбрали "Sequential"
- [ ] Нажали "Start"
- [ ] Увидели real-time прогресс
- [ ] Тест завершился успешно
- [ ] Увидели response с данными

---

## 🤖 AI Features (Optional)

Если настроили ChatGPT API:

### 1. Test AI Generation
- [ ] Создали новый Request блок
- [ ] Настроили:
  - Method: POST
  - URL: https://jsonplaceholder.typicode.com/posts
- [ ] Нажали "Generate with AI"
- [ ] AI создал payload
- [ ] Payload выглядит реалистично

### 2. Test OpenAPI Analysis
- [ ] Создали новый проект
- [ ] Загрузили OpenAPI spec (можно взять https://petstore.swagger.io/v2/swagger.json)
- [ ] Нажали "Import"
- [ ] AI проанализировал спецификацию
- [ ] Создались endpoints

---

## 🔄 Advanced Features

### 1. Clone Scenario
- [ ] Открыли сценарий
- [ ] Нажали "Clone"
- [ ] Копия создалась с названием "(копия)"

### 2. Export/Import
- [ ] Открыли сценарий
- [ ] Нажали "Export"
- [ ] Файл JSON скачался
- [ ] Нажали "Import" в другом проекте
- [ ] Сценарий импортировался

### 3. Pause/Resume Test
- [ ] Запустили длинный сценарий
- [ ] Нажали "Pause"
- [ ] Выполнение приостановилось
- [ ] Нажали "Resume"
- [ ] Выполнение продолжилось

### 4. Real-time Updates (WebSocket)
- [ ] Запустили тест
- [ ] Наблюдали обновление прогресса в реальном времени
- [ ] Процент выполнения обновлялся автоматически

---

## 🐛 Troubleshooting Checks

### If Backend Won't Start
- [ ] Проверили что PostgreSQL запущен: `docker ps`
- [ ] Проверили порт 8080: `lsof -i :8080`
- [ ] Посмотрели логи: `docker-compose logs postgres`
- [ ] Проверили Java версию: `java -version`

### If Frontend Won't Connect
- [ ] Проверили Backend health: http://localhost:8080/actuator/health
- [ ] Проверили API_MODE в .env.local
- [ ] Проверили CORS_ORIGINS в backend/.env
- [ ] Очистили кеш браузера (Ctrl+Shift+R)

### If Database Issues
- [ ] Проверили что PostgreSQL запущен
- [ ] Проверили credentials в backend/.env
- [ ] Попробовали пересоздать: `docker-compose down -v && docker-compose up -d`

### If AI Not Working
- [ ] Проверили CHATGPT_API_KEY в backend/.env
- [ ] Проверили валидность ключа на OpenAI
- [ ] Проверили баланс аккаунта OpenAI
- [ ] Fallback: приложение работает без AI

---

## 📊 Performance Checks

### Backend Performance
- [ ] Проверили что запросы выполняются < 1 сек
- [ ] Проверили что БД отвечает быстро
- [ ] Проверили memory usage: `docker stats`

### Frontend Performance
- [ ] Проверили что страницы загружаются быстро
- [ ] Проверили что нет console errors
- [ ] Проверили Network tab в DevTools

---

## 🎉 Success Criteria

Приложение готово если:

- ✅ Backend запущен и отвечает на http://localhost:8080
- ✅ Frontend запущен на http://localhost:3000
- ✅ Можно создать проект
- ✅ Можно создать сценарий
- ✅ Можно добавить блоки
- ✅ Можно запустить тест
- ✅ Можно увидеть результаты
- ✅ Real-time обновления работают
- ✅ PostgreSQL сохраняет данные

---

## 📝 Notes

- MVP версия без authentication
- AI функции требуют ChatGPT API key
- Parallel execution в разработке
- Тесты не включены в MVP

---

## 🚀 Next Steps

После успешного запуска:

1. **Прочитайте документацию:**
   - [README.md](README.md)
   - [FULL_STACK_SETUP.md](FULL_STACK_SETUP.md)

2. **Изучите API:**
   - Swagger UI: http://localhost:8080/swagger-ui.html

3. **Экспериментируйте:**
   - Создавайте сложные сценарии
   - Тестируйте разные API
   - Используйте AI генерацию

4. **Для Production:**
   - Добавьте Spring Security
   - Настройте HTTPS
   - Добавьте тесты
   - Настройте CI/CD

---

**Готово!** ✨

Если все пункты отмечены - приложение полностью готово к использованию!
