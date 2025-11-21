'use client';

import { useState } from 'react';
import { useRouter } from 'next/navigation';
import { FiArrowLeft } from 'react-icons/fi';
import useProjectStore from '@/store/useProjectStore';
import Card from '@/components/common/Card';
import Button from '@/components/common/Button';
import Spinner from '@/components/common/Spinner';

export default function NewProjectPage() {
  const router = useRouter();
  const { createProject } = useProjectStore();
  const [loading, setLoading] = useState(false);
  const [formData, setFormData] = useState({
    name: '',
    description: '',
    openapi_spec: null,
  });

  const handleSubmit = async (e) => {
    e.preventDefault();

    if (!formData.name.trim()) {
      alert('Введите название проекта');
      return;
    }

    setLoading(true);
    try {
      const newProject = await createProject(formData);
      router.push(`/projects/${newProject.id}`);
    } catch (error) {
      alert('Ошибка создания проекта: ' + error.message);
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
          onClick={() => router.push('/projects')}
          className="mb-4"
        >
          <FiArrowLeft className="inline mr-2" />
          Назад к проектам
        </Button>

        <Card>
          <h1 className="text-2xl font-bold text-gray-900 mb-6">Создать новый проект</h1>

          <form onSubmit={handleSubmit} className="space-y-6">
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-2">
                Название проекта *
              </label>
              <input
                type="text"
                value={formData.name}
                onChange={(e) => setFormData({ ...formData, name: e.target.value })}
                placeholder="Например: E-commerce API Тесты"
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
                placeholder="Краткое описание проекта..."
                rows={4}
                className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent"
              />
            </div>

            <div>
              <label className="block text-sm font-medium text-gray-700 mb-2">
                OpenAPI спецификация (опционально)
              </label>
              <textarea
                placeholder='{"openapi": "3.0.0", "info": {"title": "My API", "version": "1.0.0"}}'
                onChange={(e) => {
                  try {
                    const spec = e.target.value ? JSON.parse(e.target.value) : null;
                    setFormData({ ...formData, openapi_spec: spec });
                  } catch (err) {
                    // Invalid JSON, ignore
                  }
                }}
                rows={6}
                className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent font-mono text-sm"
              />
              <p className="mt-1 text-sm text-gray-500">
                Вставьте JSON OpenAPI спецификацию (опционально)
              </p>
            </div>

            <div className="flex gap-3 pt-4">
              <Button
                type="submit"
                disabled={loading}
                className="flex-1"
              >
                {loading ? <Spinner size="sm" /> : 'Создать проект'}
              </Button>
              <Button
                type="button"
                variant="outline"
                onClick={() => router.push('/projects')}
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
