'use client';

import { useState } from 'react';
import { FiX, FiUpload, FiLink, FiZap, FiLoader } from 'react-icons/fi';
import Button from '@/components/common/Button';
import Spinner from '@/components/common/Spinner';
import AiProgressModal from '@/components/common/AiProgressModal';
import { aiService } from '@/lib/api/services';

export default function AIGenerationModal({ projectId, onClose, onGenerate }) {
  const [loading, setLoading] = useState(false);
  const [showProgress, setShowProgress] = useState(false);
  const [prompt, setPrompt] = useState('');
  const [scenariosCount, setScenariosCount] = useState(5); // Количество сценариев
  const [authHeader, setAuthHeader] = useState(''); // Authorization header
  const [authHeaderName, setAuthHeaderName] = useState('Authorization'); // Название header
  const [swaggerSource, setSwaggerSource] = useState('url'); // 'url' or 'file'
  const [swaggerUrl, setSwaggerUrl] = useState('');
  const [swaggerFile, setSwaggerFile] = useState(null);
  const [swaggerContent, setSwaggerContent] = useState('');

  const handleFileUpload = (e) => {
    const file = e.target.files[0];
    if (file) {
      setSwaggerFile(file);
      const reader = new FileReader();
      reader.onload = (event) => {
        try {
          const content = event.target.result;
          // Проверяем, что это валидный JSON или YAML
          if (file.name.endsWith('.json')) {
            JSON.parse(content);
          }
          setSwaggerContent(content);
        } catch (err) {
          alert('Ошибка чтения файла. Убедитесь, что это валидный Swagger/OpenAPI файл.');
          setSwaggerFile(null);
        }
      };
      reader.readAsText(file);
    }
  };

  const handleGenerate = async () => {
    if (!prompt.trim()) {
      alert('Введите промпт для генерации');
      return;
    }

    if (swaggerSource === 'url' && !swaggerUrl.trim()) {
      alert('Введите URL для Swagger спецификации');
      return;
    }

    if (swaggerSource === 'file' && !swaggerFile) {
      alert('Загрузите файл Swagger спецификации');
      return;
    }

    if (!scenariosCount || scenariosCount < 1 || scenariosCount > 20) {
      alert('Количество сценариев должно быть от 1 до 20');
      return;
    }

    setLoading(true);
    try {
      // Получаем apiSpec из URL или файла
      let apiSpec;
      if (swaggerSource === 'url') {
        // Если URL, отправляем URL на бэкенд (бэкенд может загрузить его)
        apiSpec = swaggerUrl;
      } else {
        // Если файл, отправляем содержимое
        apiSpec = swaggerContent;
      }

      // Запускаем генерацию (это асинхронный процесс)
      await aiService.generateScenarios({
        projectId: projectId,
        apiSpec: apiSpec,
        additionalInstructions: prompt || null,
        scenariosCount: parseInt(scenariosCount, 10),
        authHeaderName: authHeaderName || null,
        authHeaderValue: authHeader || null,
      });

      // Сразу показываем модальное окно с прогрессом
      // Backend отправляет прогресс через WebSocket
      setLoading(false);
      setShowProgress(true);
    } catch (error) {
      setLoading(false);
      alert('Ошибка запуска генерации: ' + error.message);
    }
  };

  const handleProgressComplete = (progressData) => {
    console.log('Generation completed!', progressData);

    // Закрываем оба модальных окна
    setShowProgress(false);

    // Уведомляем родительский компонент
    if (onGenerate) {
      onGenerate(progressData);
    }

    // Показываем успешное сообщение
    const scenariosCount = progressData.message?.match(/\d+/)?.[0] || '0';
    alert(`Успешно сгенерировано ${scenariosCount} сценариев!`);

    // Закрываем модальное окно генерации
    onClose();
  };

  const handleProgressClose = () => {
    setShowProgress(false);
  };

  // Если показываем прогресс, скрываем форму
  if (showProgress) {
    return (
      <AiProgressModal
        taskId={projectId}
        onComplete={handleProgressComplete}
        onClose={handleProgressClose}
      />
    );
  }

  return (
    <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50 p-4">
      <div className="bg-white rounded-lg shadow-xl max-w-3xl w-full max-h-[90vh] overflow-y-auto">
        {/* Header */}
        <div className="sticky top-0 bg-white border-b border-gray-200 px-6 py-4 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="bg-purple-100 p-2 rounded-lg">
              <FiZap className="h-6 w-6 text-purple-600" />
            </div>
            <div>
              <h2 className="text-xl font-bold text-gray-900">Генерация через AI</h2>
              <p className="text-sm text-gray-600">Создание тестовых сценариев на основе Swagger спецификации</p>
            </div>
          </div>
          <button
            onClick={onClose}
            className="text-gray-400 hover:text-gray-600 transition-colors"
            disabled={loading}
          >
            <FiX className="h-6 w-6" />
          </button>
        </div>

        {/* Content */}
        <div className="p-6 space-y-6">
          {/* Prompt */}
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-2">
              Промпт для генерации *
            </label>
            <textarea
              value={prompt}
              onChange={(e) => setPrompt(e.target.value)}
              placeholder="Например: Создай сценарии для тестирования всех CRUD операций с пользователями, включая валидацию ошибок и граничных случаев"
              rows={4}
              className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-purple-500 focus:border-transparent"
              disabled={loading}
            />
            <p className="mt-1 text-xs text-gray-500">
              Опишите, какие сценарии вы хотите сгенерировать на основе Swagger спецификации
            </p>
          </div>

          {/* Scenarios Count */}
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-2">
              Количество сценариев *
            </label>
            <input
              type="number"
              value={scenariosCount}
              onChange={(e) => setScenariosCount(e.target.value)}
              min="1"
              max="20"
              className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-purple-500 focus:border-transparent"
              disabled={loading}
            />
            <p className="mt-1 text-xs text-gray-500">
              От 1 до 20 сценариев. Большее количество может увеличить время генерации.
            </p>
          </div>

          {/* Authorization Header */}
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-2">
              Authorization Header (опционально)
            </label>
            <p className="text-xs text-gray-500 mb-3">
              Если тестируемое API требует авторизацию, укажите header для аутентификации. Он будет добавлен ко всем запросам в сгенерированных сценариях.
            </p>
            <div className="space-y-3">
              <div>
                <label className="block text-xs font-medium text-gray-600 mb-1">
                  Название header
                </label>
                <input
                  type="text"
                  value={authHeaderName}
                  onChange={(e) => setAuthHeaderName(e.target.value)}
                  placeholder="Authorization"
                  className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-purple-500 focus:border-transparent"
                  disabled={loading}
                />
                <p className="mt-1 text-xs text-gray-500">
                  Например: Authorization, X-API-Key, X-Auth-Token
                </p>
              </div>
              <div>
                <label className="block text-xs font-medium text-gray-600 mb-1">
                  Значение header
                </label>
                <input
                  type="text"
                  value={authHeader}
                  onChange={(e) => setAuthHeader(e.target.value)}
                  placeholder="Bearer YOUR_TOKEN_HERE"
                  className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-purple-500 focus:border-transparent"
                  disabled={loading}
                />
                <p className="mt-1 text-xs text-gray-500">
                  Например: Bearer eyJhbGc..., api_key_12345
                </p>
              </div>
            </div>
          </div>

          {/* Swagger Source Toggle */}
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-3">
              Источник Swagger спецификации *
            </label>
            <div className="flex gap-3">
              <button
                onClick={() => setSwaggerSource('url')}
                disabled={loading}
                className={`flex-1 px-4 py-3 rounded-lg border-2 transition-all ${
                  swaggerSource === 'url'
                    ? 'border-purple-500 bg-purple-50 text-purple-700'
                    : 'border-gray-300 hover:border-gray-400 text-gray-700'
                }`}
              >
                <FiLink className="inline h-5 w-5 mr-2" />
                <span className="font-medium">URL</span>
              </button>
              <button
                onClick={() => setSwaggerSource('file')}
                disabled={loading}
                className={`flex-1 px-4 py-3 rounded-lg border-2 transition-all ${
                  swaggerSource === 'file'
                    ? 'border-purple-500 bg-purple-50 text-purple-700'
                    : 'border-gray-300 hover:border-gray-400 text-gray-700'
                }`}
              >
                <FiUpload className="inline h-5 w-5 mr-2" />
                <span className="font-medium">Файл</span>
              </button>
            </div>
          </div>

          {/* Swagger URL Input */}
          {swaggerSource === 'url' && (
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-2">
                URL Swagger спецификации
              </label>
              <input
                type="url"
                value={swaggerUrl}
                onChange={(e) => setSwaggerUrl(e.target.value)}
                placeholder="https://api.example.com/swagger.json"
                className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-purple-500 focus:border-transparent"
                disabled={loading}
              />
              <p className="mt-1 text-xs text-gray-500">
                Прямая ссылка на OpenAPI/Swagger JSON или YAML файл
              </p>
            </div>
          )}

          {/* Swagger File Upload */}
          {swaggerSource === 'file' && (
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-2">
                Загрузить файл Swagger
              </label>
              <div className="border-2 border-dashed border-gray-300 rounded-lg p-6 text-center hover:border-purple-400 transition-colors">
                <input
                  type="file"
                  onChange={handleFileUpload}
                  accept=".json,.yaml,.yml"
                  className="hidden"
                  id="swagger-file-upload"
                  disabled={loading}
                />
                <label
                  htmlFor="swagger-file-upload"
                  className="cursor-pointer flex flex-col items-center"
                >
                  <FiUpload className="h-12 w-12 text-gray-400 mb-3" />
                  {swaggerFile ? (
                    <div>
                      <p className="text-sm font-medium text-gray-900">{swaggerFile.name}</p>
                      <p className="text-xs text-gray-500 mt-1">
                        {(swaggerFile.size / 1024).toFixed(2)} KB
                      </p>
                    </div>
                  ) : (
                    <div>
                      <p className="text-sm font-medium text-gray-700">
                        Нажмите для выбора файла
                      </p>
                      <p className="text-xs text-gray-500 mt-1">
                        JSON, YAML или YML до 10MB
                      </p>
                    </div>
                  )}
                </label>
              </div>
            </div>
          )}

          {/* Info Box */}
          <div className="bg-blue-50 border border-blue-200 rounded-lg p-4">
            <h3 className="text-sm font-semibold text-blue-900 mb-2">
              Как работает генерация:
            </h3>
            <ul className="text-sm text-blue-800 space-y-1 list-disc list-inside">
              <li>AI анализирует вашу Swagger спецификацию</li>
              <li>Создаёт тестовые сценарии на основе промпта</li>
              <li>Генерирует тестовые данные, валидаторы и ожидаемые результаты</li>
              <li>Добавляет сценарии в текущий проект</li>
            </ul>
          </div>
        </div>

        {/* Footer */}
        <div className="sticky bottom-0 bg-gray-50 border-t border-gray-200 px-6 py-4 flex justify-end gap-3">
          <Button
            variant="outline"
            onClick={onClose}
            disabled={loading}
          >
            Отмена
          </Button>
          <Button
            onClick={handleGenerate}
            disabled={loading}
            className="bg-purple-600 hover:bg-purple-700"
          >
            {loading ? (
              <>
                <FiLoader className="inline mr-2 h-5 w-5 animate-spin" />
                Генерация...
              </>
            ) : (
              <>
                <FiZap className="inline mr-2 h-5 w-5" />
                Сгенерировать сценарии
              </>
            )}
          </Button>
        </div>
      </div>
    </div>
  );
}
