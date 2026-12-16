import React from "react";
import { AlertTriangle } from "lucide-react";
import { cn } from "@/lib/utils";

interface ErrorStateProps {
  title?: string;
  message: string;
  onRetry?: () => void;
  retryLabel?: string;
  className?: string;
}

export function ErrorState({
  title = "Unable to load content",
  message,
  onRetry,
  retryLabel = "Try again",
  className,
}: ErrorStateProps) {
  return (
    <div
      role="alert"
      className={cn(
        "flex flex-col items-center justify-center rounded-2xl border border-corp-error-30 bg-[var(--corp-surface,#ffffff)] px-6 py-12 text-center",
        className,
      )}
    >
      <div className="inline-flex h-12 w-12 items-center justify-center rounded-xl bg-corp-error-10 text-[var(--corp-error,#ef4444)]">
        <AlertTriangle className="h-6 w-6" aria-hidden="true" />
      </div>
      <h3 className="mt-4 text-lg font-semibold text-[var(--corp-heading,#263442)]">
        {title}
      </h3>
      <p className="mt-2 max-w-md text-sm text-[var(--corp-body,#59636d)]">{message}</p>
      {onRetry ? (
        <button
          type="button"
          onClick={onRetry}
          className="mt-5 inline-flex items-center rounded-md border border-[var(--corp-border,#e5e3df)] px-4 py-2 text-sm font-medium text-[var(--corp-heading,#263442)] transition-colors hover:border-[var(--corp-accent,#b77d5b)]"
        >
          {retryLabel}
        </button>
      ) : null}
    </div>
  );
}
