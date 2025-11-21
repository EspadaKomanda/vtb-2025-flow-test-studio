import { NextResponse } from 'next/server';

// Mock scenarios data - глобальное хранилище
if (!global.mockScenarios) {
  global.mockScenarios = [
  {
    id: '660e8400-e29b-41d4-a716-446655440001',
    project_id: '550e8400-e29b-41d4-a716-446655440001',
    name: 'Создание заказа',
    description: 'Полный процесс создания заказа от выбора товара до оплаты',
    flow_config: {
      blocks: [
        {
          id: 'block-1',
          type: 'request',
          name: 'Get Product',
          method: 'GET',
          url: '/api/products/123',
          order_index: 0
        },
        {
          id: 'block-2',
          type: 'validator',
          name: 'Validate Product Response',
          rules: ['status_code:200', 'schema_valid'],
          order_index: 1
        },
        {
          id: 'block-3',
          type: 'request',
          name: 'Add to Cart',
          method: 'POST',
          url: '/api/cart',
          order_index: 2
        }
      ]
    },
    created_at: '2025-01-03T10:00:00Z',
    updated_at: '2025-01-08T11:30:00Z'
  },
  {
    id: '660e8400-e29b-41d4-a716-446655440002',
    project_id: '550e8400-e29b-41d4-a716-446655440001',
    name: 'Регистрация пользователя',
    description: 'Процесс регистрации нового пользователя в системе',
    flow_config: {
      blocks: [
        {
          id: 'block-1',
          type: 'request',
          name: 'Register User',
          method: 'POST',
          url: '/api/users/register',
          order_index: 0
        },
        {
          id: 'block-2',
          type: 'validator',
          name: 'Check Registration',
          rules: ['status_code:201'],
          order_index: 1
        }
      ]
    },
    created_at: '2025-01-12T14:00:00Z',
    updated_at: new Date(Date.now() - 1000 * 60 * 45).toISOString()
  }
];
}

// GET /api/scenarios - Список сценариев
export async function GET(request) {
  const { searchParams } = new URL(request.url);
  const projectId = searchParams.get('project_id');

  // Симуляция задержки сети
  await new Promise(resolve => setTimeout(resolve, 250));

  let filteredScenarios = global.mockScenarios;

  if (projectId) {
    filteredScenarios = global.mockScenarios.filter(s => s.project_id === projectId);
  }

  return NextResponse.json({
    success: true,
    data: filteredScenarios,
    total: filteredScenarios.length
  });
}

// POST /api/scenarios - Создать сценарий
export async function POST(request) {
  const body = await request.json();

  // Симуляция задержки сети
  await new Promise(resolve => setTimeout(resolve, 400));

  const newScenario = {
    id: `660e8400-e29b-41d4-a716-${Date.now()}`,
    project_id: body.project_id,
    name: body.name || 'Новый сценарий',
    description: body.description || '',
    flow_config: body.flow_config || { blocks: [] },
    created_at: new Date().toISOString(),
    updated_at: new Date().toISOString()
  };

  global.mockScenarios.push(newScenario);

  return NextResponse.json({
    success: true,
    data: newScenario
  }, { status: 201 });
}
