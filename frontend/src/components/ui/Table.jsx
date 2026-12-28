import { cn } from '@/utils/cn';

export function Table({ columns = [], rows = [], rowKey = 'id', emptyMessage = 'No records found.', className }) {
  return (
    <div className={cn('w-full overflow-x-auto rounded-card border border-line bg-card', className)}>
      <table className="w-full min-w-[560px] border-collapse text-left text-sm">
        <thead>
          <tr className="border-b border-line bg-elevated/60">
            {columns.map((col) => (
              <th
                key={col.key}
                className={cn(
                  'px-4 py-2.5 text-[11px] font-medium uppercase tracking-wider text-ink-secondary',
                  col.align === 'right' && 'text-right',
                  col.className
                )}
              >
                {col.label}
              </th>
            ))}
          </tr>
        </thead>
        <tbody className="divide-y divide-line">
          {rows.length === 0 ? (
            <tr>
              <td colSpan={columns.length} className="px-4 py-8 text-center text-xs text-ink-secondary">
                {emptyMessage}
              </td>
            </tr>
          ) : (
            rows.map((row) => (
              <tr
                key={row[rowKey]}
                className="transition-colors duration-100 hover:bg-elevated/60"
              >
                {columns.map((col) => (
                  <td
                    key={col.key}
                    className={cn(
                      'px-4 py-3 text-sm text-ink',
                      col.align === 'right' && 'text-right',
                      col.mono && 'font-metric',
                      col.cellClassName
                    )}
                  >
                    {col.render ? col.render(row) : row[col.key]}
                  </td>
                ))}
              </tr>
            ))
          )}
        </tbody>
      </table>
    </div>
  );
}
