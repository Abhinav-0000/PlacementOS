import { cn } from '@/utils/cn';

export function Tooltip({ content, position = 'top', className, children }) {
  const posClasses = {
    top: 'bottom-full left-1/2 mb-1.5 -translate-x-1/2',
    bottom: 'top-full left-1/2 mt-1.5 -translate-x-1/2',
    right: 'left-full top-1/2 ml-2 -translate-y-1/2',
  };

  return (
    <span className={cn('group relative inline-flex', className)}>
      {children}
      <span
        role="tooltip"
        className={cn(
          'pointer-events-none absolute z-40 whitespace-nowrap rounded-md border border-line-strong bg-elevated px-2 py-1 text-[11px] font-medium text-ink opacity-0 shadow-surface transition-opacity duration-150 group-hover:opacity-100 group-focus-within:opacity-100',
          posClasses[position]
        )}
      >
        {content}
      </span>
    </span>
  );
}
