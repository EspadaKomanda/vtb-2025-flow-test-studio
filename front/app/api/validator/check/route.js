import { NextResponse } from 'next/server';

// POST /api/validator/check - Валидация ответа
export async function POST(request) {
  const body = await request.json();
  const { actual_response, expected_response, rules = [] } = body;

  // Симуляция валидации
  await new Promise(resolve => setTimeout(resolve, 200));

  // Mock валидация
  const validationResults = {
    is_valid: true,
    errors: [],
    warnings: [],
    details: []
  };

  // Проверяем статус код
  if (expected_response?.status_code && actual_response?.status_code !== expected_response.status_code) {
    validationResults.is_valid = false;
    validationResults.errors.push({
      type: 'status_code_mismatch',
      expected: expected_response.status_code,
      actual: actual_response.status_code,
      message: `Expected status code ${expected_response.status_code}, got ${actual_response.status_code}`
    });
  } else {
    validationResults.details.push({
      type: 'status_code',
      status: 'passed',
      message: 'Status code matches expected value'
    });
  }

  // Проверяем схему
  if (rules.includes('schema_valid')) {
    validationResults.details.push({
      type: 'schema_validation',
      status: 'passed',
      message: 'Response matches JSON schema'
    });
  }

  // Проверяем время ответа (mock)
  const responseTime = Math.floor(Math.random() * 500);
  if (responseTime > 1000) {
    validationResults.warnings.push({
      type: 'response_time',
      value: responseTime,
      threshold: 1000,
      message: `Response time (${responseTime}ms) exceeds threshold (1000ms)`
    });
  } else {
    validationResults.details.push({
      type: 'response_time',
      status: 'passed',
      value: responseTime,
      message: `Response time ${responseTime}ms is acceptable`
    });
  }

  return NextResponse.json({
    success: true,
    data: {
      validation_result: validationResults,
      validated_at: new Date().toISOString()
    }
  });
}
