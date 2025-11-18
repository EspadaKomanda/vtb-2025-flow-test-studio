package ru.vtb.apitest.mock.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.vtb.apitest.mock.dto.ApiErrorResponse;
import ru.vtb.apitest.mock.dto.CreateUserRequest;
import ru.vtb.apitest.mock.dto.MockUserDto;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/mock/users")
@Slf4j
@Tag(name = "Mock Users API", description = "Тестовое API для управления пользователями")
public class MockUserController {

    // In-memory хранилище пользователей
    private final Map<UUID, MockUserDto> users = new ConcurrentHashMap<>();

    public MockUserController() {
        // Добавляем тестовых пользователей при старте
        initTestUsers();
    }

    private void initTestUsers() {
        MockUserDto user1 = MockUserDto.builder()
                .id(UUID.randomUUID())
                .firstName("Иван")
                .lastName("Иванов")
                .email("ivan@example.com")
                .age(25)
                .city("Москва")
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        MockUserDto user2 = MockUserDto.builder()
                .id(UUID.randomUUID())
                .firstName("Мария")
                .lastName("Петрова")
                .email("maria@example.com")
                .age(30)
                .city("Санкт-Петербург")
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        MockUserDto user3 = MockUserDto.builder()
                .id(UUID.randomUUID())
                .firstName("Петр")
                .lastName("Сидоров")
                .email("petr@example.com")
                .age(28)
                .city("Казань")
                .active(false)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        users.put(user1.getId(), user1);
        users.put(user2.getId(), user2);
        users.put(user3.getId(), user3);
    }

