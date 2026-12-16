import React from "react";
import { Download, FileText } from "lucide-react";
import { getDictionary, isValidLocale, type Locale } from "@/lib/i18n";
import { cmsPublicApi, pickLocalized } from "@/lib/cmsApi";
import { LocaleHeader } from "@/components/layout/LocaleHeader";
import { LocaleFooter } from "@/components/layout/LocaleFooter";
import { SectionWrapper } from "@/components/content/SectionWrapper";
import { GlassCard } from "@/components/common/GlassPanel";
import { EmptyState } from "@/components/common/EmptyState";

export const dynamic = "force-dynamic";

export default async function CorporateResourcesPage({
  params,
}: {
  params: Promise<{ locale: string }>;
}) {
  const { locale: rawLocale } = await params;
  const locale: Locale = isValidLocale(rawLocale) ? rawLocale : "en";
  const dict = getDictionary(locale);
  const documents = await cmsPublicApi.listResources();

  return (
    <div className="flex min-h-screen flex-col bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
      <LocaleHeader locale={locale} />
      <main id="main-content" className="flex-1">
        <SectionWrapper>
          <div className="mb-10 max-w-3xl">
            <p className="text-sm font-semibold uppercase tracking-[.2em] text-[var(--corp-primary,#34495e)]">
              {dict.nav.resources}
            </p>
            <h1 className="mt-2 text-3xl font-bold tracking-tight md:text-5xl">
              {dict.sections.resourcesTitle}
            </h1>
            <p className="mt-4 text-lg text-[var(--corp-body,#59636d)]">
              {dict.sections.resourcesSubtitle}
            </p>
          </div>

          {documents.length === 0 ? (
            <EmptyState
              icon={FileText}
              title={dict.empty.resourcesTitle}
              description={dict.empty.resourcesDesc}
            />
          ) : (
            <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
              {documents.map((doc) => (
                <GlassCard key={doc.id} className="flex flex-col justify-between">
                  <div>
                    <div className="flex items-center justify-between gap-2 text-sm text-[var(--corp-secondary,#77838e)]">
                      <span className="font-semibold text-[var(--corp-primary,#34495e)]">
                        {doc.category}
                      </span>
                      <span>
                        {doc.fileType.toUpperCase()} • v{doc.version}
                      </span>
                    </div>
                    <h2 className="mt-3 text-lg font-semibold">
                      {pickLocalized(locale, doc.titleEn, doc.titleAr)}
                    </h2>
                  </div>
                  <a
                    href={doc.fileUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="mt-5 inline-flex items-center gap-2 text-sm font-semibold text-[var(--corp-primary,#34495e)] transition-colors hover:text-[var(--corp-accent-hover,#986347)] hover:underline"
                  >
                    <Download className="h-4 w-4" aria-hidden="true" />
                    <span>{dict.actions.download}</span>
                  </a>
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
