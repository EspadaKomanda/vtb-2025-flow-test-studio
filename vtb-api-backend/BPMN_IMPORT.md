# BPMN 2.0 Import - Руководство

Этот документ описывает, как создавать и импортировать BPMN 2.0 диаграммы для автоматического создания тестовых сценариев.

## Содержание

1. [Обзор](#обзор)
2. [Поддерживаемые элементы](#поддерживаемые-элементы)
3. [Custom Extensions (vtb namespace)](#custom-extensions-vtb-namespace)
4. [Примеры BPMN файлов](#примеры-bpmn-файлов)
5. [API Endpoint](#api-endpoint)
6. [Рекомендуемые редакторы](#рекомендуемые-редакторы)
7. [Troubleshooting](#troubleshooting)

---

## Обзор

Система поддерживает импорт BPMN 2.0 (Business Process Model and Notation) диаграмм для автоматического создания тестовых сценариев.

**Основные преимущества:**
- Визуальное проектирование тестовых сценариев
- Стандартный формат обмена между системами
- Поддержка ветвлений (несколько сценариев из одной диаграммы)
- Переиспользование существующих BPMN диаграмм

---

## Поддерживаемые элементы

| BPMN Элемент | Маппинг в систему | Описание |
|--------------|-------------------|----------|
| **Service Task** | Request блок | API вызовы (GET, POST, PUT, PATCH, DELETE) |
| **Script Task** | Validator блок | JavaScript/Python скрипты валидации |
| **Exclusive Gateway** | Несколько сценариев | Каждая ветка → отдельный сценарий |
| **Parallel Gateway** | Несколько сценариев | Каждая ветка → отдельный сценарий |
| **Start Event** | Метаданные | Начало процесса (не создает блок) |
| **End Event** | Метаданные | Конец процесса (не создает блок) |
| **Sequence Flow** | orderIndex | Определяет порядок выполнения блоков |

---

## Custom Extensions (vtb namespace)

Для хранения HTTP-специфичных данных используется custom namespace:

```xml
xmlns:vtb="http://vtb.ru/bpmn/extensions"
```

### Расширения для Service Task (Request блоки)

#### Обязательные элементы:
- `<vtb:httpMethod>` - HTTP метод (GET, POST, PUT, PATCH, DELETE)
- `<vtb:url>` - URL эндпоинта

#### Опциональные элементы:
- `<vtb:payload>` - JSON тело запроса (в CDATA)
- `<vtb:headers>` - HTTP заголовки
- `<vtb:expectedResponse>` - Ожидаемый ответ для валидации (JSON в CDATA)

**Пример:**
```xml
<bpmn:serviceTask id="Task_1" name="Create User">
  <bpmn:extensionElements>
    <vtb:httpMethod>POST</vtb:httpMethod>
    <vtb:url>https://api.example.com/users</vtb:url>
    <vtb:headers>
      <vtb:header key="Authorization" value="Bearer token123"/>
      <vtb:header key="Content-Type" value="application/json"/>
    </vtb:headers>
    <vtb:payload><![CDATA[
      {
        "name": "John Doe",
        "email": "john@example.com",
        "role": "user"
      }
    ]]></vtb:payload>
    <vtb:expectedResponse><![CDATA[
      {
        "status": 201
      }
    ]]></vtb:expectedResponse>
  </bpmn:extensionElements>
</bpmn:serviceTask>
```

### Расширения для Script Task (Validator блоки)

#### Обязательные элементы:
- `<vtb:script>` - Код скрипта валидации (в CDATA)
- `<vtb:scriptType>` - Тип скрипта: `javascript` или `python`

**Пример:**
```xml
<bpmn:scriptTask id="Task_2" name="Validate Response">
  <bpmn:extensionElements>
    <vtb:script><![CDATA[
      if (response.status !== 200) {
        return {isValid: false, errors: ["Status code should be 200"]};
      }
      if (!response.data || !Array.isArray(response.data)) {
        return {isValid: false, errors: ["Response should contain data array"]};
      }
      return {isValid: true, errors: []};
    ]]></vtb:script>
    <vtb:scriptType>javascript</vtb:scriptType>
  </bpmn:extensionElements>
</bpmn:scriptTask>
```

---

## Примеры BPMN файлов

### Пример 1: Простой линейный сценарий

**Описание:** Один запрос GET без ветвлений.

```xml
<?xml version="1.0" encoding="UTF-8"?>
<bpmn:definitions xmlns:bpmn="http://www.omg.org/spec/BPMN/20100524/MODEL"
                  xmlns:vtb="http://vtb.ru/bpmn/extensions"
                  xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                  id="Definitions_Simple"
                  targetNamespace="http://bpmn.io/schema/bpmn">

  <bpmn:process id="SimpleProcess" name="Get Users Test" isExecutable="true">

    <bpmn:startEvent id="StartEvent_1" name="Start">
      <bpmn:outgoing>Flow_1</bpmn:outgoing>
    </bpmn:startEvent>

    <bpmn:sequenceFlow id="Flow_1" sourceRef="StartEvent_1" targetRef="Task_GetUsers"/>

    <bpmn:serviceTask id="Task_GetUsers" name="Get All Users">
      <bpmn:extensionElements>
        <vtb:httpMethod>GET</vtb:httpMethod>
        <vtb:url>https://jsonplaceholder.typicode.com/users</vtb:url>
        <vtb:headers>
          <vtb:header key="Accept" value="application/json"/>
        </vtb:headers>
        <vtb:expectedResponse><![CDATA[
          {
            "status": 200
          }
        ]]></vtb:expectedResponse>
      </bpmn:extensionElements>
      <bpmn:incoming>Flow_1</bpmn:incoming>
      <bpmn:outgoing>Flow_2</bpmn:outgoing>
    </bpmn:serviceTask>

    <bpmn:sequenceFlow id="Flow_2" sourceRef="Task_GetUsers" targetRef="EndEvent_1"/>

    <bpmn:endEvent id="EndEvent_1" name="End">
      <bpmn:incoming>Flow_2</bpmn:incoming>
    </bpmn:endEvent>

  </bpmn:process>

</bpmn:definitions>
```

**Результат:** Создается 1 сценарий с 1 Request блоком.

---

### Пример 2: Сценарий с валидацией

**Описание:** GET запрос + JavaScript валидация.

```xml
<?xml version="1.0" encoding="UTF-8"?>
<bpmn:definitions xmlns:bpmn="http://www.omg.org/spec/BPMN/20100524/MODEL"
                  xmlns:vtb="http://vtb.ru/bpmn/extensions"
                  id="Definitions_Validation"
                  targetNamespace="http://bpmn.io/schema/bpmn">

  <bpmn:process id="ValidationProcess" name="Get and Validate" isExecutable="true">

    <bpmn:startEvent id="Start">
      <bpmn:outgoing>Flow_1</bpmn:outgoing>
    </bpmn:startEvent>

    <bpmn:sequenceFlow id="Flow_1" sourceRef="Start" targetRef="Task_Get"/>

    <bpmn:serviceTask id="Task_Get" name="Get User">
      <bpmn:extensionElements>
        <vtb:httpMethod>GET</vtb:httpMethod>
        <vtb:url>https://jsonplaceholder.typicode.com/users/1</vtb:url>
      </bpmn:extensionElements>
      <bpmn:incoming>Flow_1</bpmn:incoming>
      <bpmn:outgoing>Flow_2</bpmn:outgoing>
    </bpmn:serviceTask>

    <bpmn:sequenceFlow id="Flow_2" sourceRef="Task_Get" targetRef="Task_Validate"/>

    <bpmn:scriptTask id="Task_Validate" name="Validate User Data">
      <bpmn:extensionElements>
        <vtb:script><![CDATA[
          if (!response.data || !response.data.id) {
            return {isValid: false, errors: ["User ID missing"]};
          }
          if (!response.data.email) {
            return {isValid: false, errors: ["User email missing"]};
          }
          return {isValid: true, errors: []};
        ]]></vtb:script>
        <vtb:scriptType>javascript</vtb:scriptType>
      </bpmn:extensionElements>
      <bpmn:incoming>Flow_2</bpmn:incoming>
      <bpmn:outgoing>Flow_3</bpmn:outgoing>
    </bpmn:scriptTask>

    <bpmn:sequenceFlow id="Flow_3" sourceRef="Task_Validate" targetRef="End"/>

    <bpmn:endEvent id="End">
      <bpmn:incoming>Flow_3</bpmn:incoming>
    </bpmn:endEvent>

  </bpmn:process>

</bpmn:definitions>
```

**Результат:** Создается 1 сценарий с 1 Request блоком и 1 Validator блоком.

---

### Пример 3: Сценарий с ветвлениями (Gateway)

**Описание:** После GET запроса — две ветки: создание пользователя ИЛИ обновление.

```xml
<?xml version="1.0" encoding="UTF-8"?>
<bpmn:definitions xmlns:bpmn="http://www.omg.org/spec/BPMN/20100524/MODEL"
                  xmlns:vtb="http://vtb.ru/bpmn/extensions"
                  id="Definitions_Gateway"
                  targetNamespace="http://bpmn.io/schema/bpmn">

  <bpmn:process id="GatewayProcess" name="User CRUD Test" isExecutable="true">

    <bpmn:startEvent id="Start">
      <bpmn:outgoing>Flow_1</bpmn:outgoing>
    </bpmn:startEvent>

    <bpmn:sequenceFlow id="Flow_1" sourceRef="Start" targetRef="Task_GetUsers"/>

    <!-- Общая часть: Get Users -->
    <bpmn:serviceTask id="Task_GetUsers" name="Get All Users">
      <bpmn:extensionElements>
        <vtb:httpMethod>GET</vtb:httpMethod>
        <vtb:url>https://jsonplaceholder.typicode.com/users</vtb:url>
      </bpmn:extensionElements>
      <bpmn:incoming>Flow_1</bpmn:incoming>
      <bpmn:outgoing>Flow_2</bpmn:outgoing>
    </bpmn:serviceTask>

    <bpmn:sequenceFlow id="Flow_2" sourceRef="Task_GetUsers" targetRef="Gateway_1"/>

    <!-- Gateway - точка ветвления -->
    <bpmn:exclusiveGateway id="Gateway_1" name="Choose Operation">
      <bpmn:incoming>Flow_2</bpmn:incoming>
      <bpmn:outgoing>Flow_Create</bpmn:outgoing>
      <bpmn:outgoing>Flow_Update</bpmn:outgoing>
    </bpmn:exclusiveGateway>

    <!-- Ветка 1: Create User -->
    <bpmn:sequenceFlow id="Flow_Create" name="Create" sourceRef="Gateway_1" targetRef="Task_Create"/>

    <bpmn:serviceTask id="Task_Create" name="Create New User">
      <bpmn:extensionElements>
        <vtb:httpMethod>POST</vtb:httpMethod>
        <vtb:url>https://jsonplaceholder.typicode.com/users</vtb:url>
        <vtb:payload><![CDATA[
          {
            "name": "New User",
            "email": "new@example.com"
          }
        ]]></vtb:payload>
        <vtb:headers>
          <vtb:header key="Content-Type" value="application/json"/>
        </vtb:headers>
      </bpmn:extensionElements>
      <bpmn:incoming>Flow_Create</bpmn:incoming>
      <bpmn:outgoing>Flow_End1</bpmn:outgoing>
    </bpmn:serviceTask>

    <bpmn:sequenceFlow id="Flow_End1" sourceRef="Task_Create" targetRef="End_Create"/>

    <bpmn:endEvent id="End_Create">
      <bpmn:incoming>Flow_End1</bpmn:incoming>
    </bpmn:endEvent>

    <!-- Ветка 2: Update User -->
    <bpmn:sequenceFlow id="Flow_Update" name="Update" sourceRef="Gateway_1" targetRef="Task_Update"/>

    <bpmn:serviceTask id="Task_Update" name="Update Existing User">
      <bpmn:extensionElements>
        <vtb:httpMethod>PUT</vtb:httpMethod>
        <vtb:url>https://jsonplaceholder.typicode.com/users/1</vtb:url>
        <vtb:payload><![CDATA[
          {
            "name": "Updated User",
            "email": "updated@example.com"
          }
        ]]></vtb:payload>
        <vtb:headers>
          <vtb:header key="Content-Type" value="application/json"/>
        </vtb:headers>
      </bpmn:extensionElements>
      <bpmn:incoming>Flow_Update</bpmn:incoming>
      <bpmn:outgoing>Flow_End2</bpmn:outgoing>
    </bpmn:serviceTask>

    <bpmn:sequenceFlow id="Flow_End2" sourceRef="Task_Update" targetRef="End_Update"/>

    <bpmn:endEvent id="End_Update">
      <bpmn:incoming>Flow_End2</bpmn:incoming>
    </bpmn:endEvent>

  </bpmn:process>

</bpmn:definitions>
```

**Результат:** Создается **2 сценария**:
1. "User CRUD Test - Create" (Get Users → Create New User)
2. "User CRUD Test - Update" (Get Users → Update Existing User)

---

## API Endpoint

### POST /api/v1/scenarios/import-bpmn

**Описание:** Импортирует BPMN диаграмму и создает один или несколько сценариев.

**Параметры:**
- **Body** (text/plain): BPMN XML содержимое
- **Query параметр `projectId`** (UUID): ID проекта для создания сценариев

**Пример запроса:**

```bash
curl -X POST 'http://localhost:8080/api/v1/scenarios/import-bpmn?projectId=your-project-uuid' \
  -H 'Content-Type: text/plain' \
  --data-binary '@my-test-scenario.bpmn'
```

**Успешный ответ (201 Created):**

```json
{
  "success": true,
  "data": [
    {
      "id": "scenario-uuid-1",
      "name": "User CRUD Test - Create",
      "description": "Импортировано из BPMN 2.0 (ветка 1)",
      "flowConfig": { ... },
      "createdAt": "2025-11-21T10:00:00",
      "updatedAt": "2025-11-21T10:00:00"
    },
    {
      "id": "scenario-uuid-2",
      "name": "User CRUD Test - Update",
      "description": "Импортировано из BPMN 2.0 (ветка 2)",
      "flowConfig": { ... },
      "createdAt": "2025-11-21T10:00:00",
      "updatedAt": "2025-11-21T10:00:00"
    }
  ],
  "count": 2,
  "message": "Импортировано 2 сценариев из BPMN (с ветвлениями)"
}
```

**Ошибка (400 Bad Request):**

```json
{
  "success": false,
  "error": "BPMN_IMPORT_ERROR",
  "message": "BPMN файл не содержит ни одного процесса",
  "timestamp": "2025-11-21T10:00:00"
}
```

---

## Рекомендуемые редакторы

### Camunda Modeler (Рекомендуется)

**Скачать:** https://camunda.com/download/modeler/

**Преимущества:**
- Бесплатный, open-source
- Поддержка BPMN 2.0
- Properties panel для добавления extension elements
- Cross-platform (Windows, Mac, Linux)

**Как добавить vtb extensions:**
1. Выберите элемент (Service Task / Script Task)
2. Properties Panel → Extensions
3. Add Extension → Add Property
4. Namespace: `http://vtb.ru/bpmn/extensions`
5. Name: `httpMethod` / `url` / `payload` и т.д.

### bpmn.io (Web-based)

**URL:** https://demo.bpmn.io/

**Преимущества:**
- Работает в браузере
- Не требует установки
- Простой интерфейс

**Недостатки:**
- Сложнее добавлять custom extensions (нужно редактировать XML вручную)

### Visual Studio Code + BPMN Extension

**Extension:** https://marketplace.visualstudio.com/items?itemName=bpmn-io.vs-code-bpmn-io

Позволяет редактировать BPMN прямо в VS Code.

---

## Troubleshooting

### Ошибка: "BPMN файл не содержит ни одного процесса"

**Причина:** В BPMN definitions отсутствует элемент `<bpmn:process>`.

**Решение:** Убедитесь, что в файле есть:
```xml
<bpmn:process id="SomeId" isExecutable="true">
  <!-- элементы процесса -->
</bpmn:process>
```

### Ошибка: "Не удалось извлечь extension httpMethod"

**Причина:** Extension элементы не используют правильный namespace или отсутствуют.

**Решение:** Проверьте:
1. Namespace объявлен в `<bpmn:definitions>`: `xmlns:vtb="http://vtb.ru/bpmn/extensions"`
2. Extension элементы используют префикс `vtb:`: `<vtb:httpMethod>GET</vtb:httpMethod>`
3. Extension elements вложены в `<bpmn:extensionElements>`

### Импортируется только один сценарий вместо нескольких

**Причина:** Gateway отсутствует или неправильно связан sequence flows.

**Решение:**
- Добавьте `<bpmn:exclusiveGateway>` или `<bpmn:parallelGateway>`
- Убедитесь, что от gateway идут 2+ исходящих `<bpmn:sequenceFlow>`
- Каждый flow должен иметь атрибут `sourceRef="Gateway_Id"`

### Блоки создаются в неправильном порядке

**Причина:** Sequence flows нарушены или образуют цикл.

**Решение:**
- Проверьте, что каждый элемент имеет `<bpmn:incoming>` и `<bpmn:outgoing>`
- Убедитесь в отсутствии циклов (система прерывает обход при обнаружении)
- Используйте линейную последовательность элементов

### JSON payload не парсится

**Причина:** Невалидный JSON в `<vtb:payload>`.

**Решение:**
- Используйте CDATA: `<vtb:payload><![CDATA[{"key": "value"}]]></vtb:payload>`
- Проверьте JSON валидатором
- Избегайте специальных символов XML вне CDATA

---

## Пример полного workflow

1. **Создать BPMN диаграмму** в Camunda Modeler
2. **Добавить Service Tasks** для API вызовов
3. **Добавить Script Tasks** для валидаций (опционально)
4. **Добавить Gateway** для ветвлений (опционально)
5. **Добавить vtb extension elements** для каждого Task
6. **Сохранить .bpmn файл**
7. **Импортировать через API:**
   ```bash
   curl -X POST 'http://localhost:8080/api/v1/scenarios/import-bpmn?projectId={uuid}' \
     -H 'Content-Type: text/plain' \
     --data-binary '@my-scenario.bpmn'
   ```
8. **Проверить созданные сценарии** в UI или через GET /api/v1/scenarios

---

## Поддержка

При возникновении проблем:
1. Проверьте валидность BPMN файла
2. Проверьте логи сервера для деталей ошибки
3. Убедитесь, что все обязательные extension элементы присутствуют
4. Создайте issue в репозитории проекта

---

## Версия

Текущая версия BPMN import: **1.0.0**
Поддерживаемая спецификация: **BPMN 2.0**
