# Инструкции по запуску проекта VTB API Test

## Предварительные требования

Убедитесь, что установлены следующие компоненты:

- **Java 17** (установлена OpenJDK 17 через Homebrew)
- **Maven 3.9+** (установлен через Homebrew)
- **Node.js 18+** и npm
- **Docker/Colima** (для запуска PostgreSQL)

## Быстрый старт

### 1. Запуск PostgreSQL (Docker)

```bash
# Если используется Colima (Docker runtime)
colima start

# Запуск PostgreSQL контейнера
cd /Users/doroshkom/my/vtb_api/vtb-api-backend
docker-compose up -d postgres

# Проверка, что контейнер запущен
docker ps | grep vtb-api-postgres
```

**Важно:** Убедитесь, что локальный PostgreSQL остановлен, чтобы избежать конфликта портов:
```bash
brew services stop postgresql@16
```

### 2. Запуск Backend (Spring Boot)

**ВАЖНО:** Команду нужно запускать из директории backend проекта!

```bash
# Перейти в директорию backend
cd /Users/doroshkom/my/vtb_api/vtb-api-backend

# Запуск с правильной версией Java
JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home mvn spring-boot:run
```

Backend запустится на порту **8080**.

**Если вы запускаете из корня проекта**, вы получите ошибку `No plugin found for prefix 'spring-boot'`. Убедитесь, что вы находитесь в директории `vtb-api-backend`!

**Проверка работы:**
```bash
curl http://localhost:8080/actuator/health
```

Должен вернуться статус `UP`.

### 3. Запуск Frontend (Next.js)

Откройте новый терминал:

```bash
cd /Users/doroshkom/my/vtb_api/front
npm run dev
```

Frontend запустится на первом доступном порту из: **3000, 3001, 3002**.

## Доступные сервисы

После запуска будут доступны:

- **Frontend**: http://localhost:3000 (или 3001/3002)
- **Backend API**: http://localhost:8080/api/v1
- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **Health Check**: http://localhost:8080/actuator/health
- **PostgreSQL**: localhost:5432
  - База: `vtb_api_test`
  - Пользователь: `postgres`
  - Пароль: `postgres`

## Переменные окружения

### Backend (опционально)

Можно создать файл `.env` в корне backend или установить переменные окружения:

```bash
# Переменная для работы с ChatGPT API (опционально)
export CHATGPT_API_KEY=your-openai-api-key-here

# База данных (по умолчанию используются значения из docker-compose)
export DB_URL=jdbc:postgresql://localhost:5432/vtb_api_test
export DB_USER=postgres
export DB_PASSWORD=postgres

# CORS (по умолчанию разрешены порты 3000-3002)
export CORS_ORIGINS=http://localhost:3000,http://localhost:3001,http://localhost:3002
```

### Frontend

Файл `.env.local` уже настроен:

```bash
NEXT_PUBLIC_API_MODE=real
NEXT_PUBLIC_BACKEND_API_URL=http://localhost:8080/api/v1
NEXT_PUBLIC_BACKEND_WS_URL=ws://localhost:8080/ws
```

## Остановка сервисов

### Остановка Backend
Нажмите `Ctrl+C` в терминале с backend

### Остановка Frontend
Нажмите `Ctrl+C` в терминале с frontend

### Остановка PostgreSQL
```bash
cd /Users/doroshkom/my/vtb_api/vtb-api-backend
docker-compose down
```

## Решение проблем

### Ошибка: "mvn: command not found"
```bash
brew install maven
```

### Ошибка: "role postgres does not exist"
Остановите локальный PostgreSQL:
```bash
brew services stop postgresql@16
```

### Ошибка компиляции: "java.lang.ExceptionInInitializerError"
Убедитесь, что используете Java 17:
```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home mvn spring-boot:run
```

### CORS ошибки в браузере
Убедитесь, что:
1. Backend запущен
2. Frontend использует правильный порт (3000, 3001 или 3002)
3. В `application.properties` прописаны все порты в `cors.allowed-origins`

### Порт 3000 занят
Frontend автоматически попробует порты 3001 и 3002. Проверьте в выводе npm, на каком порту запустился сервер.

## Первый запуск

После успешного запуска всех сервисов:

1. Откройте браузер: http://localhost:3000 (или другой порт)
2. Создайте новый проект
3. Добавьте сценарий тестирования
4. Настройте блоки запросов
5. Запустите выполнение

## База данных

PostgreSQL создаст необходимые таблицы автоматически при первом запуске backend (используется Hibernate DDL auto-update).

Для доступа к БД через GUI можно использовать pgAdmin:
```bash
docker-compose up -d pgadmin
```

Затем откройте http://localhost:5050:
- Email: admin@example.com
- Пароль: admin

## Разработка

### Просмотр логов backend
Логи выводятся в консоль с уровнем DEBUG для пакета `ru.vtb.apitest`.

### Перезагрузка frontend
Next.js автоматически перезагружается при изменении файлов.

### Перезагрузка backend
После изменения Java кода необходимо остановить (`Ctrl+C`) и запустить заново `mvn spring-boot:run`.

## Дополнительная информация

- Документация API доступна через Swagger UI
- WebSocket подключение для real-time обновлений: `ws://localhost:8080/ws`
- Все эндпоинты API имеют префикс `/api/v1`
