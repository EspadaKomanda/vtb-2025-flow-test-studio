import { NextResponse } from 'next/server';

// GET /api/mock/:endpointId - Получить mock ответ
export async function GET(request, { params }) {
  const { endpointId } = params;

  // Симуляция задержки
  await new Promise(resolve => setTimeout(resolve, 100));

  // Mock ответы для разных endpoints
  const mockResponses = {
    'products-list': {
      status_code: 200,
      body: {
        success: true,
        data: [
          { id: '1', name: 'Laptop', price: 1299.99, stock: 15 },
          { id: '2', name: 'Mouse', price: 29.99, stock: 150 },
          { id: '3', name: 'Keyboard', price: 89.99, stock: 45 }
        ],
        total: 3
      }
    },
    'user-profile': {
      status_code: 200,
      body: {
        id: 'user-123',
        email: 'john.doe@example.com',
        name: 'John Doe',
        role: 'admin',
        created_at: '2025-01-01T00:00:00Z'
      }
    },
    'payment-process': {
      status_code: 201,
      body: {
        transaction_id: 'txn-789456123',
        status: 'completed',
        amount: 129.99,
        currency: 'USD',
        processed_at: new Date().toISOString()
      }
    },
    'error-500': {
      status_code: 500,
      body: {
        error: 'Internal Server Error',
        message: 'Something went wrong'
      }
    },
    'error-404': {
      status_code: 404,
      body: {
        error: 'Not Found',
        message: 'Resource not found'
      }
    }
  };

  const mockResponse = mockResponses[endpointId] || {
    status_code: 200,
    body: {
      message: 'Mock response',
      endpoint_id: endpointId
    }
  };

  return NextResponse.json({
    success: true,
    data: mockResponse
  });
}
