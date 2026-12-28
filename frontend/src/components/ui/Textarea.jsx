import { forwardRef, useId } from 'react';
import { cn } from '@/utils/cn';

export const Textarea = forwardRef(function Textarea(
  { label, helperText, error, className, id, rows = 4, ...props },
  ref
) {
  const generatedId = useId();
  const fieldId = id || generatedId;

  return (
    <div className={cn('w-full space-y-1.5', className)}>
      {label && (
        <label htmlFor={fieldId} className="block text-xs font-medium text-ink-secondary">
          {label}
        </label>
      )}
      <textarea
        ref={ref}
        id={fieldId}
        rows={rows}
        aria-invalid={Boolean(error)}
        className={cn(
          'w-full resize-y rounded-control border border-line bg-elevated px-3 py-2 text-sm text-ink placeholder:text-ink-secondary/75 transition-colors duration-150 hover:border-line-strong focus:border-accent focus:outline-none disabled:cursor-not-allowed disabled:opacity-50',
          error && 'border-danger/60 focus:border-danger'
        )}
        {...props}
      />
      {error ? (
        <p className="text-xs text-danger">{error}</p>
      ) : helperText ? (
        <p className="text-xs text-ink-secondary">{helperText}</p>
      ) : null}
    </div>
  );
});
