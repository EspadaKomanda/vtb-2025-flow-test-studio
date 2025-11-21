import { NextResponse } from 'next/server';

// POST /api/ai/generate - Генерация тестовых данных
export async function POST(request) {
  const body = await request.json();
  const { schema, block_type } = body;

  // Симуляция работы AI (задержка)
  await new Promise(resolve => setTimeout(resolve, 1500));

  // Mock генерация на основе типа блока
  let generatedData = {};

  if (block_type === 'request') {
    generatedData = {
      payload: {
        user_id: '123e4567-e89b-12d3-a456-426614174000',
        email: 'test.user@example.com',
        name: 'Test User',
        age: 25,
        preferences: {
          notifications: true,
          theme: 'dark'
        },
        tags: ['premium', 'verified']
      },
      headers: {
        'Content-Type': 'application/json',
        'Authorization': 'Bearer mock-jwt-token-12345'
      },
      expected_response: {
        status_code: 200,
        body: {
          success: true,
          data: {
            id: '123e4567-e89b-12d3-a456-426614174000',
            email: 'test.user@example.com',
            created_at: '2025-01-09T12:00:00Z'
          }
        }
      }
    };
  } else if (block_type === 'validator') {
    generatedData = {
      rules: [
        {
          type: 'status_code',
          expected: 200,
          description: 'HTTP статус должен быть 200'
        },
        {
          type: 'json_schema',
          schema: {
            type: 'object',
            required: ['success', 'data'],
            properties: {
              success: { type: 'boolean' },
              data: { type: 'object' }
            }
          },
          description: 'Ответ должен соответствовать JSON схеме'
        },
        {
          type: 'response_time',
          max_ms: 500,
          description: 'Время ответа не более 500ms'
        }
      ]
    };
  }

  return NextResponse.json({
    success: true,
    data: {
      generated_at: new Date().toISOString(),
      ai_model_version: 'mock-v1.0.0',
      block_type,
      ...generatedData
    }
  });
}
