'use client';

import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { FiHome, FiLayers, FiPlay, FiSettings } from 'react-icons/fi';
import clsx from 'clsx';
import { isMockMode } from '@/lib/api';

export default function Navbar() {
  const pathname = usePathname();

  const navItems = [
    { href: '/dashboard', label: 'Панель', icon: FiHome },
    { href: '/projects', label: 'Проекты', icon: FiLayers },
    { href: '/runs', label: 'Прогоны', icon: FiPlay },
    { href: '/settings', label: 'Настройки', icon: FiSettings },
  ];

  return (
    <nav className="bg-white shadow-md border-b border-gray-200">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="flex justify-between items-center h-16">
          {/* Logo */}
          <Link href="/dashboard" className="flex items-center gap-2">
            <div className="bg-blue-600 text-white p-2 rounded-lg">
              <FiPlay className="h-6 w-6" />
            </div>
            <span className="text-xl font-bold text-gray-900">
              Flow Test Studio
            </span>
          </Link>

          {/* Navigation Links */}
          <div className="flex items-center gap-1">
            {navItems.map((item) => {
              const Icon = item.icon;
              const isActive = pathname?.startsWith(item.href);

              return (
                <Link
                  key={item.href}
                  href={item.href}
                  className={clsx(
                    'flex items-center gap-2 px-4 py-2 rounded-lg font-medium transition-colors',
                    isActive
                      ? 'bg-blue-50 text-blue-700'
                      : 'text-gray-700 hover:bg-gray-100'
                  )}
                >
                  <Icon className="h-5 w-5" />
                  {item.label}
                </Link>
              );
            })}
          </div>

          {/* API Mode Indicator */}
          <div className="flex items-center gap-2">
            {isMockMode() ? (
              <span className="px-3 py-1 bg-yellow-100 text-yellow-800 text-sm font-medium rounded-full">
                Тестовый режим
              </span>
            ) : (
              <span className="px-3 py-1 bg-green-100 text-green-800 text-sm font-medium rounded-full">
                Подключен к Backend
              </span>
            )}
          </div>
        </div>
      </div>
    </nav>
  );
}
