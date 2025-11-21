'use client';

import { useState } from 'react';
import { FiCopy, FiCheck } from 'react-icons/fi';
import Button from './Button';

export default function JsonViewer({ data, editable = false, onChange }) {
  const [copied, setCopied] = useState(false);
  const [jsonString, setJsonString] = useState(
    JSON.stringify(data, null, 2)
  );
  const [error, setError] = useState(null);

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(jsonString);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    } catch (err) {
      console.error('Failed to copy:', err);
    }
  };

  const handleChange = (value) => {
    setJsonString(value);
    setError(null);

    if (editable && onChange) {
      try {
        const parsed = JSON.parse(value);
        onChange(parsed);
      } catch (err) {
        setError('Invalid JSON');
      }
    }
  };

  return (
    <div className="relative">
      {/* Header */}
      <div className="flex items-center justify-between mb-2">
        <span className="text-sm font-medium text-gray-700">JSON Data</span>
        <Button
          size="sm"
          variant="outline"
          onClick={handleCopy}
        >
          {copied ? (
            <>
              <FiCheck className="inline mr-1" />
              Copied
            </>
          ) : (
            <>
              <FiCopy className="inline mr-1" />
              Copy
            </>
          )}
        </Button>
      </div>

      {/* JSON Content */}
      {editable ? (
        <div>
          <textarea
            value={jsonString}
            onChange={(e) => handleChange(e.target.value)}
            className="w-full h-96 p-4 font-mono text-sm bg-gray-900 text-gray-100 rounded-lg border border-gray-700 focus:ring-2 focus:ring-blue-500 focus:border-transparent resize-none"
            spellCheck={false}
          />
          {error && (
            <p className="mt-2 text-sm text-red-600">{error}</p>
          )}
        </div>
      ) : (
        <pre className="w-full h-96 p-4 font-mono text-sm bg-gray-900 text-gray-100 rounded-lg border border-gray-700 overflow-auto">
          {jsonString}
        </pre>
      )}
    </div>
  );
}
