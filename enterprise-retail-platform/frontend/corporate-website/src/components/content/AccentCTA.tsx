import Link from "next/link";
import { ArrowRight } from "lucide-react";
import { cn } from "@/lib/utils";

interface Props {
  href: string;
  label: string;
  size?: "lg" | "sm";
  className?: string;
}

const sizeMap = {
  lg: "px-8 py-3.5 text-base",
  sm: "px-6 py-2 text-sm",
} as const;

const iconSizeMap = {
  lg: "h-5 w-5",
  sm: "h-4 w-4",
} as const;

export function AccentCTA({ href, label, size = "lg", className }: Props) {
  return (
    <Link
      href={href}
      className={cn(
        "inline-flex items-center justify-center gap-2 rounded-md border border-[var(--corp-accent,#b77d5b)] bg-[var(--corp-accent,#b77d5b)] font-medium text-[var(--corp-dark-background,#17232d)] transition-colors hover:bg-[var(--corp-accent-hover,#986347)] active:bg-[var(--corp-accent-active,#7f5138)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)] focus-visible:ring-offset-2",
        sizeMap[size],
        className,
      )}
    >
      {label}
      <ArrowRight
        className={`${iconSizeMap[size]} rtl:rotate-180`}
        aria-hidden="true"
      />
    </Link>
  );
}
