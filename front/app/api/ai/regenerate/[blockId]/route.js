import { NextResponse } from 'next/server';

// POST /api/ai/regenerate/:blockId - Регенерация данных для блока
export async function POST(request, { params }) {
  const { blockId } = params;

  // Симуляция работы AI
  await new Promise(resolve => setTimeout(resolve, 1200));

  const regeneratedPayload = {
    user_id: `${Math.random().toString(36).substring(7)}`,
    email: `user${Math.floor(Math.random() * 1000)}@example.com`,
    name: ['Alice Smith', 'Bob Johnson', 'Charlie Brown'][Math.floor(Math.random() * 3)],
    age: Math.floor(Math.random() * 50) + 18,
    preferences: {
      notifications: Math.random() > 0.5,
      theme: Math.random() > 0.5 ? 'dark' : 'light'
    },
    tags: ['premium', 'verified', 'new'].slice(0, Math.floor(Math.random() * 3) + 1)
  };

  return NextResponse.json({
    success: true,
    data: {
      block_id: blockId,
      payload: regeneratedPayload,
      regenerated_at: new Date().toISOString(),
      ai_model_version: 'mock-v1.0.0'
    }
  });
}
