import { NextResponse } from 'next/server';

// GET /api/scenarios/:id
export async function GET(request, { params }) {
  const { id } = params;

  await new Promise(resolve => setTimeout(resolve, 200));

  const scenario = global.mockScenarios?.find(s => s.id === id);

  if (!scenario) {
    return NextResponse.json({
      success: false,
      error: 'Scenario not found'
    }, { status: 404 });
  }

  return NextResponse.json({
    success: true,
    data: scenario
  });
}

// PUT /api/scenarios/:id
export async function PUT(request, { params }) {
  const { id } = params;
  const body = await request.json();

  await new Promise(resolve => setTimeout(resolve, 300));

  const scenarioIndex = global.mockScenarios?.findIndex(s => s.id === id);

  if (scenarioIndex === -1 || scenarioIndex === undefined) {
    return NextResponse.json({
      success: false,
      error: 'Scenario not found'
    }, { status: 404 });
  }

  const updatedScenario = {
    ...global.mockScenarios[scenarioIndex],
    ...body,
    id,
    updated_at: new Date().toISOString()
  };

  global.mockScenarios[scenarioIndex] = updatedScenario;

  return NextResponse.json({
    success: true,
    data: updatedScenario
  });
}

// DELETE /api/scenarios/:id
export async function DELETE(request, { params }) {
  const { id } = params;

  await new Promise(resolve => setTimeout(resolve, 200));

  const scenarioIndex = global.mockScenarios?.findIndex(s => s.id === id);

  if (scenarioIndex === -1 || scenarioIndex === undefined) {
    return NextResponse.json({
      success: false,
      error: 'Scenario not found'
    }, { status: 404 });
  }

  global.mockScenarios.splice(scenarioIndex, 1);

  return NextResponse.json({
    success: true,
    message: 'Scenario deleted successfully'
  });
}
