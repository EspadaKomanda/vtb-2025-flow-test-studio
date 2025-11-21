/**
 * API Module Entry Point
 * Экспорт всех API сервисов и утилит
 */

export { default as apiClient } from './client';
export * from './config';
export * from './services';

// Re-export для удобства
export {
  projectsService,
  scenariosService,
  aiService,
  runService,
  validatorService,
  mockService,
} from './services';
