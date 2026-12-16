"use client";

import React from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { Globe } from "lucide-react";
import { isValidLocale, type Locale } from "@/lib/i18n";

interface LanguageSwitcherProps {
  locale: Locale;
  className?: string;
}

export function LanguageSwitcher({ locale, className = "" }: LanguageSwitcherProps) {
  const pathname = usePathname() || `/${locale}`;
  const targetLocale: Locale = locale === "ar" ? "en" : "ar";

  const segments = pathname.split("/");
  if (segments.length > 1 && isValidLocale(segments[1])) {
    segments[1] = targetLocale;
  } else {
    segments.splice(1, 0, targetLocale);
  }
  const joined = segments.join("/").replace(/\/+$/, "");
  const targetHref = joined || `/${targetLocale}`;

  return (
    <Link
      href={targetHref}
      hrefLang={targetLocale}
      aria-label={
        targetLocale === "ar" ? "Switch to Arabic" : "Switch to English"
      }
      className={`inline-flex items-center gap-1.5 rounded-md border border-current/20 px-3 py-1.5 text-sm font-medium transition-colors hover:border-[var(--corp-accent,#b77d5b)] hover:text-[var(--corp-accent-hover,#986347)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)] ${className}`}
    >
      <Globe className="h-3.5 w-3.5" aria-hidden="true" />
      <span>{targetLocale === "ar" ? "العربية" : "English"}</span>
    </Link>
  );
}
