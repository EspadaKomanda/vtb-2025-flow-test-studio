'use client';

import { useEffect, useState } from 'react';
import { useParams, useRouter } from 'next/navigation';
import Link from 'next/link';
import { FiArrowLeft, FiPlus, FiPlay, FiEdit, FiZap, FiUpload } from 'react-icons/fi';
import useProjectStore from '@/store/useProjectStore';
import useScenarioStore from '@/store/useScenarioStore';
import Card from '@/components/common/Card';
import Button from '@/components/common/Button';
import Spinner from '@/components/common/Spinner';
import AIGenerationModal from '@/components/project/AIGenerationModal';
import BpmnImportDialog from '@/components/project/BpmnImportDialog';
import { formatTimeAgo } from '@/utils/dateUtils';

export default function ProjectDetailPage() {
  const params = useParams();
  const router = useRouter();
  const { currentProject, loading: projectLoading, fetchProjectById } = useProjectStore();
  const { scenarios, loading: scenariosLoading, fetchScenarios } = useScenarioStore();
  const [showAIModal, setShowAIModal] = useState(false);
  const [showBpmnDialog, setShowBpmnDialog] = useState(false);

  useEffect(() => {
    if (params.id) {
      fetchProjectById(params.id);
      fetchScenarios(params.id);
    }
  }, [params.id, fetchProjectById, fetchScenarios]);

  if (projectLoading || !currentProject) {
    return (
      <div className="min-h-screen flex items-center justify-center">
        <Spinner size="lg" />
      </div>
    );
  }

  const projectScenarios = scenarios.filter(s => s.project_id === currentProject.id);

  return (
    <div className="min-h-screen bg-gray-50">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
        {/* Header */}
        <div className="mb-8">
          <Button
            variant="outline"
            size="sm"
            onClick={() => router.push('/projects')}
            className="mb-4"
          >
            <FiArrowLeft className="inline mr-2" />
            Назад к проектам
          </Button>

          <div className="flex items-start justify-between">
            <div>
              <h1 className="text-3xl font-bold text-gray-900">{currentProject.name}</h1>
              <p className="mt-2 text-gray-600">{currentProject.description}</p>
              <p className="mt-1 text-sm text-gray-500">
                Обновлён {formatTimeAgo(currentProject.updated_at)}
              </p>
            </div>
            <div className="flex gap-2">
              <Button
                size="sm"
                onClick={() => setShowAIModal(true)}
                className="bg-purple-600 hover:bg-purple-700"
              >
                <FiZap className="inline mr-2" />
                AI Генерация
              </Button>
              <Button
                size="sm"
                onClick={() => setShowBpmnDialog(true)}
                className="bg-indigo-600 hover:bg-indigo-700"
              >
                <FiUpload className="inline mr-2" />
                Импорт BPMN
              </Button>
              <Button size="sm" variant="outline">
                <FiEdit className="inline mr-2" />
                Редактировать
              </Button>
            </div>
          </div>
        </div>

        {/* Project Info */}
        <Card className="mb-8">
          <h2 className="text-xl font-semibold mb-4">Информация о проекте</h2>
          <dl className="grid grid-cols-1 md:grid-cols-2 gap-4 text-sm">
            <div>
              <dt className="font-medium text-gray-600">ID проекта</dt>
              <dd className="text-gray-900 font-mono text-xs">{currentProject.id}</dd>
            </div>
            <div>
              <dt className="font-medium text-gray-600">Тип</dt>
              <dd className="text-gray-900">
                {currentProject.openapi_spec ? 'OpenAPI спецификация' : 'Ручная настройка'}
              </dd>
            </div>
            <div>
              <dt className="font-medium text-gray-600">Создан</dt>
              <dd className="text-gray-900">
                {new Date(currentProject.created_at).toLocaleDateString('ru-RU')}
              </dd>
            </div>
            <div>
              <dt className="font-medium text-gray-600">Всего сценариев</dt>
              <dd className="text-gray-900">{projectScenarios.length}</dd>
            </div>
          </dl>

          {currentProject.openapi_spec && (
            <div className="mt-4 pt-4 border-t border-gray-200">
              <h3 className="text-sm font-medium text-gray-700 mb-2">OpenAPI спецификация</h3>
              <div className="p-3 bg-gray-50 rounded-lg border border-gray-200">
                <p className="text-sm text-gray-700">
                  <span className="font-medium">Название:</span> {currentProject.openapi_spec.info?.title}
                </p>
                <p className="text-sm text-gray-700">
                  <span className="font-medium">Версия:</span> {currentProject.openapi_spec.info?.version}
                </p>
              </div>
            </div>
          )}
        </Card>

        {/* Scenarios Section */}
        <div>
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-2xl font-bold text-gray-900">Сценарии</h2>
            <Button onClick={() => router.push(`/projects/${params.id}/scenarios/new`)}>
              <FiPlus className="inline mr-2" />
              Новый сценарий
            </Button>
          </div>

          {scenariosLoading ? (
            <div className="flex justify-center py-8">
              <Spinner />
            </div>
          ) : projectScenarios.length === 0 ? (
            <Card className="text-center py-12">
              <FiPlay className="h-16 w-16 text-gray-300 mx-auto mb-4" />
              <h3 className="text-lg font-medium text-gray-900 mb-2">
                Пока нет сценариев
              </h3>
              <p className="text-gray-600 mb-4">
                Создайте первый тестовый сценарий для этого проекта
              </p>
              <Button onClick={() => router.push(`/projects/${params.id}/scenarios/new`)}>
                <FiPlus className="inline mr-2" />
                Создать первый сценарий
              </Button>
            </Card>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
              {projectScenarios.map((scenario) => (
                <Link key={scenario.id} href={`/scenarios/${scenario.id}`}>
                  <Card hover className="h-full">
                    <h3 className="text-lg font-semibold text-gray-900 mb-2 hover:text-blue-600">
                      {scenario.name}
                    </h3>
                    <p className="text-gray-600 text-sm mb-4 line-clamp-2">
                      {scenario.description || 'Нет описания'}
                    </p>
                    <div className="flex items-center justify-between text-sm">
                      <span className="text-gray-500">
                        {scenario.flow_config?.blocks?.length || 0} блоков
                      </span>
                      <span className="text-gray-500">
                        {formatTimeAgo(scenario.updated_at)}
                      </span>
                    </div>
                  </Card>
                </Link>
              ))}
            </div>
          )}
        </div>

        {/* AI Generation Modal */}
        {showAIModal && (
          <AIGenerationModal
            projectId={params.id}
            onClose={() => setShowAIModal(false)}
            onGenerate={(data) => {
              // Перезагружаем список сценариев после генерации
              fetchScenarios(params.id);
            }}
          />
        )}

        {/* BPMN Import Dialog */}
        {showBpmnDialog && (
          <BpmnImportDialog
            projectId={params.id}
            onClose={() => setShowBpmnDialog(false)}
            onImport={(data) => {
              // Перезагружаем список сценариев после импорта
              fetchScenarios(params.id);
            }}
          />
        )}
      </div>
    </div>
  );
}
