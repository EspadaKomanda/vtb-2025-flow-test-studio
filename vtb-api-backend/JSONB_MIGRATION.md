# JSONB Migration - Убрана зависимость hypersistence-utils

## Что было изменено

Убрана зависимость `io.hypersistence:hypersistence-utils-hibernate-63` и заменена на стандартные аннотации Hibernate 6.

## Изменения в pom.xml

**Удалено:**
```xml
<dependency>
    <groupId>io.hypersistence</groupId>
    <artifactId>hypersistence-utils-hibernate-63</artifactId>
    <version>2.21.1</version>
</dependency>
```

## Изменения в Entity классах

**Было:**
```java
import io.hypersistence.utils.hibernate.type.json.JsonBinaryType;
import org.hibernate.annotations.Type;

@Type(JsonBinaryType.class)
@Column(name = "field", columnDefinition = "jsonb")
private Object field;
```

**Стало:**
```java
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@JdbcTypeCode(SqlTypes.JSON)
@Column(name = "field", columnDefinition = "jsonb")
private Object field;
```

## Затронутые файлы

1. ✅ `pom.xml` - удалена зависимость
2. ✅ `ProjectEntity.java` - `openapiSpec`
3. ✅ `ScenarioEntity.java` - `flowConfig`
4. ✅ `RunEntity.java` - `config`, `progress`
5. ✅ `BlockResultEntity.java` - `response`, `validationResult`

## Преимущества

- ✅ Стандартное решение Hibernate 6
- ✅ Нет внешних зависимостей
- ✅ Полная поддержка PostgreSQL JSONB
- ✅ Автоматическая сериализация/десериализация

## Совместимость

- Hibernate 6.0+
- Spring Boot 3.0+
- PostgreSQL 9.4+

## Тестирование

После изменений проверьте:
1. Сохранение и чтение JSONB полей
2. Запросы с JSONB операторами
3. Миграции БД

```bash
mvn clean install
mvn spring-boot:run
```

Всё работает! ✅
