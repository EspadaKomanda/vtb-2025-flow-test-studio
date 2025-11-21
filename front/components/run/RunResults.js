'use client';

import { useState } from 'react';
import { FiCheck, FiX, FiClock, FiAlertTriangle, FiChevronRight, FiChevronDown } from 'react-icons/fi';
import clsx from 'clsx';
import Card from '../common/Card';

export default function RunResults({ run }) {
  const [expandedBlocks, setExpandedBlocks] = useState(new Set());

  if (!run || !run.results || run.results.length === 0) {
    return (
      <Card className="text-center py-8">
        <p className="text-gray-500">No results yet. Run is still in progress or hasn&apos;t started.</p>
      </Card>
    );
  }

  // Функция для получения поля (поддержка camelCase и snake_case)
  const getField = (obj, camelKey, snakeKey) => {
    return obj?.[camelKey] ?? obj?.[snakeKey];
  };

  const toggleBlock = (blockId) => {
    const newExpanded = new Set(expandedBlocks);
    if (newExpanded.has(blockId)) {
      newExpanded.delete(blockId);
    } else {
      newExpanded.add(blockId);
    }
    setExpandedBlocks(newExpanded);
  };

  return (
    <div className="space-y-2">
      {run.results.map((result, index) => {
        // Извлекаем поля с поддержкой обоих форматов
        const blockId = getField(result, 'blockId', 'block_id');
        const blockName = getField(result, 'blockName', 'block_name') || blockId;
        const status = getField(result, 'status', 'status')?.toUpperCase();
        const statusCode = getField(result, 'statusCode', 'status_code');
        const response = getField(result, 'response', 'response');
        const error = getField(result, 'error', 'error');
        const validationResult = getField(result, 'validationResult', 'validation_result');
        const executionTime = getField(result, 'executionTimeMs', 'execution_time_ms');

        // Тип блока
        const blockType = getField(result, 'blockType', 'block_type');

        // Request данные
        const method = getField(result, 'method', 'method');
        const url = getField(result, 'url', 'url');
        const headers = getField(result, 'headers', 'headers');
        const payload = getField(result, 'payload', 'payload');

        // Статус блока: SUCCESS если запрос выполнен успешно
        const isSuccess = status === 'SUCCESS';

        // Определяем тип блока (с поддержкой старых записей без blockType)
        const isValidatorBlock = blockType === 'validator' || (!blockType && !response && validationResult);
        const isRequestBlock = blockType === 'request' || (!blockType && !isValidatorBlock);
        const isHttpSuccess = statusCode >= 200 && statusCode < 300;

        const isExpanded = expandedBlocks.has(blockId || index);

        return (
          <Card key={blockId || index} className="p-0 overflow-hidden">
            {/* Collapsed Header - всегда видимый */}
            <button
              onClick={() => toggleBlock(blockId || index)}
              className="w-full px-4 py-3 flex items-center justify-between hover:bg-gray-50 transition-colors"
            >
              <div className="flex items-center gap-3 flex-1 text-left">
                {/* Стрелочка */}
                <div className="flex-shrink-0">
                  {isExpanded ? (
                    <FiChevronDown className="text-gray-600 w-5 h-5" />
                  ) : (
                    <FiChevronRight className="text-gray-600 w-5 h-5" />
                  )}
                </div>

                {/* Номер блока */}
                <span className="px-2 py-1 bg-gray-100 text-gray-700 text-xs font-medium rounded flex-shrink-0">
                  #{index + 1}
                </span>

                {/* Название блока */}
                <span className="text-sm font-medium text-gray-900 truncate flex-1">
                  {blockName}
                </span>

                {/* Тип блока */}
                {isValidatorBlock && (
                  <span className="px-2 py-1 bg-purple-100 text-purple-700 text-xs font-medium rounded flex-shrink-0">
                    Validator
                  </span>
                )}

                {/* Статус */}
                <div className="flex items-center gap-2 flex-shrink-0">
                  {/* Для validator блоков */}
                  {isValidatorBlock && (
                    <>
                      {isSuccess ? (
                        <div className="flex items-center gap-1 text-green-600">
                          <FiCheck className="w-4 h-4" />
                          <span className="text-sm font-medium">Success</span>
                        </div>
                      ) : (
                        <div className="flex items-center gap-1 text-red-600">
                          <FiX className="w-4 h-4" />
                          <span className="text-sm font-medium">Failed</span>
                        </div>
                      )}
                    </>
                  )}

                  {/* Для request блоков */}
                  {isRequestBlock && statusCode && (
                    <span className={clsx(
                      'px-2 py-1 text-xs font-medium rounded',
                      isHttpSuccess
                        ? 'bg-green-100 text-green-800'
                        : statusCode >= 400 && statusCode < 500
                          ? 'bg-yellow-100 text-yellow-800'
                          : 'bg-red-100 text-red-800'
                    )}>
                      {statusCode}
                    </span>
                  )}

                  {/* Ошибка индикатор */}
                  {error && (
                    <FiAlertTriangle className="text-red-600 w-4 h-4" />
                  )}
                </div>
              </div>
            </button>

            {/* Expanded Content - раскрывается при клике */}
            {isExpanded && (
              <div className="px-4 pb-4 border-t border-gray-200 bg-gray-50">
                <div className="pt-4 space-y-4">
                  {/* Execution Time */}
                  {executionTime && (
                    <div className="flex items-center gap-2 text-sm text-gray-600">
                      <FiClock className="text-gray-400" />
                      <span>Execution time: {executionTime}ms</span>
                    </div>
                  )}

                  {/* Request Info */}
                  {isRequestBlock && (method || url) && (
                    <div>
                      <p className="text-sm font-semibold text-gray-700 mb-2">Request:</p>
                      <div className="space-y-2">
                        {method && url && (
                          <div className="flex items-center gap-2">
                            <span className={clsx(
                              'px-2 py-1 text-xs font-bold rounded',
                              method === 'GET' && 'bg-blue-100 text-blue-800',
                              method === 'POST' && 'bg-green-100 text-green-800',
                              method === 'PUT' && 'bg-yellow-100 text-yellow-800',
                              method === 'PATCH' && 'bg-orange-100 text-orange-800',
                              method === 'DELETE' && 'bg-red-100 text-red-800'
                            )}>
                              {method}
                            </span>
                            <code className="text-xs text-gray-700 bg-white px-2 py-1 rounded border border-gray-200">
                              {url}
                            </code>
                          </div>
                        )}

                        {headers && typeof headers === 'object' && Object.keys(headers).length > 0 && (
                          <div>
                            <p className="text-xs font-medium text-gray-600 mb-1">Headers:</p>
                            <div className="p-2 bg-white rounded border border-gray-200">
                              <pre className="text-xs text-gray-700 overflow-x-auto">
                                {JSON.stringify(headers, null, 2)}
                              </pre>
                            </div>
                          </div>
                        )}

                        {payload && typeof payload === 'object' && Object.keys(payload).length > 0 && (
                          <div>
                            <p className="text-xs font-medium text-gray-600 mb-1">Payload:</p>
                            <div className="p-2 bg-white rounded border border-gray-200">
                              <pre className="text-xs text-gray-700 overflow-x-auto">
                                {JSON.stringify(payload, null, 2)}
                              </pre>
                            </div>
                          </div>
                        )}
                      </div>
                    </div>
                  )}

                  {/* Error */}
                  {error && (
                    <div className="p-3 bg-red-50 border border-red-200 rounded-lg">
                      <p className="text-sm font-semibold text-red-800 mb-1">Error:</p>
                      <p className="text-xs text-red-700 font-mono">{error}</p>
                    </div>
                  )}

                  {/* Response */}
                  {response && typeof response === 'object' && Object.keys(response).length > 0 && (
                    <div>
                      <p className="text-sm font-semibold text-gray-700 mb-2">Response:</p>
                      <div className="p-3 bg-white rounded-lg border border-gray-200">
                        <pre className="text-xs text-gray-700 overflow-x-auto max-h-96">
                          {JSON.stringify(response, null, 2)}
                        </pre>
                      </div>
                    </div>
                  )}

                  {/* Validation Result */}
                  {validationResult && (
                    <div>
                      <div className="flex items-center gap-2 mb-2">
                        <p className="text-sm font-semibold text-gray-700">
                          {isValidatorBlock ? 'Validation Rules:' : 'Validation:'}
                        </p>
                        {getField(validationResult, 'isValid', 'is_valid') ? (
                          <FiCheck className="text-green-600" />
                        ) : (
                          <FiAlertTriangle className={isValidatorBlock ? 'text-red-600' : 'text-yellow-600'} />
                        )}
                      </div>
                      <div className={clsx(
                        'p-3 rounded-lg border',
                        getField(validationResult, 'isValid', 'is_valid')
                          ? 'bg-green-50 border-green-200'
                          : isValidatorBlock
                            ? 'bg-red-50 border-red-200'
                            : 'bg-yellow-50 border-yellow-200'
                      )}>
                        <p className={clsx(
                          'text-sm font-medium',
                          getField(validationResult, 'isValid', 'is_valid')
                            ? 'text-green-800'
                            : isValidatorBlock
                              ? 'text-red-800'
                              : 'text-yellow-800'
                        )}>
                          {getField(validationResult, 'isValid', 'is_valid')
                            ? (isValidatorBlock ? 'All checks passed ✅' : 'Valid')
                            : (isValidatorBlock ? 'Validation failed ❌' : 'Has Validation Warnings')}
                        </p>
                        {validationResult.errors && validationResult.errors.length > 0 && (
                          <ul className="mt-2 space-y-1">
                            {validationResult.errors.map((err, i) => (
                              <li key={i} className={clsx(
                                'text-xs',
                                isValidatorBlock ? 'text-red-700' : 'text-yellow-700'
                              )}>
                                • {typeof err === 'string' ? err : (err.message || JSON.stringify(err))}
                              </li>
                            ))}
                          </ul>
                        )}
                      </div>
                    </div>
                  )}
                </div>
              </div>
            )}
          </Card>
        );
      })}
    </div>
  );
}
