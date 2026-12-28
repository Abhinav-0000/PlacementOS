import { cn } from '@/utils/cn';

export function Tabs({ tabs = [], activeTab, onChange, className }) {
  return (
    <div
      role="tablist"
      className={cn(
        'inline-flex items-center gap-1 rounded-control border border-line bg-elevated p-1',
        className
      )}
    >
      {tabs.map((tab) => {
        const isActive = tab.id === activeTab;
        const Icon = tab.icon;
        return (
          <button
            key={tab.id}
            type="button"
            role="tab"
            aria-selected={isActive}
            onClick={() => onChange(tab.id)}
            className={cn(
              'inline-flex items-center gap-1.5 rounded-[5px] px-3 py-1.5 text-xs font-medium transition-colors duration-150 ease-smooth',
              isActive
                ? 'bg-card text-ink shadow-surface'
                : 'text-ink-secondary hover:text-ink'
            )}
          >
            {Icon && <Icon className="h-3.5 w-3.5" />}
            <span>{tab.label}</span>
            {typeof tab.count === 'number' && (
              <span
                className={cn(
                  'font-metric rounded-full px-1.5 py-0.2 text-[10px]',
                  isActive ? 'bg-accent/15 text-accent-text' : 'bg-subtle text-ink-secondary'
                )}
              >
                {tab.count}
              </span>
            )}
          </button>
        );
      })}
    </div>
  );
}
