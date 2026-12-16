import React from "react";
import Link from "next/link";
import { getDictionary, localePath, type Locale } from "@/lib/i18n";

interface LocaleFooterProps {
  locale: Locale;
  enabledModules?: string[];
}

export function LocaleFooter({ locale, enabledModules }: LocaleFooterProps) {
  const dict = getDictionary(locale);

  const isEnabled = (moduleKey?: string) =>
    !moduleKey || !enabledModules || enabledModules.length === 0 || enabledModules.includes(moduleKey);

  const groups = [
    {
      title: dict.footer.ecosystem,
      links: [
        { label: dict.nav.business, href: localePath(locale, "/business"), moduleKey: "business-divisions" },
        { label: dict.nav.brands, href: localePath(locale, "/brands"), moduleKey: "brand-portfolio" },
        { label: dict.nav.partnerships, href: localePath(locale, "/partnerships"), moduleKey: "enquiries" },
        { label: dict.nav.resources, href: localePath(locale, "/corporate-resources"), moduleKey: "corporate-resources" },
      ].filter((l) => isEnabled(l.moduleKey)),
    },
    {
      title: dict.footer.company,
      links: [
        { label: dict.nav.company, href: localePath(locale, "/company"), moduleKey: "corporate-pages" },
        { label: dict.sections.leadershipTitle, href: localePath(locale, "/company/leadership"), moduleKey: "leadership-governance" },
        { label: dict.sections.sustainabilityTitle, href: localePath(locale, "/sustainability") },
        { label: dict.nav.news, href: localePath(locale, "/news"), moduleKey: "news-insights" },
        { label: dict.nav.careers, href: localePath(locale, "/careers"), moduleKey: "careers-recruitment" },
      ].filter((l) => isEnabled(l.moduleKey)),
    },
    {
      title: dict.footer.governance,
      links: [
        { label: dict.footer.privacy, href: "/privacy" },
        { label: dict.footer.terms, href: "/terms" },
        { label: dict.footer.cookies, href: "/cookies" },
        { label: dict.footer.accessibility, href: "/accessibility" },
        { label: dict.nav.admin, href: "/admin/dashboard" },
      ],
    },
  ];

  return (
    <footer
      className="border-t border-[var(--corp-footer-border,rgba(255,255,255,0.12))] bg-[var(--corp-footer-bg,#263746)] text-white/75"
      role="contentinfo"
    >
      <div className="container py-14 md:py-16">
        <div className="grid gap-12 md:grid-cols-[1.4fr_2fr]">
          <div className="max-w-sm">
            <Link
              href={localePath(locale, "/")}
              className="flex items-center gap-3 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)]"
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
                className={`text-base font-semibold text-white ${
                  locale === "ar" ? "" : "tracking-[.08em]"
                }`}
              >
                {dict.brandName}
              </span>
            </Link>
            <p className="mt-4 text-[15px] leading-relaxed">
              {dict.positioningTagline}
            </p>
          </div>

          <div className="grid grid-cols-2 gap-8 sm:grid-cols-3">
            {groups.map((group) => (
              <nav key={group.title} aria-label={group.title}>
                <h2 className="text-sm font-semibold uppercase tracking-[.14em] text-white">
                  {group.title}
                </h2>
                <ul className="mt-4 space-y-2.5">
                  {group.links.map((link) => (
                    <li key={link.href}>
                      <Link
                        href={link.href}
                        className="text-[15px] leading-relaxed transition-colors hover:text-[var(--corp-accent-light,#e9dad0)] focus-visible:underline"
                      >
                        {link.label}
                      </Link>
                    </li>
                  ))}
                </ul>
              </nav>
            ))}
          </div>
        </div>

        <div className="mt-12 flex flex-col gap-3 border-t border-[var(--corp-footer-border,rgba(255,255,255,0.12))] pt-6 text-sm sm:flex-row sm:items-center sm:justify-between">
          <span>
            &copy; {new Date().getFullYear()} {dict.brandName}
          </span>
          <span>{dict.footer.rights}</span>
        </div>
      </div>
    </footer>
  );
}
