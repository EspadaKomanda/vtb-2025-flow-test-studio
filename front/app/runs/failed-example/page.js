'use client';

import { useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';
import { FiArrowLeft, FiAlertCircle } from 'react-icons/fi';
import RunProgress from '@/components/run/RunProgress';
import RunResults from '@/components/run/RunResults';
import Button from '@/components/common/Button';
import Card from '@/components/common/Card';
import Spinner from '@/components/common/Spinner';

/**
 * Демонстрационная страница для failed пайплайна
 * Показывает как отображаются ошибки, невалидные блоки и общий failed статус
 */
export default function FailedExamplePage() {
  const router = useRouter();
  const [run, setRun] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    loadFailedRun();
  }, []);

  const loadFailedRun = async () => {
    setLoading(true);
    try {
      // Загружаем специальный failed-example run из mock API
      const response = await fetch('/api/run/failed-example');
      const json = await response.json();
      
      if (json.success) {
        setRun(json.data);
      }
    } catch (error) {
      console.error('Failed to fetch run:', error);
    } finally {
      setLoading(false);
    }
  };

  if (loading || !run) {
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
            onClick={() => router.push('/runs')}
            className="mb-4"
          >
            <FiArrowLeft className="inline mr-2" />
            Back to Runs
          </Button>

          <div className="flex items-start justify-between">
            <div>
              <h1 className="text-3xl font-bold text-gray-900">
                Failed Pipeline Example
              </h1>
              <p className="mt-2 text-gray-600">
                This is a demonstration of a failed test run with errors
              </p>
              <p className="text-sm text-gray-500 mt-1">
                Run ID: {run.id}
              </p>
            </div>

            {/* Failed Badge */}
            <div className="px-4 py-2 bg-red-100 border border-red-300 rounded-lg">
              <div className="flex items-center gap-2">
                <FiAlertCircle className="text-red-600" />
                <span className="text-red-600 font-semibold">Pipeline Failed</span>
              </div>
            </div>
          </div>
        </div>

        {/* Error Message */}
        {run.error && (
          <Card className="mb-6 border-l-4 border-red-500 bg-red-50">
            <div className="flex items-start gap-3">
              <FiAlertCircle className="text-red-600 flex-shrink-0 mt-0.5" size={20} />
              <div>
                <h3 className="font-semibold text-red-900 mb-1">Pipeline Error</h3>
                <p className="text-red-800 text-sm">{run.error}</p>
              </div>
            </div>
          </Card>
        )}

        {/* Progress Section */}
        <div className="mb-6">
          <h2 className="text-xl font-semibold text-gray-900 mb-4">Progress Overview</h2>
          <Card>
            <RunProgress run={run} />
          </Card>
        </div>

        {/* Run Metadata */}
        <div className="mb-6">
          <h2 className="text-xl font-semibold text-gray-900 mb-4">Run Information</h2>
          <Card>
            <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
              <div>
                <p className="text-sm text-gray-600 mb-1">Status</p>
                <p className="font-semibold text-red-600 capitalize">{run.status}</p>
              </div>
              <div>
                <p className="text-sm text-gray-600 mb-1">Mode</p>
                <p className="font-semibold text-gray-900 capitalize">{run.mode}</p>
              </div>
              <div>
                <p className="text-sm text-gray-600 mb-1">Started At</p>
                <p className="font-semibold text-gray-900">
                  {new Date(run.started_at).toLocaleTimeString()}
                </p>
              </div>
              <div>
                <p className="text-sm text-gray-600 mb-1">Completed At</p>
                <p className="font-semibold text-gray-900">
                  {run.completed_at ? new Date(run.completed_at).toLocaleTimeString() : 'N/A'}
                </p>
              </div>
            </div>
          </Card>
        </div>

        {/* Results Section */}
        <div>
          <h2 className="text-xl font-semibold text-gray-900 mb-4">Execution Results</h2>
          <RunResults run={run} />
        </div>

        {/* Legend/Explanation */}
        <Card className="mt-6 bg-blue-50 border-blue-200">
          <h3 className="font-semibold text-blue-900 mb-3">About this Example</h3>
          <div className="text-sm text-blue-800 space-y-2">
            <p>
              <strong>Block 1:</strong> ✅ Successful API call with status 200
            </p>
            <p>
              <strong>Block 2:</strong> ✅ Validation passed successfully
            </p>
            <p>
              <strong>Block 3:</strong> ❌ Failed with HTTP 500 error (server timeout)
            </p>
            <p>
              <strong>Block 4:</strong> ❌ Validation failed with 2 errors (price & stock fields)
            </p>
            <p className="pt-2 border-t border-blue-300 mt-3">
              This demonstrates how the system handles and displays various error types:
              HTTP errors, timeouts, and validation failures.
            </p>
          </div>
        </Card>

        {/* Access Information */}
        <Card className="mt-6 bg-gray-50">
          <h3 className="font-semibold text-gray-900 mb-2">How to Access</h3>
          <p className="text-sm text-gray-700">
            This example can be viewed at: <code className="bg-gray-200 px-2 py-1 rounded text-xs">/runs/failed-example</code>
          </p>
          <p className="text-sm text-gray-600 mt-2">
            API endpoint: <code className="bg-gray-200 px-2 py-1 rounded text-xs">/api/run/failed-example</code>
          </p>
        </Card>
      </div>
    </div>
  );
}
