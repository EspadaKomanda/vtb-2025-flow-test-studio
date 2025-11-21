'use client';

import { useState, useEffect } from 'react';
import Link from 'next/link';
import { FiPlay, FiCheck, FiX, FiClock, FiPause } from 'react-icons/fi';
import Card from '@/components/common/Card';
import clsx from 'clsx';
import { formatDistance } from 'date-fns';
import { runService } from '@/lib/api';

export default function RunsPage() {
  const [runs, setRuns] = useState([]);
  const [filter, setFilter] = useState('all');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  // Загрузка данных при монтировании компонента
  useEffect(() => {
    loadRuns();

    // Автообновление каждые 5 секунд для обновления статусов
    const interval = setInterval(() => {
      loadRuns();
    }, 5000);

    return () => clearInterval(interval);
  }, []);

  const loadRuns = async () => {
    try {
      const response = await runService.getAll();
      if (response.success && response.data) {
        setRuns(response.data);
        setError(null);
      }
    } catch (err) {
      console.error('Error loading runs:', err);
      setError('Failed to load test runs');
    } finally {
      setLoading(false);
    }
  };

  const filteredRuns = runs.filter((run) => {
    if (filter === 'all') return true;
    return run.status === filter;
  });

  const getStatusIcon = (status) => {
    switch (status) {
      case 'running':
        return <FiPlay className="text-blue-600" />;
      case 'completed':
        return <FiCheck className="text-green-600" />;
      case 'failed':
        return <FiX className="text-red-600" />;
      case 'paused':
        return <FiPause className="text-yellow-600" />;
      default:
        return <FiClock className="text-gray-600" />;
    }
  };

  const getStatusColor = (status) => {
    switch (status) {
      case 'running':
        return 'bg-blue-100 text-blue-800';
      case 'completed':
        return 'bg-green-100 text-green-800';
      case 'failed':
        return 'bg-red-100 text-red-800';
      case 'paused':
        return 'bg-yellow-100 text-yellow-800';
      default:
        return 'bg-gray-100 text-gray-800';
    }
  };

  return (
    <div className="min-h-screen bg-gray-50">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
        {/* Header */}
        <div className="mb-8">
          <h1 className="text-3xl font-bold text-gray-900">Test Runs History</h1>
          <p className="mt-2 text-gray-600">
            View and monitor all test executions
          </p>
        </div>

        {/* Example Card */}
        <Card className="mb-6 bg-gradient-to-r from-blue-50 to-purple-50 border-blue-200">
          <div className="flex items-start justify-between">
            <div>
              <h3 className="font-semibold text-gray-900 mb-2">📘 Failed Pipeline Example</h3>
              <p className="text-sm text-gray-700 mb-3">
                See how errors, HTTP failures, and validation issues are displayed in the UI
              </p>
            </div>
            <Link 
              href="/runs/failed-example"
              className="inline-flex items-center px-4 py-2 bg-blue-600 hover:bg-blue-700 text-white rounded-lg text-sm font-medium transition-colors"
            >
              View Example →
            </Link>
          </div>
        </Card>

        {/* Filter Tabs */}
        <div className="mb-6">
          <div className="flex gap-2">
            {['all', 'running', 'completed', 'failed', 'paused'].map((status) => (
              <button
                key={status}
                onClick={() => setFilter(status)}
                className={clsx(
                  'px-4 py-2 rounded-lg font-medium transition-colors capitalize',
                  filter === status
                    ? 'bg-blue-600 text-white'
                    : 'bg-white text-gray-700 hover:bg-gray-100'
                )}
              >
                {status}
              </button>
            ))}
          </div>
        </div>

        {/* Loading State */}
        {loading ? (
          <Card className="text-center py-12">
            <div className="animate-spin rounded-full h-16 w-16 border-b-2 border-blue-600 mx-auto mb-4"></div>
            <h3 className="text-lg font-medium text-gray-900 mb-2">
              Loading runs...
            </h3>
          </Card>
        ) : error ? (
          <Card className="text-center py-12 bg-red-50 border-red-200">
            <FiX className="h-16 w-16 text-red-500 mx-auto mb-4" />
            <h3 className="text-lg font-medium text-red-900 mb-2">
              Error loading runs
            </h3>
            <p className="text-red-600 mb-4">{error}</p>
            <button
              onClick={loadRuns}
              className="px-4 py-2 bg-red-600 hover:bg-red-700 text-white rounded-lg font-medium transition-colors"
            >
              Try Again
            </button>
          </Card>
        ) : filteredRuns.length === 0 ? (
          <Card className="text-center py-12">
            <FiPlay className="h-16 w-16 text-gray-300 mx-auto mb-4" />
            <h3 className="text-lg font-medium text-gray-900 mb-2">
              No runs found
            </h3>
            <p className="text-gray-600">
              {filter === 'all'
                ? 'Start running test scenarios to see history here'
                : `No ${filter} runs at the moment`}
            </p>
          </Card>
        ) : (
          <div className="space-y-4">
            {filteredRuns.map((run) => (
              <Link key={run.id} href={`/runs/${run.id}`}>
                <Card hover>
                  <div className="flex items-center justify-between">
                    <div className="flex-1">
                      {/* Run Info */}
                      <div className="flex items-center gap-3 mb-2">
                        <div className="text-xl">
                          {getStatusIcon(run.status)}
                        </div>
                        <div>
                          <h3 className="font-semibold text-gray-900 hover:text-blue-600">
                            {run.scenario_name}
                          </h3>
                          <p className="text-sm text-gray-500">Run ID: {run.id}</p>
                        </div>
                      </div>

                      {/* Status and Progress */}
                      <div className="flex items-center gap-4 text-sm">
                        <span className={clsx(
                          'px-3 py-1 rounded-full font-medium capitalize',
                          getStatusColor(run.status)
                        )}>
                          {run.status}
                        </span>
                        <span className="text-gray-600">
                          {run.progress.completed_blocks} / {run.progress.total_blocks} blocks
                        </span>
                        <span className="text-gray-600 capitalize">
                          Mode: {run.mode}
                        </span>
                        <span className="text-gray-500">
                          Started {run.started_at ? formatDistance(new Date(run.started_at), new Date(), { addSuffix: true }) : 'N/A'}
                        </span>
                      </div>

                      {/* Progress Bar */}
                      {run.status === 'running' && (
                        <div className="mt-3">
                          <div className="w-full bg-gray-200 rounded-full h-2">
                            <div
                              className="bg-blue-500 h-2 rounded-full transition-all duration-500"
                              style={{ width: `${run.progress.percentage}%` }}
                            />
                          </div>
                        </div>
                      )}
                    </div>

                    {/* Duration */}
                    {run.completed_at && (
                      <div className="text-right">
                        <p className="text-sm font-medium text-gray-600">Duration</p>
                        <p className="text-lg font-semibold text-gray-900">
                          {Math.round(
                            (new Date(run.completed_at) - new Date(run.started_at)) / 1000
                          )}s
                        </p>
                      </div>
                    )}
                  </div>
                </Card>
              </Link>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
