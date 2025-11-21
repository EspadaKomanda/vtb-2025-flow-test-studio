'use client';

import { FiSend, FiCheckCircle, FiGitBranch, FiLock, FiUnlock } from 'react-icons/fi';
import clsx from 'clsx';

export default function FlowBlock({ block, isActive, onClick }) {
  const getIcon = () => {
    switch (block.type) {
      case 'request':
        return FiSend;
      case 'validator':
        return FiCheckCircle;
      case 'condition':
        return FiGitBranch;
      default:
        return FiSend;
    }
  };

  const getColor = () => {
    switch (block.type) {
      case 'request':
        return 'bg-blue-500';
      case 'validator':
        return 'bg-green-500';
      case 'condition':
        return 'bg-purple-500';
      default:
        return 'bg-gray-500';
    }
  };

  const Icon = getIcon();

  return (
    <div
      onClick={onClick}
      className={clsx(
        'relative p-4 rounded-lg border-2 cursor-pointer transition-all duration-200',
        isActive
          ? 'border-blue-500 shadow-lg bg-blue-50'
          : 'border-gray-200 hover:border-gray-300 bg-white hover:shadow-md'
      )}
    >
      {/* Lock Indicator */}
      {block.is_locked && (
        <div className="absolute top-2 right-2">
          <FiLock className="h-4 w-4 text-gray-400" />
        </div>
      )}

      {/* Block Icon */}
      <div className={clsx('inline-flex p-2 rounded-lg mb-2', getColor())}>
        <Icon className="h-5 w-5 text-white" />
      </div>

      {/* Block Name */}
      <h4 className="font-semibold text-gray-900 mb-1">{block.name}</h4>

      {/* Block Details */}
      {block.type === 'request' && (
        <div className="text-sm text-gray-600">
          <span className="font-medium">{block.method}</span> {block.url}
        </div>
      )}

      {block.type === 'validator' && (
        <div className="text-sm text-gray-600">
          {block.script && block.script.trim() ? (
            <span>
              <span className="font-medium">{block.scriptType || 'javascript'}</span> скрипт
            </span>
          ) : (
            <span>{block.rules?.length || 0} правил</span>
          )}
        </div>
      )}

      {/* Order Index Badge */}
      <div className="absolute top-2 left-2 bg-gray-700 text-white text-xs px-2 py-1 rounded-full">
        #{block.order_index + 1}
      </div>
    </div>
  );
}
