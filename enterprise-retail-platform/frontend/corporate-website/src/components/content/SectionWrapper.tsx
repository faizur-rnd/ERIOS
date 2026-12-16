import type { ReactNode } from "react";
import { cn } from "@/lib/utils";

interface Props {
  children: ReactNode;
  className?: string;
  py?: "20" | "28";
  bg?: "background" | "surface" | "muted" | "primary";
}

const pyMap = {
  "20": "py-16 md:py-20",
  "28": "py-20 md:py-28",
} as const;

const bgMap = {
  background: "bg-[var(--corp-background,#f3f1ed)]",
  surface: "bg-[var(--corp-surface,#ffffff)]",
  muted: "bg-[var(--corp-sage,#e9eef1)]",
  primary: "bg-[var(--corp-primary,#34495e)] text-[var(--corp-on-dark,#ffffff)]",
} as const;

export function SectionWrapper({
  children,
  className,
  py = "28",
  bg = "background",
}: Props) {
  return (
    <section className={cn(pyMap[py], bgMap[bg], className)}>
      <div className="container">{children}</div>
    </section>
  );
}
