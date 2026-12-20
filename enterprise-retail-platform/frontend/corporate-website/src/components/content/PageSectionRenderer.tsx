"use client";

import React from "react";
import Link from "next/link";
import type {
  BusinessDivisionDto,
  CmsBrandDto,
  GovernanceDocumentDto,
  LeadershipProfileDto,
  NewsArticleDto,
  PageSectionDto,
} from "@/types/cms";
import dynamic from "next/dynamic";
import { pickLocalized } from "@/lib/cmsPublicApi";
import { RichTextRenderer } from "@/components/content/RichTextRenderer";
import { EmptyState } from "@/components/common/EmptyState";
import { Reveal } from "@/components/common/Reveal";
import { CmsImage } from "@/components/common/CmsImage";
import type { HeroSlide } from "@/components/hero/HeroSlider";
import { ArrowRight, Building2, FileText, Globe, Mail, MapPin, Phone, Sparkles } from "lucide-react";

const HeroSlider = dynamic(() =>
  import("@/components/hero/HeroSlider").then((mod) => mod.HeroSlider),
);

export interface PageSectionContext {
  locale: string;
  businesses?: BusinessDivisionDto[];
  brands?: CmsBrandDto[];
  news?: NewsArticleDto[];
  documents?: GovernanceDocumentDto[];
  leadership?: LeadershipProfileDto[];
}

interface PageSectionRendererProps {
  sections: PageSectionDto[];
  context: PageSectionContext;
}

function str(val: unknown): string {
  return typeof val === "string" ? val : "";
}

function arr(val: unknown): Array<Record<string, unknown>> {
  return Array.isArray(val) ? (val as Array<Record<string, unknown>>) : [];
}

export function PageSectionRenderer({ sections, context }: PageSectionRendererProps) {
  const { locale } = context;
  const visible = [...sections]
    .filter((s) => s.isVisible)
    .sort((a, b) => a.displayOrder - b.displayOrder);

  if (visible.length === 0) {
    return (
      <div className="mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:px-8">
        <EmptyState
          title={locale === "ar" ? "لا يوجد محتوى منشور بعد" : "No published sections yet"}
          description={
            locale === "ar"
              ? "قم بإضافة الأقسام ونشر هذه الصفحة من مركز إدارة المحتوى."
              : "Add and publish sections for this page from the CMS Command Centre."
          }
        />
      </div>
    );
  }

  return (
    <div className="space-y-0">
      {visible.map((section, idx) =>
        section.sectionType === "HERO" || section.sectionType === "HERO_SLIDER" || idx === 0 ? (
          <SingleSection key={section.id} section={section} context={context} />
        ) : (
          <Reveal key={section.id}>
            <SingleSection section={section} context={context} />
          </Reveal>
        ),
      )}
    </div>
  );
}

