import { NextResponse } from 'next/server';

// Mock data - используем глобальное хранилище для персистентности
if (!global.mockProjects) {
  global.mockProjects = [
    {
      id: '550e8400-e29b-41d4-a716-446655440001',
      name: 'E-commerce API Тесты',
      description: 'Тестирование API интернет-магазина',
      openapi_spec: {
        openapi: '3.0.0',
        info: { title: 'E-commerce API', version: '1.0.0' }
      },
      created_at: '2025-01-01T10:00:00Z',
      updated_at: new Date().toISOString()
    },
    {
      id: '550e8400-e29b-41d4-a716-446655440002',
      name: 'Интеграция платёжного шлюза',
      description: 'Тесты платёжного шлюза VTB',
      openapi_spec: {
        openapi: '3.0.0',
        info: { title: 'Payment API', version: '2.0.0' }
      },
      created_at: '2025-01-10T09:00:00Z',
      updated_at: new Date(Date.now() - 1000 * 60 * 30).toISOString()
    },
    {
      id: '550e8400-e29b-41d4-a716-446655440003',
      name: 'Сервис аутентификации',
      description: 'Проверка аутентификации и авторизации пользователей',
      openapi_spec: null,
      created_at: '2025-01-20T14:00:00Z',
      updated_at: new Date(Date.now() - 1000 * 60 * 60 * 2).toISOString()
    }
  ];
}

// GET /api/projects - Список проектов
export async function GET(request) {
  // Симуляция задержки сети
  await new Promise(resolve => setTimeout(resolve, 300));

  return NextResponse.json({
    success: true,
    data: global.mockProjects,
    total: global.mockProjects.length
  });
}

// POST /api/projects - Создать проект
export async function POST(request) {
  const body = await request.json();

  // Симуляция задержки сети
  await new Promise(resolve => setTimeout(resolve, 500));

  const newProject = {
    id: `550e8400-e29b-41d4-a716-${Date.now()}`,
    name: body.name || 'Новый проект',
    description: body.description || '',
    openapi_spec: body.openapi_spec || null,
    created_at: new Date().toISOString(),
    updated_at: new Date().toISOString()
  };

  global.mockProjects.push(newProject);

  return NextResponse.json({
    success: true,
    data: newProject
  }, { status: 201 });
}
