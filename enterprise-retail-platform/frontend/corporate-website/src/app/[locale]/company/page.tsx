import React from "react";
import Link from "next/link";
import { ArrowRight, Compass, Target, Users, Layers } from "lucide-react";
import { getDictionary, isValidLocale, localePath, type Locale } from "@/lib/i18n";
import { LocaleHeader } from "@/components/layout/LocaleHeader";
import { LocaleFooter } from "@/components/layout/LocaleFooter";
import { SectionWrapper } from "@/components/content/SectionWrapper";
import { GlassFeatureCard } from "@/components/common/GlassPanel";

export default async function CompanyPage({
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
        <SectionWrapper>
          <div className="max-w-3xl">
            <p className="text-sm font-semibold uppercase tracking-[.2em] text-[var(--corp-primary,#34495e)]">
              {dict.nav.company}
            </p>
            <h1 className="mt-2 text-3xl font-bold tracking-tight md:text-5xl">
              {dict.sections.introTitle}
            </h1>
            <p className="mt-4 text-lg leading-relaxed text-[var(--corp-body,#59636d)]">
              {dict.sections.introBody}
            </p>
          </div>

          <div className="mt-12 grid gap-6 md:grid-cols-2 lg:grid-cols-4">
            <GlassFeatureCard
              icon={<Compass className="h-5 w-5" aria-hidden="true" />}
              title={dict.sections.visionTitle}
              description={dict.sections.overviewSubtitle}
            />
            <GlassFeatureCard
              icon={<Target className="h-5 w-5" aria-hidden="true" />}
              title={dict.sections.missionTitle}
              description={dict.positioningTagline}
            />
            <GlassFeatureCard
              icon={<Users className="h-5 w-5" aria-hidden="true" />}
              title={dict.sections.leadershipTitle}
              description={dict.sections.leadershipSubtitle}
            >
              <Link
                href={localePath(locale, "/company/leadership")}
                className="inline-flex items-center gap-1 text-sm font-semibold text-[var(--corp-primary,#34495e)] transition-colors hover:text-[var(--corp-accent-hover,#986347)] hover:underline"
              >
                <span>{dict.actions.discoverMore}</span>
                <ArrowRight className="h-4 w-4 rtl:rotate-180" aria-hidden="true" />
              </Link>
            </GlassFeatureCard>
            <GlassFeatureCard
              icon={<Layers className="h-5 w-5" aria-hidden="true" />}
              title={dict.sections.cultureTitle}
              description={dict.sections.cultureSubtitle}
            >
              <Link
                href={localePath(locale, "/company/culture")}
                className="inline-flex items-center gap-1 text-sm font-semibold text-[var(--corp-primary,#34495e)] transition-colors hover:text-[var(--corp-accent-hover,#986347)] hover:underline"
              >
                <span>{dict.actions.discoverMore}</span>
                <ArrowRight className="h-4 w-4 rtl:rotate-180" aria-hidden="true" />
              </Link>
            </GlassFeatureCard>
          </div>
        </SectionWrapper>
      </main>
      <LocaleFooter locale={locale} />
    </div>
  );
}
