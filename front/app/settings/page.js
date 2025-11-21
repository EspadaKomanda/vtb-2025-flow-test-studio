'use client';

import { useState, useEffect } from 'react';
import { FiSave, FiRefreshCw } from 'react-icons/fi';
import Card from '@/components/common/Card';
import Button from '@/components/common/Button';
import { isMockMode, getApiBaseUrl, getWebSocketUrl, logApiMode } from '@/lib/api';

export default function SettingsPage() {
  const [apiMode, setApiMode] = useState('mock');

  useEffect(() => {
    setApiMode(isMockMode() ? 'mock' : 'real');
    logApiMode();
  }, []);

  const handleSave = () => {
    alert('Settings are configured via .env.local file. Please edit the file and restart the dev server to apply changes.');
  };

  return (
    <div className="min-h-screen bg-gray-50">
      <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
        {/* Header */}
        <div className="mb-8">
          <h1 className="text-3xl font-bold text-gray-900">Settings</h1>
          <p className="mt-2 text-gray-600">
            Configure your Flow Test Studio application
          </p>
        </div>

        {/* API Configuration */}
        <Card className="mb-6">
          <h2 className="text-xl font-semibold mb-4">API Configuration</h2>

          <div className="space-y-4">
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-2">
                Current API Mode
              </label>
              <div className="flex items-center gap-4">
                <span className={`px-4 py-2 rounded-lg font-medium ${
                  apiMode === 'mock'
                    ? 'bg-yellow-100 text-yellow-800'
                    : 'bg-green-100 text-green-800'
                }`}>
                  {apiMode === 'mock' ? 'Mock Mode' : 'Live Backend'}
                </span>
              </div>
            </div>

            <div>
              <label className="block text-sm font-medium text-gray-700 mb-2">
                API Base URL
              </label>
              <input
                type="text"
                value={getApiBaseUrl()}
                readOnly
                className="w-full px-4 py-2 bg-gray-100 border border-gray-300 rounded-lg text-gray-700"
              />
            </div>

            {!isMockMode() && (
              <div>
                <label className="block text-sm font-medium text-gray-700 mb-2">
                  WebSocket URL
                </label>
                <input
                  type="text"
                  value={getWebSocketUrl() || 'N/A'}
                  readOnly
                  className="w-full px-4 py-2 bg-gray-100 border border-gray-300 rounded-lg text-gray-700"
                />
              </div>
            )}

            <div className="p-4 bg-blue-50 border border-blue-200 rounded-lg">
              <p className="text-sm text-blue-900">
                <strong>Note:</strong> To change API mode, edit the <code className="px-2 py-1 bg-blue-100 rounded">.env.local</code> file and restart the development server.
              </p>
            </div>
          </div>
        </Card>

        {/* Environment Variables */}
        <Card className="mb-6">
          <h2 className="text-xl font-semibold mb-4">Environment Variables</h2>

          <div className="space-y-4">
            <div>
              <h3 className="text-sm font-medium text-gray-700 mb-2">Mock Mode (default):</h3>
              <pre className="p-4 bg-gray-900 text-gray-100 rounded-lg text-sm overflow-x-auto">
{`NEXT_PUBLIC_API_MODE=mock`}
              </pre>
            </div>

            <div>
              <h3 className="text-sm font-medium text-gray-700 mb-2">Real Backend Mode:</h3>
              <pre className="p-4 bg-gray-900 text-gray-100 rounded-lg text-sm overflow-x-auto">
{`NEXT_PUBLIC_API_MODE=real
NEXT_PUBLIC_BACKEND_API_URL=http://localhost:8080/api/v1
NEXT_PUBLIC_BACKEND_WS_URL=ws://localhost:8080/ws`}
              </pre>
            </div>
          </div>
        </Card>

        {/* Application Info */}
        <Card>
          <h2 className="text-xl font-semibold mb-4">Application Info</h2>

          <dl className="grid grid-cols-1 md:grid-cols-2 gap-4 text-sm">
            <div>
              <dt className="font-medium text-gray-600">Application Name</dt>
              <dd className="text-gray-900">Flow Test Studio</dd>
            </div>
            <div>
              <dt className="font-medium text-gray-600">Version</dt>
              <dd className="text-gray-900">1.0.0</dd>
            </div>
            <div>
              <dt className="font-medium text-gray-600">Framework</dt>
              <dd className="text-gray-900">Next.js 14 (App Router)</dd>
            </div>
            <div>
              <dt className="font-medium text-gray-600">Language</dt>
              <dd className="text-gray-900">JavaScript</dd>
            </div>
          </dl>
        </Card>

        {/* Actions */}
        <div className="mt-6 flex gap-4">
          <Button onClick={handleSave}>
            <FiSave className="inline mr-2" />
            Save Settings
          </Button>
          <Button variant="outline" onClick={() => window.location.reload()}>
            <FiRefreshCw className="inline mr-2" />
            Reload Page
          </Button>
        </div>
      </div>
    </div>
  );
}
