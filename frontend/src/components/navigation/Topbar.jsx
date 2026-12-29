import { Link, useLocation } from 'react-router-dom';
import { Menu, ChevronRight, Code2 } from 'lucide-react';
import { ROUTE_TITLES } from './navConfig';
import { Button, ThemeToggle } from '@/components/ui';

export function Topbar({ onOpenMobileNav }) {
  const { pathname } = useLocation();
  const meta = ROUTE_TITLES[pathname] || { section: 'Workspace', title: 'PlacementOS' };

  return (
    <header className="sticky top-0 z-30 flex h-14 shrink-0 items-center justify-between gap-4 border-b border-line bg-canvas/90 px-4 backdrop-blur-md lg:px-6">
      <div className="flex min-w-0 items-center gap-3">
        <button
          type="button"
          onClick={onOpenMobileNav}
          aria-label="Open navigation menu"
          className="inline-flex h-8 w-8 items-center justify-center rounded-control border border-line bg-elevated text-ink-secondary transition-colors hover:text-ink lg:hidden"
        >
          <Menu className="h-4 w-4" />
        </button>

        <div className="flex min-w-0 items-center gap-1.5 text-sm">
          <span className="hidden text-ink-secondary sm:inline">{meta.section}</span>
          <ChevronRight className="hidden h-3.5 w-3.5 text-ink-secondary/60 sm:inline" />
          <h1 className="truncate font-heading text-sm font-semibold text-ink sm:text-[15px]">
            {meta.title}
          </h1>
        </div>
      </div>

      <div className="flex shrink-0 items-center gap-2">
        {pathname !== '/dsa' && (
          <Link to="/dsa" className="hidden sm:inline-flex">
            <Button variant="secondary" size="sm" leftIcon={Code2}>
              DSA Tracker
            </Button>
          </Link>
        )}
        <ThemeToggle compact className="lg:hidden" />
      </div>
    </header>
  );
}
