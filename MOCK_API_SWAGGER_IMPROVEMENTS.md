# Улучшения Mock API со Swagger схемами

## Обзор изменений

Добавлены детальные Swagger схемы с примерами запросов и ответов для всех эндпоинтов Mock Users API, чтобы AI могла правильно генерировать тестовые сценарии.

## Новые DTO классы

### 1. CreateUserRequest.java
**Назначение:** DTO для создания нового пользователя (только входные поля)

**Файл:** `/vtb-api-backend/src/main/java/ru/vtb/apitest/mock/dto/CreateUserRequest.java`

```java
@Schema(description = "Запрос на создание пользователя")
public class CreateUserRequest {
    @NotBlank
    @Schema(description = "Имя пользователя", example = "Иван", required = true)
    private String firstName;

    @NotBlank
    @Schema(description = "Фамилия пользователя", example = "Иванов", required = true)
    private String lastName;

    @Email
    @Schema(description = "Email пользователя", example = "ivan@example.com", required = true)
    private String email;

    @Min(1)
    @Schema(description = "Возраст пользователя", example = "25", minimum = "1", maximum = "150")
    private Integer age;

    @Schema(description = "Город", example = "Москва")
    private String city;

    @Schema(description = "Активен ли пользователь (по умолчанию true)", example = "true")
    private Boolean active;
}
```

**Преимущества:**
- ✅ Не содержит `id`, `createdAt`, `updatedAt` (генерируются сервером)
- ✅ Все валидационные аннотации
- ✅ Swagger примеры для каждого поля

### 2. ApiSuccessResponse.java
**Назначение:** Типизированный ответ для успешных операций

**Файл:** `/vtb-api-backend/src/main/java/ru/vtb/apitest/mock/dto/ApiSuccessResponse.java`

```java
@Schema(description = "Успешный ответ API с данными")
public class ApiSuccessResponse<T> {
    @Schema(description = "Статус успешности операции", example = "true")
    private Boolean success;

    @Schema(description = "Данные ответа")
    private T data;

    @Schema(description = "Дополнительное сообщение", example = "Операция выполнена успешно")
    private String message;

    @Schema(description = "Общее количество элементов (для списков)", example = "10")
    private Integer total;
}
```

### 3. ApiErrorResponse.java
**Назначение:** Стандартизированный ответ для ошибок

**Файл:** `/vtb-api-backend/src/main/java/ru/vtb/apitest/mock/dto/ApiErrorResponse.java`

```java
@Schema(description = "Ответ API с ошибкой")
public class ApiErrorResponse {
    @Schema(description = "Статус успешности операции", example = "false")
    private Boolean success;

    @Schema(description = "Код ошибки", example = "USER_NOT_FOUND")
    private String error;

    @Schema(description = "Описание ошибки", example = "Пользователь с ID 123 не найден")
    private String message;
}
```

## Обновлённые эндпоинты

### GET /api/v1/mock/users

**Swagger аннотации:**
```java
@ApiResponse(
    responseCode = "200",
    description = "Успешно получен список пользователей",
    content = @Content(
        mediaType = MediaType.APPLICATION_JSON_VALUE,
        examples = @ExampleObject(
            name = "Список пользователей",
            value = """
                {
                  "success": true,
                  "data": [
                    {
                      "id": "550e8400-e29b-41d4-a916-446655440000",
                      "first_name": "Иван",
                      "last_name": "Иванов",
                      "email": "ivan@example.com",
                      "age": 25,
                      "city": "Москва",
                      "active": true,
                      "created_at": "2025-11-15T10:30:00",
                      "updated_at": "2025-11-15T10:30:00"
                    }
                  ],
                  "total": 1
                }
                """
        )
    )
)
```

**Параметры:**
- `city` (optional) - Фильтр по городу
- `active` (optional) - Фильтр по активности
- `minAge` (optional) - Минимальный возраст
- `maxAge` (optional) - Максимальный возраст

### GET /api/v1/mock/users/{id}

