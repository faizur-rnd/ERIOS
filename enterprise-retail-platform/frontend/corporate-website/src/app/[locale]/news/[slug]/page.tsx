import React from "react";
import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { ArrowLeft } from "lucide-react";
import { getDictionary, isValidLocale, localePath, type Locale } from "@/lib/i18n";
import { cmsPublicApi, pickLocalized } from "@/lib/cmsApi";
import { LocaleHeader } from "@/components/layout/LocaleHeader";
import { LocaleFooter } from "@/components/layout/LocaleFooter";
import { SectionWrapper } from "@/components/content/SectionWrapper";
import { RichTextRenderer } from "@/components/content/RichTextRenderer";

export const dynamic = "force-dynamic";

export async function generateMetadata({
  params,
}: {
  params: Promise<{ locale: string; slug: string }>;
}): Promise<Metadata> {
  const { locale: rawLocale, slug } = await params;
  const locale: Locale = isValidLocale(rawLocale) ? rawLocale : "en";
  const article = await cmsPublicApi.getArticle(slug);
  if (!article) return {};

  const headline = pickLocalized(locale, article.titleEn, article.titleAr);
  const description = pickLocalized(locale, article.summaryEn, article.summaryAr);
  const url = `/${locale}/news/${slug}`;
  const datePublished = article.publishedAt || new Date().toISOString();
  const dateModified = article.publishedAt || new Date().toISOString();

  const articleSchema = {
    "@context": "https://schema.org",
    "@type": "Article",
    headline,
    description,
    datePublished,
    dateModified,
    author: {
      "@type": "Organization",
      name: "Retail Corp",
      url: "https://gulfretail.ai",
    },
    publisher: {
      "@type": "Organization",
      name: "Retail Corp",
      logo: {
        "@type": "ImageObject",
        url: "https://gulfretail.ai/images/logo.svg",
      },
    },
    mainEntityOfPage: {
      "@type": "WebPage",
      "@id": `https://gulfretail.ai${url}`,
    },
  };

  return {
    title: headline,
    description,
    alternates: {
      canonical: url,
      languages: {
        en: `/en/news/${slug}`,
        ar: `/ar/news/${slug}`,
      },
    },
    other: {
      "script:ld+json:article": JSON.stringify(articleSchema),
    },
  };
}

export default async function NewsDetailPage({
  params,
}: {
  params: Promise<{ locale: string; slug: string }>;
}) {
  const { locale: rawLocale, slug } = await params;
  const locale: Locale = isValidLocale(rawLocale) ? rawLocale : "en";
  const dict = getDictionary(locale);
  const article = await cmsPublicApi.getArticle(slug);

  if (!article) {
    notFound();
  }

  return (
    <div className="flex min-h-screen flex-col bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
      <LocaleHeader locale={locale} />
      <main id="main-content" className="flex-1">
        <SectionWrapper>
          <div className="mx-auto max-w-3xl">
            <Link
              href={localePath(locale, "/news")}
              className="inline-flex items-center gap-2 text-sm text-[var(--corp-primary,#34495e)] transition-colors hover:text-[var(--corp-accent-hover,#986347)] hover:underline"
            >
              <ArrowLeft className="h-4 w-4 rtl:rotate-180" aria-hidden="true" />
              <span>{dict.sections.newsTitle}</span>
            </Link>
            <h1 className="mt-6 text-3xl font-bold tracking-tight md:text-5xl">
              {pickLocalized(locale, article.titleEn, article.titleAr)}
            </h1>
            {article.authorName ? (
              <p className="mt-3 text-sm text-[var(--corp-secondary,#77838e)]">
                {article.authorName}
              </p>
            ) : null}
            <div className="mt-8">
              <RichTextRenderer
                html={pickLocalized(
                  locale,
                  article.contentEn || article.summaryEn,
                  article.contentAr || article.summaryAr,
                )}
              />
            </div>
          </div>
        </SectionWrapper>
      </main>
      <LocaleFooter locale={locale} />
    </div>
  );
}
