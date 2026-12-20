"use client";

import React, { useEffect, useState } from "react";
import Link from "next/link";
import { useTheme } from "next-themes";
import { Menu, Moon, Search, Sun, X } from "lucide-react";
import { getDictionary, localePath, type Locale } from "@/lib/i18n";
import { cmsPublicApi } from "@/lib/cmsPublicApi";
import { LanguageSwitcher } from "@/components/layout/LanguageSwitcher";

interface LocaleHeaderProps {
  locale: Locale;
  transparent?: boolean;
  enabledModules?: string[];
}

export function LocaleHeader({
  locale,
  transparent = false,
  enabledModules: initialEnabledModules,
}: LocaleHeaderProps) {
  const [menuOpen, setMenuOpen] = useState(false);
  const [scrolled, setScrolled] = useState(false);
  const [mounted, setMounted] = useState(false);
  const [enabledModules, setEnabledModules] = useState<string[] | undefined>(
    initialEnabledModules,
  );
  const { resolvedTheme, setTheme } = useTheme();
  const dict = getDictionary(locale);

  useEffect(() => {
    setMounted(true);
    if (!initialEnabledModules) {
      cmsPublicApi.getEnabledModules().then((keys) => {
        if (keys.length > 0) setEnabledModules(keys);
      });
    }
  }, [initialEnabledModules]);

  useEffect(() => {
    const onScroll = () => setScrolled(window.scrollY > 8);
    onScroll();
    window.addEventListener("scroll", onScroll, { passive: true });
    return () => window.removeEventListener("scroll", onScroll);
  }, []);

  useEffect(() => {
    if (!menuOpen) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape") setMenuOpen(false);
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [menuOpen]);

  const solid = !transparent || scrolled || menuOpen;
  const isDark = mounted && resolvedTheme === "dark";

  const allNavItems = [
    { label: dict.nav.company, href: localePath(locale, "/company"), moduleKey: "corporate-pages" },
    { label: dict.nav.business, href: localePath(locale, "/business"), moduleKey: "business-divisions" },
    { label: dict.nav.brands, href: localePath(locale, "/brands"), moduleKey: "brand-portfolio" },
    { label: dict.nav.news, href: localePath(locale, "/news"), moduleKey: "news-insights" },
    { label: dict.nav.careers, href: localePath(locale, "/careers"), moduleKey: "careers-recruitment" },
    { label: dict.nav.resources, href: localePath(locale, "/corporate-resources"), moduleKey: "corporate-resources" },
  ];

  const navItems =
    enabledModules && enabledModules.length > 0
      ? allNavItems.filter((item) => enabledModules.includes(item.moduleKey))
      : allNavItems;

  const linkClass = solid
    ? "text-base font-medium leading-[1.5] text-[var(--corp-body,#59636d)] transition-colors hover:text-[var(--corp-accent-hover,#986347)]"
    : "text-base font-medium leading-[1.5] text-white/90 transition-colors hover:text-[var(--corp-accent-light,#e9dad0)]";

  const iconBtnClass = solid
    ? "grid h-9 w-9 place-items-center rounded-md text-[var(--corp-secondary,#77838e)] transition-colors hover:text-[var(--corp-heading,#263442)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)]"
    : "grid h-9 w-9 place-items-center rounded-md text-white/90 transition-colors hover:text-white focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)]";

  return (
    <header
      className={`sticky top-0 z-50 border-b transition-colors duration-300 ${
        solid
          ? "corp-header-solid border-[var(--corp-border,#e5e3df)] text-[var(--corp-heading,#263442)]"
          : "border-transparent bg-transparent text-white"
      }`}
    >
      <nav
        className="container flex h-[4.25rem] items-center justify-between gap-4"
        aria-label={locale === "ar" ? "التنقل الرئيسي" : "Main navigation"}
      >
        <Link
          href={localePath(locale, "/")}
          className="flex items-center gap-3 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)]"
          onClick={() => setMenuOpen(false)}
        >
          <svg
            viewBox="0 0 40 40"
            className="h-9 w-9 shrink-0"
            fill="none"
            aria-hidden="true"
          >
            <path
              d="M20 4 L36 32 L4 32 Z"
              className="fill-[var(--corp-accent,#b77d5b)] stroke-[var(--corp-accent,#b77d5b)]"
              strokeWidth="1"
            />
          </svg>
          <span
            className={`text-base font-semibold ${
              locale === "ar" ? "" : "tracking-[.08em]"
            }`}
          >
            {dict.brandName}
          </span>
        </Link>

        <div className="hidden items-center gap-5 lg:flex">
          {navItems.map((item) => (
            <Link key={item.href} href={item.href} className={linkClass}>
              {item.label}
            </Link>
          ))}
        </div>

        <div className="hidden items-center gap-2.5 lg:flex">
          <Link
            href={localePath(locale, "/search")}
            className={iconBtnClass}
            aria-label={dict.nav.search}
            title={dict.nav.search}
          >
            <Search className="h-4 w-4" aria-hidden="true" />
          </Link>
          <Link href="/auth/login" className={linkClass}>{locale === "ar" ? "تسجيل الدخول" : "Sign in"}</Link>
          <LanguageSwitcher locale={locale} />
          <button
            type="button"
            onClick={() => setTheme(isDark ? "light" : "dark")}
            className={iconBtnClass}
            aria-label={dict.actions.switchTheme}
            title={dict.actions.switchTheme}
          >
            {isDark ? (
              <Sun className="h-4 w-4" aria-hidden="true" />
            ) : (
              <Moon className="h-4 w-4" aria-hidden="true" />
            )}
          </button>
          <Link
            href={localePath(locale, "/contact")}
            className="rounded-md bg-[var(--corp-accent,#b77d5b)] px-5 py-2 text-base font-semibold text-[var(--corp-dark-background,#17232d)] transition-colors hover:bg-[var(--corp-accent-hover,#986347)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)]"
          >
            {dict.nav.contact}
          </Link>
        </div>

        <div className="flex items-center gap-2 lg:hidden">
          <LanguageSwitcher locale={locale} />
          <button
            type="button"
            onClick={() => setTheme(isDark ? "light" : "dark")}
            className={iconBtnClass}
            aria-label={dict.actions.switchTheme}
          >
            {isDark ? (
              <Sun className="h-4 w-4" aria-hidden="true" />
            ) : (
              <Moon className="h-4 w-4" aria-hidden="true" />
            )}
          </button>
          <button
            type="button"
            onClick={() => setMenuOpen((prev) => !prev)}
            className={iconBtnClass}
            aria-expanded={menuOpen}
            aria-label="Toggle navigation menu"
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
        <div className="border-t border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] px-4 py-5 text-[var(--corp-heading,#263442)] lg:hidden">
          <div className="container flex flex-col gap-3">
            {navItems.map((item) => (
              <Link
                key={item.href}
                href={item.href}
                onClick={() => setMenuOpen(false)}
                className="rounded-lg px-3 py-2 text-base font-medium leading-[1.5] text-[var(--corp-body,#59636d)] hover:bg-[var(--corp-background,#f3f1ed)] hover:text-[var(--corp-accent-hover,#986347)]"
              >
                {item.label}
              </Link>
            ))}
            <Link
              href={localePath(locale, "/search")}
              onClick={() => setMenuOpen(false)}
              className="rounded-lg px-3 py-2 text-base font-medium leading-[1.5] text-[var(--corp-body,#59636d)] hover:bg-[var(--corp-background,#f3f1ed)]"
            >
              {dict.nav.search}
            </Link>
            <Link href="/auth/login" onClick={() => setMenuOpen(false)} className="rounded-lg px-3 py-2 text-base font-medium text-[var(--corp-body,#59636d)] hover:bg-[var(--corp-background,#f3f1ed)]">{locale === "ar" ? "تسجيل الدخول" : "Sign in"}</Link>
            <Link
              href={localePath(locale, "/contact")}
              onClick={() => setMenuOpen(false)}
              className="mt-2 rounded-md bg-[var(--corp-accent,#b77d5b)] px-4 py-2.5 text-center text-base font-semibold text-[var(--corp-dark-background,#17232d)]"
            >
              {dict.nav.contact}
            </Link>
          </div>
        </div>
      ) : null}
    </header>
  );
}
