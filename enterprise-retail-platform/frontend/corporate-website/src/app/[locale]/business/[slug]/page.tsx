import React from "react";
import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { ArrowLeft, Mail, MapPin, Phone, Send } from "lucide-react";
import { getDictionary, isValidLocale, localePath, type Locale } from "@/lib/i18n";
import { cmsPublicApi, pickLocalized } from "@/lib/cmsApi";
import { LocaleHeader } from "@/components/layout/LocaleHeader";
import { LocaleFooter } from "@/components/layout/LocaleFooter";
import { SectionWrapper } from "@/components/content/SectionWrapper";
import { GlassCard } from "@/components/common/GlassPanel";
import { EmptyState } from "@/components/common/EmptyState";

export const dynamic = "force-dynamic";

export async function generateMetadata({
  params,
}: {
  params: Promise<{ locale: string; slug: string }>;
}): Promise<Metadata> {
  const { locale: rawLocale, slug } = await params;
  const locale: Locale = isValidLocale(rawLocale) ? rawLocale : "en";
  const business = await cmsPublicApi.getBusiness(slug);
  if (!business) return {};

  const name = pickLocalized(locale, business.nameEn, business.nameAr);
  const tagline = pickLocalized(locale, business.taglineEn, business.taglineAr);
  const description = pickLocalized(locale, business.seoDescriptionEn, business.seoDescriptionAr) || tagline;
  const url = `/${locale}/business/${slug}`;

  const businessSchema = {
    "@context": "https://schema.org",
    "@type": "Organization",
    name,
    description,
    url: `https://gulfretail.ai${url}`,
    parentOrganization: {
      "@type": "Organization",
      name: "Retail Corp",
      url: "https://gulfretail.ai",
    },
    areaServed: "Worldwide",
    contactPoint: {
      "@type": "ContactPoint",
      telephone: business.contactPhone || "+971-4-420-0000",
      contactType: "customer service",
      availableLanguage: ["English", "Arabic"],
      email: business.contactEmail,
    },
  };

  return {
    title: name,
    description,
    alternates: {
      canonical: url,
      languages: {
        en: `/en/business/${slug}`,
        ar: `/ar/business/${slug}`,
      },
    },
    other: {
      "script:ld+json:business": JSON.stringify(businessSchema),
    },
  };
}

