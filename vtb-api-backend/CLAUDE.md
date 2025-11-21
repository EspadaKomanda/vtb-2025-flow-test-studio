# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

**Flow Test Studio Backend** - Spring Boot backend for an API testing platform with visual scenario editor and AI-powered test data generation. The platform allows users to create, execute, and monitor complex API test scenarios with real-time WebSocket updates.

**Full Stack Context**: This backend is part of a complete full-stack application:
- **Backend** (this repo): Java 17 + Spring Boot - handles all business logic, database, and AI integration
- **Frontend**: Next.js 14 application located at `../front/` - provides visual UI, flow editor, and real-time monitoring
- **Communication**: REST API + WebSocket for real-time updates
- **Database**: PostgreSQL (managed entirely by backend, no direct frontend access)

## Technology Stack

- **Java 17** with Spring Boot 3.2.5
- **PostgreSQL 15** with JSONB for flexible schema storage
- **Maven** for dependency management
- **MapStruct** for DTO mapping (with Lombok integration)
- **WebSocket/STOMP** for real-time execution updates
- **WebFlux** for asynchronous HTTP requests
- **DeepSeek/ChatGPT API** for AI-powered test generation

## Essential Commands

### Full Stack Quick Start

```bash
# From parent directory (vtb_api/)
./start-full-stack.sh    # Starts both backend and frontend
./stop-all.sh            # Stops all services

# Or manually:
# Terminal 1 - Backend
cd vtb-api-backend
docker-compose up -d postgres
mvn spring-boot:run

# Terminal 2 - Frontend
cd ../front
npm install
npm run dev
```

### Backend Only

```bash
# Build project
mvn clean install

# Run application
mvn spring-boot:run

# Run as JAR
java -jar target/api-test-backend-0.0.1-SNAPSHOT.jar

# Start PostgreSQL via Docker
docker-compose up -d
```

### Database Management

```bash
# Check database status
docker-compose ps

# View PostgreSQL logs
docker-compose logs postgres

# Access pgAdmin UI
# URL: http://localhost:5050
# Email: admin@example.com / Password: admin
```

### Access Points After Startup

When both frontend and backend are running:
- **Frontend UI**: http://localhost:3000
- **Backend API**: http://localhost:8080
- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **OpenAPI Spec**: http://localhost:8080/api-docs
- **pgAdmin**: http://localhost:5050
- **Health Check**: http://localhost:8080/actuator/health

### Required Environment Variables

```bash
DB_URL=jdbc:postgresql://localhost:5432/vtb_api_test
DB_USER=postgres
DB_PASSWORD=postgres
DEEPSEEK_API_KEY=your-api-key-here
CORS_ORIGINS=http://localhost:3000
```

## Architecture Overview

The codebase follows a **modular Spring Boot architecture** with clear separation by feature domains:

### Core Modules

