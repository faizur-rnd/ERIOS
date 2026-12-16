import React from "react";
import { Handshake } from "lucide-react";
import { getDictionary, isValidLocale, type Locale } from "@/lib/i18n";
import { cmsPublicApi } from "@/lib/cmsApi";
import { LocaleHeader } from "@/components/layout/LocaleHeader";
import { LocaleFooter } from "@/components/layout/LocaleFooter";
import { SectionWrapper } from "@/components/content/SectionWrapper";
import { GlassCard } from "@/components/common/GlassPanel";
import { GccEnquiryForm } from "@/components/contact/GccEnquiryForm";

export const dynamic = "force-dynamic";

export default async function PartnershipsPage({
  params,
}: {
  params: Promise<{ locale: string }>;
}) {
  const { locale: rawLocale } = await params;
  const locale: Locale = isValidLocale(rawLocale) ? rawLocale : "en";
  const dict = getDictionary(locale);
  const businesses = await cmsPublicApi.listBusinesses();

  return (
    <div className="flex min-h-screen flex-col bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
      <LocaleHeader locale={locale} />
      <main id="main-content" className="flex-1">
        <SectionWrapper bg="surface">
          <div className="max-w-3xl">
            <div className="inline-flex items-center gap-2 text-sm font-semibold uppercase tracking-[.2em] text-[var(--corp-primary,#34495e)]">
              <Handshake className="h-4 w-4" aria-hidden="true" />
              <span>{dict.nav.partnerships}</span>
            </div>
            <h1 className="mt-2 text-3xl font-bold tracking-tight md:text-5xl">
              {dict.sections.enquiryTitle}
            </h1>
            <p className="mt-4 text-lg text-[var(--corp-body,#59636d)]">
              {dict.sections.enquirySubtitle}
            </p>
          </div>

          <GlassCard className="max-w-3xl">
            <GccEnquiryForm
              locale={locale}
              businesses={businesses}
              defaultEnquiryType="PARTNERSHIP"
            />
          </GlassCard>
        </SectionWrapper>
      </main>
      <LocaleFooter locale={locale} />
    </div>
  );
}