export default async function BusinessDetailPage({
  params,
}: {
  params: Promise<{ locale: string; slug: string }>;
}) {
  const { locale: rawLocale, slug } = await params;
  const locale: Locale = isValidLocale(rawLocale) ? rawLocale : "en";
  const dict = getDictionary(locale);
  const business = await cmsPublicApi.getBusiness(slug);

  if (!business) {
    notFound();
  }

  const [locations, capabilities, services, brands, relatedNews] = await Promise.all([
    cmsPublicApi.getBusinessLocations(slug),
    cmsPublicApi.getBusinessCapabilities(slug),
    cmsPublicApi.getBusinessServices(slug),
    cmsPublicApi.getBusinessBrands(slug),
    cmsPublicApi.getBusinessNews(slug),
  ]);
  const name = pickLocalized(locale, business.nameEn, business.nameAr);
  const tagline = pickLocalized(locale, business.taglineEn, business.taglineAr);
  const overview = pickLocalized(
    locale,
    business.overviewEn || business.introEn,
    business.overviewAr || business.introAr,
  );

  return (
    <div className="flex min-h-screen flex-col bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
      <LocaleHeader locale={locale} />
      <main id="main-content" className="flex-1">
        <section className="corp-hero-backdrop py-16 text-white md:py-24">
          <div className="container">
            <Link
              href={localePath(locale, "/business")}
              className="inline-flex items-center gap-2 text-sm text-white/80 hover:text-[var(--corp-accent-light,#e9dad0)]"
            >
              <ArrowLeft className="h-4 w-4 rtl:rotate-180" aria-hidden="true" />
              <span>{dict.sections.businessesTitle}</span>
            </Link>
            <h1 className="typo-page-title mt-6 tracking-tight">
              {name}
            </h1>
            {tagline ? (
              <p className="typo-body mt-4 max-w-2xl text-white/85">{tagline}</p>
            ) : null}
          </div>
        </section>

        <SectionWrapper>
          <div className="grid gap-10 lg:grid-cols-[1.4fr_0.8fr]">
            <div className="space-y-8">
              <div>
                <h2 className="typo-subheading font-bold">{dict.sections.overviewTitle}</h2>
                <p className="typo-body typo-prose mt-4 whitespace-pre-line text-[var(--corp-body,#59636d)]">
                  {overview}
                </p>
              </div>

              <div>
                <h2 className="text-2xl font-bold">{dict.sections.gccTitle}</h2>
                <div className="mt-4">
                  {locations.length === 0 ? (
                    <EmptyState
                      icon={MapPin}
                      title={dict.empty.locationsTitle}
                      description={dict.empty.locationsDesc}
                    />
                  ) : (
                    <div className="grid gap-4 sm:grid-cols-2">
                      {locations.map((loc) => (
                        <GlassCard key={loc.id}>
                          <h3 className="font-semibold">
                            {pickLocalized(locale, loc.nameEn, loc.nameAr)}
                          </h3>
                          <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
                            {loc.city},{" "}
                            {pickLocalized(locale, loc.countryNameEn, loc.countryNameAr)}
                          </p>
                        </GlassCard>
                      ))}
                    </div>
                  )}
                </div>
              </div>

              {capabilities.length > 0 && (
                <div>
                  <h2 className="text-2xl font-bold">
                    {locale === "ar" ? "القدرات التشغيلية" : "Capabilities"}
                  </h2>
                  <div className="mt-4 grid gap-4 sm:grid-cols-2">
                    {capabilities.map((cap) => (
                      <GlassCard key={cap.id}>
                        <h3 className="font-semibold">
                          {pickLocalized(locale, cap.titleEn, cap.titleAr)}
                        </h3>
                        <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
                          {pickLocalized(locale, cap.descriptionEn, cap.descriptionAr)}
                        </p>
                      </GlassCard>
                    ))}
                  </div>
                </div>
              )}

              {services.length > 0 && (
                <div>
                  <h2 className="text-2xl font-bold">
                    {locale === "ar" ? "الخدمات" : "Services"}
                  </h2>
                  <div className="mt-4 grid gap-4 sm:grid-cols-2">
                    {services.map((srv) => (
                      <GlassCard key={srv.id}>
                        <h3 className="font-semibold">
                          {pickLocalized(locale, srv.titleEn, srv.titleAr)}
                        </h3>
                        <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
                          {pickLocalized(locale, srv.descriptionEn, srv.descriptionAr)}
                        </p>
                      </GlassCard>
                    ))}
                  </div>
                </div>
              )}

              {brands.length > 0 && (
                <div>
                  <h2 className="text-2xl font-bold">{dict.sections.brandsTitle}</h2>
                  <div className="mt-4 grid gap-4 sm:grid-cols-2">
                    {brands.map((brand) => (
                      <Link
                        key={brand.id}
                        href={localePath(locale, `/brands/${brand.slug}`)}
                        className="rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-4 hover:border-[var(--corp-accent,#b77d5b)]"
                      >
                        <h3 className="font-semibold">
                          {pickLocalized(locale, brand.nameEn, brand.nameAr)}
                        </h3>
                        <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
                          {pickLocalized(locale, brand.shortDescEn, brand.shortDescAr)}
                        </p>
                      </Link>
                    ))}
                  </div>
                </div>
              )}

              {relatedNews.length > 0 && (
                <div>
                  <h2 className="text-2xl font-bold">{dict.sections.newsTitle}</h2>
                  <div className="mt-4 space-y-3">
                    {relatedNews.map((article) => (
                      <Link
                        key={article.id}
                        href={localePath(locale, `/news/${article.slug}`)}
                        className="block rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-4 hover:border-[var(--corp-accent,#b77d5b)]"
                      >
                        <h3 className="font-semibold">
                          {pickLocalized(locale, article.titleEn, article.titleAr)}
                        </h3>
                        <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
                          {pickLocalized(locale, article.summaryEn, article.summaryAr)}
                        </p>
                      </Link>
                    ))}
                  </div>
                </div>
              )}
            </div>

            <aside>
              <GlassCard>
                <h3 className="text-lg font-semibold">{dict.nav.contact}</h3>
                <div className="mt-4 space-y-3 text-sm text-[var(--corp-body,#59636d)]">
                  {business.contactEmail ? (
                    <p className="flex items-center gap-2">
                      <Mail className="h-4 w-4 text-[var(--corp-primary,#34495e)]" aria-hidden="true" />
                      <span>{business.contactEmail}</span>
                    </p>
                  ) : null}
                  {business.contactPhone ? (
                    <p className="flex items-center gap-2">
                      <Phone className="h-4 w-4 text-[var(--corp-primary,#34495e)]" aria-hidden="true" />
                      <span dir="ltr">{business.contactPhone}</span>
                    </p>
                  ) : null}
                </div>
                <Link
                  href={`${localePath(locale, "/contact")}?business=${business.slug}`}
                  className="mt-6 inline-flex w-full items-center justify-center gap-2 rounded-md bg-[var(--corp-accent,#b77d5b)] px-4 py-2.5 text-sm font-semibold text-[var(--corp-dark-background,#17232d)] hover:bg-[var(--corp-accent-hover,#986347)]"
                >
                  <Send className="h-4 w-4" aria-hidden="true" />
                  <span>{dict.actions.submitEnquiry}</span>
                </Link>
              </GlassCard>
            </aside>
          </div>
        </SectionWrapper>
      </main>
      <LocaleFooter locale={locale} />
    </div>
  );
}
