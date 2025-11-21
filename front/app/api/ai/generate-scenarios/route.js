import { NextResponse } from 'next/server';

// POST /api/ai/generate-scenarios - Генерация тестовых сценариев через AI
export async function POST(request) {
  const body = await request.json();
  const { project_id, prompt, swagger_source, swagger_url, swagger_content } = body;

  // Симуляция работы AI (2-3 секунды)
  await new Promise(resolve => setTimeout(resolve, 2500));

  // Mock генерация сценариев на основе промпта и Swagger
  const generatedScenarios = [];

  // Анализируем промпт для определения типов тестов
  const needsCRUD = prompt.toLowerCase().includes('crud') || prompt.toLowerCase().includes('создай') || prompt.toLowerCase().includes('все операции');
  const needsValidation = prompt.toLowerCase().includes('валидац') || prompt.toLowerCase().includes('ошибок') || prompt.toLowerCase().includes('граничных');
  const needsAuth = prompt.toLowerCase().includes('auth') || prompt.toLowerCase().includes('аутент') || prompt.toLowerCase().includes('авториз');

  // Генерация CRUD сценариев
  if (needsCRUD) {
    generatedScenarios.push(
      {
        id: `gen-${Date.now()}-1`,
        project_id,
        name: 'Создание нового объекта (POST)',
        description: 'Тестирование создания нового ресурса через API',
        flow_config: {
          blocks: [
            {
              id: 'block-1',
              type: 'request',
              name: 'Create Resource',
              method: 'POST',
              url: '/api/resources',
              order_index: 0,
              payload: {
                name: 'Test Resource',
                status: 'active',
                value: 100
              },
              headers: {
                'Content-Type': 'application/json',
                'Authorization': 'Bearer test-token'
              }
            },
            {
              id: 'block-2',
              type: 'validator',
              name: 'Validate Response',
              order_index: 1,
              rules: [
                { type: 'status_code', expected: 201 },
                { type: 'json_schema', schema: { type: 'object', required: ['id', 'name'] } }
              ]
            }
          ]
        },
        created_at: new Date().toISOString(),
        updated_at: new Date().toISOString()
      },
      {
        id: `gen-${Date.now()}-2`,
        project_id,
        name: 'Получение списка объектов (GET)',
        description: 'Тестирование получения списка ресурсов с пагинацией',
        flow_config: {
          blocks: [
            {
              id: 'block-1',
              type: 'request',
              name: 'Get Resources List',
              method: 'GET',
              url: '/api/resources?page=1&limit=10',
              order_index: 0,
              headers: {
                'Authorization': 'Bearer test-token'
              }
            },
            {
              id: 'block-2',
              type: 'validator',
              name: 'Validate List Response',
              order_index: 1,
              rules: [
                { type: 'status_code', expected: 200 },
                { type: 'response_time', max_ms: 500 },
                { type: 'json_schema', schema: { type: 'object', required: ['data', 'total'] } }
              ]
            }
          ]
        },
        created_at: new Date().toISOString(),
        updated_at: new Date().toISOString()
      },
      {
        id: `gen-${Date.now()}-3`,
        project_id,
        name: 'Обновление объекта (PUT)',
        description: 'Тестирование обновления существующего ресурса',
        flow_config: {
          blocks: [
            {
              id: 'block-1',
              type: 'request',
              name: 'Update Resource',
              method: 'PUT',
              url: '/api/resources/123',
              order_index: 0,
              payload: {
                name: 'Updated Resource',
                status: 'inactive'
              },
              headers: {
                'Content-Type': 'application/json',
                'Authorization': 'Bearer test-token'
              }
            },
            {
              id: 'block-2',
              type: 'validator',
              name: 'Validate Update',
              order_index: 1,
              rules: [
                { type: 'status_code', expected: 200 }
              ]
            }
          ]
        },
        created_at: new Date().toISOString(),
        updated_at: new Date().toISOString()
      },
      {
        id: `gen-${Date.now()}-4`,
        project_id,
        name: 'Удаление объекта (DELETE)',
        description: 'Тестирование удаления ресурса',
        flow_config: {
          blocks: [
            {
              id: 'block-1',
              type: 'request',
              name: 'Delete Resource',
              method: 'DELETE',
              url: '/api/resources/123',
              order_index: 0,
              headers: {
                'Authorization': 'Bearer test-token'
              }
            },
            {
              id: 'block-2',
              type: 'validator',
              name: 'Validate Deletion',
              order_index: 1,
              rules: [
                { type: 'status_code', expected: 204 }
              ]
            }
          ]
        },
        created_at: new Date().toISOString(),
        updated_at: new Date().toISOString()
      }
    );
  }

  // Генерация сценариев валидации ошибок
  if (needsValidation) {
    generatedScenarios.push(
      {
        id: `gen-${Date.now()}-6`,
        project_id,
        name: 'Валидация: Граничные случаи',
        description: 'Тестирование граничных значений параметров',
        flow_config: {
          blocks: [
            {
              id: 'block-1',
              type: 'request',
              name: 'Test Max Value',
              method: 'POST',
              url: '/api/resources',
              order_index: 0,
              payload: {
                name: 'A'.repeat(255),
                value: 999999999
              },
              headers: {
                'Content-Type': 'application/json',
                'Authorization': 'Bearer test-token'
              }
            },
            {
              id: 'block-2',
              type: 'validator',
              name: 'Validate Boundary',
              order_index: 1,
              rules: [
                { type: 'status_code', expected: [200, 201, 400] }
              ]
            }
          ]
        },
        created_at: new Date().toISOString(),
        updated_at: new Date().toISOString()
      }
    );
  }

  // Генерация сценариев аутентификации
  if (needsAuth) {
    generatedScenarios.push(
      {
        id: `gen-${Date.now()}-7`,
        project_id,
        name: 'Аутентификация: Нет токена',
        description: 'Проверка доступа без токена аутентификации',
        flow_config: {
          blocks: [
            {
              id: 'block-1',
              type: 'request',
              name: 'Request Without Token',
              method: 'GET',
              url: '/api/resources',
              order_index: 0,
              headers: {}
            },
            {
              id: 'block-2',
              type: 'validator',
              name: 'Expect Unauthorized',
              order_index: 1,
              rules: [
                { type: 'status_code', expected: 401 }
              ]
            }
          ]
        },
        created_at: new Date().toISOString(),
        updated_at: new Date().toISOString()
      }
    );
  }

  // Если не было специфических запросов, генерируем базовый набор
  if (generatedScenarios.length === 0) {
    generatedScenarios.push(
      {
        id: `gen-${Date.now()}-default`,
        project_id,
        name: 'Базовый тестовый сценарий',
        description: 'Сгенерированный AI сценарий на основе Swagger спецификации',
        flow_config: {
          blocks: [
            {
              id: 'block-1',
              type: 'request',
              name: 'API Request',
              method: 'GET',
              url: '/api/endpoint',
              order_index: 0,
              headers: {
                'Content-Type': 'application/json'
              }
            },
            {
              id: 'block-2',
              type: 'validator',
              name: 'Validate Response',
              order_index: 1,
              rules: [
                { type: 'status_code', expected: 200 }
              ]
            }
          ]
        },
        created_at: new Date().toISOString(),
        updated_at: new Date().toISOString()
      }
    );
  }

  // Сохраняем сгенерированные сценарии в глобальное хранилище
  if (!global.mockScenarios) {
    global.mockScenarios = [];
  }

  generatedScenarios.forEach(scenario => {
    global.mockScenarios.push(scenario);
  });

  return NextResponse.json({
    success: true,
    data: {
      scenarios_count: generatedScenarios.length,
      scenarios: generatedScenarios,
      ai_model_version: 'mock-v1.0.0',
      swagger_source,
      prompt_analyzed: prompt
    },
    message: `Успешно сгенерировано ${generatedScenarios.length} тестовых сценариев`
  });
}
