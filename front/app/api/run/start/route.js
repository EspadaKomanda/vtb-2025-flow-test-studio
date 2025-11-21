import { NextResponse } from 'next/server';

// POST /api/run/start - Запуск прогона сценария
export async function POST(request) {
  const body = await request.json();
  const { scenario_id, mode = 'sequential', config = {} } = body;

  // Симуляция создания прогона
  await new Promise(resolve => setTimeout(resolve, 300));

  const runId = `run-${Date.now()}-${Math.random().toString(36).substring(7)}`;

  const runData = {
    id: runId,
    scenario_id,
    status: 'running',
    mode,
    config,
    started_at: new Date().toISOString(),
    progress: {
      total_blocks: 3,
      completed_blocks: 0,
      current_block_id: 'block-1',
      percentage: 0
    },
    results: []
  };

  return NextResponse.json({
    success: true,
    data: runData,
    message: 'Run started successfully. Use WebSocket to monitor progress.',
    websocket_url: `/ws/run/${runId}/status`
  }, { status: 201 });
}
