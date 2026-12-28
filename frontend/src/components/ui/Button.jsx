import { forwardRef } from 'react';
import { Loader2 } from 'lucide-react';
import { cn } from '@/utils/cn';

const VARIANT_CLASSES = {
  primary:
    'bg-accent-solid text-on-accent border border-transparent hover:bg-accent-solid-hover font-medium',
  secondary:
    'bg-elevated text-ink border border-line hover:border-line-strong hover:bg-subtle',
  ghost:
    'bg-transparent text-ink-secondary border border-transparent hover:bg-subtle hover:text-ink',
  outline:
    'bg-transparent text-accent-text border border-accent/40 hover:bg-accent/10',
  danger:
    'bg-danger/15 text-danger border border-danger/35 hover:bg-danger/25',
};

const SIZE_CLASSES = {
  sm: 'h-8 px-3 text-xs gap-1.5',
  md: 'h-9 px-3.5 text-sm gap-2',
  lg: 'h-10 px-4 text-sm gap-2',
  icon: 'h-9 w-9 p-0',
};

export const Button = forwardRef(function Button(
  {
    className,
    variant = 'primary',
    size = 'md',
    type = 'button',
    loading = false,
    disabled = false,
    leftIcon: LeftIcon,
    rightIcon: RightIcon,
    children,
    ...props
  },
  ref
) {
  const isDisabled = disabled || loading;

  return (
    <button
      ref={ref}
      type={type}
      disabled={isDisabled}
      className={cn(
        'inline-flex items-center justify-center rounded-control font-medium transition-colors duration-150 ease-smooth disabled:cursor-not-allowed disabled:opacity-50',
        VARIANT_CLASSES[variant],
        SIZE_CLASSES[size],
        className
      )}
      {...props}
    >
      {loading ? (
        <Loader2 className="h-4 w-4 animate-spin" />
      ) : (
        LeftIcon && <LeftIcon className="h-4 w-4 shrink-0" />
      )}
      {children}
      {!loading && RightIcon && <RightIcon className="h-4 w-4 shrink-0" />}
    </button>
  );
});
