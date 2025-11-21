'use client';

import { useState, useEffect } from 'react';
import { projectsService, isMockMode, logApiMode } from '@/lib/api';

export default function ExamplePage() {
  const [projects, setProjects] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  useEffect(() => {
    // Логируем режим API при загрузке
    logApiMode();
  }, []);

  const fetchProjects = async () => {
    setLoading(true);
    setError(null);

    try {
      const response = await projectsService.getAll();
      setProjects(response.data);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const createProject = async () => {
    setLoading(true);
    setError(null);

    try {
      const newProject = {
        name: 'New Test Project',
        description: 'Created from example page',
        openapi_spec: null
      };

      const response = await projectsService.create(newProject);
      console.log('Created project:', response.data);

      // Перезагружаем список
      await fetchProjects();
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen p-8">
      <div className="max-w-4xl mx-auto">
        <div className="mb-8">
          <h1 className="text-3xl font-bold mb-4">API Example Page</h1>

          {isMockMode() ? (
            <div className="bg-yellow-100 border border-yellow-400 text-yellow-800 px-4 py-3 rounded mb-4">
              <strong>Mock Mode:</strong> Using local Next.js API routes
            </div>
          ) : (
            <div className="bg-green-100 border border-green-400 text-green-800 px-4 py-3 rounded mb-4">
              <strong>Real Mode:</strong> Using Backend API at {process.env.NEXT_PUBLIC_BACKEND_API_URL}
            </div>
          )}
        </div>

        <div className="mb-6 flex gap-4">
          <button
            onClick={fetchProjects}
            disabled={loading}
            className="bg-blue-500 hover:bg-blue-600 text-white px-6 py-2 rounded disabled:bg-gray-400"
          >
            {loading ? 'Loading...' : 'Fetch Projects'}
          </button>

          <button
            onClick={createProject}
            disabled={loading}
            className="bg-green-500 hover:bg-green-600 text-white px-6 py-2 rounded disabled:bg-gray-400"
          >
            Create Project
          </button>
        </div>

        {error && (
          <div className="bg-red-100 border border-red-400 text-red-800 px-4 py-3 rounded mb-4">
            <strong>Error:</strong> {error}
          </div>
        )}

        <div className="bg-white rounded-lg shadow-lg p-6">
          <h2 className="text-xl font-semibold mb-4">Projects ({projects.length})</h2>

          {projects.length === 0 ? (
            <p className="text-gray-500">No projects loaded. Click &quot;Fetch Projects&quot; to load data.</p>
          ) : (
            <div className="space-y-4">
              {projects.map((project) => (
                <div key={project.id} className="border border-gray-200 rounded p-4">
                  <h3 className="font-semibold text-lg">{project.name}</h3>
                  <p className="text-gray-600 text-sm mb-2">{project.description}</p>
                  <div className="text-xs text-gray-400">
                    <span>ID: {project.id}</span>
                    <span className="ml-4">Created: {new Date(project.created_at).toLocaleDateString()}</span>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="mt-8 bg-gray-100 rounded-lg p-6">
          <h2 className="text-xl font-semibold mb-4">How to Switch API Mode</h2>
          <div className="space-y-2 text-sm">
            <p><strong>1. Mock Mode (default):</strong></p>
            <pre className="bg-gray-800 text-white p-3 rounded overflow-x-auto">
              NEXT_PUBLIC_API_MODE=mock
            </pre>

            <p className="mt-4"><strong>2. Real Backend Mode:</strong></p>
            <pre className="bg-gray-800 text-white p-3 rounded overflow-x-auto">
              NEXT_PUBLIC_API_MODE=real
            </pre>

            <p className="mt-4 text-gray-600">
              Edit <code className="bg-gray-200 px-2 py-1 rounded">.env.local</code> file and restart dev server
            </p>
          </div>
        </div>

        <div className="mt-8 bg-blue-50 border border-blue-200 rounded-lg p-6">
          <h2 className="text-xl font-semibold mb-4 text-blue-900">Run Examples</h2>
          <div className="space-y-3">
            <div>
              <h3 className="font-semibold text-blue-800 mb-2">Failed Pipeline Example</h3>
              <p className="text-sm text-blue-700 mb-3">
                See how the system displays failed test runs with HTTP errors, timeouts, and validation failures.
              </p>
              <a 
                href="/runs/failed-example"
                className="inline-block bg-blue-600 hover:bg-blue-700 text-white px-4 py-2 rounded text-sm font-medium transition-colors"
              >
                View Failed Run Example →
              </a>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
