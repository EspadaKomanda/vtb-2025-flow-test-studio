'use client';

import { useEffect } from 'react';
import Link from 'next/link';
import { FiPlus, FiFolder, FiPlay, FiCheck, FiX } from 'react-icons/fi';
import useProjectStore from '@/store/useProjectStore';
import useScenarioStore from '@/store/useScenarioStore';
import Card from '@/components/common/Card';
import Button from '@/components/common/Button';
import Spinner from '@/components/common/Spinner';
import { formatTimeAgo } from '@/utils/dateUtils';

export default function DashboardPage() {
  const { projects, loading: projectsLoading, fetchProjects } = useProjectStore();
  const { scenarios, fetchScenarios } = useScenarioStore();

  useEffect(() => {
    fetchProjects();
    fetchScenarios();
  }, [fetchProjects, fetchScenarios]);

  const stats = [
    {
      label: 'Всего проектов',
      value: projects.length,
      icon: FiFolder,
      color: 'bg-blue-500',
    },
    {
      label: 'Всего сценариев',
      value: scenarios.length,
      icon: FiPlay,
      color: 'bg-purple-500',
    },
  ];

  if (projectsLoading) {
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
        <div className="mb-8">
          <h1 className="text-3xl font-bold text-gray-900">Панель управления</h1>
          <p className="mt-2 text-gray-600">
            Управление проектами тестирования API
          </p>
        </div>

        {/* Stats Grid */}
        <div className="grid grid-cols-1 md:grid-cols-2 gap-6 mb-8">
          {stats.map((stat) => {
            const Icon = stat.icon;
            return (
              <Card key={stat.label} className="p-6">
                <div className="flex items-center justify-between">
                  <div>
                    <p className="text-sm font-medium text-gray-600">{stat.label}</p>
                    <p className="text-3xl font-bold text-gray-900 mt-2">
                      {stat.value}
                    </p>
                  </div>
                  <div className={`${stat.color} p-3 rounded-lg`}>
                    <Icon className="h-6 w-6 text-white" />
                  </div>
                </div>
              </Card>
            );
          })}
        </div>

        {/* Recent Projects */}
        <div className="mb-8">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-2xl font-bold text-gray-900">Последние проекты</h2>
            <Link href="/projects">
              <Button variant="outline" size="sm">
                Все проекты
              </Button>
            </Link>
          </div>

          {projects.length === 0 ? (
            <Card className="text-center py-12">
              <FiFolder className="h-16 w-16 text-gray-300 mx-auto mb-4" />
              <h3 className="text-lg font-medium text-gray-900 mb-2">
                Проектов пока нет
              </h3>
              <p className="text-gray-600 mb-4">
                Создайте свой первый проект для тестирования API
              </p>
              <Link href="/projects">
                <Button>
                  <FiPlus className="inline mr-2" />
                  Создать первый проект
                </Button>
              </Link>
            </Card>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
              {projects.slice(0, 6).map((project) => (
                <Link key={project.id} href={`/projects/${project.id}`}>
                  <Card hover className="h-full">
                    <div className="flex items-start justify-between mb-3">
                      <h3 className="text-lg font-semibold text-gray-900 line-clamp-1">
                        {project.name}
                      </h3>
                      <span className="px-2 py-1 bg-blue-100 text-blue-800 text-xs font-medium rounded">
                        Активен
                      </span>
                    </div>
                    <p className="text-gray-600 text-sm mb-4 line-clamp-2">
                      {project.description || 'Нет описания'}
                    </p>
                    <div className="flex items-center justify-between text-sm text-gray-500">
                      <span>
                        Обновлён {formatTimeAgo(project.updated_at)}
                      </span>
                    </div>
                  </Card>
                </Link>
              ))}
            </div>
          )}
        </div>

        {/* Recent Scenarios */}
        <div>
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-2xl font-bold text-gray-900">Последние сценарии</h2>
            <Link href="/scenarios">
              <Button variant="outline" size="sm">
                Все сценарии
              </Button>
            </Link>
          </div>

          {scenarios.length === 0 ? (
            <Card className="text-center py-8">
              <p className="text-gray-600">Сценариев пока нет. Сначала создайте проект.</p>
            </Card>
          ) : (
            <div className="space-y-3">
              {scenarios.slice(0, 5).map((scenario) => (
                <Link key={scenario.id} href={`/scenarios/${scenario.id}`}>
                  <Card hover className="flex items-center justify-between">
                    <div>
                      <h3 className="font-semibold text-gray-900">{scenario.name}</h3>
                      <p className="text-sm text-gray-600">{scenario.description}</p>
                    </div>
                    <div className="flex items-center gap-4">
                      <span className="text-sm text-gray-500">
                        {scenario.flow_config?.blocks?.length || 0} блоков
                      </span>
                      <Button size="sm" variant="outline">
                        Открыть
                      </Button>
                    </div>
                  </Card>
                </Link>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
