"use client";

import React, { useEffect, useRef } from "react";
import { X } from "lucide-react";
import { cn } from "@/lib/utils";

interface GlassBaseProps {
  children: React.ReactNode;
  className?: string;
  variant?: "light" | "dark" | "auto";
}

function getGlassClass(variant: "light" | "dark" | "auto" = "auto"): string {
  if (variant === "dark") return "corp-glass-dark text-white";
  return "corp-glass text-[var(--corp-heading,#263442)]";
}

export function GlassPanel({
  children,
  className,
  variant = "auto",
}: GlassBaseProps) {
  return (
    <div
      className={cn(
        "rounded-2xl shadow-lg transition-all duration-300",
        getGlassClass(variant),
        className,
      )}
    >
      {children}
    </div>
  );
}

export function GlassCard({
  children,
  className,
  variant = "auto",
}: GlassBaseProps) {
  return (
    <div
      className={cn(
        "rounded-xl p-6 shadow-sm transition-all duration-300 hover:border-corp-accent-50 hover:shadow-md",
        getGlassClass(variant),
        className,
      )}
    >
      {children}
    </div>
  );
}

export function GlassNavigation({
  children,
  className,
  variant = "auto",
}: GlassBaseProps) {
  return (
    <nav
      className={cn(
        "rounded-full px-4 py-2 shadow-sm transition-all duration-300",
        getGlassClass(variant),
        className,
      )}
    >
      {children}
    </nav>
  );
}

interface GlassFeatureCardProps extends GlassBaseProps {
  icon?: React.ReactNode;
  title: string;
  description: string;
  badge?: string;
}

export function GlassFeatureCard({
  icon,
  title,
  description,
  badge,
  children,
  className,
  variant = "auto",
}: Omit<GlassFeatureCardProps, "children"> & { children?: React.ReactNode }) {
  return (
    <div
      className={cn(
        "group relative overflow-hidden rounded-2xl p-6 shadow-sm transition-all duration-300 hover:-translate-y-0.5 hover:border-corp-accent-60 hover:shadow-lg",
        getGlassClass(variant),
        className,
      )}
    >
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-x-0 top-0 h-0.5 bg-gradient-to-r from-transparent via-[rgba(183,125,91,0.7)] to-transparent opacity-0 transition-opacity duration-300 group-hover:opacity-100"
      />
      <div className="flex items-start justify-between gap-3">
        {icon ? (
          <div className="inline-flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-corp-accent-15 text-[var(--corp-primary,#34495e)]">
            {icon}
          </div>
        ) : null}
        {badge ? (
          <span className="rounded-full border border-corp-accent-30 bg-corp-accent-10 px-2.5 py-0.5 text-xs font-medium text-[var(--corp-primary,#34495e)] dark:text-[var(--corp-accent-light,#e9dad0)]">
            {badge}
          </span>
        ) : null}
      </div>
      <h3 className="mt-4 text-lg font-semibold tracking-tight">{title}</h3>
      <p className="mt-2 text-sm leading-relaxed text-[var(--corp-body,#59636d)]">
        {description}
      </p>
      {children ? <div className="mt-4">{children}</div> : null}
    </div>
  );
}

interface GlassModalProps {
  open: boolean;
  onClose: () => void;
  title: string;
  subtitle?: string;
  children: React.ReactNode;
  className?: string;
}

export function GlassModal({
  open,
  onClose,
  title,
  subtitle,
  children,
  className,
}: GlassModalProps) {
  const dialogRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!open) return;
    const previousFocus = document.activeElement as HTMLElement | null;

    const focusableSelector =
      'a[href], button:not([disabled]), textarea:not([disabled]), input:not([disabled]), select:not([disabled]), [tabindex]:not([tabindex="-1"])';

    const focusFirst = () => {
      const container = dialogRef.current;
      if (!container) return;
      const focusables = Array.from(
        container.querySelectorAll<HTMLElement>(focusableSelector),
      );
      if (focusables.length > 0) {
        focusables[0].focus();
      } else {
        container.focus();
      }
    };

    const rafId = window.requestAnimationFrame(focusFirst);

    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape") {
        onClose();
        return;
      }
      if (e.key !== "Tab") return;

      const container = dialogRef.current;
      if (!container) return;
      const focusables = Array.from(
        container.querySelectorAll<HTMLElement>(focusableSelector),
      );
      if (focusables.length === 0) {
        e.preventDefault();
        return;
      }
      const first = focusables[0];
      const last = focusables[focusables.length - 1];
      if (e.shiftKey) {
        if (document.activeElement === first || !container.contains(document.activeElement)) {
          e.preventDefault();
          last.focus();
        }
      } else if (document.activeElement === last || !container.contains(document.activeElement)) {
        e.preventDefault();
        first.focus();
      }
    };

    window.addEventListener("keydown", handleKeyDown);
    return () => {
      window.cancelAnimationFrame(rafId);
      window.removeEventListener("keydown", handleKeyDown);
      previousFocus?.focus?.();
    };
  }, [open, onClose]);

  if (!open) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4 backdrop-blur-sm"
      role="dialog"
      aria-modal="true"
      aria-labelledby="glass-modal-title"
      onClick={onClose}
    >
      <div
        ref={dialogRef}
        tabIndex={-1}
        className={cn(
          "corp-glass relative max-h-[90vh] w-full max-w-2xl overflow-y-auto rounded-2xl p-6 shadow-2xl md:p-8",
          className,
        )}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-start justify-between gap-4 border-b border-[var(--corp-border,#e5e3df)] pb-4">
          <div>
            <h2
              id="glass-modal-title"
              className="text-xl font-semibold text-[var(--corp-heading,#263442)]"
            >
              {title}
            </h2>
            {subtitle ? (
              <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">{subtitle}</p>
            ) : null}
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close modal"
            className="inline-flex h-9 w-9 items-center justify-center rounded-lg border border-[var(--corp-border,#e5e3df)] text-[var(--corp-secondary,#77838e)] transition-colors hover:border-[var(--corp-accent,#b77d5b)] hover:text-[var(--corp-heading,#263442)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)]"
          >
            <X className="h-4 w-4" aria-hidden="true" />
          </button>
        </div>
        <div className="mt-5">{children}</div>
      </div>
    </div>
  );
}
