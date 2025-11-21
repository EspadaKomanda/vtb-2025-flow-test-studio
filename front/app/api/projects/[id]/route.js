import { NextResponse } from 'next/server';

// GET /api/projects/:id - Детали проекта
export async function GET(request, { params }) {
  const { id } = params;

  // Симуляция задержки сети
  await new Promise(resolve => setTimeout(resolve, 200));

  const project = global.mockProjects?.find(p => p.id === id);

  if (!project) {
    return NextResponse.json({
      success: false,
      error: 'Project not found'
    }, { status: 404 });
  }

  return NextResponse.json({
    success: true,
    data: project
  });
}

// PUT /api/projects/:id - Обновить проект
export async function PUT(request, { params }) {
  const { id } = params;
  const body = await request.json();

  // Симуляция задержки сети
  await new Promise(resolve => setTimeout(resolve, 300));

  const projectIndex = global.mockProjects?.findIndex(p => p.id === id);

  if (projectIndex === -1 || projectIndex === undefined) {
    return NextResponse.json({
      success: false,
      error: 'Project not found'
    }, { status: 404 });
  }

  const updatedProject = {
    ...global.mockProjects[projectIndex],
    ...body,
    id, // сохраняем оригинальный ID
    updated_at: new Date().toISOString()
  };

  global.mockProjects[projectIndex] = updatedProject;

  return NextResponse.json({
    success: true,
    data: updatedProject
  });
}

// DELETE /api/projects/:id - Удалить проект
export async function DELETE(request, { params }) {
  const { id } = params;

  // Симуляция задержки сети
  await new Promise(resolve => setTimeout(resolve, 200));

  const projectIndex = global.mockProjects?.findIndex(p => p.id === id);

  if (projectIndex === -1 || projectIndex === undefined) {
    return NextResponse.json({
      success: false,
      error: 'Project not found'
    }, { status: 404 });
  }

  global.mockProjects.splice(projectIndex, 1);

  return NextResponse.json({
    success: true,
    message: 'Project deleted successfully'
  });
}
