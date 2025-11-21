import { NextResponse } from 'next/server';

// Mock run data - используем глобальное хранилище
if (!global.mockRuns) {
  global.mockRuns = {};
}

// Функция генерации случайных результатов
function generateRandomRunResults(id, scenario_id) {
  const hasFailure = Math.random() < 0.3; // 30% шанс неудачи
  const totalBlocks = Math.floor(Math.random() * 4) + 2; // 2-5 блоков
  const failureBlock = hasFailure ? Math.floor(Math.random() * totalBlocks) : -1;

  const results = [];
  const startTime = Date.now() - Math.random() * 10000; // Начало от 0 до 10 секунд назад

  for (let i = 0; i < totalBlocks; i++) {
    const blockId = `block-${i + 1}`;
    const isFailed = hasFailure && i === failureBlock;
    const isValidator = Math.random() < 0.3; // 30% шанс что это валидатор

    if (isFailed) {
      // Генерация неудачного блока
      if (isValidator) {
        results.push({
          block_id: blockId,
          status: 'failed',
          validation_result: {
            is_valid: false,
            errors: [
              { field: ['price', 'email', 'status', 'quantity'][Math.floor(Math.random() * 4)],
                message: ['Must be a positive number', 'Invalid format', 'Required field missing', 'Out of range'][Math.floor(Math.random() * 4)] }
            ]
          },
          execution_time_ms: Math.floor(Math.random() * 50) + 5,
          error: 'Validation failed'
        });
      } else {
        const errorCode = [400, 401, 403, 404, 500, 503][Math.floor(Math.random() * 6)];
        results.push({
          block_id: blockId,
          status: 'failed',
          response: {
            status_code: errorCode,
            body: {
              error: ['Bad Request', 'Unauthorized', 'Forbidden', 'Not Found', 'Internal Server Error', 'Service Unavailable'][Math.floor(Math.random() * 6)],
              message: ['Invalid parameters', 'Authentication required', 'Access denied', 'Resource not found', 'Server error', 'Service temporarily unavailable'][Math.floor(Math.random() * 6)]
            }
          },
          execution_time_ms: Math.floor(Math.random() * 3000) + 500,
          error: `HTTP ${errorCode}`
        });
      }
      break; // Прекращаем выполнение после ошибки
    } else {
      // Генерация успешного блока
      if (isValidator) {
        results.push({
          block_id: blockId,
          status: 'success',
          validation_result: {
            is_valid: true,
            errors: []
          },
          execution_time_ms: Math.floor(Math.random() * 30) + 5
        });
      } else {
        const responseData = {
          id: Math.random().toString(36).substring(7),
          timestamp: new Date().toISOString(),
          data: {
            value: Math.floor(Math.random() * 1000),
            status: ['active', 'pending', 'completed'][Math.floor(Math.random() * 3)]
          }
        };

        results.push({
          block_id: blockId,
          status: 'success',
          response: {
            status_code: [200, 201][Math.floor(Math.random() * 2)],
            body: responseData
          },
          execution_time_ms: Math.floor(Math.random() * 800) + 100
        });
      }
    }
  }

  const completedBlocks = results.length;
  const status = hasFailure ? 'failed' : 'completed';
  const duration = Math.floor(Math.random() * 5000) + 2000;

  return {
    id,
    scenario_id,
    status,
    mode: 'sequential',
    started_at: new Date(startTime).toISOString(),
    completed_at: new Date(startTime + duration).toISOString(),
    progress: {
      total_blocks: totalBlocks,
      completed_blocks: completedBlocks,
      current_block_id: status === 'failed' ? results[results.length - 1].block_id : null,
      percentage: Math.floor((completedBlocks / totalBlocks) * 100)
    },
    results,
    ...(hasFailure && { error: `Pipeline failed at ${results[results.length - 1].block_id}: ${results[results.length - 1].error}` })
  };
}

// GET /api/run/:id - Получить статус прогона
export async function GET(request, { params }) {
  const { id } = params;

  await new Promise(resolve => setTimeout(resolve, 150));

  // Генерируем mock данные если их нет
  if (!global.mockRuns[id]) {
    global.mockRuns[id] = generateRandomRunResults(id, '660e8400-e29b-41d4-a716-446655440001');
  }

  return NextResponse.json({
    success: true,
    data: global.mockRuns[id]
  });
}

// POST /api/run/:id/pause - Приостановить прогон
export async function POST(request, { params }) {
  const { id } = params;
  const body = await request.json();
  const { action } = body; // pause, resume, stop

  await new Promise(resolve => setTimeout(resolve, 100));

  if (!global.mockRuns[id]) {
    return NextResponse.json({
      success: false,
      error: 'Run not found'
    }, { status: 404 });
  }

  // Обновляем статус
  if (action === 'pause') {
    global.mockRuns[id].status = 'paused';
  } else if (action === 'resume') {
    global.mockRuns[id].status = 'running';
  } else if (action === 'stop') {
    global.mockRuns[id].status = 'stopped';
    global.mockRuns[id].completed_at = new Date().toISOString();
  }

  return NextResponse.json({
    success: true,
    data: global.mockRuns[id],
    message: `Run ${action}d successfully`
  });
}
