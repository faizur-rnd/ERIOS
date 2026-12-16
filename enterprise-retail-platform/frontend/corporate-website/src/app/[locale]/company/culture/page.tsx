import React from "react";
import Link from "next/link";
import { ArrowRight, Layers } from "lucide-react";
import { getDictionary, isValidLocale, localePath, type Locale } from "@/lib/i18n";
import { LocaleHeader } from "@/components/layout/LocaleHeader";
import { LocaleFooter } from "@/components/layout/LocaleFooter";
import { SectionWrapper } from "@/components/content/SectionWrapper";
import { GlassCard } from "@/components/common/GlassPanel";

export default async function CulturePage({
  params,
}: {
  params: Promise<{ locale: string }>;
}) {
  const { locale: rawLocale } = await params;
  const locale: Locale = isValidLocale(rawLocale) ? rawLocale : "en";
  const dict = getDictionary(locale);

  return (
    <div className="flex min-h-screen flex-col bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
      <LocaleHeader locale={locale} />
      <main id="main-content" className="flex-1">
        <SectionWrapper bg="primary">
          <div className="max-w-3xl">
            <p className="text-sm font-semibold uppercase tracking-[.2em] text-[var(--corp-accent-light,#e9dad0)]">
              {dict.nav.company}
            </p>
            <h1 className="mt-2 text-3xl font-bold tracking-tight md:text-5xl">
              {dict.sections.cultureTitle}
            </h1>
            <p className="mt-4 text-lg text-white/75">
              {dict.sections.cultureSubtitle}
            </p>
          </div>

          <div className="mt-10 grid gap-6 md:grid-cols-2">
            <GlassCard variant="dark">
              <Layers className="h-6 w-6 text-[var(--corp-accent-light,#e9dad0)]" aria-hidden="true" />
              <h2 className="mt-4 text-xl font-semibold">
                {dict.sections.careersTitle}
              </h2>
              <p className="mt-2 text-sm text-white/75">
                {dict.sections.careersSubtitle}
              </p>
              <Link
                href={localePath(locale, "/careers")}
                className="mt-4 inline-flex items-center gap-1.5 text-sm font-semibold text-[var(--corp-accent-light,#e9dad0)] transition-colors hover:text-white hover:underline"
              >
                <span>{dict.actions.viewAll}</span>
                <ArrowRight className="h-4 w-4 rtl:rotate-180" aria-hidden="true" />
              </Link>
            </GlassCard>
          </div>
        </SectionWrapper>
      </main>
      <LocaleFooter locale={locale} />
    </div>
  );
}
