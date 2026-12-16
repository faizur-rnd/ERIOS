import React from "react";
import Link from "next/link";
import { Search } from "lucide-react";
import { getDictionary, isValidLocale, localePath, type Locale } from "@/lib/i18n";
import { cmsPublicApi, pickLocalized } from "@/lib/cmsApi";
import { LocaleHeader } from "@/components/layout/LocaleHeader";
import { LocaleFooter } from "@/components/layout/LocaleFooter";
import { SectionWrapper } from "@/components/content/SectionWrapper";
import { GlassCard } from "@/components/common/GlassPanel";

export const dynamic = "force-dynamic";

export default async function SearchPage({
  params,
  searchParams,
}: {
  params: Promise<{ locale: string }>;
  searchParams: Promise<{ q?: string }>;
}) {
  const [{ locale: rawLocale }, resolvedSearchParams] = await Promise.all([
    params,
    searchParams,
  ]);
  const locale: Locale = isValidLocale(rawLocale) ? rawLocale : "en";
  const dict = getDictionary(locale);
  const query = (resolvedSearchParams.q ?? "").trim().toLowerCase();

  const [businesses, brands, news, locations] = await Promise.all([
    cmsPublicApi.listBusinesses(),
    cmsPublicApi.listBrands(),
    cmsPublicApi.listNews(),
    cmsPublicApi.listLocations(),
  ]);

  const match = (en?: string | null, ar?: string | null) => {
    if (!query) return true;
    return (
      (en ?? "").toLowerCase().includes(query) ||
      (ar ?? "").toLowerCase().includes(query)
    );
  };

  const matchedBusinesses = businesses.filter((b) =>
    match(b.nameEn + " " + b.taglineEn, b.nameAr + " " + b.taglineAr),
  );
  const matchedBrands = brands.filter((b) =>
    match(b.nameEn + " " + b.shortDescEn, b.nameAr + " " + b.shortDescAr),
  );
  const matchedNews = news.filter((n) =>
    match(n.titleEn + " " + n.summaryEn, n.titleAr + " " + n.summaryAr),
  );
  const matchedLocations = locations.filter((l) =>
    match(l.nameEn + " " + l.city, l.nameAr + " " + l.countryNameAr),
  );

  return (
    <div className="flex min-h-screen flex-col bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
      <LocaleHeader locale={locale} />
      <main id="main-content" className="flex-1">
        <SectionWrapper>
          <div className="max-w-3xl">
            <h1 className="text-3xl font-bold tracking-tight md:text-4xl">
              {dict.nav.search}
            </h1>
            <form method="GET" className="mt-6 flex gap-3">
              <div className="relative flex-1">
                <Search
                  className="pointer-events-none absolute top-3.5 h-4 w-4 text-[var(--corp-secondary,#77838e)] ltr:left-3.5 rtl:right-3.5"
                  aria-hidden="true"
                />
                <input
                  type="search"
                  name="q"
                  defaultValue={resolvedSearchParams.q ?? ""}
                  placeholder={dict.actions.searchPlaceholder}
                  className="w-full rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] py-3 text-sm text-[var(--corp-heading,#263442)] focus:border-[var(--corp-accent,#b77d5b)] focus:outline-none ltr:pl-10 ltr:pr-4 rtl:pl-4 rtl:pr-10"
                />
              </div>
              <button
                type="submit"
                className="rounded-lg bg-[var(--corp-accent,#b77d5b)] px-6 py-3 text-sm font-semibold text-[var(--corp-dark-background,#17232d)] hover:bg-[var(--corp-accent-hover,#986347)]"
              >
                {dict.nav.search}
              </button>
            </form>
          </div>

          <div className="mt-10 grid gap-6 md:grid-cols-2">
            <GlassCard>
              <h2 className="text-lg font-semibold">
                {dict.nav.business} ({matchedBusinesses.length})
              </h2>
              <ul className="mt-4 space-y-2 text-sm">
                {matchedBusinesses.map((b) => (
                  <li key={b.id}>
                    <Link
                      href={localePath(locale, `/business/${b.slug}`)}
                      className="text-[var(--corp-primary,#34495e)] transition-colors hover:text-[var(--corp-accent-hover,#986347)] hover:underline"
                    >
                      {pickLocalized(locale, b.nameEn, b.nameAr)}
                    </Link>
                  </li>
                ))}
              </ul>
            </GlassCard>

            <GlassCard>
              <h2 className="text-lg font-semibold">
                {dict.nav.brands} ({matchedBrands.length})
              </h2>
              <ul className="mt-4 space-y-2 text-sm">
                {matchedBrands.map((b) => (
                  <li key={b.id}>
                    <Link
                      href={localePath(locale, `/brands/${b.slug}`)}
                      className="text-[var(--corp-primary,#34495e)] transition-colors hover:text-[var(--corp-accent-hover,#986347)] hover:underline"
                    >
                      {pickLocalized(locale, b.nameEn, b.nameAr)}
                    </Link>
                  </li>
                ))}
              </ul>
            </GlassCard>

            <GlassCard>
              <h2 className="text-lg font-semibold">
                {dict.nav.news} ({matchedNews.length})
              </h2>
              <ul className="mt-4 space-y-2 text-sm">
                {matchedNews.map((n) => (
                  <li key={n.id}>
                    <Link
                      href={localePath(locale, `/news/${n.slug}`)}
                      className="text-[var(--corp-primary,#34495e)] transition-colors hover:text-[var(--corp-accent-hover,#986347)] hover:underline"
                    >
                      {pickLocalized(locale, n.titleEn, n.titleAr)}
                    </Link>
                  </li>
                ))}
              </ul>
            </GlassCard>

            <GlassCard>
              <h2 className="text-lg font-semibold">
                {dict.nav.gccPresence} ({matchedLocations.length})
              </h2>
              <ul className="mt-4 space-y-2 text-sm text-[var(--corp-body,#59636d)]">
                {matchedLocations.map((l) => (
                  <li key={l.id}>
                    {pickLocalized(locale, l.nameEn, l.nameAr)} — {l.city} (
                    {l.countryCode})
                  </li>
                ))}
              </ul>
            </GlassCard>
          </div>
        </SectionWrapper>
      </main>
      <LocaleFooter locale={locale} />
    </div>
  );
}
