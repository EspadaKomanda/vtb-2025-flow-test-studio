'use client';

import { useEffect, useState } from 'react';
import { useParams, useRouter } from 'next/navigation';
import { FiArrowLeft } from 'react-icons/fi';
import useScenarioStore from '@/store/useScenarioStore';
import useRunStore from '@/store/useRunStore';
import FlowEditor from '@/components/flow/FlowEditor';
import Button from '@/components/common/Button';
import Spinner from '@/components/common/Spinner';

export default function ScenarioDetailPage() {
  const params = useParams();
  const router = useRouter();
  const { currentScenario, loading, fetchScenarioById, updateScenario } = useScenarioStore();
  const { startRun } = useRunStore();
  const [saving, setSaving] = useState(false);
  const [running, setRunning] = useState(false);

  useEffect(() => {
    if (params.id) {
      fetchScenarioById(params.id);
    }
  }, [params.id, fetchScenarioById]);

  const handleUpdateBlocks = async (blocks) => {
    if (!currentScenario) return;

    setSaving(true);
    try {
      await updateScenario(currentScenario.id, {
        ...currentScenario,
        flow_config: {
          ...currentScenario.flow_config,
          blocks,
        },
      });
    } catch (error) {
      alert('Ошибка сохранения: ' + error.message);
    } finally {
      setSaving(false);
    }
  };

  const handleRun = async () => {
    if (!currentScenario) return;

    setRunning(true);
    try {
      const run = await startRun(currentScenario.id, 'sequential');
      alert(`Прогон запущен! ID: ${run.id}`);
      router.push(`/runs/${run.id}`);
    } catch (error) {
      alert('Ошибка запуска прогона: ' + error.message);
    } finally {
      setRunning(false);
    }
  };

  if (loading || !currentScenario) {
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
          <Button
            variant="outline"
            size="sm"
            onClick={() => router.back()}
            className="mb-4"
          >
            <FiArrowLeft className="inline mr-2" />
            Назад
          </Button>

          <div className="flex items-start justify-between">
            <div>
              <h1 className="text-3xl font-bold text-gray-900">{currentScenario.name}</h1>
              <p className="mt-2 text-gray-600">{currentScenario.description}</p>
            </div>
            <div className="flex gap-2">
              {saving && <Spinner size="sm" />}
            </div>
          </div>
        </div>

        {/* Flow Editor */}
        <FlowEditor
          scenario={currentScenario}
          onUpdate={handleUpdateBlocks}
          onRun={handleRun}
        />
      </div>
    </div>
  );
}