1. **project/** - Manages API testing projects and OpenAPI specifications
   - Stores OpenAPI specs as JSONB in PostgreSQL
   - Handles project CRUD and import functionality

2. **scenario/** - Test scenario management with flow-based configuration
   - `ScenarioEntity.flowConfig` stores entire test flow as JSONB
   - Supports clone, export/import operations
   - Each scenario belongs to a project

3. **run/** - Execution engine for running test scenarios
   - `RunEngineService` orchestrates sequential/parallel execution
   - `HttpExecutorService` performs actual HTTP requests
   - Real-time progress via WebSocket (`/topic/run/{runId}`)
   - Supports pause/resume/stop operations
   - Uses `ConcurrentHashMap<UUID, RunContext>` for managing active runs

4. **ai/** - AI-powered test data generation
   - `AiGeneratorService` - coordinates AI operations for payload generation
   - `AiScenarioGeneratorService` - full scenario generation with progress tracking
   - `AiBlockRegeneratorService` - regenerates specific blocks in existing scenarios
   - `ChatGptService` - communicates with DeepSeek API (ChatGPT-compatible)
   - `PromptTemplateService` - loads templates from `src/main/resources/templates/`
   - `OpenApiResolverService` - resolves $ref in OpenAPI specs using Swagger Parser
   - Generates payloads, analyzes OpenAPI specs, suggests improvements
   - Real-time progress via WebSocket (`/topic/ai/{taskId}`)

5. **validator/** - Response validation against expected results
   - JSON Schema validation support
   - Custom validation rules
   - `ScriptExecutorService` - executes JavaScript and Python validation scripts
   - Supports both inline validation and script-based validation

6. **mock/** - Mock API endpoints for testing

### Key Design Patterns

**JSONB Storage Pattern**: Complex objects (OpenAPI specs, flow configs, run progress) are stored as PostgreSQL JSONB using Hibernate 6's native support:

```java
@JdbcTypeCode(SqlTypes.JSON)
@Column(name = "field_name", columnDefinition = "jsonb")
private Map<String, Object> field;
```

**Important**: No external libraries (hypersistence-utils) are used. The project migrated to Hibernate 6's native `@JdbcTypeCode(SqlTypes.JSON)` annotation (see JSONB_MIGRATION.md).

**Async Execution Pattern**: Test scenarios run asynchronously with `@Async` and report progress via WebSocket:
- RunEngineService stores active runs in memory (`activeRuns` map)
- Each run has a `RunContext` for pause/resume coordination
- Progress updates sent to `/topic/run/{runId}`

**MapStruct + Lombok Integration**: DTOs are mapped using MapStruct with Lombok processing order configured in pom.xml (see `maven-compiler-plugin` annotation processor paths).

## Important Implementation Details

### Working with JSONB Fields

When reading JSONB fields from entities, Hibernate returns them as `Map<String, Object>`. When saving, convert objects to Map:

```java
// Reading
Map<String, Object> config = runEntity.getConfig();
RunProgressDto progress = objectMapper.convertValue(run.getProgress(), RunProgressDto.class);

// Writing
Map progressForDb = objectMapper.convertValue(progressDto, Map.class);
entity.setProgress(progressForDb);
```

### WebSocket Message Format

Real-time updates are sent via STOMP to `/topic/run/{runId}`:

```json
{
  "type": "progress",
  "runId": "uuid",
  "completed": 5,
  "total": 10,
  "percentage": 50,
  "currentBlockId": "uuid"
}
```

### AI Prompt Templates

AI prompts are loaded from `src/main/resources/templates/`:
- `generate_payload_prompt.txt` - payload generation
- `analyze_api_prompt.txt` - OpenAPI analysis
- `suggest_improvements_prompt.txt` - scenario improvements
- `generate_scenario.txt` - full scenario generation
- `select_endpoints.txt` - endpoint selection
- `create_api_map.txt` - API mapping

### Run Execution Flow

1. Client calls `POST /api/v1/run/start` with `scenarioId` and `mode`
2. `RunEngineService.startRun()` creates `RunEntity` and returns immediately
3. `executeAsync()` runs scenario blocks in separate thread
4. For each block:
   - Check if stopped/paused
   - Execute HTTP request via `HttpExecutorService`
   - Validate response if `expectedResponse` exists
   - Save `BlockResultEntity` to database
   - Send progress via WebSocket
5. On completion, set final status and send completion notification

### Exception Handling

Global exception handler in `exception/GlobalExceptionHandler.java` catches domain exceptions and returns appropriate HTTP responses. All domain exceptions extend base exception classes and include error codes.

## Common Development Tasks

### Documenting Changes

**IMPORTANT**: After completing any development task, bug fix, or feature implementation, always document it briefly in `SUMMARY_OF_TASKS.MD`:

```markdown
## [Date] - Brief Title
- What was done
- What issue was fixed
- Key changes made
```

This helps track project evolution and provides context for future development.

### Adding a New Module

1. Create package under `ru.vtb.apitest.<module>`
2. Follow structure: `controller/`, `service/`, `entity/`, `dto/`, `repository/`, `mapper/`
3. Use MapStruct for DTO mapping
4. Register controllers with `@RestController` and `@RequestMapping("/api/v1/<module>")`
5. Document the addition in `SUMMARY_OF_TASKS.MD`

### Modifying JSONB Schema

Since `spring.jpa.hibernate.ddl-auto=update` is enabled, schema changes happen automatically. However:
- Always use `Map<String, Object>` as the Java type for JSONB columns
- Use `ObjectMapper` for conversions between DTOs and Maps
- Test JSON serialization/deserialization thoroughly

### Working with AI Services

To add new AI functionality:
1. Create prompt template in `src/main/resources/templates/`
2. Add method in `PromptTemplateService` to load it
3. Add service method in `AiGeneratorService` using `chatGptService.sendRequest()`
4. Parse response with `chatGptService.parseJsonResponse()`

AI Service includes retry logic with configurable parameters:
- `chatgpt.retry.max-attempts` - max retry attempts (default: 3)
- `chatgpt.retry.delay-ms` - delay between retries (default: 1000ms)
- `chatgpt.parse.max-full-retries` - max full retries for JSON parsing (default: 2)
- `chatgpt.parse.max-fix-attempts` - max attempts to fix malformed JSON (default: 1)

### Adding Validation Scripts

The validator module supports JavaScript and Python scripts:
1. Scripts receive `response`, `statusCode`, and `context` variables
2. JavaScript executes via Java's ScriptEngine (Nashorn/GraalVM)
3. Python executes via subprocess with JSON I/O
4. Scripts must return `{isValid: boolean, errors: string[]}`

## Configuration Notes

- **Liquibase is disabled** (`spring.liquibase.enabled=false`), schema management uses Hibernate DDL auto-update
- **AI API is configurable**: Can use DeepSeek (default) or ChatGPT by changing environment variables
- **CORS origins** support multiple frontend URLs (default: localhost:3000, 3001, 3002)
- **Async pool size**: 5 core threads, 10 max threads (configurable in application.properties)

## API Documentation

Swagger UI available at: http://localhost:8080/swagger-ui.html
OpenAPI JSON at: http://localhost:8080/api-docs

## Frontend Integration

The backend is consumed by a Next.js 14 frontend application located at `../front/`.

### Frontend Architecture
- **State Management**: Zustand stores (`useProjectStore`, `useScenarioStore`, `useRunStore`)
- **API Layer**: Service abstraction in `lib/api/` (projects, scenarios, runs, ai, validator)
- **API Modes**:
  - **Mock Mode**: Uses Next.js API routes for local development
  - **Real Mode**: Connects to this backend (controlled by `NEXT_PUBLIC_API_MODE` env var)

### Frontend Configuration (../front/.env.local)
```bash
NEXT_PUBLIC_API_MODE=real
NEXT_PUBLIC_BACKEND_API_URL=http://localhost:8080/api/v1
NEXT_PUBLIC_BACKEND_WS_URL=ws://localhost:8080/ws
```

### Key Frontend Routes
- `/projects` - Projects dashboard
- `/projects/[id]` - Project details with scenarios
- `/scenarios/[id]` - Scenario flow editor
- `/runs` - Run history and monitoring
- `/runs/[id]` - Real-time run execution view

### Frontend Components Structure
- `components/flow/` - Flow editor UI (BPMN-like visualization)
- `components/common/` - Shared UI components
- `components/run/` - Run monitoring and progress display
- `components/project/` - Project management UI

### WebSocket Integration in Frontend
Frontend connects to `/ws` endpoint and subscribes to `/topic/run/{runId}` for real-time updates during test execution. It uses SockJS/STOMP client for WebSocket communication.

### Important: Backend-First Design
- All business logic resides in the backend
- Frontend is purely presentational and state management
- Database is never accessed directly from frontend
- All data operations go through REST API endpoints

## Related Documentation

- **JSONB Migration**: `JSONB_MIGRATION.md` - Details on Hibernate 6 migration from hypersistence-utils
- **Full Stack Setup**: `../FULL_STACK_SETUP.md` - Complete deployment guide
- **Quick Start**: `../QUICKSTART.md` - 5-minute startup guide
- **Frontend CLAUDE.md**: `../front/CLAUDE.md` - Frontend architecture details
- **Architecture Diagram**: `../front/ARCHITECTURE.md` - System-wide architecture overview

## Troubleshooting

### MapStruct compilation errors
MapStruct generates code during compilation. If you see mapper implementation errors:
```bash
mvn clean install -U
```

### JSONB serialization errors
Ensure you're using `Map<String, Object>` for JSONB fields, not custom DTOs directly. Use `ObjectMapper.convertValue()` for conversions.

### WebSocket connection issues
Check CORS configuration in `application.properties` - `spring.websocket.allowed-origins` must include frontend URL.

### AI API failures
Verify `DEEPSEEK_API_KEY` environment variable is set. Check logs for API response errors from `ChatGptService`.

### Frontend not connecting to backend
1. Verify backend is running: `curl http://localhost:8080/actuator/health`
2. Check frontend `.env.local` has `NEXT_PUBLIC_API_MODE=real`
3. Verify CORS origins in `application.properties` includes `http://localhost:3000`
4. Check browser console for CORS errors
5. Restart backend after changing CORS configuration

### WebSocket connection fails from frontend
- Ensure `spring.websocket.allowed-origins` in `application.properties` includes frontend URL
- Check that frontend `NEXT_PUBLIC_BACKEND_WS_URL` points to correct WebSocket endpoint
- Verify no firewall blocking WebSocket connections
- Look for WebSocket upgrade errors in browser Network tab
