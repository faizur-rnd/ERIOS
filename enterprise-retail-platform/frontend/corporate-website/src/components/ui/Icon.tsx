import React from "react";
import type { LucideIcon } from "lucide-react";
import { cn } from "@/lib/utils";

export type IconSize = "xs" | "sm" | "md" | "lg" | "xl";

const SIZE_MAP: Record<IconSize, string> = {
  xs: "h-3.5 w-3.5",
  sm: "h-4 w-4",
  md: "h-5 w-5",
  lg: "h-6 w-6",
  xl: "h-8 w-8",
};

interface IconProps {
  icon: LucideIcon;
  size?: IconSize;
  accent?: boolean;
  label?: string;
  strokeWidth?: number;
  className?: string;
}

export function Icon({
  icon: LucideComponent,
  size = "md",
  accent = false,
  label,
  strokeWidth = 1.75,
  className,
}: IconProps) {
  return (
    <LucideComponent
      className={cn(
        SIZE_MAP[size],
        accent ? "text-[var(--corp-primary,#34495e)]" : "text-current",
        "shrink-0",
        className,
      )}
      strokeWidth={strokeWidth}
      aria-hidden={label ? undefined : true}
      aria-label={label}
    />
  );
}
