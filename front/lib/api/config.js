/**
 * API Configuration
 * Настройка для переключения между mock и реальным Backend API
 */

// Режим работы API: 'mock' или 'real'
export const API_MODE = process.env.NEXT_PUBLIC_API_MODE || 'mock';

// URL Backend API (для продакшена)
export const BACKEND_API_URL = process.env.NEXT_PUBLIC_BACKEND_API_URL || 'http://localhost:8080/api/v1';

// URL Frontend Mock API (Next.js API routes)
export const MOCK_API_URL = '/api';

// WebSocket URL для Backend
export const BACKEND_WS_URL = process.env.NEXT_PUBLIC_BACKEND_WS_URL || 'ws://localhost:8080/ws';

/**
 * Получить базовый URL API в зависимости от режима
 */
export function getApiBaseUrl() {
  return API_MODE === 'mock' ? MOCK_API_URL : BACKEND_API_URL;
}

/**
 * Получить WebSocket URL
 */
export function getWebSocketUrl() {
  return API_MODE === 'mock' ? null : BACKEND_WS_URL;
}

/**
 * Проверить, используется ли mock режим
 */
export function isMockMode() {
  return API_MODE === 'mock';
}

/**
 * Логирование режима API (для отладки)
 */
export function logApiMode() {
  if (typeof window !== 'undefined') {
    console.log(`[API Config] Mode: ${API_MODE}`);
    console.log(`[API Config] Base URL: ${getApiBaseUrl()}`);
    console.log(`[API Config] WebSocket URL: ${getWebSocketUrl() || 'Not available in mock mode'}`);
  }
}
