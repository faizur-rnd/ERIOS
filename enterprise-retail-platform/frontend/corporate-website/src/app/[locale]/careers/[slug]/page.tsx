import React from "react";
import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { ArrowLeft, MapPin } from "lucide-react";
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
  const job = await cmsPublicApi.getCareer(slug);
  if (!job) return {};

  const title = pickLocalized(locale, job.titleEn, job.titleAr);
  const description = pickLocalized(locale, job.descriptionEn, job.descriptionAr);
  const url = `/${locale}/careers/${slug}`;
  const datePosted = job.publishedAt || new Date().toISOString();

  const jobSchema = {
    "@context": "https://schema.org",
    "@type": "JobPosting",
    title,
    description,
    identifier: {
      "@type": "PropertyValue",
      name: "Retail Corp",
      value: job.id,
    },
    datePosted,
    validThrough: job.expiresAt || new Date(Date.now() + 30 * 24 * 60 * 60 * 1000).toISOString(),
    employmentType: job.employmentType,
    hiringOrganization: {
      "@type": "Organization",
      name: "Retail Corp",
      url: "https://gulfretail.ai",
      logo: "https://gulfretail.ai/images/logo.svg",
    },
    jobLocation: {
      "@type": "Place",
      address: {
        "@type": "PostalAddress",
        addressLocality: pickLocalized(locale, job.locationEn, job.locationAr),
        addressCountry: "UAE",
      },
    },
  };

  return {
    title,
    description,
    alternates: {
      canonical: url,
      languages: {
        en: `/en/careers/${slug}`,
        ar: `/ar/careers/${slug}`,
      },
    },
    other: {
      "script:ld+json:job": JSON.stringify(jobSchema),
    },
  };
}

export default async function CareerSlugPage({
  params,
}: {
  params: Promise<{ locale: string; slug: string }>;
}) {
  const { locale: rawLocale, slug } = await params;
  const locale: Locale = isValidLocale(rawLocale) ? rawLocale : "en";
  const dict = getDictionary(locale);
  const job = await cmsPublicApi.getCareer(slug);

  if (!job) {
    notFound();
  }

  return (
    <div className="flex min-h-screen flex-col bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
      <LocaleHeader locale={locale} />
      <main id="main-content" className="flex-1">
        <SectionWrapper>
          <div className="mx-auto max-w-3xl">
            <Link
              href={localePath(locale, "/careers")}
              className="inline-flex items-center gap-2 text-sm text-[var(--corp-primary,#34495e)] transition-colors hover:text-[var(--corp-accent-hover,#986347)] hover:underline"
            >
              <ArrowLeft className="h-4 w-4 rtl:rotate-180" aria-hidden="true" />
              <span>{dict.sections.careersTitle}</span>
            </Link>
            <h1 className="mt-6 text-3xl font-bold tracking-tight md:text-4xl">
              {pickLocalized(locale, job.titleEn, job.titleAr)}
            </h1>
            <p className="mt-2 flex items-center gap-2 text-sm text-[var(--corp-body,#59636d)]">
              <MapPin className="h-4 w-4 text-[var(--corp-primary,#34495e)]" aria-hidden="true" />
              <span>
                {job.department} •{" "}
                {pickLocalized(locale, job.locationEn, job.locationAr)} •{" "}
                {job.employmentType}
              </span>
            </p>
            <div className="mt-8 whitespace-pre-line leading-relaxed text-[var(--corp-body,#59636d)]">
              {pickLocalized(locale, job.descriptionEn, job.descriptionAr)}
            </div>
          </div>
        </SectionWrapper>
      </main>
      <LocaleFooter locale={locale} />
    </div>
  );
}
