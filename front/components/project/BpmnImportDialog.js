'use client';

import { useState, useRef } from 'react';
import { FiX, FiUpload, FiCheckCircle, FiAlertCircle, FiFile } from 'react-icons/fi';
import Button from '../common/Button';
import { scenariosService } from '@/lib/api';

/**
 * Диалог импорта BPMN 2.0 диаграмм
 * Позволяет загрузить .bpmn файл и создать сценарии из него
 */
export default function BpmnImportDialog({ projectId, onClose, onImport }) {
  const [selectedFile, setSelectedFile] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState(null);
  const fileInputRef = useRef(null);

  const handleFileSelect = (event) => {
    const file = event.target.files[0];
    if (file) {
      // Проверка расширения файла
      if (!file.name.endsWith('.bpmn') && !file.name.endsWith('.xml')) {
        setError('Пожалуйста, выберите файл BPMN (.bpmn или .xml)');
        return;
      }

      setSelectedFile(file);
      setError(null);
      setSuccess(null);
    }
  };

  const handleImport = async () => {
    if (!selectedFile) {
      setError('Пожалуйста, выберите BPMN файл');
      return;
    }

    setLoading(true);
    setError(null);
    setSuccess(null);

    try {
      // Читаем содержимое файла как текст, убираем BOM если есть
      let fileContent = await selectedFile.text();

      // Удаляем UTF-8 BOM если присутствует
      if (fileContent.charCodeAt(0) === 0xFEFF) {
        fileContent = fileContent.substring(1);
      }

      // Trim для удаления лишних пробелов
      fileContent = fileContent.trim();

      // Отправляем на backend
      const response = await scenariosService.importBpmn(fileContent, projectId);

      if (response.success) {
        const scenariosCount = response.count || response.data.length;
        setSuccess(
          `Успешно импортировано ${scenariosCount} ${
            scenariosCount === 1 ? 'сценарий' : scenariosCount > 4 ? 'сценариев' : 'сценария'
          }`
        );

        // Вызываем callback для обновления списка сценариев
        if (onImport) {
          onImport(response.data);
        }

        // Закрываем диалог через 2 секунды
        setTimeout(() => {
          onClose();
        }, 2000);
      } else {
        setError(response.message || 'Ошибка импорта BPMN');
      }
    } catch (err) {
      console.error('BPMN import error:', err);
      setError(
        err.response?.data?.message ||
          err.message ||
          'Не удалось импортировать BPMN файл. Проверьте формат файла.'
      );
    } finally {
      setLoading(false);
    }
  };

  const handleDragOver = (e) => {
    e.preventDefault();
    e.stopPropagation();
  };

  const handleDrop = (e) => {
    e.preventDefault();
    e.stopPropagation();

    const file = e.dataTransfer.files[0];
    if (file) {
      if (!file.name.endsWith('.bpmn') && !file.name.endsWith('.xml')) {
        setError('Пожалуйста, выберите файл BPMN (.bpmn или .xml)');
        return;
      }

      setSelectedFile(file);
      setError(null);
      setSuccess(null);
    }
  };

  return (
    <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50 p-4">
      <div className="bg-white rounded-lg shadow-xl max-w-2xl w-full max-h-[90vh] overflow-y-auto">
        {/* Header */}
        <div className="flex items-center justify-between p-6 border-b border-gray-200">
          <h2 className="text-2xl font-bold text-gray-900">Импорт BPMN 2.0</h2>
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
          {/* Info Block */}
          <div className="bg-blue-50 border border-blue-200 rounded-lg p-4">
            <h3 className="text-sm font-semibold text-blue-900 mb-2">
              Поддерживаемые элементы BPMN:
            </h3>
            <ul className="text-sm text-blue-800 space-y-1">
              <li>• <strong>Service Task</strong> → Request блоки (API вызовы)</li>
              <li>• <strong>Script Task</strong> → Validator блоки (валидация)</li>
              <li>
                • <strong>Gateway</strong> → Несколько сценариев (ветвление)
              </li>
            </ul>
          </div>

          {/* File Upload Area */}
          <div
            onDragOver={handleDragOver}
            onDrop={handleDrop}
            className={`border-2 border-dashed rounded-lg p-8 text-center transition-colors ${
              selectedFile
                ? 'border-green-400 bg-green-50'
                : 'border-gray-300 hover:border-gray-400 bg-gray-50'
            }`}
          >
            <input
              ref={fileInputRef}
              type="file"
              accept=".bpmn,.xml"
              onChange={handleFileSelect}
              className="hidden"
              disabled={loading}
            />

            {selectedFile ? (
              <div className="space-y-3">
                <FiFile className="h-12 w-12 text-green-600 mx-auto" />
                <div>
                  <p className="text-sm font-medium text-gray-900">{selectedFile.name}</p>
                  <p className="text-xs text-gray-600 mt-1">
                    {(selectedFile.size / 1024).toFixed(2)} KB
                  </p>
                </div>
                <Button
                  size="sm"
                  variant="outline"
                  onClick={() => fileInputRef.current?.click()}
                  disabled={loading}
                >
                  Выбрать другой файл
                </Button>
              </div>
            ) : (
              <div className="space-y-3">
                <FiUpload className="h-12 w-12 text-gray-400 mx-auto" />
                <div>
                  <p className="text-sm font-medium text-gray-900">
                    Перетащите BPMN файл сюда или
                  </p>
                  <Button
                    size="sm"
                    variant="outline"
                    onClick={() => fileInputRef.current?.click()}
                    className="mt-2"
                    disabled={loading}
                  >
                    Выбрать файл
                  </Button>
                </div>
                <p className="text-xs text-gray-500">Форматы: .bpmn, .xml</p>
              </div>
            )}
          </div>

          {/* Error Message */}
          {error && (
            <div className="bg-red-50 border border-red-200 rounded-lg p-4 flex items-start gap-3">
              <FiAlertCircle className="h-5 w-5 text-red-600 flex-shrink-0 mt-0.5" />
              <div className="flex-1">
                <p className="text-sm font-medium text-red-900">Ошибка импорта</p>
                <p className="text-sm text-red-700 mt-1">{error}</p>
              </div>
            </div>
          )}

          {/* Success Message */}
          {success && (
            <div className="bg-green-50 border border-green-200 rounded-lg p-4 flex items-start gap-3">
              <FiCheckCircle className="h-5 w-5 text-green-600 flex-shrink-0 mt-0.5" />
              <div className="flex-1">
                <p className="text-sm font-medium text-green-900">Успешно!</p>
                <p className="text-sm text-green-700 mt-1">{success}</p>
              </div>
            </div>
          )}

          {/* Help Text */}
          <div className="text-xs text-gray-600 space-y-2">
            <p>
              <strong>Важно:</strong> BPMN файл должен содержать custom extensions для
              HTTP параметров (httpMethod, url, payload, headers).
            </p>
            <p>
              Подробнее о формате и примеры см. в{' '}
              <a
                href="/docs/BPMN_IMPORT.md"
                target="_blank"
                className="text-blue-600 hover:underline"
              >
                документации
              </a>
              .
            </p>
          </div>
        </div>

        {/* Footer */}
        <div className="flex items-center justify-end gap-3 p-6 border-t border-gray-200 bg-gray-50">
          <Button variant="outline" onClick={onClose} disabled={loading}>
            Отмена
          </Button>
          <Button onClick={handleImport} disabled={!selectedFile || loading}>
            {loading ? 'Импорт...' : 'Импортировать'}
          </Button>
        </div>
      </div>
    </div>
  );
}
