import React from "react";
import type { Metadata } from "next";
import { getDictionary, isValidLocale, type Locale } from "@/lib/i18n";
import { cmsPublicApi } from "@/lib/cmsApi";
import { LocaleHeader } from "@/components/layout/LocaleHeader";
import { LocaleFooter } from "@/components/layout/LocaleFooter";
import { SectionWrapper } from "@/components/content/SectionWrapper";
import { GCCExplorer } from "@/components/regional/GCCExplorer";

export const dynamic = "force-dynamic";

export async function generateMetadata({
  params,
}: {
  params: Promise<{ locale: string }>;
}): Promise<Metadata> {
  const { locale: rawLocale } = await params;
  const locale: Locale = isValidLocale(rawLocale) ? rawLocale : "en";
  const dict = getDictionary(locale);
  return {
    title: `${dict.sections.gccTitle} | ${dict.brandName}`,
    description: dict.sections.gccSubtitle,
    alternates: {
      canonical: `/${locale}/gcc-presence`,
      languages: { en: "/en/gcc-presence", ar: "/ar/gcc-presence" },
    },
  };
}

export default async function GccPresencePage({
  params,
}: {
  params: Promise<{ locale: string }>;
}) {
  const { locale: rawLocale } = await params;
  const locale: Locale = isValidLocale(rawLocale) ? rawLocale : "en";
  const dict = getDictionary(locale);
  const locations = await cmsPublicApi.listLocations();

  return (
    <div className="flex min-h-screen flex-col bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
      <LocaleHeader locale={locale} />
      <main id="main-content" className="flex-1">
        <section className="corp-hero-backdrop py-16 text-white md:py-24">
          <div className="container">
            <h1 className="text-4xl font-bold tracking-tight md:text-5xl">
              {dict.sections.gccTitle}
            </h1>
            <p className="mt-4 max-w-2xl text-lg text-white/80">
              {dict.sections.gccSubtitle}
            </p>
          </div>
        </section>
        <SectionWrapper>
          <GCCExplorer locale={locale} locations={locations} />
        </SectionWrapper>
      </main>
      <LocaleFooter locale={locale} />
    </div>
  );
}
