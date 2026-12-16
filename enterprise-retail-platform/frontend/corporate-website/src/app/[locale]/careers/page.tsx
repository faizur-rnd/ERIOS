import React from "react";
import Link from "next/link";
import { ArrowRight, Briefcase, MapPin } from "lucide-react";
import { getDictionary, isValidLocale, localePath, type Locale } from "@/lib/i18n";
import { cmsPublicApi, pickLocalized } from "@/lib/cmsApi";
import { LocaleHeader } from "@/components/layout/LocaleHeader";
import { LocaleFooter } from "@/components/layout/LocaleFooter";
import { SectionWrapper } from "@/components/content/SectionWrapper";
import { GlassCard } from "@/components/common/GlassPanel";
import { EmptyState } from "@/components/common/EmptyState";

export const dynamic = "force-dynamic";

export default async function CareersListPage({
  params,
}: {
  params: Promise<{ locale: string }>;
}) {
  const { locale: rawLocale } = await params;
  const locale: Locale = isValidLocale(rawLocale) ? rawLocale : "en";
  const dict = getDictionary(locale);
  const vacancies = await cmsPublicApi.listCareers();

  return (
    <div className="flex min-h-screen flex-col bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
      <LocaleHeader locale={locale} />
      <main id="main-content" className="flex-1">
        <SectionWrapper>
          <div className="mb-10 max-w-3xl">
            <p className="text-sm font-semibold uppercase tracking-[.2em] text-[var(--corp-primary,#34495e)]">
              {dict.nav.careers}
            </p>
            <h1 className="mt-2 text-3xl font-bold tracking-tight md:text-5xl">
              {dict.sections.careersTitle}
            </h1>
            <p className="mt-4 text-lg text-[var(--corp-body,#59636d)]">
              {dict.sections.careersSubtitle}
            </p>
          </div>

          {vacancies.length === 0 ? (
            <EmptyState
              icon={Briefcase}
              title={dict.empty.careersTitle}
              description={dict.empty.careersDesc}
            />
          ) : (
            <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
              {vacancies.map((job) => (
                <GlassCard key={job.id} className="flex flex-col justify-between">
                  <div>
                    <span className="rounded-full bg-corp-accent-15 px-2.5 py-0.5 text-sm font-semibold text-[var(--corp-primary,#34495e)] dark:text-[var(--corp-accent-light,#e9dad0)]">
                      {job.department}
                    </span>
                    <h2 className="mt-3 text-xl font-semibold">
                      {pickLocalized(locale, job.titleEn, job.titleAr)}
                    </h2>
                    <p className="mt-2 flex items-center gap-1.5 text-sm text-[var(--corp-body,#59636d)]">
                      <MapPin className="h-4 w-4 text-[var(--corp-primary,#34495e)]" aria-hidden="true" />
                      <span>{pickLocalized(locale, job.locationEn, job.locationAr)}</span>
                    </p>
                  </div>
                  <Link
                    href={localePath(locale, `/careers/${job.slug}`)}
                    className="mt-5 inline-flex items-center gap-1.5 text-sm font-semibold text-[var(--corp-primary,#34495e)] transition-colors hover:text-[var(--corp-accent-hover,#986347)] hover:underline"
                  >
                    <span>{dict.actions.applyNow}</span>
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
