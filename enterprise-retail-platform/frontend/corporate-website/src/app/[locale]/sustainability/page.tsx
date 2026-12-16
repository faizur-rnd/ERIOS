import React from "react";
import { Leaf } from "lucide-react";
import { getDictionary, isValidLocale, type Locale } from "@/lib/i18n";
import { cmsPublicApi, pickLocalized } from "@/lib/cmsApi";
import { LocaleHeader } from "@/components/layout/LocaleHeader";
import { LocaleFooter } from "@/components/layout/LocaleFooter";
import { SectionWrapper } from "@/components/content/SectionWrapper";
import { GlassCard } from "@/components/common/GlassPanel";
import { EmptyState } from "@/components/common/EmptyState";

export const dynamic = "force-dynamic";

export default async function SustainabilityPage({
  params,
}: {
  params: Promise<{ locale: string }>;
}) {
  const { locale: rawLocale } = await params;
  const locale: Locale = isValidLocale(rawLocale) ? rawLocale : "en";
  const dict = getDictionary(locale);
  const initiatives = await cmsPublicApi.listInitiatives();

  return (
    <div className="flex min-h-screen flex-col bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
      <LocaleHeader locale={locale} />
      <main id="main-content" className="flex-1">
        <SectionWrapper bg="muted">
          <div className="mb-10 max-w-3xl">
            <p className="text-sm font-semibold uppercase tracking-[.2em] text-[var(--corp-primary,#34495e)]">
              ESG
            </p>
            <h1 className="mt-2 text-3xl font-bold tracking-tight md:text-5xl">
              {dict.sections.sustainabilityTitle}
            </h1>
            <p className="mt-4 text-lg text-[var(--corp-body,#59636d)]">
              {dict.sections.sustainabilitySubtitle}
            </p>
          </div>

          {initiatives.length === 0 ? (
            <EmptyState
              icon={Leaf}
              title={dict.empty.sustainabilityTitle}
              description={dict.empty.sustainabilityDesc}
            />
          ) : (
            <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-3">
              {initiatives.map((item) => (
                <GlassCard key={item.id}>
                  <span className="rounded-full bg-corp-accent-15 px-2.5 py-0.5 text-sm font-semibold text-[var(--corp-primary,#34495e)] dark:text-[var(--corp-accent-light,#e9dad0)]">
                    {item.initiativeType}
                  </span>
                  <h2 className="mt-3 text-xl font-semibold">
                    {pickLocalized(locale, item.titleEn, item.titleAr)}
                  </h2>
                  <p className="mt-2 text-sm text-[var(--corp-body,#59636d)]">
                    {pickLocalized(locale, item.summaryEn, item.summaryAr)}
                  </p>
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
