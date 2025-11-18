# ⚡ Quick Start Guide - Flow Test Studio

Самый быстрый способ запустить Flow Test Studio за **5 минут**.

---

## 📋 Перед началом

Убедитесь что установлены:
- ✅ Java 17+
- ✅ Maven 3.8+
- ✅ Node.js 18+
- ✅ Docker & Docker Compose

---

## 🚀 Запуск (3 команды)

### Вариант 1: Автоматический скрипт

```bash
# Сделать скрипт исполняемым
chmod +x start-full-stack.sh

# Запустить всё
./start-full-stack.sh
```

Готово! Откройте http://localhost:3000

---

### Вариант 2: Вручную

**Терминал 1 - Backend:**
```bash
cd vtb-api-backend
cp .env.example .env
docker-compose up -d postgres
sleep 10
mvn spring-boot:run
```

**Терминал 2 - Frontend:**
```bash
cd front
npm install
npm run dev
```

Готово! Откройте http://localhost:3000

---

## ✅ Проверка

### Backend запущен?
Откройте: http://localhost:8080/swagger-ui.html

### Frontend запущен?
Откройте: http://localhost:3000

---

## 🎯 Первый тест за 3 минуты

### 1. Создать проект (30 секунд)
1. Откройте http://localhost:3000/projects/new
2. Name: `My First Project`
3. Click "Create"

### 2. Создать сценарий (1 минута)
1. Откройте созданный проект
2. Click "New Scenario"
3. Name: `Test JSONPlaceholder API`
4. Click "Add Block" → "Request"
5. Настройте блок:
   - Method: `GET`
   - URL: `https://jsonplaceholder.typicode.com/posts/1`
6. Click "Save"

### 3. Запустить тест (30 секунд)
1. Click "Run Test"
2. Select "Sequential"
3. Click "Start"
4. Наблюдайте за выполнением!

### 4. Проверить результаты (30 секунд)
- ✅ Status: Success
- ✅ Response: JSON с данными поста
- ✅ Status Code: 200

🎉 **Поздравляем! Ваш первый API тест выполнен!**

---

## 🤖 Попробуйте AI (опционально)

Если у вас есть ChatGPT API key:

### 1. Настройте ключ
```bash
# Отредактируйте vtb-api-backend/.env
CHATGPT_API_KEY=sk-your-key-here
```

### 2. Перезапустите Backend
```bash
# Ctrl+C в терминале Backend
mvn spring-boot:run
```

### 3. Используйте AI
1. Создайте новый Request блок
2. Click "Generate with AI"
3. AI создаст payload автоматически!

---

## 🛑 Остановка

```bash
# Автоматически
./stop-all.sh

# Или вручную
# Ctrl+C в обоих терминалах
cd vtb-api-backend && docker-compose down
```

---

## 🆘 Проблемы?

### Port 8080 занят?
```bash
lsof -i :8080
kill -9 <PID>
```

### Backend не запускается?
```bash
cd vtb-api-backend
docker-compose restart postgres
```

### Frontend ошибки?
```bash
cd front
rm -rf .next node_modules
npm install
npm run dev
```

---

## 📚 Что дальше?

- 📖 [Полная документация](FULL_STACK_SETUP.md)
- 🔧 [Backend README](vtb-api-backend/README.md)
- 🎨 [Frontend Guide](front/CLAUDE.md)
- 🌐 [Swagger UI](http://localhost:8080/swagger-ui.html)

---

## 💡 Полезные ссылки

После запуска:

| Сервис | URL | Логин |
|--------|-----|-------|
| Frontend | http://localhost:3000 | - |
| Backend API | http://localhost:8080 | - |
| Swagger UI | http://localhost:8080/swagger-ui.html | - |
| pgAdmin | http://localhost:5050 | admin@example.com / admin |

---

**Готово!** Теперь вы можете создавать и запускать API тесты! 🚀
