'use client';

import { useEffect, useState } from 'react';
import Link from 'next/link';
import { FiPlus, FiSearch, FiFolder, FiMoreVertical } from 'react-icons/fi';
import useProjectStore from '@/store/useProjectStore';
import Card from '@/components/common/Card';
import Button from '@/components/common/Button';
import Spinner from '@/components/common/Spinner';
import { formatTimeAgo } from '@/utils/dateUtils';

export default function ProjectsPage() {
  const { projects, loading, fetchProjects, deleteProject } = useProjectStore();
  const [searchQuery, setSearchQuery] = useState('');
  const [deleting, setDeleting] = useState(null);

  useEffect(() => {
    fetchProjects();
  }, [fetchProjects]);

  const filteredProjects = projects.filter((project) =>
    project.name.toLowerCase().includes(searchQuery.toLowerCase()) ||
    project.description?.toLowerCase().includes(searchQuery.toLowerCase())
  );

  const handleDelete = async (id, name) => {
    if (!confirm(`Вы уверены, что хотите удалить проект "${name}"?`)) {
      return;
    }

    setDeleting(id);
    try {
      await deleteProject(id);
    } catch (error) {
      alert('Ошибка удаления проекта: ' + error.message);
    } finally {
      setDeleting(null);
    }
  };

  if (loading && projects.length === 0) {
    return (
      <div className="min-h-screen flex items-center justify-center">
        <Spinner size="lg" />
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-gray-50">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
        {/* Header */}
        <div className="flex items-center justify-between mb-8">
          <div>
            <h1 className="text-3xl font-bold text-gray-900">Проекты</h1>
            <p className="mt-2 text-gray-600">
              Управление проектами тестирования API
            </p>
          </div>
          <Link href="/projects/new">
            <Button>
              <FiPlus className="inline mr-2" />
              Новый проект
            </Button>
          </Link>
        </div>

        {/* Search */}
        <div className="mb-6">
          <div className="relative">
            <FiSearch className="absolute left-3 top-1/2 transform -translate-y-1/2 text-gray-400 h-5 w-5" />
            <input
              type="text"
              placeholder="Поиск проектов..."
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              className="w-full pl-10 pr-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent"
            />
          </div>
        </div>

        {/* Projects Grid */}
        {filteredProjects.length === 0 ? (
          <Card className="text-center py-12">
            <FiFolder className="h-16 w-16 text-gray-300 mx-auto mb-4" />
            <h3 className="text-lg font-medium text-gray-900 mb-2">
              {searchQuery ? 'Проекты не найдены' : 'Пока нет проектов'}
            </h3>
            <p className="text-gray-600 mb-4">
              {searchQuery
                ? 'Попробуйте изменить запрос поиска'
                : 'Начните с создания первого проекта для тестирования API'}
            </p>
            {!searchQuery && (
              <Link href="/projects/new">
                <Button>
                  <FiPlus className="inline mr-2" />
                  Создать первый проект
                </Button>
              </Link>
            )}
          </Card>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
            {filteredProjects.map((project) => (
              <Card key={project.id} hover className="relative">
                <div className="flex items-start justify-between mb-3">
                  <Link
                    href={`/projects/${project.id}`}
                    className="flex-1"
                  >
                    <h3 className="text-lg font-semibold text-gray-900 hover:text-blue-600 line-clamp-1">
                      {project.name}
                    </h3>
                  </Link>
                  <button
                    onClick={() => handleDelete(project.id, project.name)}
                    disabled={deleting === project.id}
                    className="text-gray-400 hover:text-red-600 p-1"
                  >
                    {deleting === project.id ? (
                      <Spinner size="sm" />
                    ) : (
                      <FiMoreVertical className="h-5 w-5" />
                    )}
                  </button>
                </div>

                <Link href={`/projects/${project.id}`}>
                  <p className="text-gray-600 text-sm mb-4 line-clamp-2">
                    {project.description || 'Нет описания'}
                  </p>

                  <div className="flex items-center justify-between">
                    <span className="px-2 py-1 bg-blue-100 text-blue-800 text-xs font-medium rounded">
                      {project.openapi_spec ? 'OpenAPI' : 'Вручную'}
                    </span>
                    <span className="text-xs text-gray-500">
                      {formatTimeAgo(project.updated_at)}
                    </span>
                  </div>
                </Link>
              </Card>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
