import { useCallback, useMemo, useRef, useState } from 'react';
import { CheckCircle2, AlertTriangle, Info, X, XCircle } from 'lucide-react';
import { cn } from '@/utils/cn';
import { ToastContext } from './contexts';

const TONE_META = {
  success: {
    icon: CheckCircle2,
    border: 'border-success/35',
    accent: 'text-success',
  },
  warning: {
    icon: AlertTriangle,
    border: 'border-warning/35',
    accent: 'text-warning',
  },
  error: {
    icon: XCircle,
    border: 'border-danger/35',
    accent: 'text-danger',
  },
  info: {
    icon: Info,
    border: 'border-secondary/35',
    accent: 'text-secondary-text',
  },
};

export function ToastProvider({ children }) {
  const [toasts, setToasts] = useState([]);
  const idCounter = useRef(0);

  const dismiss = useCallback((id) => {
    setToasts((prev) => prev.filter((item) => item.id !== id));
  }, []);

  const toast = useCallback(
    ({ title, description, tone = 'info', duration = 3600 }) => {
      const id = ++idCounter.current;
      setToasts((prev) => [...prev, { id, title, description, tone }]);
      if (duration > 0) {
        window.setTimeout(() => dismiss(id), duration);
      }
      return id;
    },
    [dismiss]
  );

  const value = useMemo(() => ({ toast, dismiss }), [toast, dismiss]);

  return (
    <ToastContext.Provider value={value}>
      {children}
      <div
        aria-live="polite"
        aria-atomic="true"
        className="pointer-events-none fixed bottom-4 right-4 z-[60] flex w-full max-w-sm flex-col gap-2 px-4 sm:px-0"
      >
        {toasts.map((item) => {
          const meta = TONE_META[item.tone] || TONE_META.info;
          const Icon = meta.icon;
          return (
            <div
              key={item.id}
              role="status"
              className={cn(
                'pointer-events-auto flex items-start gap-3 rounded-card border bg-card p-3.5 shadow-overlay transition-all duration-200 ease-smooth',
                meta.border
              )}
            >
              <Icon className={cn('mt-0.5 h-4 w-4 shrink-0', meta.accent)} />
              <div className="min-w-0 flex-1">
                <p className="text-sm font-medium text-ink">{item.title}</p>
                {item.description && (
                  <p className="mt-0.5 text-xs text-ink-secondary">{item.description}</p>
                )}
              </div>
              <button
                type="button"
                onClick={() => dismiss(item.id)}
                className="rounded p-0.5 text-ink-secondary transition-colors hover:bg-subtle hover:text-ink"
                aria-label="Dismiss notification"
              >
                <X className="h-3.5 w-3.5" />
              </button>
            </div>
          );
        })}
      </div>
    </ToastContext.Provider>
  );
}
