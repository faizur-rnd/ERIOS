import React from "react";
import Link from "next/link";
import { Inbox, type LucideIcon } from "lucide-react";
import { cn } from "@/lib/utils";

interface EmptyStateProps {
  title: string;
  description: string;
  icon?: LucideIcon;
  actionLabel?: string;
  actionHref?: string;
  onAction?: () => void;
  className?: string;
}

export function EmptyState({
  title,
  description,
  icon: IconComponent = Inbox,
  actionLabel,
  actionHref,
  onAction,
  className,
}: EmptyStateProps) {
  return (
    <div
      className={cn(
        "flex flex-col items-center justify-center rounded-2xl border border-dashed border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] px-6 py-14 text-center",
        className,
      )}
    >
      <div className="inline-flex h-14 w-14 items-center justify-center rounded-2xl bg-corp-accent-15 text-[var(--corp-primary,#34495e)]">
        <IconComponent className="h-7 w-7" aria-hidden="true" />
      </div>
      <h3 className="mt-4 text-lg font-semibold text-[var(--corp-heading,#263442)]">
        {title}
      </h3>
      <p className="mt-2 max-w-md text-sm leading-relaxed text-[var(--corp-body,#59636d)]">
        {description}
      </p>
      {actionLabel && actionHref ? (
        <Link
          href={actionHref}
          className="mt-6 inline-flex items-center rounded-md bg-[var(--corp-accent,#b77d5b)] px-5 py-2.5 text-sm font-semibold text-[var(--corp-dark-background,#17232d)] transition-colors hover:bg-[var(--corp-accent-hover,#986347)]"
        >
          {actionLabel}
        </Link>
      ) : actionLabel && onAction ? (
        <button
          type="button"
          onClick={onAction}
          className="mt-6 inline-flex items-center rounded-md bg-[var(--corp-accent,#b77d5b)] px-5 py-2.5 text-sm font-semibold text-[var(--corp-dark-background,#17232d)] transition-colors hover:bg-[var(--corp-accent-hover,#986347)]"
        >
          {actionLabel}
        </button>
      ) : null}
    </div>
  );
}
