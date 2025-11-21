'use client';

import { useState, useEffect } from 'react';
import { useParams, useRouter } from 'next/navigation';
import { FiArrowLeft } from 'react-icons/fi';
import useScenarioStore from '@/store/useScenarioStore';
import useProjectStore from '@/store/useProjectStore';
import Card from '@/components/common/Card';
import Button from '@/components/common/Button';
import Spinner from '@/components/common/Spinner';

export default function NewScenarioPage() {
  const params = useParams();
  const router = useRouter();
  const { createScenario } = useScenarioStore();
  const { currentProject, fetchProjectById } = useProjectStore();
  const [loading, setLoading] = useState(false);
  const [formData, setFormData] = useState({
    name: '',
    description: '',
  });

  useEffect(() => {
    if (params.id) {
      fetchProjectById(params.id);
    }
  }, [params.id, fetchProjectById]);

  const handleSubmit = async (e) => {
    e.preventDefault();

    if (!formData.name.trim()) {
      alert('Введите название сценария');
      return;
    }

    setLoading(true);
    try {
      const newScenario = await createScenario({
        ...formData,
        project_id: params.id,
        flow_config: {
          blocks: []
        }
      });
      router.push(`/scenarios/${newScenario.id}`);
    } catch (error) {
      alert('Ошибка создания сценария: ' + error.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-gray-50">
      <div className="max-w-3xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
        <Button
          variant="outline"
          size="sm"
          onClick={() => router.push(`/projects/${params.id}`)}
          className="mb-4"
        >
          <FiArrowLeft className="inline mr-2" />
          Назад к проекту
        </Button>

        <Card>
          <div className="mb-6">
            <h1 className="text-2xl font-bold text-gray-900">Создать новый сценарий</h1>
            {currentProject && (
              <p className="mt-2 text-sm text-gray-600">
                Проект: <span className="font-medium">{currentProject.name}</span>
              </p>
            )}
          </div>

          <form onSubmit={handleSubmit} className="space-y-6">
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-2">
                Название сценария *
              </label>
              <input
                type="text"
                value={formData.name}
                onChange={(e) => setFormData({ ...formData, name: e.target.value })}
                placeholder="Например: Создание заказа"
                className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent"
                required
              />
            </div>

            <div>
              <label className="block text-sm font-medium text-gray-700 mb-2">
                Описание
              </label>
              <textarea
                value={formData.description}
                onChange={(e) => setFormData({ ...formData, description: e.target.value })}
                placeholder="Краткое описание тестового сценария..."
                rows={4}
                className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent"
              />
            </div>

            <div className="bg-blue-50 border border-blue-200 rounded-lg p-4">
              <p className="text-sm text-blue-800">
                <strong>Подсказка:</strong> После создания сценария вы сможете добавить блоки запросов и валидаторов в редакторе потока.
              </p>
            </div>

            <div className="flex gap-3 pt-4">
              <Button
                type="submit"
                disabled={loading}
                className="flex-1"
              >
                {loading ? <Spinner size="sm" /> : 'Создать сценарий'}
              </Button>
              <Button
                type="button"
                variant="outline"
                onClick={() => router.push(`/projects/${params.id}`)}
                disabled={loading}
              >
                Отмена
              </Button>
            </div>
          </form>
        </Card>
      </div>
    </div>
  );
}
