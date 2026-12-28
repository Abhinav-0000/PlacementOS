import { Outlet } from 'react-router-dom';
import { Compass } from 'lucide-react';
import { ThemeToggle } from '@/components/ui';
import { APP_NAME } from '@/utils/constants';

export function PublicPortfolioLayout() {
  return (
    <div className="min-h-screen bg-canvas text-ink">
      <header className="sticky top-0 z-20 border-b border-line bg-canvas/90 backdrop-blur-md">
        <div className="mx-auto flex h-14 max-w-4xl items-center justify-between px-4 sm:px-6">
          <div className="flex items-center gap-2">
            <Compass className="h-4 w-4 text-accent-text" />
            <span className="font-heading text-xs font-semibold text-ink-secondary">
              Powered by {APP_NAME}
            </span>
          </div>
          <ThemeToggle compact />
        </div>
      </header>
      <main className="mx-auto max-w-4xl px-4 py-10 sm:px-6">
        <Outlet />
      </main>
    </div>
  );
}
