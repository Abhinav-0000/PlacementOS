import { forwardRef, useId } from 'react';
import { cn } from '@/utils/cn';

export const Input = forwardRef(function Input(
  { label, helperText, error, className, inputClassName, id, leftIcon: LeftIcon, ...props },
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
      <div className="relative">
        {LeftIcon && (
          <LeftIcon className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-ink-secondary" />
        )}
        <input
          ref={ref}
          id={fieldId}
          aria-invalid={Boolean(error)}
          className={cn(
            'h-9 w-full rounded-control border border-line bg-elevated px-3 text-sm text-ink placeholder:text-ink-secondary/75 transition-colors duration-150 hover:border-line-strong focus:border-accent focus:outline-none disabled:cursor-not-allowed disabled:opacity-50',
            LeftIcon && 'pl-9',
            error && 'border-danger/60 focus:border-danger',
            inputClassName
          )}
          {...props}
        />
      </div>
      {error ? (
        <p className="text-xs text-danger">{error}</p>
      ) : helperText ? (
        <p className="text-xs text-ink-secondary">{helperText}</p>
      ) : null}
    </div>
  );
});
