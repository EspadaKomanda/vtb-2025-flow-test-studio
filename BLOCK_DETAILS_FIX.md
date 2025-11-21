# Исправление: Детальная информация о блоках в результатах прогона

## Проблема

После добавления аккордеона в `RunResults.js`, старые прогоны перестали открываться. Это происходит потому что в старых записях БД отсутствуют новые колонки.

## Что было добавлено

### 1. Новые поля в BlockResultEntity и BlockResultDto

**Добавлены поля:**
- `blockName` - название блока (например, "Создать пользователя")
- `blockType` - тип блока (`request` или `validator`)
- `method` - HTTP метод (GET, POST, PUT, PATCH, DELETE)
- `url` - URL запроса
- `headers` - HTTP заголовки запроса
- `payload` - тело запроса (payload)
- `executionTimeMs` - время выполнения блока в миллисекундах

### 2. Обновлен фронтенд (RunResults.js)

**Аккордеон для результатов:**

**Collapsed view (всегда видимый):**
- Стрелочка (→/↓) для раскрытия
- Номер блока (#1, #2, ...)
- Название блока
- Тип блока (Validator badge)
- Статус (Success/Failed + HTTP код)

**Expanded view (раскрывается по клику):**
- Время выполнения (execution time)
- Request info:
  - HTTP метод (цветной badge)
  - URL
  - Headers (JSON)
  - Payload (JSON)
- Error (если есть)
- Response (JSON)
- Validation результаты

**Поддержка старых записей:**
- Автоматическое определение типа блока (request/validator) для записей без `blockType`
- Fallback на `blockId` если нет `blockName`
- Безопасные проверки для всех полей (`typeof`, `Object.keys()`)
- Не показывает пустые секции

### 3. Типы данных

**Entity (BlockResultEntity):**
```java
private String blockName;
private String blockType;
private String method;
private String url;
private Map<String, String> headers;      // JSONB
private Map<String, Object> payload;      // JSONB
private Map<String, Object> response;     // JSONB
private Long executionTimeMs;
```

**DTO (BlockResultDto):**
```java
private String blockName;
private String blockType;
private String method;
private String url;
private Map<String, String> headers;
private Map<String, Object> payload;
private Map<String, Object> response;
private Long executionTimeMs;
```

**Важно:** Используется `Map<String, Object>` вместо `Object` для корректной работы Hibernate с JSONB.

## Решение проблемы со старыми прогонами

### Вариант 1: SQL миграция (Рекомендуется)

Если после перезапуска приложения старые прогоны все еще не открываются, выполните SQL миграцию:

```bash
cd /Users/doroshkom/my/vtb_api/vtb-api-backend

# Подключитесь к вашей БД и выполните:
psql -U ваш_пользователь -d ваша_база -f ADD_BLOCK_DETAILS_COLUMNS.sql
```

Или через любой SQL клиент выполните содержимое файла `ADD_BLOCK_DETAILS_COLUMNS.sql`.

### Вариант 2: Автоматическое создание при перезапуске

Если у вас настройка `spring.jpa.hibernate.ddl-auto=update`, то при перезапуске приложения Hibernate автоматически добавит новые колонки.

**Проверьте логи при запуске:**
```
Hibernate: alter table block_results add column block_name varchar(255)
Hibernate: alter table block_results add column block_type varchar(50)
...
```

## Измененные файлы

### Backend:

1. `/Users/doroshkom/my/vtb_api/vtb-api-backend/src/main/java/ru/vtb/apitest/run/entity/BlockResultEntity.java`
   - Добавлены новые поля для детальной информации
   - Используется `Map<String, Object>` для JSONB полей

2. `/Users/doroshkom/my/vtb_api/vtb-api-backend/src/main/java/ru/vtb/apitest/run/dto/BlockResultDto.java`
   - Добавлены те же поля что и в Entity
   - Используется `Map<String, Object>` для JSON полей

3. `/Users/doroshkom/my/vtb_api/vtb-api-backend/src/main/java/ru/vtb/apitest/run/service/RunEngineService.java`
   - Обновлен `executeAndSaveBlock()` - добавлено измерение времени выполнения
   - Обновлен `executeValidatorBlock()` - добавлено измерение времени
   - Обновлен `convertBlockResultToDto()` - добавлены новые поля
   - Добавлена конвертация payload в `Map<String, Object>` для БД

### Frontend:

1. `/Users/doroshkom/my/vtb_api/front/components/run/RunResults.js`
   - Полная переработка с аккордеоном
   - Добавлена поддержка старых записей без новых полей
   - Безопасные проверки для всех полей
   - Автоматическое определение типа блока для старых записей

### SQL:

1. `/Users/doroshkom/my/vtb_api/vtb-api-backend/ADD_BLOCK_DETAILS_COLUMNS.sql`
   - SQL миграция для добавления новых колонок

## Тестирование

### 1. Проверка новых прогонов

1. Запустите новый сценарий
2. Откройте результаты прогона
3. Проверьте что отображается:
   - Название блока (не просто block-1)
   - HTTP метод (GET/POST/etc)
   - URL запроса
   - Headers
   - Payload
   - Response
   - Время выполнения

### 2. Проверка старых прогонов

1. Откройте старый прогон (до обновления)
2. Проверьте что он открывается без ошибок
3. Collapsed view должен показывать:
   - Номер блока
   - block-id (если нет blockName)
   - Статус
4. Expanded view должен показывать:
   - Response (если есть)
   - Validation результаты (если есть)
   - НЕ должен показывать request info (т.к. нет method/url)

## Результат

✅ Детальная информация о блоках сохраняется в БД
✅ Аккордеон показывает всю информацию о запросах
✅ Старые прогоны корректно обрабатываются
✅ Новые поля nullable - старые записи работают
✅ Время выполнения отображается в миллисекундах
✅ Request/Response информация видна в раскрывающихся секциях
