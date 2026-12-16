interface Props {
  value: string;
  label: string;
}

export function StatCard({ value, label }: Props) {
  return (
    <div className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6 text-center">
      <div className="text-4xl font-bold text-[var(--corp-primary,#34495e)] dark:text-[var(--corp-accent-light,#e9dad0)]">
        {value}
      </div>
      <div className="mt-2 text-sm text-[var(--corp-body,#59636d)]">{label}</div>
    </div>
  );
}
