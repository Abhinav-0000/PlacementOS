import { Moon, Sun } from 'lucide-react';
import { useTheme } from '@/hooks';
import { cn } from '@/utils/cn';

export function ThemeToggle({ compact = false, className }) {
  const { isDark, toggleTheme } = useTheme();

  return (
    <button
      type="button"
      onClick={toggleTheme}
      aria-label={isDark ? 'Switch to light theme' : 'Switch to dark theme'}
      title={isDark ? 'Switch to light theme' : 'Switch to dark theme'}
      className={cn(
        'inline-flex items-center rounded-control border border-line bg-elevated text-ink-secondary transition-colors duration-150 hover:border-line-strong hover:text-ink',
        compact ? 'h-8 w-8 justify-center' : 'h-8 gap-2 px-2.5 text-xs font-medium',
        className
      )}
    >
      {isDark ? <Sun className="h-3.5 w-3.5 text-warning" /> : <Moon className="h-3.5 w-3.5 text-secondary-text" />}
      {!compact && <span>{isDark ? 'Light mode' : 'Dark mode'}</span>}
    </button>
  );
}
