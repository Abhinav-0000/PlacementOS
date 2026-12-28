import { Outlet } from 'react-router-dom';
import { Compass } from 'lucide-react';
import { ThemeToggle } from '@/components/ui';
import { APP_NAME, APP_TAGLINE } from '@/utils/constants';

export function AuthLayout() {
  return (
    <div className="flex min-h-screen flex-col bg-canvas text-ink">
      <header className="flex h-14 items-center justify-between border-b border-line px-6">
        <div className="flex items-center gap-2.5">
          <div className="flex h-7 w-7 items-center justify-center rounded-control border border-accent/35 bg-accent/15 text-accent-text">
            <Compass className="h-4 w-4" />
          </div>
          <span className="font-heading text-sm font-semibold">{APP_NAME}</span>
        </div>
        <ThemeToggle />
      </header>
      <main className="flex flex-1 items-center justify-center p-4">
        <div className="w-full max-w-md space-y-5">
          <div className="text-center">
            <p className="text-xs font-medium uppercase tracking-wider text-accent-text">
              {APP_TAGLINE}
            </p>
          </div>
          <Outlet />
        </div>
      </main>
    </div>
  );
}