**Swagger аннотации:**
```java
@ApiResponse(responseCode = "200", description = "Пользователь найден", ...)
@ApiResponse(responseCode = "404", description = "Пользователь не найден",
    content = @Content(
        schema = @Schema(implementation = ApiErrorResponse.class),
        examples = @ExampleObject(
            value = """
                {
                  "success": false,
                  "error": "USER_NOT_FOUND",
                  "message": "Пользователь с ID 550e8400... не найден"
                }
                """
        )
    )
)
```

**Path параметр:**
- `id` (UUID, required) - ID пользователя, пример: `550e8400-e29b-41d4-a916-446655440000`

### POST /api/v1/mock/users

**Swagger аннотации:**
```java
@Operation(
    requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Данные нового пользователя",
        content = @Content(
            schema = @Schema(implementation = CreateUserRequest.class),
            examples = @ExampleObject(
                value = """
                    {
                      "first_name": "Иван",
                      "last_name": "Иванов",
                      "email": "ivan.new@example.com",
                      "age": 25,
                      "city": "Москва",
                      "active": true
                    }
                    """
            )
        )
    )
)
```

**Responses:**
- **201 Created** - Пользователь успешно создан
- **400 Bad Request** - Некорректные данные (невалидный email, и т.д.)
- **409 Conflict** - Пользователь с таким email уже существует

**Пример успешного ответа:**
```json
{
  "success": true,
  "data": {
    "id": "550e8400-e29b-41d4-a916-446655440000",
    "first_name": "Иван",
    "last_name": "Иванов",
    "email": "ivan.new@example.com",
    "age": 25,
    "city": "Москва",
    "active": true,
    "created_at": "2025-11-15T10:30:00",
    "updated_at": "2025-11-15T10:30:00"
  },
  "message": "Пользователь успешно создан"
}
```

**Пример ошибки 409:**
```json
{
  "success": false,
  "error": "EMAIL_ALREADY_EXISTS",
  "message": "Пользователь с email ivan@example.com уже существует"
}
```

### DELETE /api/v1/mock/users/{id}

**Swagger аннотации:**
```java
@ApiResponse(responseCode = "200", description = "Пользователь успешно удален", ...)
@ApiResponse(responseCode = "404", description = "Пользователь не найден", ...)
```

**Пример успешного ответа:**
```json
{
  "success": true,
  "message": "Пользователь успешно удален",
  "data": {
    "id": "550e8400-e29b-41d4-a916-446655440000",
    "first_name": "Иван",
    "last_name": "Иванов",
    "email": "ivan@example.com",
    "age": 25,
    "city": "Москва",
    "active": true,
    "created_at": "2025-11-15T10:30:00",
    "updated_at": "2025-11-15T10:30:00"
  }
}
```

## Коды ошибок API

| Код ошибки | HTTP статус | Описание |
|-----------|-------------|----------|
| `USER_NOT_FOUND` | 404 | Пользователь не найден |
| `EMAIL_ALREADY_EXISTS` | 409 | Email уже используется другим пользователем |
| `VALIDATION_ERROR` | 400 | Невалидные данные в запросе |
| `INVALID_QUERY` | 400 | Некорректный поисковый запрос (< 2 символов) |

## Структура ответов

### Успешные операции (2xx)

```json
{
  "success": true,
  "data": {...},          // Данные ответа
  "message": "...",       // Опционально: сообщение
  "total": 10             // Опционально: для списков
}
```

### Ошибки (4xx, 5xx)

```json
{
  "success": false,
  "error": "ERROR_CODE",   // Код ошибки
  "message": "..."         // Описание ошибки
}
```

## Naming Convention

Все поля в JSON используют **snake_case**:
- ✅ `first_name`, `last_name`, `created_at`, `updated_at`
- ❌ НЕ `firstName`, `lastName`, `createdAt`, `updatedAt`

Это обеспечивается аннотацией:
```java
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
```

## Доступ к Swagger UI

После запуска backend, Swagger UI доступен по адресу:

```
http://localhost:8080/swagger-ui/index.html
```

**Что можно делать:**
- 📖 Просматривать все эндпоинты с описаниями
- 🔍 Видеть примеры запросов и ответов
- ✅ Тестировать API прямо из браузера
- 📋 Копировать примеры для тестов

## Преимущества для AI генерации

