'use client';

import { FiCheck, FiX, FiLoader, FiClock } from 'react-icons/fi';
import clsx from 'clsx';

export default function RunProgress({ run }) {
  if (!run) return null;

  const { status, progress } = run;
  const percentage = progress?.percentage || 0;

  // Нормализуем статус (поддержка UPPERCASE и lowercase)
  const normalizedStatus = status?.toLowerCase() || '';

  const getStatusIcon = () => {
    switch (normalizedStatus) {
      case 'running':
        return <FiLoader className="animate-spin" />;
      case 'completed':
        return <FiCheck />;
      case 'failed':
        return <FiX />;
      case 'paused':
        return <FiClock />;
      default:
        return <FiLoader />;
    }
  };

  const getStatusColor = () => {
    switch (normalizedStatus) {
      case 'running':
        return 'text-blue-600';
      case 'completed':
        return 'text-green-600';
      case 'failed':
        return 'text-red-600';
      case 'paused':
        return 'text-yellow-600';
      default:
        return 'text-gray-600';
    }
  };

  return (
    <div className="space-y-4">
      {/* Status Header */}
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-3">
          <div className={clsx('text-xl', getStatusColor())}>
            {getStatusIcon()}
          </div>
          <div>
            <p className="text-sm font-medium text-gray-600">Status</p>
            <p className={clsx('text-lg font-semibold capitalize', getStatusColor())}>
              {normalizedStatus}
            </p>
          </div>
        </div>
        <div className="text-right">
          <p className="text-sm font-medium text-gray-600">Progress</p>
          <p className="text-lg font-semibold text-gray-900">
            {progress?.completedBlocks ?? progress?.completed_blocks ?? 0} / {progress?.totalBlocks ?? progress?.total_blocks ?? 0}
          </p>
        </div>
      </div>

      {/* Progress Bar */}
      <div>
        <div className="flex items-center justify-between mb-1">
          <span className="text-sm font-medium text-gray-700">
            Overall Progress
          </span>
          <span className="text-sm font-medium text-gray-700">
            {Math.round(percentage)}%
          </span>
        </div>
        <div className="w-full bg-gray-200 rounded-full h-3 overflow-hidden">
          <div
            className={clsx(
              'h-full transition-all duration-500 rounded-full',
              normalizedStatus === 'completed' ? 'bg-green-500' :
              normalizedStatus === 'failed' ? 'bg-red-500' :
              'bg-blue-500'
            )}
            style={{ width: `${percentage}%` }}
          />
        </div>
      </div>

      {/* Current Block */}
      {(progress?.currentBlockId || progress?.current_block_id) && normalizedStatus === 'running' && (
        <div className="p-3 bg-blue-50 border border-blue-200 rounded-lg">
          <p className="text-sm font-medium text-blue-900">
            Currently executing: Block {progress?.currentBlockId || progress?.current_block_id}
          </p>
        </div>
      )}
    </div>
  );
}
