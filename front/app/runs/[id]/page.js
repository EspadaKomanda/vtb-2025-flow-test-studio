'use client';

import { useEffect, useState } from 'react';
import { useParams, useRouter } from 'next/navigation';
import { FiArrowLeft, FiPause, FiPlay, FiSquare, FiRefreshCw } from 'react-icons/fi';
import useRunStore from '@/store/useRunStore';
import RunProgress from '@/components/run/RunProgress';
import RunResults from '@/components/run/RunResults';
import Button from '@/components/common/Button';
import Card from '@/components/common/Card';
import Spinner from '@/components/common/Spinner';

export default function RunDetailPage() {
  const params = useParams();
  const router = useRouter();
  const { currentRun, fetchRunStatus, pauseRun, resumeRun, stopRun } = useRunStore();
  const [loading, setLoading] = useState(true);
  const [actionLoading, setActionLoading] = useState(false);

  useEffect(() => {
    if (params.id) {
      loadRun();
    }
  }, [params.id]);

  const loadRun = async () => {
    setLoading(true);
    try {
      await fetchRunStatus(params.id);
    } catch (error) {
      console.error('Failed to fetch run:', error);
    } finally {
      setLoading(false);
    }
  };

  // Опрос статуса каждые 2 секунды если прогон активен
  useEffect(() => {
    if (!currentRun) return;

    const status = currentRun.status?.toLowerCase();
    if (status === 'completed' || status === 'failed' || status === 'stopped') {
      return;
    }

    const interval = setInterval(() => {
      fetchRunStatus(params.id);
    }, 2000);

    return () => clearInterval(interval);
  }, [currentRun?.status, params.id]);

  const handlePause = async () => {
    setActionLoading(true);
    try {
      await pauseRun(params.id);
    } catch (error) {
      alert('Failed to pause: ' + error.message);
    } finally {
      setActionLoading(false);
    }
  };

  const handleResume = async () => {
    setActionLoading(true);
    try {
      await resumeRun(params.id);
    } catch (error) {
      alert('Failed to resume: ' + error.message);
    } finally {
      setActionLoading(false);
    }
  };

  const handleStop = async () => {
    if (!confirm('Are you sure you want to stop this run?')) {
      return;
    }

    setActionLoading(true);
    try {
      await stopRun(params.id);
    } catch (error) {
      alert('Failed to stop: ' + error.message);
    } finally {
      setActionLoading(false);
    }
  };

  if (loading || !currentRun) {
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
            Back
          </Button>

          <div className="flex items-start justify-between">
            <div>
              <h1 className="text-3xl font-bold text-gray-900">Test Run</h1>
              <p className="mt-2 text-gray-600">Run ID: {currentRun.id}</p>
            </div>

            {/* Control Buttons */}
            <div className="flex gap-2">
              {currentRun.status?.toLowerCase() === 'running' && (
                <>
                  <Button
                    variant="outline"
                    size="sm"
                    onClick={handlePause}
                    disabled={actionLoading}
                  >
                    <FiPause className="inline mr-1" />
                    Pause
                  </Button>
                  <Button
                    variant="danger"
                    size="sm"
                    onClick={handleStop}
                    disabled={actionLoading}
                  >
                    <FiSquare className="inline mr-1" />
                    Stop
                  </Button>
                </>
              )}

              {currentRun.status?.toLowerCase() === 'paused' && (
                <Button
                  size="sm"
                  onClick={handleResume}
                  disabled={actionLoading}
                >
                  <FiPlay className="inline mr-1" />
                  Resume
                </Button>
              )}

              <Button
                variant="outline"
                size="sm"
                onClick={loadRun}
              >
                <FiRefreshCw className="inline mr-1" />
                Refresh
              </Button>
            </div>
          </div>
        </div>

        {/* Progress Section */}
        <div className="mb-8">
          <Card>
            <h2 className="text-xl font-semibold mb-4">Progress</h2>
            <RunProgress run={currentRun} />
          </Card>
        </div>

        {/* Results Section */}
        <div>
          <h2 className="text-xl font-semibold mb-4">Block Results</h2>
          <RunResults run={currentRun} />
        </div>

        {/* Run Info */}
        <Card className="mt-8">
          <h3 className="text-lg font-semibold mb-3">Run Information</h3>
          <dl className="grid grid-cols-1 md:grid-cols-2 gap-4 text-sm">
            <div>
              <dt className="font-medium text-gray-600">Scenario</dt>
              <dd className="text-gray-900">
                {currentRun.scenarioName || currentRun.scenario_name || currentRun.scenarioId || currentRun.scenario_id}
              </dd>
            </div>
            <div>
              <dt className="font-medium text-gray-600">Mode</dt>
              <dd className="text-gray-900 capitalize">{currentRun.mode?.toLowerCase()}</dd>
            </div>
            <div>
              <dt className="font-medium text-gray-600">Started At</dt>
              <dd className="text-gray-900">
                {new Date(currentRun.startedAt || currentRun.started_at).toLocaleString()}
              </dd>
            </div>
            {(currentRun.completedAt || currentRun.completed_at) && (
              <div>
                <dt className="font-medium text-gray-600">Completed At</dt>
                <dd className="text-gray-900">
                  {new Date(currentRun.completedAt || currentRun.completed_at).toLocaleString()}
                </dd>
              </div>
            )}
          </dl>
        </Card>
      </div>
    </div>
  );
}
