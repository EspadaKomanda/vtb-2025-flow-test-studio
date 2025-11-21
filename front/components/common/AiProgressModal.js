'use client';

import { useEffect, useState, useRef } from 'react';
import { FiLoader, FiCheck, FiX, FiAlertCircle } from 'react-icons/fi';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

/**
 * Модальное окно для отображения прогресса AI-генерации
 * Подключается к WebSocket для real-time обновлений
 */
export default function AiProgressModal({ taskId, onClose, onComplete }) {
  const [progress, setProgress] = useState({
    type: 'STARTED',
    status: 'RUNNING',
    currentStep: 'INITIALIZING',
    message: 'Подключение к серверу и инициализация...',
    percentage: 0,
    current: 0,
    total: 0,
    attempt: 0,
    maxAttempts: 0,
    errorDetails: null
  });

  const [isConnected, setIsConnected] = useState(false);
  const stompClientRef = useRef(null);

  console.log('🚀 AiProgressModal mounted with taskId:', taskId);

  useEffect(() => {
    if (!taskId) return;

    // Подключаемся к WebSocket
    connectWebSocket();

    return () => {
      // Отключаемся при размонтировании
      if (stompClientRef.current) {
        stompClientRef.current.deactivate();
      }
    };
  }, [taskId]);

  const connectWebSocket = () => {
    // Получаем URL WebSocket из env
    const backendUrl = process.env.NEXT_PUBLIC_BACKEND_URL || 'http://localhost:8080';
    const wsUrl = backendUrl + '/ws';

    console.log('🔌 Connecting to WebSocket:', wsUrl);
    console.log('🎯 Task ID:', taskId);
    console.log('📍 Subscribing to topic:', `/topic/ai-progress/${taskId}`);

    try {
      // Создаем STOMP клиент
      const client = new Client({
        webSocketFactory: () => new SockJS(wsUrl),
        reconnectDelay: 5000,
        heartbeatIncoming: 4000,
        heartbeatOutgoing: 4000,
        debug: (str) => {
          console.log('STOMP:', str);
        },
        onConnect: () => {
          console.log('✅ STOMP connected for AI progress');
          setIsConnected(true);

          // Подписываемся на топик прогресса
          const subscription = client.subscribe(`/topic/ai-progress/${taskId}`, (message) => {
            console.log('📨 Received WebSocket message:', message);
            try {
              const progressData = JSON.parse(message.body);
              handleProgressUpdate(progressData);
            } catch (e) {
              console.error('❌ Failed to parse progress message:', e);
            }
          });
          console.log('✅ Subscribed to progress topic:', subscription);
        },
        onStompError: (frame) => {
          console.error('STOMP error:', frame);
          setProgress(prev => ({
            ...prev,
            status: 'ERROR',
            message: 'Ошибка подключения к серверу'
          }));
        },
        onWebSocketClose: () => {
          console.log('WebSocket disconnected');
          setIsConnected(false);
        }
      });

      client.activate();
      stompClientRef.current = client;
    } catch (error) {
      console.error('Failed to connect WebSocket:', error);
      setProgress(prev => ({
        ...prev,
        status: 'ERROR',
        message: 'Не удалось подключиться к серверу'
      }));
    }
  };

  const handleProgressUpdate = (progressData) => {
    console.log('📊 Progress update:', progressData);
    console.log('Current state:', {
      type: progressData.type,
      status: progressData.status,
      currentStep: progressData.currentStep,
      message: progressData.message,
      percentage: progressData.percentage
    });

    setProgress(progressData);

    // Если процесс завершен успешно
    if (progressData.type === 'COMPLETED' && progressData.status === 'SUCCESS') {
      console.log('✅ Generation completed successfully!');
      setTimeout(() => {
        if (onComplete) {
          onComplete(progressData);
        }
      }, 1500); // Даем пользователю увидеть успешное завершение
    }

    // Если процесс завершился с ошибкой
    if (progressData.type === 'FAILED' || progressData.status === 'ERROR') {
      console.error('❌ Generation failed:', progressData.errorDetails);
      // Не закрываем автоматически, даем пользователю прочитать ошибку
    }
  };

  const getStepIcon = () => {
    switch (progress.status) {
      case 'RUNNING':
        return <FiLoader className="animate-spin text-blue-500 text-2xl" />;
      case 'RETRYING':
        return <FiAlertCircle className="text-yellow-500 text-2xl animate-pulse" />;
      case 'SUCCESS':
        return <FiCheck className="text-green-500 text-2xl" />;
      case 'ERROR':
        return <FiX className="text-red-500 text-2xl" />;
      default:
        return <FiLoader className="animate-spin text-gray-500 text-2xl" />;
    }
  };

  const getStepLabel = (step) => {
    const labels = {
      'INITIALIZING': 'Инициализация',
      'API_MAP': 'Анализ API спецификации',
      'API_MAP_REQUEST': 'Запрос к AI: Анализ API',
      'API_MAP_FIX': 'Исправление JSON: API карта',
      'API_MAP_RETRY': 'Повторный запрос: API карта',
      'SELECT_ENDPOINTS': 'Выбор эндпоинтов',
      'SELECT_ENDPOINTS_REQUEST': 'Запрос к AI: Выбор эндпоинтов',
      'SELECT_ENDPOINTS_FIX': 'Исправление JSON: Эндпоинты',
      'SELECT_ENDPOINTS_RETRY': 'Повторный запрос: Эндпоинты',
      'GENERATE_SCENARIOS': 'Генерация сценариев',
      'GENERATE_SCENARIO': 'Генерация сценария',
      'GENERATE_SCENARIO_REQUEST': 'Запрос к AI: Генерация',
      'GENERATE_SCENARIO_FIX': 'Исправление JSON: Сценарий',
      'GENERATE_SCENARIO_RETRY': 'Повторный запрос: Сценарий'
    };
    return labels[step] || step;
  };

  console.log('🔄 Rendering AiProgressModal, taskId:', taskId);
  console.log('📡 Connection status:', isConnected);
  console.log('📋 Current progress:', progress);

  return (
    <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-[100]">
      <div className="bg-white rounded-lg shadow-xl max-w-lg w-full mx-4 p-6">
        {/* Header */}
        <div className="flex items-center justify-between mb-6">
          <h3 className="text-lg font-semibold flex items-center gap-2">
            {getStepIcon()}
            <span>AI Генерация Сценариев</span>
          </h3>
          {progress.status === 'ERROR' || progress.status === 'SUCCESS' ? (
            <button
              onClick={onClose}
              className="text-gray-400 hover:text-gray-600 transition-colors"
            >
              <FiX className="text-xl" />
            </button>
          ) : null}
        </div>

        {/* Connection Status */}
        {!isConnected && progress.status !== 'ERROR' && (
          <div className="mb-4 p-3 bg-yellow-50 border border-yellow-200 rounded text-sm text-yellow-800">
            <FiAlertCircle className="inline mr-2" />
            Подключение к серверу...
          </div>
        )}

        {/* Current Step */}
        {progress.currentStep && (
          <div className="mb-4">
            <div className="text-sm font-medium text-gray-500 mb-1">Текущий шаг:</div>
            <div className="text-base font-semibold text-gray-900">
              {getStepLabel(progress.currentStep)}
            </div>
          </div>
        )}

        {/* Progress Message */}
        <div className="mb-4">
          <p className="text-gray-700">{progress.message}</p>
        </div>

        {/* Progress Bar */}
        {progress.total > 0 && (
          <div className="mb-4">
            <div className="flex justify-between text-sm text-gray-600 mb-2">
              <span>Прогресс: {progress.current} / {progress.total}</span>
              <span>{progress.percentage}%</span>
            </div>
            <div className="w-full bg-gray-200 rounded-full h-2.5">
              <div
                className="bg-blue-600 h-2.5 rounded-full transition-all duration-300"
                style={{ width: `${progress.percentage}%` }}
              />
            </div>
          </div>
        )}

        {/* Retry Information */}
        {progress.status === 'RETRYING' && progress.attempt > 0 && (
          <div className="mb-4 p-3 bg-yellow-50 border border-yellow-200 rounded">
            <div className="flex items-center gap-2 text-yellow-800">
              <FiAlertCircle />
              <span className="font-medium">
                Повторная попытка {progress.attempt} из {progress.maxAttempts}
              </span>
            </div>
            <p className="text-sm text-yellow-700 mt-1">{progress.message}</p>
          </div>
        )}

        {/* Error Details */}
        {progress.status === 'ERROR' && progress.errorDetails && (
          <div className="mb-4 p-4 bg-red-50 border border-red-200 rounded">
            <div className="flex items-center gap-2 text-red-800 font-medium mb-2">
              <FiX />
              <span>Ошибка</span>
            </div>
            <p className="text-sm text-red-700 whitespace-pre-wrap">{progress.errorDetails}</p>
          </div>
        )}

        {/* Success Message */}
        {progress.status === 'SUCCESS' && (
          <div className="mb-4 p-4 bg-green-50 border border-green-200 rounded">
            <div className="flex items-center gap-2 text-green-800 font-medium">
              <FiCheck />
              <span>Успешно завершено!</span>
            </div>
          </div>
        )}

        {/* Footer */}
        <div className="flex justify-end gap-2 mt-6">
          {progress.status === 'ERROR' && (
            <button
              onClick={onClose}
              className="px-4 py-2 bg-gray-200 hover:bg-gray-300 rounded transition-colors"
            >
              Закрыть
            </button>
          )}
          {progress.status === 'SUCCESS' && (
            <button
              onClick={onClose}
              className="px-4 py-2 bg-blue-600 hover:bg-blue-700 text-white rounded transition-colors"
            >
              Готово
            </button>
          )}
          {(progress.status === 'RUNNING' || progress.status === 'RETRYING') && (
            <button
              disabled
              className="px-4 py-2 bg-gray-300 text-gray-600 rounded cursor-not-allowed"
            >
              Идет обработка...
            </button>
          )}
        </div>
      </div>
    </div>
  );
}
