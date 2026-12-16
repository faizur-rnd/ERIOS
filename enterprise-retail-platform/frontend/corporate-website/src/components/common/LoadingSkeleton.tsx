import React from "react";
import { cn } from "@/lib/utils";

interface LoadingSkeletonProps {
  className?: string;
  cards?: number;
}

export function LoadingSkeleton({ className, cards = 3 }: LoadingSkeletonProps) {
  return (
    <div
      className={cn("grid gap-6 sm:grid-cols-2 lg:grid-cols-3", className)}
      aria-busy="true"
      aria-label="Loading content"
    >
      {Array.from({ length: cards }).map((_, idx) => (
        <div
          key={idx}
          className="animate-pulse rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6"
        >
          <div className="h-10 w-10 rounded-lg bg-[var(--corp-border,#e5e3df)]" />
          <div className="mt-4 h-5 w-2/3 rounded bg-[var(--corp-border,#e5e3df)]" />
          <div className="mt-3 h-4 w-full rounded bg-corp-border-70" />
          <div className="mt-2 h-4 w-4/5 rounded bg-corp-border-70" />
        </div>
      ))}
    </div>
  );
}
