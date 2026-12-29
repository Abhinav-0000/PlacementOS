import { NavLink, useNavigate } from 'react-router-dom';
import { PanelLeftClose, PanelLeftOpen, Compass, LogOut } from 'lucide-react';
import { NAV_SECTIONS, FOOTER_NAV_ITEMS } from './navConfig';
import { ThemeToggle, Tooltip } from '@/components/ui';
import { useAuth, useToast } from '@/hooks';
import { cn } from '@/utils/cn';

function BrandMark({ collapsed }) {
  return (
    <div className={cn('flex items-center gap-2.5 overflow-hidden', collapsed && 'justify-center')}>
      <div className="flex h-7 w-7 shrink-0 items-center justify-center rounded-control border border-accent/35 bg-accent/15 text-accent-text">
        <Compass className="h-4 w-4" />
      </div>
      {!collapsed && (
        <div className="min-w-0 leading-tight">
          <p className="truncate font-heading text-sm font-semibold tracking-tight text-ink">
            PlacementOS
          </p>
          <p className="truncate text-[10px] text-ink-secondary">Career Intelligence</p>
        </div>
      )}
    </div>
  );
}

function SidebarItem({ item, collapsed, onNavigate }) {
  const Icon = item.icon;
  const link = (
    <NavLink
      to={item.path}
      onClick={onNavigate}
      className={({ isActive }) =>
        cn(
          'group flex h-8 items-center gap-2.5 rounded-control px-2.5 text-[13px] font-medium transition-colors duration-150 ease-smooth',
          collapsed && 'w-9 justify-center px-0',
          isActive
            ? 'bg-accent/15 text-accent-text'
            : 'text-ink-secondary hover:bg-subtle/70 hover:text-ink'
        )
      }
    >
      <Icon className="h-4 w-4 shrink-0" />
      {!collapsed && <span className="truncate">{item.label}</span>}
    </NavLink>
  );

  if (collapsed) {
    return (
      <Tooltip content={item.label} position="right" className="flex justify-center">
        {link}
      </Tooltip>
    );
  }
  return link;
}

export function Sidebar({ collapsed = false, onToggleCollapse, onNavigate, className }) {
  const { user, logout } = useAuth();
  const { toast } = useToast();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    onNavigate?.();
    toast({ tone: 'info', title: 'Signed out' });
    navigate('/login', { replace: true });
  };

  const initials = user?.fullName
    ? user.fullName
        .split(' ')
        .filter(Boolean)
        .slice(0, 2)
        .map((part) => part[0].toUpperCase())
        .join('')
    : '?';

  return (
    <aside
      className={cn(
        'flex h-full flex-col border-r border-line bg-sidebar transition-[width] duration-200 ease-smooth',
        collapsed ? 'w-[60px]' : 'w-[240px]',
        className
      )}
    >
      <div
        className={cn(
          'flex h-14 shrink-0 items-center border-b border-line px-3',
          collapsed ? 'justify-center' : 'justify-between'
        )}
      >
        <BrandMark collapsed={collapsed} />
        {onToggleCollapse && !collapsed && (
          <button
            type="button"
            onClick={onToggleCollapse}
            aria-label="Collapse sidebar"
            className="rounded-control p-1 text-ink-secondary transition-colors hover:bg-subtle hover:text-ink"
          >
            <PanelLeftClose className="h-4 w-4" />
          </button>
        )}
      </div>

      <nav className="flex-1 overflow-y-auto px-2.5 py-3" aria-label="Main navigation">
        {collapsed && onToggleCollapse && (
          <div className="mb-2 flex justify-center">
            <button
              type="button"
              onClick={onToggleCollapse}
              aria-label="Expand sidebar"
              className="flex h-8 w-9 items-center justify-center rounded-control text-ink-secondary transition-colors hover:bg-subtle hover:text-ink"
            >
              <PanelLeftOpen className="h-4 w-4" />
            </button>
          </div>
        )}

        <div className="space-y-4">
          {NAV_SECTIONS.map((section) => (
            <div key={section.id} className="space-y-1">
              {!collapsed && (
                <p className="px-2.5 pb-0.5 text-[10px] font-semibold uppercase tracking-wider text-ink-secondary/80">
                  {section.label}
                </p>
              )}
              {section.items.map((item) => (
                <SidebarItem
                  key={item.path}
                  item={item}
                  collapsed={collapsed}
                  onNavigate={onNavigate}
                />
              ))}
            </div>
          ))}
        </div>
      </nav>

      <div className="shrink-0 space-y-1 border-t border-line px-2.5 py-3">
        {FOOTER_NAV_ITEMS.map((item) => (
          <SidebarItem
            key={item.path}
            item={item}
            collapsed={collapsed}
            onNavigate={onNavigate}
          />
        ))}
        <div className={cn('pt-1', collapsed && 'flex justify-center')}>
          <ThemeToggle compact={collapsed} className={cn(!collapsed && 'w-full justify-start')} />
        </div>

        {user && (
          <div className={cn('mt-2 border-t border-line pt-2.5', collapsed && 'flex flex-col items-center gap-2')}>
            {!collapsed ? (
              <div className="flex items-center gap-2.5 rounded-control px-1.5 py-1">
                <div className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full border border-accent/35 bg-accent/15 font-metric text-[11px] font-semibold text-accent-text">
                  {initials}
                </div>
                <div className="min-w-0 flex-1 leading-tight">
                  <p className="truncate text-xs font-medium text-ink">{user.fullName}</p>
                  <p className="truncate text-[11px] text-ink-secondary">{user.email}</p>
                </div>
                <Tooltip content="Sign out" position="top">
                  <button
                    type="button"
                    onClick={handleLogout}
                    aria-label="Sign out"
                    className="rounded-control p-1.5 text-ink-secondary transition-colors hover:bg-danger/15 hover:text-danger"
                  >
                    <LogOut className="h-3.5 w-3.5" />
                  </button>
                </Tooltip>
              </div>
            ) : (
              <Tooltip content="Sign out" position="right">
                <button
                  type="button"
                  onClick={handleLogout}
                  aria-label="Sign out"
                  className="flex h-8 w-8 items-center justify-center rounded-control border border-line bg-elevated text-ink-secondary transition-colors hover:border-danger/40 hover:text-danger"
                >
                  <LogOut className="h-3.5 w-3.5" />
                </button>
              </Tooltip>
            )}
          </div>
        )}
      </div>
    </aside>
  );
}
