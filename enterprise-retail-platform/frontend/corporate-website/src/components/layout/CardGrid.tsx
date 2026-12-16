import type { ReactNode } from "react";
import { cn } from "@/lib/utils";

interface Props {
  children: ReactNode;
  cols?: "1" | "2" | "3";
  gap?: "6" | "8";
  className?: string;
}

const colsMap = {
  "1": "grid-cols-1",
  "2": "grid-cols-1 md:grid-cols-2",
  "3": "grid-cols-1 md:grid-cols-2 lg:grid-cols-3",
} as const;

const gapMap = {
  "6": "gap-6",
  "8": "gap-8",
} as const;

export function CardGrid({ children, cols = "3", gap = "8", className }: Props) {
  return (
    <div className={cn("grid", colsMap[cols], gapMap[gap], className)}>
      {children}
    </div>
  );
}
