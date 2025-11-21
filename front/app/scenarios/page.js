'use client';

import { useEffect, useState } from 'react';
import Link from 'next/link';
import { FiSearch, FiPlay, FiFolder } from 'react-icons/fi';
import useScenarioStore from '@/store/useScenarioStore';
import Card from '@/components/common/Card';
import Spinner from '@/components/common/Spinner';
import { formatDistance } from 'date-fns';

export default function ScenariosPage() {
  const { scenarios, loading, fetchScenarios } = useScenarioStore();
  const [searchQuery, setSearchQuery] = useState('');

  useEffect(() => {
    fetchScenarios();
  }, [fetchScenarios]);

  const filteredScenarios = scenarios.filter((scenario) =>
    scenario.name.toLowerCase().includes(searchQuery.toLowerCase()) ||
    scenario.description?.toLowerCase().includes(searchQuery.toLowerCase())
  );

  if (loading && scenarios.length === 0) {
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
          <h1 className="text-3xl font-bold text-gray-900">All Scenarios</h1>
          <p className="mt-2 text-gray-600">
            Browse and manage all test scenarios
          </p>
        </div>

        {/* Search */}
        <div className="mb-6">
          <div className="relative">
            <FiSearch className="absolute left-3 top-1/2 transform -translate-y-1/2 text-gray-400 h-5 w-5" />
            <input
              type="text"
              placeholder="Search scenarios..."
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              className="w-full pl-10 pr-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent"
            />
          </div>
        </div>

        {/* Scenarios List */}
        {filteredScenarios.length === 0 ? (
          <Card className="text-center py-12">
            <FiPlay className="h-16 w-16 text-gray-300 mx-auto mb-4" />
            <h3 className="text-lg font-medium text-gray-900 mb-2">
              {searchQuery ? 'No scenarios found' : 'No scenarios yet'}
            </h3>
            <p className="text-gray-600">
              {searchQuery
                ? 'Try a different search query'
                : 'Create scenarios in your projects'}
            </p>
          </Card>
        ) : (
          <div className="space-y-3">
            {filteredScenarios.map((scenario) => (
              <Link key={scenario.id} href={`/scenarios/${scenario.id}`}>
                <Card hover className="flex items-center justify-between">
                  <div className="flex-1">
                    <div className="flex items-center gap-3 mb-2">
                      <h3 className="font-semibold text-gray-900 hover:text-blue-600">
                        {scenario.name}
                      </h3>
                      <span className="px-2 py-1 bg-gray-100 text-gray-700 text-xs font-medium rounded">
                        <FiFolder className="inline mr-1" />
                        Project: {scenario.project_id.substring(0, 8)}...
                      </span>
                    </div>
                    <p className="text-sm text-gray-600 line-clamp-1">{scenario.description}</p>
                  </div>
                  <div className="flex items-center gap-6 text-sm text-gray-500">
                    <span>
                      {scenario.flow_config?.blocks?.length || 0} blocks
                    </span>
                    <span>
                      {formatDistance(new Date(scenario.updated_at), new Date(), { addSuffix: true })}
                    </span>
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