    @GetMapping
    @Operation(
            summary = "Получить список пользователей",
            description = "Возвращает список всех пользователей с возможностью фильтрации по городу, активности и возрасту"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Успешно получен список пользователей",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = Object.class),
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
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Внутренняя ошибка сервера",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class)
                    )
            )
    })
    public ResponseEntity<Map<String, Object>> getAllUsers(
            @Parameter(description = "Фильтр по городу") @RequestParam(required = false) String city,
            @Parameter(description = "Фильтр по активности") @RequestParam(required = false) Boolean active,
            @Parameter(description = "Минимальный возраст") @RequestParam(required = false) Integer minAge,
            @Parameter(description = "Максимальный возраст") @RequestParam(required = false) Integer maxAge
    ) {
        log.info("GET /api/v1/mock/users - city: {}, active: {}, minAge: {}, maxAge: {}",
                city, active, minAge, maxAge);

        List<MockUserDto> filteredUsers = users.values().stream()
                .filter(user -> city == null || city.equalsIgnoreCase(user.getCity()))
                .filter(user -> active == null || active.equals(user.getActive()))
                .filter(user -> minAge == null || user.getAge() >= minAge)
                .filter(user -> maxAge == null || user.getAge() <= maxAge)
                .sorted(Comparator.comparing(MockUserDto::getCreatedAt).reversed())
                .collect(Collectors.toList());

        return ResponseEntity.ok(Map.of(
                "success", true,
                "data", filteredUsers,
                "total", filteredUsers.size()
        ));
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Получить пользователя по ID",
            description = "Возвращает информацию о конкретном пользователе по его уникальному идентификатору"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Пользователь найден",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            examples = @ExampleObject(
                                    name = "Успешный ответ",
                                    value = """
                                            {
                                              "success": true,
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
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Пользователь не найден",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(
                                    name = "Пользователь не найден",
                                    value = """
                                            {
                                              "success": false,
                                              "error": "USER_NOT_FOUND",
                                              "message": "Пользователь с ID 550e8400-e29b-41d4-a916-446655440000 не найден"
                                            }
                                            """
                            )
                    )
            )
    })
    public ResponseEntity<Map<String, Object>> getUserById(
            @Parameter(
                    description = "ID пользователя (UUID)",
                    required = true,
                    example = "550e8400-e29b-41d4-a916-446655440000"
            ) @PathVariable UUID id
    ) {
        log.info("GET /api/v1/mock/users/{}", id);

        MockUserDto user = users.get(id);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                    "success", false,
                    "error", "USER_NOT_FOUND",
                    "message", "Пользователь с ID " + id + " не найден"
            ));
        }

        return ResponseEntity.ok(Map.of(
                "success", true,
                "data", user
        ));
    }

    @PostMapping
    @Operation(
            summary = "Создать нового пользователя",
            description = "Создает нового пользователя и возвращает его данные с автогенерированным ID",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Данные нового пользователя",
                    required = true,
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = CreateUserRequest.class),
                            examples = @ExampleObject(
                                    name = "Создание пользователя",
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
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Пользователь успешно создан",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            examples = @ExampleObject(
                                    name = "Успешное создание",
                                    value = """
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
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Некорректные данные",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(
                                    name = "Невалидный email",
                                    value = """
                                            {
                                              "success": false,
                                              "error": "VALIDATION_ERROR",
                                              "message": "Некорректный email"
                                            }
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Пользователь с таким email уже существует",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(
                                    name = "Email уже существует",
                                    value = """
                                            {
                                              "success": false,
                                              "error": "EMAIL_ALREADY_EXISTS",
                                              "message": "Пользователь с email ivan@example.com уже существует"
                                            }
                                            """
                            )
                    )
            )
    })
    public ResponseEntity<Map<String, Object>> createUser(
            @Valid @RequestBody CreateUserRequest userDto
    ) {
        log.info("POST /api/v1/mock/users - Creating user: {}", userDto.getEmail());

        // Проверка на дубликат email
        boolean emailExists = users.values().stream()
                .anyMatch(u -> u.getEmail().equalsIgnoreCase(userDto.getEmail()));

        if (emailExists) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                    "success", false,
                    "error", "EMAIL_ALREADY_EXISTS",
                    "message", "Пользователь с email " + userDto.getEmail() + " уже существует"
            ));
        }

        // Маппинг CreateUserRequest в MockUserDto
        UUID id = UUID.randomUUID();
        MockUserDto newUser = MockUserDto.builder()
                .id(id)
                .firstName(userDto.getFirstName())
                .lastName(userDto.getLastName())
                .email(userDto.getEmail())
                .age(userDto.getAge())
                .city(userDto.getCity())
                .active(userDto.getActive() != null ? userDto.getActive() : true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        users.put(id, newUser);

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "success", true,
                "data", newUser,
                "message", "Пользователь успешно создан"
        ));
    }

    @PutMapping("/{id}")
    @Operation(
            summary = "Обновить пользователя",
            description = "Обновляет данные существующего пользователя"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Пользователь успешно обновлен"),
            @ApiResponse(responseCode = "404", description = "Пользователь не найден"),
            @ApiResponse(responseCode = "400", description = "Некорректные данные")
    })
    public ResponseEntity<Map<String, Object>> updateUser(
            @Parameter(description = "ID пользователя", required = true) @PathVariable UUID id,
            @Valid @RequestBody MockUserDto userDto
    ) {
        log.info("PUT /api/v1/mock/users/{}", id);

        MockUserDto existingUser = users.get(id);
        if (existingUser == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                    "success", false,
                    "error", "USER_NOT_FOUND",
                    "message", "Пользователь с ID " + id + " не найден"
            ));
        }

        // Проверка на дубликат email (кроме текущего пользователя)
        boolean emailExists = users.values().stream()
                .anyMatch(u -> !u.getId().equals(id) && u.getEmail().equalsIgnoreCase(userDto.getEmail()));

        if (emailExists) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                    "success", false,
                    "error", "EMAIL_ALREADY_EXISTS",
                    "message", "Пользователь с email " + userDto.getEmail() + " уже существует"
            ));
        }

        userDto.setId(id);
        userDto.setCreatedAt(existingUser.getCreatedAt());
        userDto.setUpdatedAt(LocalDateTime.now());

        users.put(id, userDto);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "data", userDto,
                "message", "Пользователь успешно обновлен"
        ));
    }

    @PatchMapping("/{id}")
    @Operation(
            summary = "Частично обновить пользователя",
            description = "Обновляет только переданные поля пользователя"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Пользователь успешно обновлен"),
            @ApiResponse(responseCode = "404", description = "Пользователь не найден")
    })
    public ResponseEntity<Map<String, Object>> patchUser(
            @Parameter(description = "ID пользователя", required = true) @PathVariable UUID id,
            @RequestBody Map<String, Object> updates
    ) {
        log.info("PATCH /api/v1/mock/users/{} - updates: {}", id, updates);

        MockUserDto user = users.get(id);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                    "success", false,
                    "error", "USER_NOT_FOUND",
                    "message", "Пользователь с ID " + id + " не найден"
            ));
        }

        // Обновляем только переданные поля
        if (updates.containsKey("first_name")) {
            user.setFirstName((String) updates.get("first_name"));
        }
        if (updates.containsKey("last_name")) {
            user.setLastName((String) updates.get("last_name"));
        }
        if (updates.containsKey("email")) {
            user.setEmail((String) updates.get("email"));
        }
        if (updates.containsKey("age")) {
            user.setAge((Integer) updates.get("age"));
        }
        if (updates.containsKey("city")) {
            user.setCity((String) updates.get("city"));
        }
        if (updates.containsKey("active")) {
            user.setActive((Boolean) updates.get("active"));
        }

        user.setUpdatedAt(LocalDateTime.now());
        users.put(id, user);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "data", user,
                "message", "Пользователь успешно обновлен"
        ));
    }

    @DeleteMapping("/{id}")
    @Operation(
            summary = "Удалить пользователя",
            description = "Удаляет пользователя по ID и возвращает данные удалённого пользователя"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Пользователь успешно удален",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            examples = @ExampleObject(
                                    name = "Успешное удаление",
                                    value = """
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
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Пользователь не найден",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(
                                    name = "Пользователь не найден",
                                    value = """
                                            {
                                              "success": false,
                                              "error": "USER_NOT_FOUND",
                                              "message": "Пользователь с ID 550e8400-e29b-41d4-a916-446655440000 не найден"
                                            }
                                            """
                            )
                    )
            )
    })
    public ResponseEntity<Map<String, Object>> deleteUser(
            @Parameter(
                    description = "ID пользователя (UUID)",
                    required = true,
                    example = "550e8400-e29b-41d4-a916-446655440000"
            ) @PathVariable UUID id
    ) {
        log.info("DELETE /api/v1/mock/users/{}", id);

        MockUserDto user = users.remove(id);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                    "success", false,
                    "error", "USER_NOT_FOUND",
                    "message", "Пользователь с ID " + id + " не найден"
            ));
        }

        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Пользователь успешно удален",
                "data", user
        ));
    }

    @PostMapping("/{id}/activate")
    @Operation(
            summary = "Активировать пользователя",
            description = "Устанавливает статус пользователя как активный"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Пользователь успешно активирован"),
            @ApiResponse(responseCode = "404", description = "Пользователь не найден")
    })
    public ResponseEntity<Map<String, Object>> activateUser(
            @Parameter(description = "ID пользователя", required = true) @PathVariable UUID id
    ) {
        log.info("POST /api/v1/mock/users/{}/activate", id);

        MockUserDto user = users.get(id);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                    "success", false,
                    "error", "USER_NOT_FOUND",
                    "message", "Пользователь с ID " + id + " не найден"
            ));
        }

        user.setActive(true);
        user.setUpdatedAt(LocalDateTime.now());

        return ResponseEntity.ok(Map.of(
                "success", true,
                "data", user,
                "message", "Пользователь активирован"
        ));
    }

    @PostMapping("/{id}/deactivate")
    @Operation(
            summary = "Деактивировать пользователя",
            description = "Устанавливает статус пользователя как неактивный"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Пользователь успешно деактивирован"),
            @ApiResponse(responseCode = "404", description = "Пользователь не найден")
    })
    public ResponseEntity<Map<String, Object>> deactivateUser(
            @Parameter(description = "ID пользователя", required = true) @PathVariable UUID id
    ) {
        log.info("POST /api/v1/mock/users/{}/deactivate", id);

        MockUserDto user = users.get(id);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                    "success", false,
                    "error", "USER_NOT_FOUND",
                    "message", "Пользователь с ID " + id + " не найден"
            ));
        }

        user.setActive(false);
        user.setUpdatedAt(LocalDateTime.now());

        return ResponseEntity.ok(Map.of(
                "success", true,
                "data", user,
                "message", "Пользователь деактивирован"
        ));
    }

    @GetMapping("/search")
    @Operation(
            summary = "Поиск пользователей",
            description = "Поиск пользователей по имени, фамилии или email"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Результаты поиска"),
            @ApiResponse(responseCode = "400", description = "Некорректный запрос")
    })
    public ResponseEntity<Map<String, Object>> searchUsers(
            @Parameter(description = "Поисковый запрос", required = true) @RequestParam String query
    ) {
        log.info("GET /api/v1/mock/users/search?query={}", query);

        if (query == null || query.trim().length() < 2) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "INVALID_QUERY",
                    "message", "Поисковый запрос должен содержать минимум 2 символа"
            ));
        }

        String lowerQuery = query.toLowerCase();
        List<MockUserDto> results = users.values().stream()
                .filter(user ->
                        user.getFirstName().toLowerCase().contains(lowerQuery) ||
                                user.getLastName().toLowerCase().contains(lowerQuery) ||
                                user.getEmail().toLowerCase().contains(lowerQuery)
                )
                .collect(Collectors.toList());

        return ResponseEntity.ok(Map.of(
                "success", true,
                "data", results,
                "total", results.size(),
                "query", query
        ));
    }
}
