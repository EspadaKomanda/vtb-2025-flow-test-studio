'use client';

import { useState, useEffect } from 'react';
import { FiX, FiLock, FiUnlock, FiRefreshCw } from 'react-icons/fi';
import Button from '../common/Button';
import JsonViewer from '../common/JsonViewer';
import { aiService } from '@/lib/api';

export default function BlockConfigModal({ block, onClose, onSave, onRegenerateSuccess }) {
  const [formData, setFormData] = useState({
    name: block?.name || '',
    type: block?.type || 'request',
    method: block?.method || 'GET',
    url: block?.url || '',
    payload: block?.payload || {},
    headers: block?.headers || {},
    expected_response: block?.expected_response || {},
    rules: block?.rules || [],
    script: block?.script || '',
    scriptType: block?.scriptType || 'javascript',
    is_locked: block?.is_locked || false,
  });

  // Извлекаем авторизацию из headers если есть
  const [authConfig, setAuthConfig] = useState({
    enabled: false,
    type: 'bearer', // bearer, basic, api-key
    token: '',
    username: '',
    password: '',
    apiKey: '',
    apiKeyHeader: 'X-API-Key',
  });

  // Инициализация authConfig из headers при загрузке
  useEffect(() => {
    if (block?.headers) {
      const authHeader = block.headers['Authorization'];
      if (authHeader) {
        if (authHeader.startsWith('Bearer ')) {
          setAuthConfig(prev => ({
            ...prev,
            enabled: true,
            type: 'bearer',
            token: authHeader.replace('Bearer ', ''),
          }));
        } else if (authHeader.startsWith('Basic ')) {
          const decoded = atob(authHeader.replace('Basic ', ''));
          const [username, password] = decoded.split(':');
          setAuthConfig(prev => ({
            ...prev,
            enabled: true,
            type: 'basic',
            username: username || '',
            password: password || '',
          }));
        }
      } else {
        // Проверяем API Key
        const apiKeyHeader = Object.keys(block.headers).find(key =>
          key.toLowerCase().includes('api') && key.toLowerCase().includes('key')
        );
        if (apiKeyHeader) {
          setAuthConfig(prev => ({
            ...prev,
            enabled: true,
            type: 'api-key',
            apiKey: block.headers[apiKeyHeader],
            apiKeyHeader: apiKeyHeader,
          }));
        }
      }
    }
  }, [block]);

  const [validationMode, setValidationMode] = useState(
    block?.script && block.script.trim() ? 'script' : 'rules'
  );

  const [generating, setGenerating] = useState(false);
  const [showCommentModal, setShowCommentModal] = useState(false);
  const [regenerateComment, setRegenerateComment] = useState('');

  useEffect(() => {
    if (block) {
      // Не устанавливаем headers напрямую - они будут установлены через authConfig
      const headers = block.headers || { 'Content-Type': 'application/json' };

      setFormData({
        name: block.name || '',
        type: block.type || 'request',
        method: block.method || 'GET',
        url: block.url || '',
        payload: block.payload || {},
        headers: headers,
        expected_response: block.expected_response || {},
        rules: block.rules || [],
        script: block.script || '',
        scriptType: block.scriptType || 'javascript',
        is_locked: block.is_locked || false,
      });
      setValidationMode(block.script && block.script.trim() ? 'script' : 'rules');
    }
  }, [block]);

  const handleGeneratePayload = async () => {
    setGenerating(true);
    try {
      const response = await aiService.generate({
        block_type: formData.type,
        schema: {},
      });

      if (response.data.payload) {
        setFormData(prev => ({
          ...prev,
          payload: response.data.payload,
          headers: response.data.headers || prev.headers,
          expected_response: response.data.expected_response || prev.expected_response,
        }));
      }
    } catch (error) {
      alert('Failed to generate payload: ' + error.message);
    } finally {
      setGenerating(false);
    }
  };

  const handleRegeneratePayload = () => {
    if (!block?.id) return;
    setShowCommentModal(true);
  };

  const handleConfirmRegenerate = async () => {
    if (!block?.id) return;

    setShowCommentModal(false);
    setGenerating(true);
    try {
      const response = await aiService.regenerateWithComment(block.id, regenerateComment);

      // API теперь возвращает данные о новой версии сценария
      const result = response.data;
      const newScenarioId = result.newScenarioId;
      const newScenarioName = result.newScenarioName;

      // Закрыть модальное окно
      onClose();

      // Показать сообщение о создании новой версии
      alert(`Создана новая версия сценария: ${newScenarioName}\n\nСейчас вы будете перенаправлены на новый сценарий.`);

      // Перенаправить на страницу нового сценария
      window.location.href = `/scenarios/${newScenarioId}`;
    } catch (error) {
      alert('Failed to regenerate block: ' + error.message);
      setGenerating(false);
      setRegenerateComment('');
    }
  };

  const handleSave = () => {
    // Подготовка headers с авторизацией
    let updatedHeaders = { ...formData.headers };

    // Удаляем старые заголовки авторизации
    delete updatedHeaders['Authorization'];
    Object.keys(updatedHeaders).forEach(key => {
      if (key.toLowerCase().includes('api') && key.toLowerCase().includes('key')) {
        delete updatedHeaders[key];
      }
    });

    // Добавляем новую авторизацию если включена
    if (authConfig.enabled) {
      if (authConfig.type === 'bearer' && authConfig.token) {
        updatedHeaders['Authorization'] = `Bearer ${authConfig.token}`;
      } else if (authConfig.type === 'basic' && authConfig.username) {
        const credentials = btoa(`${authConfig.username}:${authConfig.password}`);
        updatedHeaders['Authorization'] = `Basic ${credentials}`;
      } else if (authConfig.type === 'api-key' && authConfig.apiKey) {
        updatedHeaders[authConfig.apiKeyHeader] = authConfig.apiKey;
      }
    }

    onSave({
      ...block,
      ...formData,
      headers: updatedHeaders,
    });
    onClose();
  };

  if (!block) return null;

  return (
    <div className="fixed inset-0 z-50 overflow-y-auto">
      {/* Overlay */}
      <div className="fixed inset-0 bg-black bg-opacity-50" onClick={onClose} />

      {/* Modal */}
      <div className="relative min-h-screen flex items-center justify-center p-4">
        <div className="relative bg-white rounded-lg shadow-xl max-w-6xl w-full max-h-[90vh] overflow-hidden flex flex-col">
          {/* Header */}
          <div className="flex items-center justify-between px-6 py-4 border-b border-gray-200">
            <div className="flex items-center gap-3">
              <h2 className="text-2xl font-bold text-gray-900">Configure Block</h2>
              <Button
                size="sm"
                variant={formData.is_locked ? 'secondary' : 'outline'}
                onClick={() => setFormData(prev => ({ ...prev, is_locked: !prev.is_locked }))}
              >
                {formData.is_locked ? (
                  <>
                    <FiLock className="inline mr-1" />
                    Locked
                  </>
                ) : (
                  <>
                    <FiUnlock className="inline mr-1" />
                    Unlocked
                  </>
                )}
              </Button>
            </div>
            <button
              onClick={onClose}
              className="text-gray-400 hover:text-gray-600 transition-colors"
            >
              <FiX className="h-6 w-6" />
            </button>
          </div>

          {/* Content */}
          <div className="flex-1 overflow-y-auto px-6 py-6">
            <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
              {/* Left Column - Basic Settings */}
              <div className="space-y-6">
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-2">
                    Block Name
                  </label>
                  <input
                    type="text"
                    value={formData.name}
                    onChange={(e) => setFormData(prev => ({ ...prev, name: e.target.value }))}
                    className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent"
                    placeholder="Enter block name"
                  />
                </div>

                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-2">
                    Block Type
                  </label>
                  <select
                    value={formData.type}
                    onChange={(e) => setFormData(prev => ({ ...prev, type: e.target.value }))}
                    className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent"
                    disabled
                  >
                    <option value="request">HTTP Request</option>
                    <option value="validator">Validator</option>
                    <option value="condition">Condition</option>
                  </select>
                </div>

                {formData.type === 'request' && (
                  <>
                    <div>
                      <label className="block text-sm font-medium text-gray-700 mb-2">
                        HTTP Method
                      </label>
                      <select
                        value={formData.method}
                        onChange={(e) => setFormData(prev => ({ ...prev, method: e.target.value }))}
                        className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent"
                      >
                        <option value="GET">GET</option>
                        <option value="POST">POST</option>
                        <option value="PUT">PUT</option>
                        <option value="PATCH">PATCH</option>
                        <option value="DELETE">DELETE</option>
                      </select>
                    </div>

                    <div>
                      <label className="block text-sm font-medium text-gray-700 mb-2">
                        URL / Endpoint
                      </label>
                      <input
                        type="text"
                        value={formData.url}
                        onChange={(e) => setFormData(prev => ({ ...prev, url: e.target.value }))}
                        className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent"
                        placeholder="/api/endpoint"
                      />
                    </div>

                    {/* Authorization Section */}
                    <div className="border border-gray-200 rounded-lg p-4 bg-gray-50">
                      <div className="flex items-center justify-between mb-3">
                        <label className="block text-sm font-medium text-gray-700">
                          Авторизация
                        </label>
                        <label className="relative inline-flex items-center cursor-pointer">
                          <input
                            type="checkbox"
                            checked={authConfig.enabled}
                            onChange={(e) => setAuthConfig(prev => ({ ...prev, enabled: e.target.checked }))}
                            className="sr-only peer"
                          />
                          <div className="w-11 h-6 bg-gray-200 peer-focus:outline-none peer-focus:ring-4 peer-focus:ring-blue-300 rounded-full peer peer-checked:after:translate-x-full peer-checked:after:border-white after:content-[''] after:absolute after:top-[2px] after:left-[2px] after:bg-white after:border-gray-300 after:border after:rounded-full after:h-5 after:w-5 after:transition-all peer-checked:bg-blue-600"></div>
                        </label>
                      </div>

                      {authConfig.enabled && (
                        <div className="space-y-3">
                          <div>
                            <label className="block text-xs font-medium text-gray-600 mb-1">
                              Тип авторизации
                            </label>
                            <select
                              value={authConfig.type}
                              onChange={(e) => setAuthConfig(prev => ({ ...prev, type: e.target.value }))}
                              className="w-full px-3 py-2 text-sm border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent"
                            >
                              <option value="bearer">Bearer Token</option>
                              <option value="basic">Basic Auth</option>
                              <option value="api-key">API Key</option>
                            </select>
                          </div>

                          {authConfig.type === 'bearer' && (
                            <div>
                              <label className="block text-xs font-medium text-gray-600 mb-1">
                                Token
                              </label>
                              <input
                                type="text"
                                value={authConfig.token}
                                onChange={(e) => setAuthConfig(prev => ({ ...prev, token: e.target.value }))}
                                className="w-full px-3 py-2 text-sm border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent"
                                placeholder="eyJhbGciOiJIUzI1NiIsInR5cCI6..."
                              />
                            </div>
                          )}

                          {authConfig.type === 'basic' && (
                            <>
                              <div>
                                <label className="block text-xs font-medium text-gray-600 mb-1">
                                  Username
                                </label>
                                <input
                                  type="text"
                                  value={authConfig.username}
                                  onChange={(e) => setAuthConfig(prev => ({ ...prev, username: e.target.value }))}
                                  className="w-full px-3 py-2 text-sm border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent"
                                  placeholder="username"
                                />
                              </div>
                              <div>
                                <label className="block text-xs font-medium text-gray-600 mb-1">
                                  Password
                                </label>
                                <input
                                  type="password"
                                  value={authConfig.password}
                                  onChange={(e) => setAuthConfig(prev => ({ ...prev, password: e.target.value }))}
                                  className="w-full px-3 py-2 text-sm border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent"
                                  placeholder="password"
                                />
                              </div>
                            </>
                          )}

                          {authConfig.type === 'api-key' && (
                            <>
                              <div>
                                <label className="block text-xs font-medium text-gray-600 mb-1">
                                  Header Name
                                </label>
                                <input
                                  type="text"
                                  value={authConfig.apiKeyHeader}
                                  onChange={(e) => setAuthConfig(prev => ({ ...prev, apiKeyHeader: e.target.value }))}
                                  className="w-full px-3 py-2 text-sm border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent"
                                  placeholder="X-API-Key"
                                />
                              </div>
                              <div>
                                <label className="block text-xs font-medium text-gray-600 mb-1">
                                  API Key
                                </label>
                                <input
                                  type="text"
                                  value={authConfig.apiKey}
                                  onChange={(e) => setAuthConfig(prev => ({ ...prev, apiKey: e.target.value }))}
                                  className="w-full px-3 py-2 text-sm border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent"
                                  placeholder="your-api-key-here"
                                />
                              </div>
                            </>
                          )}

                          <p className="text-xs text-gray-500 mt-2">
                            Авторизация будет автоматически добавлена в headers при сохранении
                          </p>
                        </div>
                      )}
                    </div>

                    <div>
                      <div className="flex items-center justify-between mb-2">
                        <label className="block text-sm font-medium text-gray-700">
                          Request Headers (дополнительные)
                        </label>
                      </div>
                      <JsonViewer
                        data={(() => {
                          // Фильтруем заголовки авторизации из отображения
                          const filteredHeaders = { ...formData.headers };
                          delete filteredHeaders['Authorization'];
                          Object.keys(filteredHeaders).forEach(key => {
                            if (key.toLowerCase().includes('api') && key.toLowerCase().includes('key')) {
                              delete filteredHeaders[key];
                            }
                          });
                          return filteredHeaders;
                        })()}
                        editable
                        onChange={(data) => {
                          // Сохраняем заголовки авторизации при обновлении
                          const authHeaders = {};
                          if (formData.headers['Authorization']) {
                            authHeaders['Authorization'] = formData.headers['Authorization'];
                          }
                          Object.keys(formData.headers).forEach(key => {
                            if (key.toLowerCase().includes('api') && key.toLowerCase().includes('key')) {
                              authHeaders[key] = formData.headers[key];
                            }
                          });
                          setFormData(prev => ({ ...prev, headers: { ...data, ...authHeaders } }));
                        }}
                      />
                      <p className="text-xs text-gray-500 mt-1">
                        Заголовки авторизации управляются отдельной настройкой выше
                      </p>
                    </div>
                  </>
                )}

                {formData.type === 'validator' && (
                  <div className="space-y-4">
                    {/* Validation Mode Selector */}
                    <div>
                      <label className="block text-sm font-medium text-gray-700 mb-2">
                        Тип валидации
                      </label>
                      <div className="flex gap-2">
                        <Button
                          size="sm"
                          variant={validationMode === 'rules' ? 'primary' : 'outline'}
                          onClick={() => setValidationMode('rules')}
                        >
                          Правила (Rules)
                        </Button>
                        <Button
                          size="sm"
                          variant={validationMode === 'script' ? 'primary' : 'outline'}
                          onClick={() => setValidationMode('script')}
                        >
                          Скрипт (Script)
                        </Button>
                      </div>
                    </div>

                    {/* Rules Mode */}
                    {validationMode === 'rules' && (
                      <div>
                        <label className="block text-sm font-medium text-gray-700 mb-2">
                          Правила валидации
                        </label>
                        <div className="space-y-2">
                          {formData.rules.map((rule, index) => (
                            <div key={index} className="flex items-center gap-2">
                              <input
                                type="text"
                                value={rule}
                                onChange={(e) => {
                                  const newRules = [...formData.rules];
                                  newRules[index] = e.target.value;
                                  setFormData(prev => ({ ...prev, rules: newRules }));
                                }}
                                className="flex-1 px-3 py-2 border border-gray-300 rounded-lg"
                                placeholder="e.g., status_code:200"
                              />
                              <Button
                                size="sm"
                                variant="danger"
                                onClick={() => {
                                  const newRules = formData.rules.filter((_, i) => i !== index);
                                  setFormData(prev => ({ ...prev, rules: newRules }));
                                }}
                              >
                                <FiX />
                              </Button>
                            </div>
                          ))}
                          <Button
                            size="sm"
                            variant="outline"
                            onClick={() => setFormData(prev => ({ ...prev, rules: [...prev.rules, 'status_code:200'] }))}
                          >
                            Добавить правило
                          </Button>
                        </div>
                      </div>
                    )}

                    {/* Script Mode */}
                    {validationMode === 'script' && (
                      <div className="space-y-4">
                        <div>
                          <label className="block text-sm font-medium text-gray-700 mb-2">
                            Тип скрипта
                          </label>
                          <select
                            value={formData.scriptType}
                            onChange={(e) => setFormData(prev => ({ ...prev, scriptType: e.target.value }))}
                            className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent"
                          >
                            <option value="javascript">JavaScript</option>
                            <option value="python">Python</option>
                          </select>
                        </div>

                        <div>
                          <label className="block text-sm font-medium text-gray-700 mb-2">
                            Код скрипта валидации
                          </label>
                          <textarea
                            value={formData.script}
                            onChange={(e) => setFormData(prev => ({ ...prev, script: e.target.value }))}
                            className="w-full h-64 px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent font-mono text-sm"
                            placeholder={formData.scriptType === 'javascript'
                              ? "// Доступные переменные:\n// response - ответ от API\n// statusCode - HTTP код ответа\n// context - объект с переменными из предыдущих запросов\n\nvar data = response.data;\nvar isValid = data && data.id != null;\n\n// Вернуть результат:\n// true/false или {isValid: boolean, errors: []}\nisValid;"
                              : "# Доступные переменные:\n# response - ответ от API\n# status_code - HTTP код ответа\n# context - объект с переменными из предыдущих запросов\n\ndata = response.get('data', {})\nis_valid = data and data.get('id') is not None\n\n# Вернуть результат:\nresult = is_valid"
                            }
                          />
                          <p className="mt-2 text-sm text-gray-500">
                            {formData.scriptType === 'javascript'
                              ? 'Доступны: response, statusCode, context. Вернуть: true/false или {isValid, errors}'
                              : 'Доступны: response, status_code, context. Вернуть: result = true/false или dict'
                            }
                          </p>
                        </div>
                      </div>
                    )}
                  </div>
                )}
              </div>

              {/* Right Column - Payload Inspector */}
              <div className="space-y-6">
                {formData.type === 'request' && (
                  <>
                    <div>
                      <div className="flex items-center justify-between mb-2">
                        <label className="block text-sm font-medium text-gray-700">
                          Request Payload
                        </label>
                        <div className="flex gap-2">
                          {!formData.is_locked && (
                            <>
                              {block.id ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  onClick={handleRegeneratePayload}
                                  loading={generating}
                                >
                                  <FiRefreshCw className="inline mr-1" />
                                  Regenerate
                                </Button>
                              ) : (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  onClick={handleGeneratePayload}
                                  loading={generating}
                                >
                                  <FiRefreshCw className="inline mr-1" />
                                  Generate
                                </Button>
                              )}
                            </>
                          )}
                        </div>
                      </div>
                      <JsonViewer
                        data={formData.payload}
                        editable={!formData.is_locked}
                        onChange={(data) => setFormData(prev => ({ ...prev, payload: data }))}
                      />
                    </div>

                    <div>
                      <label className="block text-sm font-medium text-gray-700 mb-2">
                        Expected Response
                      </label>
                      <JsonViewer
                        data={formData.expected_response}
                        editable={!formData.is_locked}
                        onChange={(data) => setFormData(prev => ({ ...prev, expected_response: data }))}
                      />
                    </div>
                  </>
                )}
              </div>
            </div>
          </div>

          {/* Footer */}
          <div className="flex items-center justify-end gap-3 px-6 py-4 border-t border-gray-200 bg-gray-50">
            <Button variant="outline" onClick={onClose}>
              Cancel
            </Button>
            <Button onClick={handleSave}>
              Save Changes
            </Button>
          </div>
        </div>
      </div>

      {/* Comment Modal for Regenerate */}
      {showCommentModal && (
        <div className="fixed inset-0 z-[60] flex items-center justify-center p-4">
          <div className="fixed inset-0 bg-black bg-opacity-50" onClick={() => setShowCommentModal(false)} />
          <div className="relative bg-white rounded-lg shadow-xl max-w-lg w-full p-6">
            <h3 className="text-xl font-bold text-gray-900 mb-4">Regenerate Block</h3>
            <p className="text-sm text-gray-600 mb-4">
              Опишите, что нужно изменить в этом блоке и всех последующих блоках:
            </p>
            <textarea
              value={regenerateComment}
              onChange={(e) => setRegenerateComment(e.target.value)}
              className="w-full h-32 px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent"
              placeholder="Например: использовать другой email, изменить формат данных, добавить новое поле..."
            />
            <div className="flex items-center justify-end gap-3 mt-4">
              <Button variant="outline" onClick={() => {
                setShowCommentModal(false);
                setRegenerateComment('');
              }}>
                Cancel
              </Button>
              <Button onClick={handleConfirmRegenerate} disabled={!regenerateComment.trim()}>
                Regenerate
              </Button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
