/**
 * API Services
 * Сервисный слой для всех API вызовов
 */

import apiClient from './client';

/**
 * Projects Service
 */
export const projectsService = {
  /**
   * Получить список проектов
   */
  getAll: () => apiClient.get('/projects'),

  /**
   * Получить проект по ID
   */
  getById: (id) => apiClient.get(`/projects/${id}`),

  /**
   * Создать проект
   */
  create: (data) => apiClient.post('/projects', data),

  /**
   * Обновить проект
   */
  update: (id, data) => apiClient.put(`/projects/${id}`, data),

  /**
   * Удалить проект
   */
  delete: (id) => apiClient.delete(`/projects/${id}`),

  /**
   * Импортировать проект
   */
  import: (data) => apiClient.post('/projects/import', data),
};

/**
 * Scenarios Service
 */
export const scenariosService = {
  /**
   * Получить список сценариев
   */
  getAll: (projectId) =>
    apiClient.get('/scenarios', projectId ? { projectId: projectId } : {}),

  /**
   * Получить сценарий по ID
   */
  getById: (id) => apiClient.get(`/scenarios/${id}`),

  /**
   * Создать сценарий
   */
  create: (data) => apiClient.post('/scenarios', data),

  /**
   * Обновить сценарий
   */
  update: (id, data) => apiClient.put(`/scenarios/${id}`, data),

  /**
   * Удалить сценарий
   */
  delete: (id) => apiClient.delete(`/scenarios/${id}`),

  /**
   * Импортировать сценарий
   */
  import: (data) => apiClient.post('/scenarios/import', data),

  /**
   * Импортировать сценарий(и) из BPMN 2.0 диаграммы
   * @param {string} bpmnXml - BPMN XML содержимое
   * @param {string} projectId - UUID проекта
   * @returns {Promise} - Возвращает массив созданных сценариев
   */
  importBpmn: (bpmnXml, projectId) =>
    apiClient.post(`/scenarios/import-bpmn?projectId=${projectId}`, bpmnXml, {
      headers: { 'Content-Type': 'text/plain' },
    }),

  /**
   * Экспортировать сценарий
   */
  export: (id) => apiClient.get(`/scenarios/${id}/export`),

  /**
   * Клонировать сценарий
   */
  clone: (id) => apiClient.post(`/scenarios/${id}/clone`),

  /**
   * Создать версию сценария с изменёнными блоками
   */
  createVersion: (id, data) => apiClient.post(`/scenarios/${id}/create-version`, data),
};

/**
 * AI Service
 */
export const aiService = {
  /**
   * Сгенерировать тестовые данные
   */
  generate: (data) => apiClient.post('/ai/generate', data),

  /**
   * Регенерировать данные для блока
   */
  regenerate: (blockId, blockData) => apiClient.post(`/ai/regenerate/${blockId}`, blockData),

  /**
   * Регенерировать блок и последующие блоки с комментарием
   */
  regenerateWithComment: (blockId, comment) => apiClient.post(`/ai/regenerate-block/${blockId}`, { comment }),

  /**
   * Анализ API схемы
   */
  analyze: (data) => apiClient.post('/ai/analyze', data),

  /**
   * Получить рекомендации
   */
  getSuggestions: (scenario, executionResults) =>
    apiClient.get('/ai/suggestions', { scenario, executionResults }),

  /**
   * Сгенерировать сценарии на основе API спецификации
   */
  generateScenarios: (data) => apiClient.post('/ai/generate-scenarios', data),
};

/**
 * Run Service
 */
export const runService = {
  /**
   * Получить все прогоны
   */
  getAll: (scenarioId) => apiClient.get('/run', scenarioId ? { scenarioId } : {}),

  /**
   * Запустить прогон
   */
  start: (data) => apiClient.post('/run/start', data),

  /**
   * Получить статус прогона
   */
  getStatus: (id) => apiClient.get(`/run/${id}`),

  /**
   * Приостановить прогон
   */
  pause: (id) => apiClient.post(`/run/${id}/pause`),

  /**
   * Возобновить прогон
   */
  resume: (id) => apiClient.post(`/run/${id}/resume`),

  /**
   * Остановить прогон
   */
  stop: (id) => apiClient.post(`/run/${id}/stop`),
};

/**
 * Validator Service
 */
export const validatorService = {
  /**
   * Проверить ответ
   */
  check: (data) => apiClient.post('/validator/check', data),

  /**
   * Проверить схему
   */
  checkSchema: (data) => apiClient.post('/validator/schema', data),

  /**
   * Получить правила валидации
   */
  getRules: () => apiClient.get('/validator/rules'),
};

/**
 * Mock Service
 */
export const mockService = {
  /**
   * Получить mock ответ
   */
  getResponse: (endpointId) => apiClient.get(`/mock/${endpointId}`),

  /**
   * Настроить mock
   */
  configure: (data) => apiClient.post('/mock/configure', data),

  /**
   * Получить список mock сценариев
   */
  getScenarios: () => apiClient.get('/mock/scenarios'),

  /**
   * Создать mock сценарий
   */
  createScenario: (data) => apiClient.post('/mock/scenarios', data),
};
