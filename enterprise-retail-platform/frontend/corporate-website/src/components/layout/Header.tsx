"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useTheme } from "next-themes";
import { Globe, Menu, Moon, Search, Sun, X } from "lucide-react";
import { NAV_LINKS } from "@/lib/siteContent";

interface HeaderProps {
  transparent?: boolean;
}

export function Header({ transparent = false }: HeaderProps) {
  const [menuOpen, setMenuOpen] = useState(false);
  const [scrolled, setScrolled] = useState(false);
  const [mounted, setMounted] = useState(false);
  const { resolvedTheme, setTheme } = useTheme();

  useEffect(() => {
    setMounted(true);
  }, []);

  useEffect(() => {
    const onScroll = () => setScrolled(window.scrollY > 8);
    onScroll();
    window.addEventListener("scroll", onScroll, { passive: true });
    return () => window.removeEventListener("scroll", onScroll);
  }, []);

  useEffect(() => {
    if (!menuOpen) return;
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape") setMenuOpen(false);
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [menuOpen]);

  const solid = !transparent || scrolled || menuOpen;
  const isDark = mounted && resolvedTheme === "dark";

  const navLinkClass = solid
    ? "text-sm font-medium text-[var(--corp-body,#59636d)] transition-colors hover:text-[var(--corp-primary,#34495e)]"
    : "text-sm font-medium text-white/90 transition-colors hover:text-white";

  const iconButtonClass = solid
    ? "grid h-9 w-9 place-items-center text-[var(--corp-secondary,#77838e)] transition-colors hover:text-[var(--corp-heading,#263442)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)]"
    : "grid h-9 w-9 place-items-center text-white/90 transition-colors hover:text-white focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)]";

  return (
    <header
      className={`sticky top-0 z-50 border-b transition-colors duration-300 ${
        solid
          ? "corp-header-solid border-[var(--corp-border,#e5e3df)] text-[var(--corp-heading,#263442)]"
          : "border-transparent bg-transparent text-white"
      }`}
    >
      <nav
        className="container flex h-[4.25rem] items-center justify-between"
        aria-label="Main navigation"
      >
        <Link
          href="/"
          className="flex items-center gap-3 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)]"
          aria-label="Retail Corp home"
          onClick={() => setMenuOpen(false)}
        >
          <svg
            viewBox="0 0 40 40"
            className="h-10 w-10"
            fill="none"
            aria-hidden="true"
          >
            <path
              d="M20 4 L36 32 L4 32 Z"
              className="fill-[var(--corp-accent,#b77d5b)] stroke-[var(--corp-accent,#b77d5b)]"
              strokeWidth="1"
            />
          </svg>
          <span className="text-lg font-semibold tracking-[.08em]">
            RETAIL CORP
          </span>
        </Link>

        <div className="hidden items-center gap-8 lg:flex">
          {NAV_LINKS.map((item) => (
            <Link key={item.href} href={item.href} className={navLinkClass}>
              {item.label}
            </Link>
          ))}
        </div>

        <div className="hidden items-center gap-3 lg:flex">
          <Link
            href="/en/search"
            className={iconButtonClass}
            aria-label="Search corporate ecosystem"
            title="Search"
          >
            <Search className="h-4 w-4" aria-hidden="true" />
          </Link>
          <Link href="/auth/login" className={navLinkClass}>Sign in</Link>
          <Link
            href="/ar"
            className="inline-flex items-center gap-1.5 rounded-md border border-current/20 px-2.5 py-1.5 text-xs font-medium transition-colors hover:border-[var(--corp-accent,#b77d5b)]"
            aria-label="Switch to Arabic"
          >
            <Globe className="h-3.5 w-3.5" aria-hidden="true" />
            <span>العربية</span>
          </Link>
          <button
            type="button"
            onClick={() =>
              setTheme(resolvedTheme === "dark" ? "light" : "dark")
            }
            className={iconButtonClass}
            aria-label={`Switch to ${
              isDark ? "light" : "dark"
            } theme`}
            title="Toggle theme"
          >
            {isDark ? (
              <Sun className="h-4 w-4" aria-hidden="true" />
            ) : (
              <Moon className="h-4 w-4" aria-hidden="true" />
            )}
          </button>
          <Link
            href="/contact"
            className="rounded-md bg-[var(--corp-accent,#b77d5b)] px-6 py-2.5 text-sm font-semibold text-[var(--corp-dark-background,#17232d)] transition-colors hover:bg-[var(--corp-accent-hover,#986347)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)] focus-visible:ring-offset-2"
          >
            Contact Us
          </Link>
        </div>

        <div className="flex items-center gap-2 lg:hidden">
          <button
            type="button"
            onClick={() =>
              setTheme(resolvedTheme === "dark" ? "light" : "dark")
            }
            className={solid ? iconButtonClass : "grid h-10 w-10 place-items-center text-white/90"}
            aria-label={`Switch to ${
              isDark ? "light" : "dark"
            } theme`}
          >
            {isDark ? (
              <Sun className="h-5 w-5" aria-hidden="true" />
            ) : (
              <Moon className="h-5 w-5" aria-hidden="true" />
            )}
          </button>
          <button
            type="button"
            onClick={() => setMenuOpen((open) => !open)}
            className={`grid h-10 w-10 place-items-center focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)] ${
              solid ? "text-[var(--corp-heading,#263442)]" : "text-white"
            }`}
            aria-expanded={menuOpen}
            aria-controls="mobile-navigation"
            aria-label={
              menuOpen ? "Close navigation menu" : "Open navigation menu"
            }
          >
            {menuOpen ? (
              <X className="h-5 w-5" aria-hidden="true" />
            ) : (
              <Menu className="h-5 w-5" aria-hidden="true" />
            )}
          </button>
        </div>
      </nav>

      {menuOpen ? (
        <div
          id="mobile-navigation"
          className="absolute inset-x-0 top-full max-h-[calc(100svh-4.25rem)] overflow-y-auto border-b border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] px-5 pb-8 pt-3 text-[var(--corp-heading,#263442)] shadow-xl lg:hidden"
        >
          <div className="flex flex-col">
            {NAV_LINKS.map((item) => (
              <Link
                key={item.href}
                href={item.href}
                onClick={() => setMenuOpen(false)}
                className="border-b border-[var(--corp-border,#e5e3df)] py-4 text-base text-[var(--corp-body,#59636d)] transition-colors hover:text-[var(--corp-primary,#34495e)] focus-visible:outline-none focus-visible:underline"
              >
                {item.label}
              </Link>
            ))}
            <Link
              href="/en/search"
              onClick={() => setMenuOpen(false)}
              className="border-b border-[var(--corp-border,#e5e3df)] py-4 text-base text-[var(--corp-body,#59636d)] transition-colors hover:text-[var(--corp-primary,#34495e)]"
            >
              Search
            </Link>
            <Link href="/auth/login" onClick={() => setMenuOpen(false)} className="border-b border-[var(--corp-border,#e5e3df)] py-4 text-base font-medium text-[var(--corp-body,#59636d)]">Sign in</Link>
            <Link
              href="/ar"
              onClick={() => setMenuOpen(false)}
              className="border-b border-[var(--corp-border,#e5e3df)] py-4 text-base text-[var(--corp-body,#59636d)] transition-colors hover:text-[var(--corp-primary,#34495e)]"
            >
              العربية
            </Link>
            <Link
              href="/contact"
              onClick={() => setMenuOpen(false)}
              className="mt-6 flex items-center justify-center rounded-md bg-[var(--corp-accent,#b77d5b)] px-5 py-4 text-sm font-semibold text-[var(--corp-dark-background,#17232d)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)]"
            >
              Contact Us
            </Link>
          </div>
        </div>
      ) : null}
    </header>
  );
}
