import React from "react";
import Link from "next/link";
import { ArrowRight, Newspaper } from "lucide-react";
import { getDictionary, isValidLocale, localePath, type Locale } from "@/lib/i18n";
import { cmsPublicApi, pickLocalized } from "@/lib/cmsApi";
import { LocaleHeader } from "@/components/layout/LocaleHeader";
import { LocaleFooter } from "@/components/layout/LocaleFooter";
import { SectionWrapper } from "@/components/content/SectionWrapper";
import { GlassCard } from "@/components/common/GlassPanel";
import { EmptyState } from "@/components/common/EmptyState";

export const dynamic = "force-dynamic";

export default async function NewsPage({
  params,
}: {
  params: Promise<{ locale: string }>;
}) {
  const { locale: rawLocale } = await params;
  const locale: Locale = isValidLocale(rawLocale) ? rawLocale : "en";
  const dict = getDictionary(locale);
  const articles = await cmsPublicApi.listNews();

  return (
    <div className="flex min-h-screen flex-col bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
      <LocaleHeader locale={locale} />
      <main id="main-content" className="flex-1">
        <SectionWrapper bg="surface">
          <div className="mb-10 max-w-3xl">
            <p className="text-sm font-semibold uppercase tracking-[.2em] text-[var(--corp-primary,#34495e)]">
              {dict.nav.news}
            </p>
            <h1 className="mt-2 text-3xl font-bold tracking-tight md:text-5xl">
              {dict.sections.newsTitle}
            </h1>
            <p className="mt-4 text-lg text-[var(--corp-body,#59636d)]">
              {dict.sections.newsSubtitle}
            </p>
          </div>

          {articles.length === 0 ? (
            <EmptyState
              icon={Newspaper}
              title={dict.empty.newsTitle}
              description={dict.empty.newsDesc}
            />
          ) : (
            <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
              {articles.map((article) => (
                <GlassCard key={article.id} className="flex flex-col justify-between">
                  <div>
                    <h2 className="text-xl font-semibold">
                      {pickLocalized(locale, article.titleEn, article.titleAr)}
                    </h2>
                    <p className="mt-2 text-sm text-[var(--corp-body,#59636d)]">
                      {pickLocalized(locale, article.summaryEn, article.summaryAr)}
                    </p>
                  </div>
                  <Link
                    href={localePath(locale, `/news/${article.slug}`)}
                    className="mt-5 inline-flex items-center gap-1.5 text-sm font-semibold text-[var(--corp-primary,#34495e)] transition-colors hover:text-[var(--corp-accent-hover,#986347)] hover:underline"
                  >
                    <span>{dict.actions.discoverMore}</span>
                    <ArrowRight className="h-4 w-4 rtl:rotate-180" aria-hidden="true" />
                  </Link>
                </GlassCard>
              ))}
            </div>
          )}
        </SectionWrapper>
      </main>
      <LocaleFooter locale={locale} />
    </div>
  );
}