### До улучшений:
```yaml
GET /api/v1/mock/users:
  responses:
    '200':
      description: Успешно получен список пользователей
```

❌ AI не знает структуру ответа
❌ Не понятно какие поля обязательные
❌ Нет примеров данных

### После улучшений:
```yaml
GET /api/v1/mock/users:
  responses:
    '200':
      description: Успешно получен список пользователей
      content:
        application/json:
          example:
            success: true
            data:
              - id: "550e8400-e29b-41d4-a916-446655440000"
                first_name: "Иван"
                last_name: "Иванов"
                email: "ivan@example.com"
                age: 25
                city: "Москва"
                active: true
                created_at: "2025-11-15T10:30:00"
                updated_at: "2025-11-15T10:30:00"
            total: 1
```

✅ AI видит точную структуру ответа
✅ Понятны все поля и их типы
✅ Есть реалистичные примеры данных
✅ AI может сгенерировать корректные validator блоки

## Примеры генерации AI

### Пример 1: Генерация теста на создание

**AI видит в Swagger:**
```json
POST /api/v1/mock/users
Request Body:
{
  "first_name": "Иван",
  "last_name": "Иванов",
  "email": "ivan.new@example.com",
  "age": 25,
  "city": "Москва",
  "active": true
}

Response 201:
{
  "success": true,
  "data": {
    "id": "550e8400-e29b-41d4-a916-446655440000",
    ...
  },
  "message": "Пользователь успешно создан"
}
```

**AI генерирует:**
```json
{
  "blocks": [
    {
      "type": "request",
      "method": "POST",
      "url": "/api/v1/mock/users",
      "payload": {
        "first_name": "Алексей",
        "last_name": "Смирнов",
        "email": "alexey.smirnov@example.com",
        "age": 30,
        "city": "Санкт-Петербург",
        "active": true
      }
    },
    {
      "type": "validator",
      "rules": [
        "status_code:201",
        "contains:id",
        "contains:created_at"
      ]
    }
  ]
}
```

### Пример 2: Генерация негативного теста

**AI видит в Swagger:**
```json
Response 409 Conflict:
{
  "success": false,
  "error": "EMAIL_ALREADY_EXISTS",
  "message": "Пользователь с email ivan@example.com уже существует"
}
```

**AI генерирует:**
```json
{
  "blocks": [
    {
      "type": "request",
      "method": "POST",
      "url": "/api/v1/mock/users",
      "payload": {
        "first_name": "Дубликат",
        "last_name": "Тест",
        "email": "ivan@example.com"
      }
    },
    {
      "type": "validator",
      "rules": ["status_code:409", "contains:EMAIL_ALREADY_EXISTS"]
    }
  ]
}
```

## Для применения

### 1. Перезапустить backend:
```bash
cd /Users/doroshkom/my/vtb_api/vtb-api-backend
mvn clean install
mvn spring-boot:run
```

### 2. Открыть Swagger UI:
```
http://localhost:8080/swagger-ui/index.html
```

### 3. Проверить Mock Users API:
- Раскройте секцию "Mock Users API"
- Просмотрите каждый эндпоинт
- Проверьте примеры запросов и ответов
- Протестируйте эндпоинты через "Try it out"

### 4. Сгенерировать новый проект через AI:
- AI теперь увидит все схемы и примеры из Swagger
- Сценарии будут генерироваться с правильными данными
- Validator блоки будут проверять правильные поля

## Итоги

✅ Добавлены 3 новых DTO класса для запросов и ответов
✅ Все эндпоинты Mock API обновлены с детальными Swagger аннотациями
✅ Примеры запросов и ответов для всех сценариев (success, error)
✅ Стандартизированная структура ответов API
✅ Коды ошибок с описаниями
✅ AI теперь может генерировать корректные тестовые сценарии на основе Swagger документации
✅ Улучшенная читаемость и документированность API

Swagger UI теперь показывает полную документацию с примерами, что позволяет AI правильно генерировать:
- Структуру payload для POST/PUT запросов
- Правильные validator rules для проверки ответов
- Негативные тесты для проверки ошибок
- Реалистичные тестовые данные
