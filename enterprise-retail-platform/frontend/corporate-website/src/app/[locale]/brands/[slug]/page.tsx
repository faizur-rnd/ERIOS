import React from "react";
import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { ArrowLeft, ExternalLink } from "lucide-react";
import { getDictionary, isValidLocale, localePath, type Locale } from "@/lib/i18n";
import { cmsPublicApi, pickLocalized } from "@/lib/cmsApi";
import { LocaleHeader } from "@/components/layout/LocaleHeader";
import { LocaleFooter } from "@/components/layout/LocaleFooter";
import { SectionWrapper } from "@/components/content/SectionWrapper";

export const dynamic = "force-dynamic";

export async function generateMetadata({
  params,
}: {
  params: Promise<{ locale: string; slug: string }>;
}): Promise<Metadata> {
  const { locale: rawLocale, slug } = await params;
  const locale: Locale = isValidLocale(rawLocale) ? rawLocale : "en";
  const brand = await cmsPublicApi.getBrand(slug);
  if (!brand) return {};
  return {
    title:
      pickLocalized(locale, brand.seoTitleEn, brand.seoTitleAr) ||
      pickLocalized(locale, brand.nameEn, brand.nameAr),
    description: pickLocalized(locale, brand.shortDescEn, brand.shortDescAr),
    alternates: {
      canonical: `/${locale}/brands/${slug}`,
      languages: {
        en: `/en/brands/${slug}`,
        ar: `/ar/brands/${slug}`,
      },
    },
  };
}

export default async function BrandDetailPage({
  params,
}: {
  params: Promise<{ locale: string; slug: string }>;
}) {
  const { locale: rawLocale, slug } = await params;
  const locale: Locale = isValidLocale(rawLocale) ? rawLocale : "en";
  const dict = getDictionary(locale);
  const brand = await cmsPublicApi.getBrand(slug);

  if (!brand) {
    notFound();
  }

  return (
    <div className="flex min-h-screen flex-col bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
      <LocaleHeader locale={locale} />
      <main id="main-content" className="flex-1">
        <section className="corp-hero-backdrop py-16 text-white md:py-24">
          <div className="container">
            <Link
              href={localePath(locale, "/brands")}
              className="inline-flex items-center gap-2 text-sm text-white/80 hover:text-[var(--corp-accent-light,#e9dad0)]"
            >
              <ArrowLeft className="h-4 w-4 rtl:rotate-180" aria-hidden="true" />
              <span>{dict.sections.brandsTitle}</span>
            </Link>
            <h1 className="mt-6 text-4xl font-bold tracking-tight md:text-5xl">
              {pickLocalized(locale, brand.nameEn, brand.nameAr)}
            </h1>
            {brand.shortDescEn || brand.shortDescAr ? (
              <p className="mt-4 max-w-2xl text-lg text-white/80">
                {pickLocalized(locale, brand.shortDescEn, brand.shortDescAr)}
              </p>
            ) : null}
          </div>
        </section>

        <SectionWrapper>
          <div className="max-w-3xl space-y-6">
            <p className="whitespace-pre-line text-lg leading-relaxed text-[var(--corp-body,#59636d)]">
              {pickLocalized(locale, brand.descriptionEn, brand.descriptionAr)}
            </p>
            {brand.websiteUrl ? (
              <a
                href={brand.websiteUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex items-center gap-2 rounded-md bg-[var(--corp-accent,#b77d5b)] px-5 py-2.5 text-sm font-semibold text-[var(--corp-dark-background,#17232d)] hover:bg-[var(--corp-accent-hover,#986347)]"
              >
                <span>{brand.websiteUrl}</span>
                <ExternalLink className="h-4 w-4" aria-hidden="true" />
              </a>
            ) : null}
          </div>
        </SectionWrapper>
      </main>
      <LocaleFooter locale={locale} />
    </div>
  );
}
