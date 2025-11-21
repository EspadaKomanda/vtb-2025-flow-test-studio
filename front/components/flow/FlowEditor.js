'use client';

import { useState } from 'react';
import { FiPlus, FiPlay, FiSave, FiX } from 'react-icons/fi';
import FlowBlock from './FlowBlock';
import BlockConfigModal from './BlockConfigModal';
import Button from '@/components/common/Button';
import Card from '@/components/common/Card';
import { scenariosService } from '@/lib/api';

export default function FlowEditor({ scenario, onUpdate, onRun, onRegenerateScenario }) {
  const [selectedBlock, setSelectedBlock] = useState(null);
  const [blocks, setBlocks] = useState(scenario?.flow_config?.blocks || []);
  const [showConfigModal, setShowConfigModal] = useState(false);
  const [showSaveModal, setShowSaveModal] = useState(false);
  const [saving, setSaving] = useState(false);

  const handleBlockClick = (block) => {
    setSelectedBlock(block);
    setShowConfigModal(true);
  };

  const handleBlockSave = (updatedBlock) => {
    const updatedBlocks = blocks.map(b =>
      b.id === updatedBlock.id ? updatedBlock : b
    );
    setBlocks(updatedBlocks);
    if (onUpdate) {
      onUpdate(updatedBlocks);
    }
  };

  const handleRegenerateSuccess = () => {
    // Вызвать callback для перезагрузки всего сценария
    if (onRegenerateScenario) {
      onRegenerateScenario();
    }
  };

  const handleAddBlock = (type) => {
    const blockNames = {
      request: 'Новый блок запроса',
      validator: 'Новый блок валидатора'
    };

    const newBlock = {
      id: `block-${Date.now()}`,
      type,
      name: blockNames[type] || `Новый блок ${type}`,
      order_index: blocks.length,
      is_locked: false,
    };

    if (type === 'request') {
      newBlock.method = 'GET';
      newBlock.url = '/api/endpoint';
    } else if (type === 'validator') {
      newBlock.rules = [];
    }

    const updatedBlocks = [...blocks, newBlock];
    setBlocks(updatedBlocks);
    setSelectedBlock(newBlock);

    if (onUpdate) {
      onUpdate(updatedBlocks);
    }
  };

  const handleSave = () => {
    // Показать модальное окно с выбором
    setShowSaveModal(true);
  };

  const handleSaveReplace = async () => {
    setSaving(true);
    try {
      // Заменить текущий сценарий
      const updatedScenario = {
        projectId: scenario.project_id,
        name: scenario.name,
        description: scenario.description,
        flowConfig: {
          ...scenario.flow_config,
          blocks: blocks,
        },
      };

      await scenariosService.update(scenario.id, updatedScenario);

      setShowSaveModal(false);
      alert('Сценарий успешно сохранён!');

      // Вызвать callback для обновления
      if (onUpdate) {
        onUpdate(blocks);
      }
    } catch (error) {
      alert('Ошибка сохранения: ' + error.message);
    } finally {
      setSaving(false);
    }
  };

  const handleSaveAsVersion = async () => {
    setSaving(true);
    try {
      // Создать новую версию сценария
      const versionData = {
        projectId: scenario.project_id,
        name: scenario.name,
        description: scenario.description,
        flowConfig: {
          ...scenario.flow_config,
          blocks: blocks,
        },
      };

      const response = await scenariosService.createVersion(scenario.id, versionData);
      const newScenario = response.data;

      setShowSaveModal(false);
      alert(`Создана новая версия: ${newScenario.name}\n\nСейчас вы будете перенаправлены на новый сценарий.`);

      // Перенаправить на новый сценарий
      window.location.href = `/scenarios/${newScenario.id}`;
    } catch (error) {
      alert('Ошибка создания версии: ' + error.message);
      setSaving(false);
    }
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
      {/* Flow Canvas */}
      <div className="lg:col-span-2">
        <Card>
          <div className="flex items-center justify-between mb-6">
            <h3 className="text-lg font-semibold">Рабочая область</h3>
            <div className="flex gap-2">
              <Button size="sm" variant="outline" onClick={handleSave}>
                <FiSave className="inline mr-1" />
                Сохранить
              </Button>
              {onRun && (
                <Button size="sm" onClick={onRun}>
                  <FiPlay className="inline mr-1" />
                  Запустить
                </Button>
              )}
            </div>
          </div>

          {/* Blocks */}
          {blocks.length === 0 ? (
            <div className="text-center py-12 border-2 border-dashed border-gray-300 rounded-lg">
              <p className="text-gray-500 mb-4">Нет блоков. Добавьте первый блок для начала работы.</p>
              <div className="flex gap-2 justify-center">
                <Button size="sm" onClick={() => handleAddBlock('request')}>
                  Добавить запрос
                </Button>
                <Button size="sm" variant="outline" onClick={() => handleAddBlock('validator')}>
                  Добавить валидатор
                </Button>
              </div>
            </div>
          ) : (
            <div className="space-y-4">
              {blocks
                .sort((a, b) => a.order_index - b.order_index)
                .map((block, index) => (
                  <div key={block.id}>
                    <FlowBlock
                      block={block}
                      isActive={selectedBlock?.id === block.id}
                      onClick={() => handleBlockClick(block)}
                    />
                    {index < blocks.length - 1 && (
                      <div className="flex justify-center py-2">
                        <div className="w-0.5 h-8 bg-gray-300" />
                      </div>
                    )}
                  </div>
                ))}
            </div>
          )}

          {/* Add Block Buttons */}
          {blocks.length > 0 && (
            <div className="mt-6 pt-6 border-t border-gray-200">
              <div className="flex gap-2">
                <Button size="sm" variant="outline" onClick={() => handleAddBlock('request')}>
                  <FiPlus className="inline mr-1" />
                  Блок запроса
                </Button>
                <Button size="sm" variant="outline" onClick={() => handleAddBlock('validator')}>
                  <FiPlus className="inline mr-1" />
                  Блок валидатора
                </Button>
              </div>
            </div>
          )}
        </Card>
      </div>

      {/* Properties Panel */}
      <div>
        <Card>
          <h3 className="text-lg font-semibold mb-4">Свойства блока</h3>

          {selectedBlock ? (
            <div className="space-y-4">
              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">
                  Название блока
                </label>
                <input
                  type="text"
                  value={selectedBlock.name}
                  onChange={(e) => {
                    const updated = blocks.map((b) =>
                      b.id === selectedBlock.id ? { ...b, name: e.target.value } : b
                    );
                    setBlocks(updated);
                    setSelectedBlock({ ...selectedBlock, name: e.target.value });
                  }}
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent"
                />
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">
                  Тип
                </label>
                <p className="px-3 py-2 bg-gray-100 rounded-lg text-gray-700 capitalize">
                  {selectedBlock.type === 'request' ? 'Запрос' : selectedBlock.type === 'validator' ? 'Валидатор' : selectedBlock.type}
                </p>
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 mb-2">
                  Краткая информация
                </label>
                {selectedBlock.type === 'request' && (
                  <div className="text-sm space-y-1">
                    <p className="text-gray-600">
                      <span className="font-medium">Метод:</span> {selectedBlock.method || 'GET'}
                    </p>
                    <p className="text-gray-600">
                      <span className="font-medium">URL:</span> {selectedBlock.url || 'Не задан'}
                    </p>
                  </div>
                )}
                {selectedBlock.type === 'validator' && (
                  <div className="text-sm space-y-1">
                    {selectedBlock.script && selectedBlock.script.trim() ? (
                      <>
                        <p className="text-gray-600">
                          <span className="font-medium">Тип:</span> Скрипт ({selectedBlock.scriptType || 'javascript'})
                        </p>
                        <p className="text-gray-600">
                          <span className="font-medium">Скрипт:</span> {selectedBlock.script.substring(0, 50)}
                          {selectedBlock.script.length > 50 && '...'}
                        </p>
                      </>
                    ) : (
                      <p className="text-gray-600">
                        <span className="font-medium">Правила:</span> {selectedBlock.rules?.length || 0} правил валидации
                      </p>
                    )}
                  </div>
                )}
              </div>

              <Button
                className="w-full"
                onClick={() => setShowConfigModal(true)}
              >
                Настроить детали блока
              </Button>

              <div className="pt-4 border-t border-gray-200">
                <Button
                  variant="danger"
                  size="sm"
                  className="w-full"
                  onClick={() => {
                    const updated = blocks.filter((b) => b.id !== selectedBlock.id);
                    setBlocks(updated);
                    setSelectedBlock(null);
                    if (onUpdate) onUpdate(updated);
                  }}
                >
                  Удалить блок
                </Button>
              </div>
            </div>
          ) : (
            <p className="text-gray-500 text-center py-8">
              Выберите блок для просмотра свойств
            </p>
          )}
        </Card>
      </div>

      {/* Block Configuration Modal */}
      {showConfigModal && selectedBlock && (
        <BlockConfigModal
          block={selectedBlock}
          onClose={() => setShowConfigModal(false)}
          onSave={handleBlockSave}
          onRegenerateSuccess={handleRegenerateSuccess}
        />
      )}

      {/* Save Options Modal */}
      {showSaveModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
          <div className="fixed inset-0 bg-black bg-opacity-50" onClick={() => !saving && setShowSaveModal(false)} />
          <div className="relative bg-white rounded-lg shadow-xl max-w-md w-full p-6">
            <div className="flex items-center justify-between mb-4">
              <h3 className="text-xl font-bold text-gray-900">Сохранить изменения</h3>
              {!saving && (
                <button
                  onClick={() => setShowSaveModal(false)}
                  className="text-gray-400 hover:text-gray-600 transition-colors"
                >
                  <FiX className="h-5 w-5" />
                </button>
              )}
            </div>

            <p className="text-sm text-gray-600 mb-6">
              Выберите, как сохранить изменения:
            </p>

            <div className="space-y-3">
              <Button
                className="w-full justify-center"
                onClick={handleSaveReplace}
                loading={saving}
                disabled={saving}
              >
                Заменить текущий сценарий
              </Button>

              <Button
                className="w-full justify-center"
                variant="outline"
                onClick={handleSaveAsVersion}
                loading={saving}
                disabled={saving}
              >
                Создать новую версию
              </Button>

              <Button
                className="w-full justify-center"
                variant="outline"
                onClick={() => setShowSaveModal(false)}
                disabled={saving}
              >
                Отмена
              </Button>
            </div>

            <div className="mt-4 p-3 bg-blue-50 rounded-lg">
              <p className="text-xs text-blue-800">
                <strong>Заменить текущий:</strong> перезапишет существующий сценарий<br />
                <strong>Создать версию:</strong> создаст новый сценарий с изменениями
              </p>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