function SingleSection({
  section,
  context,
}: {
  section: PageSectionDto;
  context: PageSectionContext;
}) {
  const { locale } = context;
  const p =
    locale === "ar" && section.payloadAr && Object.keys(section.payloadAr).length > 0
      ? section.payloadAr
      : section.payloadEn ?? {};

  switch (section.sectionType) {
    case "HERO_SLIDER": {
      const rawSlides = arr(p.slides);
      const slides: HeroSlide[] = rawSlides
        .map((s) => ({
          heading: str(s.heading),
          supporting: str(s.supporting),
          ctaLabel: str(s.ctaLabel) || "Explore",
          ctaHref: str(s.ctaHref) || `/${locale}/business`,
          imageUrl: str(s.imageUrl),
        }))
        .filter((s) => s.heading.length > 0);
      return <HeroSlider slides={slides} />;
    }

    case "HERO": {
      const eyebrow = str(p.eyebrow);
      const title = str(p.title);
      const subtitle = str(p.subtitle);
      const primaryLabel = str(p.primaryCtaLabel);
      const primaryHref = str(p.primaryCtaHref) || `/${locale}/business`;
      const secondaryLabel = str(p.secondaryCtaLabel);
      const secondaryHref = str(p.secondaryCtaHref) || `/${locale}/contact`;
      const bgUrl = str(p.backgroundImageUrl);

      return (
        <section
          className="relative overflow-hidden bg-[var(--corp-dark-background,#17232d)] py-24 text-white"
          style={
            bgUrl
              ? {
                  backgroundImage: `linear-gradient(rgba(23,35,45,0.82), rgba(23,35,45,0.9)), url(${bgUrl})`,
                  backgroundSize: "cover",
                  backgroundPosition: "center",
                }
              : undefined
          }
        >
          <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
            {eyebrow && (
              <span className="inline-flex items-center gap-2 rounded-full border border-white/15 bg-white/10 px-3.5 py-1 text-sm font-semibold uppercase tracking-wider text-[var(--corp-accent,#b77d5b)]">
                <Sparkles className="h-3.5 w-3.5" />
                {eyebrow}
              </span>
            )}
            <h1 className="mt-5 max-w-4xl text-4xl font-bold tracking-tight sm:text-5xl lg:text-6xl">
              {title}
            </h1>
            {subtitle && (
              <p className="mt-5 max-w-2xl text-lg leading-relaxed text-slate-200">{subtitle}</p>
            )}
            {(primaryLabel || secondaryLabel) && (
              <div className="mt-8 flex flex-wrap gap-4">
                {primaryLabel && (
                  <Link
                    href={primaryHref}
                    className="inline-flex items-center gap-2 rounded-md bg-[var(--corp-accent,#b77d5b)] px-6 py-3 text-sm font-semibold text-[#17232d] transition-colors hover:bg-[var(--corp-accent-hover,#986347)]"
                  >
                    {primaryLabel}
                    <ArrowRight className="h-4 w-4 rtl:rotate-180" />
                  </Link>
                )}
                {secondaryLabel && (
                  <Link
                    href={secondaryHref}
                    className="inline-flex items-center gap-2 rounded-md border border-white/25 px-6 py-3 text-sm font-semibold text-white transition-colors hover:bg-white/10"
                  >
                    {secondaryLabel}
                  </Link>
                )}
              </div>
            )}
          </div>
        </section>
      );
    }

    case "RICH_TEXT":
    case "IMAGE_TEXT": {
      const title = str(p.title);
      const subtitle = str(p.subtitle);
      const body = str(p.body);
      const imageUrl = str(p.imageUrl);
      const pos = str(p.imagePosition) || str(p.layout) || "right";
      const imageFirst = pos === "left" || pos === "image-left" || pos === "image-top";

      return (
        <section className="mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:px-8">
          <div className={imageUrl ? "grid items-center gap-10 lg:grid-cols-2" : "max-w-4xl"}>
            {imageUrl && imageFirst && (
              <CmsImage
                src={imageUrl}
                alt={str(locale === "ar" ? p.imageAltAr : p.imageAltEn) || title}
                width={800}
                height={540}
                sizes="(max-width: 1024px) 100vw, 50vw"
                className="h-auto w-full rounded-2xl object-cover shadow-md"
              />
            )}
            <div>
              {title && (
                <h2 className="text-3xl font-bold text-[var(--corp-heading,#263442)]">{title}</h2>
              )}
              {subtitle && (
                <p className="mt-2 text-base text-[var(--corp-body,#59636d)]">{subtitle}</p>
              )}
              <RichTextRenderer html={body} className="mt-5" />
            </div>
            {imageUrl && !imageFirst && (
              <CmsImage
                src={imageUrl}
                alt={str(locale === "ar" ? p.imageAltAr : p.imageAltEn) || title}
                width={800}
                height={540}
                sizes="(max-width: 1024px) 100vw, 50vw"
                className="h-auto w-full rounded-2xl object-cover shadow-md"
              />
            )}
          </div>
        </section>
      );
    }

    case "FEATURE_GRID": {
      const title = str(p.title);
      const subtitle = str(p.subtitle);
      const items = arr(p.items);
      return (
        <section className="bg-[var(--corp-surface-alt,#f8f7f5)] py-16">
          <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
            {title && (
              <h2 className="text-3xl font-bold text-[var(--corp-heading,#263442)]">{title}</h2>
            )}
            {subtitle && (
              <p className="mt-2 max-w-2xl text-[var(--corp-body,#59636d)]">{subtitle}</p>
            )}
            <div className="mt-10 grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
              {items.map((item, idx) => (
                <div
                  key={idx}
                  className="rounded-2xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6 shadow-sm"
                >
                  <h3 className="text-lg font-semibold text-[var(--corp-heading,#263442)]">
                    {str(item.title)}
                  </h3>
                  <p className="mt-2 text-sm leading-relaxed text-[var(--corp-body,#59636d)]">
                    {str(item.description)}
                  </p>
                  {str(item.href) && (
                    <Link
                      href={str(item.href)}
                      className="mt-4 inline-flex items-center gap-1.5 text-sm font-semibold text-[var(--corp-accent,#b77d5b)]"
                    >
                      {locale === "ar" ? "استكشف" : "Explore"}
                      <ArrowRight className="h-4 w-4 rtl:rotate-180" />
                    </Link>
                  )}
                </div>
              ))}
            </div>
          </div>
        </section>
      );
    }

    case "BUSINESS_CARDS": {
      const title = str(p.title) || (locale === "ar" ? "قطاعات الأعمال" : "Business Divisions");
      const subtitle = str(p.subtitle);
      const limit = typeof p.limit === "number" ? p.limit : 6;
      const items = (context.businesses ?? []).slice(0, limit);

      return (
        <section className="mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:px-8">
          <div className="flex flex-wrap items-end justify-between gap-4">
            <div>
              <h2 className="text-3xl font-bold text-[var(--corp-heading,#263442)]">{title}</h2>
              {subtitle && <p className="mt-2 text-[var(--corp-body,#59636d)]">{subtitle}</p>}
            </div>
            <Link
              href={`/${locale}/business`}
              className="inline-flex items-center gap-1.5 text-sm font-semibold text-[var(--corp-accent,#b77d5b)]"
            >
              {str(p.ctaLabel) || (locale === "ar" ? "عرض الكل" : "View all divisions")}
              <ArrowRight className="h-4 w-4 rtl:rotate-180" />
            </Link>
          </div>
          {items.length === 0 ? (
            <EmptyState
              className="mt-8"
              icon={Building2}
              title={locale === "ar" ? "لا توجد قطاعات أعمال منشورة" : "No published businesses yet"}
              description={
                locale === "ar"
                  ? "ستظهر قطاعات الأعمال هنا فور نشرها من لوحة التحكم."
                  : "Published business divisions will appear here automatically."
              }
            />
          ) : (
            <div className="mt-8 grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
              {items.map((biz) => (
                <Link
                  key={biz.id}
                  href={`/${locale}/business/${biz.slug}`}
                  className="group rounded-2xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6 transition-all hover:border-[var(--corp-accent,#b77d5b)] hover:shadow-md"
                >
                  <h3 className="text-lg font-bold text-[var(--corp-heading,#263442)] group-hover:text-[var(--corp-accent,#b77d5b)]">
                    {pickLocalized(locale, biz.nameEn, biz.nameAr)}
                  </h3>
                  <p className="mt-2 text-sm text-[var(--corp-body,#59636d)]">
                    {pickLocalized(locale, biz.taglineEn, biz.taglineAr)}
                  </p>
                </Link>
              ))}
            </div>
          )}
        </section>
      );
    }

    case "BRAND_CARDS": {
      const title = str(p.title) || (locale === "ar" ? "محفظة العلامات التجارية" : "Brand Portfolio");
      const subtitle = str(p.subtitle);
      const limit = typeof p.limit === "number" ? p.limit : 8;
      const items = (context.brands ?? []).slice(0, limit);

      return (
        <section className="bg-[var(--corp-surface-alt,#f8f7f5)] py-16">
          <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
            <div className="flex flex-wrap items-end justify-between gap-4">
              <div>
                <h2 className="text-3xl font-bold text-[var(--corp-heading,#263442)]">{title}</h2>
                {subtitle && <p className="mt-2 text-[var(--corp-body,#59636d)]">{subtitle}</p>}
              </div>
              <Link
                href={`/${locale}/brands`}
                className="inline-flex items-center gap-1.5 text-sm font-semibold text-[var(--corp-accent,#b77d5b)]"
              >
                {str(p.ctaLabel) || (locale === "ar" ? "استعرض العلامات" : "Explore brands")}
                <ArrowRight className="h-4 w-4 rtl:rotate-180" />
              </Link>
            </div>
            {items.length === 0 ? (
              <EmptyState
                className="mt-8"
                icon={Globe}
                title={locale === "ar" ? "لا توجد علامات تجارية منشورة" : "No published brands yet"}
                description={
                  locale === "ar"
                    ? "ستظهر العلامات التجارية هنا فور نشرها."
                    : "Published portfolio brands will appear here."
                }
              />
            ) : (
              <div className="mt-8 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
                {items.map((brand) => (
                  <Link
                    key={brand.id}
                    href={`/${locale}/brands/${brand.slug}`}
                    className="rounded-2xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5 transition-all hover:border-[var(--corp-accent,#b77d5b)]"
                  >
                    {brand.logoUrl && (
                      <CmsImage
                        src={brand.logoUrl}
                        alt={pickLocalized(locale, brand.nameEn, brand.nameAr)}
                        width={160}
                        height={40}
                        className="mb-3 h-10 w-auto object-contain"
                      />
                    )}
                    <h3 className="font-semibold text-[var(--corp-heading,#263442)]">
                      {pickLocalized(locale, brand.nameEn, brand.nameAr)}
                    </h3>
                    <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
                      {pickLocalized(locale, brand.shortDescEn, brand.shortDescAr)}
                    </p>
                  </Link>
                ))}
              </div>
            )}
          </div>
        </section>
      );
    }

    case "STATISTICS": {
      const title = str(p.title);
      const items = arr(p.items);
      return (
        <section className="bg-[var(--corp-dark-background,#17232d)] py-16 text-white">
          <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
            {title && <h2 className="text-center text-3xl font-bold">{title}</h2>}
            <div className="mt-10 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
              {items.map((stat, idx) => (
                <div key={idx} className="rounded-2xl border border-white/10 bg-white/5 p-6 text-center">
                  <div className="text-3xl font-bold text-[var(--corp-accent,#b77d5b)]">
                    {str(stat.value)}
                    {str(stat.suffix)}
                  </div>
                  <div className="mt-2 text-sm text-slate-300">{str(stat.label)}</div>
                </div>
              ))}
            </div>
          </div>
        </section>
      );
    }

    case "TIMELINE": {
      const title = str(p.title);
      const items = arr(p.items);
      return (
        <section className="mx-auto max-w-5xl px-4 py-16 sm:px-6 lg:px-8">
          {title && (
            <h2 className="text-3xl font-bold text-[var(--corp-heading,#263442)]">{title}</h2>
          )}
          <div className="mt-8 space-y-6 border-s-2 border-[var(--corp-accent,#b77d5b)] ps-6">
            {items.map((item, idx) => (
              <div key={idx} className="relative">
                <span className="text-sm font-bold uppercase tracking-wider text-[var(--corp-accent,#b77d5b)]">
                  {str(item.year)}
                </span>
                <h3 className="mt-1 text-lg font-semibold text-[var(--corp-heading,#263442)]">
                  {str(item.title)}
                </h3>
                <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">{str(item.description)}</p>
              </div>
            ))}
          </div>
        </section>
      );
    }

    case "TESTIMONIALS": {
      const title = str(p.title);
      const items = arr(p.items);
      return (
        <section className="bg-[var(--corp-surface-alt,#f8f7f5)] py-16">
          <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
            {title && (
              <h2 className="text-3xl font-bold text-[var(--corp-heading,#263442)]">{title}</h2>
            )}
            <div className="mt-8 grid gap-6 md:grid-cols-3">
              {items.map((item, idx) => (
                <blockquote
                  key={idx}
                  className="rounded-2xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6"
                >
                  <p className="text-sm italic text-[var(--corp-body,#59636d)]">
                    &ldquo;{str(item.quote)}&rdquo;
                  </p>
                  <footer className="mt-4 text-sm font-semibold text-[var(--corp-heading,#263442)]">
                    {str(item.name)} {str(item.role) ? `— ${str(item.role)}` : ""}
                  </footer>
                </blockquote>
              ))}
            </div>
          </div>
        </section>
      );
    }

    case "GALLERY": {
      const title = str(p.title);
      const subtitle = str(p.subtitle);
      const items = arr(p.items);
      return (
        <section className="mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:px-8">
          {title && (
            <h2 className="text-3xl font-bold text-[var(--corp-heading,#263442)]">{title}</h2>
          )}
          {subtitle && <p className="mt-2 text-[var(--corp-body,#59636d)]">{subtitle}</p>}
          <div className="mt-8 grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
            {items.map((item, idx) => (
              <div
                key={idx}
                className="overflow-hidden rounded-2xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)]"
              >
                {str(item.imageUrl) && (
                  <div className="relative h-48 w-full overflow-hidden">
                    <CmsImage
                      src={str(item.imageUrl)}
                      alt={str(item.title)}
                      fill
                      sizes="(max-width: 640px) 100vw, (max-width: 1024px) 50vw, 33vw"
                      className="object-cover"
                    />
                  </div>
                )}
                <div className="p-5">
                  <h3 className="font-semibold text-[var(--corp-heading,#263442)]">
                    {str(item.title)}
                  </h3>
                  {str(item.description) && (
                    <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
                      {str(item.description)}
                    </p>
                  )}
                </div>
              </div>
            ))}
          </div>
        </section>
      );
    }

    case "VIDEO": {
      const title = str(p.title);
      const videoUrl = str(p.videoUrl);
      return (
        <section className="mx-auto max-w-5xl px-4 py-16 sm:px-6 lg:px-8">
          {title && (
            <h2 className="mb-6 text-3xl font-bold text-[var(--corp-heading,#263442)]">{title}</h2>
          )}
          {videoUrl && (
            <div className="aspect-video overflow-hidden rounded-2xl border border-[var(--corp-border,#e5e3df)] bg-black">
              <video controls poster={str(p.thumbnailUrl) || undefined} className="h-full w-full">
                <source src={videoUrl} />
              </video>
            </div>
          )}
        </section>
      );
    }

    case "NEWS_LISTING": {
      const title = str(p.title) || (locale === "ar" ? "الأخبار والرؤى" : "News & Insights");
      const limit = typeof p.limit === "number" ? p.limit : 3;
      const items = (context.news ?? []).slice(0, limit);
      return (
        <section className="mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:px-8">
          <div className="flex items-end justify-between">
            <h2 className="text-3xl font-bold text-[var(--corp-heading,#263442)]">{title}</h2>
            <Link
              href={`/${locale}/news`}
              className="inline-flex items-center gap-1.5 text-sm font-semibold text-[var(--corp-accent,#b77d5b)]"
            >
              {str(p.ctaLabel) || (locale === "ar" ? "جميع الأخبار" : "All news")}
              <ArrowRight className="h-4 w-4 rtl:rotate-180" />
            </Link>
          </div>
          {items.length === 0 ? (
            <EmptyState
              className="mt-8"
              title={locale === "ar" ? "لا توجد أخبار منشورة" : "No published news yet"}
              description={
                locale === "ar" ? "ستظهر المقالات المنشورة هنا." : "Published articles will appear here."
              }
            />
          ) : (
            <div className="mt-8 grid gap-6 md:grid-cols-3">
              {items.map((article) => (
                <Link
                  key={article.id}
                  href={`/${locale}/news/${article.slug}`}
                  className="rounded-2xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6 transition-all hover:border-[var(--corp-accent,#b77d5b)]"
                >
                  <h3 className="font-bold text-[var(--corp-heading,#263442)]">
                    {pickLocalized(locale, article.titleEn, article.titleAr)}
                  </h3>
                  <p className="mt-2 text-sm text-[var(--corp-body,#59636d)]">
                    {pickLocalized(locale, article.summaryEn, article.summaryAr)}
                  </p>
                </Link>
              ))}
            </div>
          )}
        </section>
      );
    }

    case "DOCUMENT_LIBRARY": {
      const title = str(p.title) || (locale === "ar" ? "الوثائق المؤسسية" : "Corporate Documents");
      const docs = context.documents ?? [];
      return (
        <section className="mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:px-8">
          <h2 className="text-3xl font-bold text-[var(--corp-heading,#263442)]">{title}</h2>
          {docs.length === 0 ? (
            <EmptyState
              className="mt-6"
              icon={FileText}
              title={locale === "ar" ? "لا توجد وثائق متاحة" : "No public documents yet"}
              description={
                locale === "ar"
                  ? "ستظهر تقارير الحوكمة والوثائق المنشورة هنا."
                  : "Published governance and corporate documents will appear here."
              }
            />
          ) : (
            <div className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
              {docs.map((doc) => (
                <a
                  key={doc.id}
                  href={doc.fileUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="flex items-start gap-3 rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-4 hover:border-[var(--corp-accent,#b77d5b)]"
                >
                  <FileText className="mt-0.5 h-5 w-5 shrink-0 text-[var(--corp-accent,#b77d5b)]" />
                  <div>
                    <div className="font-semibold text-[var(--corp-heading,#263442)]">
                      {pickLocalized(locale, doc.titleEn, doc.titleAr)}
                    </div>
                    <div className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
                      {doc.category} • {doc.fileType} • v{doc.version}
                    </div>
                  </div>
                </a>
              ))}
            </div>
          )}
        </section>
      );
    }

    case "LEADERSHIP_GRID": {
      const title = str(p.title) || (locale === "ar" ? "القيادة التنفيذية" : "Leadership");
      const limit = typeof p.limit === "number" ? p.limit : 4;
      const leaders = (context.leadership ?? []).slice(0, limit);
      return (
        <section className="mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:px-8">
          <h2 className="text-3xl font-bold text-[var(--corp-heading,#263442)]">{title}</h2>
          <div className="mt-8 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
            {leaders.map((leader) => (
              <div
                key={leader.id}
                className="rounded-2xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5"
              >
                {leader.photoUrl && (
                  <div className="relative mb-4 h-44 w-full overflow-hidden rounded-xl">
                    <CmsImage
                      src={leader.photoUrl}
                      alt={pickLocalized(locale, leader.fullNameEn, leader.fullNameAr)}
                      fill
                      sizes="(max-width: 640px) 100vw, (max-width: 1024px) 50vw, 25vw"
                      className="object-cover"
                    />
                  </div>
                )}
                <h3 className="font-bold text-[var(--corp-heading,#263442)]">
                  {pickLocalized(locale, leader.fullNameEn, leader.fullNameAr)}
                </h3>
                <p className="text-sm font-medium text-[var(--corp-accent,#b77d5b)]">
                  {pickLocalized(locale, leader.roleTitleEn, leader.roleTitleAr)}
                </p>
              </div>
            ))}
          </div>
        </section>
      );
    }

    case "CONTACT_SECTION": {
      const title = str(p.title) || (locale === "ar" ? "تواصل معنا" : "Contact Details");
      const items = arr(p.items);
      return (
        <section className="mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:px-8">
          <h2 className="text-3xl font-bold text-[var(--corp-heading,#263442)]">{title}</h2>
          <div className="mt-8 grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
            {items.map((item, idx) => (
              <div
                key={idx}
                className="flex items-start gap-3 rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5"
              >
                {str(item.type) === "email" ? (
                  <Mail className="h-5 w-5 text-[var(--corp-accent,#b77d5b)]" />
                ) : str(item.type) === "phone" ? (
                  <Phone className="h-5 w-5 text-[var(--corp-accent,#b77d5b)]" />
                ) : (
                  <MapPin className="h-5 w-5 text-[var(--corp-accent,#b77d5b)]" />
                )}
                <div>
                  <div className="text-sm font-semibold uppercase text-[var(--corp-body,#59636d)]">
                    {str(item.label) || str(item.type)}
                  </div>
                  <div className="mt-1 text-sm font-medium text-[var(--corp-heading,#263442)]">
                    {str(item.value)}
                  </div>
                </div>
              </div>
            ))}
          </div>
        </section>
      );
    }

    case "CTA":
    default: {
      const title = str(p.title);
      const body = str(p.subtitle) || str(p.body);
      const primaryLabel = str(p.primaryCtaLabel) || str(p.ctaLabel);
      const primaryHref = str(p.primaryCtaHref) || str(p.ctaHref) || `/${locale}/contact`;
      if (!title && !body) return null;
      return (
        <section className="bg-[var(--corp-primary,#34495e)] py-16 text-white">
          <div className="mx-auto flex max-w-7xl flex-col items-start justify-between gap-6 px-4 sm:flex-row sm:items-center sm:px-6 lg:px-8">
            <div>
              {title && <h2 className="text-2xl font-bold sm:text-3xl">{title}</h2>}
              {body && <p className="mt-2 max-w-2xl text-slate-200">{body}</p>}
            </div>
            {primaryLabel && (
              <Link
                href={primaryHref}
                className="inline-flex shrink-0 items-center gap-2 rounded-md bg-[var(--corp-accent,#b77d5b)] px-6 py-3 text-sm font-semibold text-[#17232d] transition-colors hover:bg-[var(--corp-accent-hover,#986347)]"
              >
                {primaryLabel}
                <ArrowRight className="h-4 w-4 rtl:rotate-180" />
              </Link>
            )}
          </div>
        </section>
      );
    }
  }
}
