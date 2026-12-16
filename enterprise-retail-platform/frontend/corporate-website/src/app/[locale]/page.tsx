import React from "react";
import type { Metadata } from "next";
import { draftMode } from "next/headers";
import Link from "next/link";
import {
  ArrowRight,
  Award,
  Briefcase,
  Building2,
  Compass,
  FileText,
  Gem,
  Globe2,
  Handshake,
  Layers,
  Leaf,
  Newspaper,
  ShieldCheck,
  Target,
  Users,
} from "lucide-react";
import {
  getDictionary,
  isValidLocale,
  localePath,
  type Locale,
} from "@/lib/i18n";
import { cmsPublicApi, pickLocalized } from "@/lib/cmsApi";
import { LocaleHeader } from "@/components/layout/LocaleHeader";
import { LocaleFooter } from "@/components/layout/LocaleFooter";
import { SectionWrapper } from "@/components/content/SectionWrapper";
import { PageSectionRenderer } from "@/components/content/PageSectionRenderer";
import { LiveContentRefresh } from "@/components/content/LiveContentRefresh";
import { BusinessUniverse } from "@/components/ecosystem/BusinessUniverse";
import { GCCExplorer } from "@/components/regional/GCCExplorer";
import { GlassCard, GlassFeatureCard, GlassPanel } from "@/components/common/GlassPanel";
import { Reveal } from "@/components/common/Reveal";
import { EmptyState } from "@/components/common/EmptyState";

export const dynamic = "force-dynamic";

export async function generateMetadata({
  params,
}: {
  params: Promise<{ locale: string }>;
}): Promise<Metadata> {
  const { locale: rawLocale } = await params;
  const locale: Locale = isValidLocale(rawLocale) ? rawLocale : "en";
  const dict = getDictionary(locale);
  const homePageData = await cmsPublicApi.getPage("home");
  const page = homePageData?.page;

  const title =
    (page && pickLocalized(locale, page.seoTitleEn || page.titleEn, page.seoTitleAr || page.titleAr)) ||
    `${dict.hero.title} | ${dict.brandName}`;
  const description =
    (page && pickLocalized(locale, page.seoDescriptionEn || page.subtitleEn, page.seoDescriptionAr || page.subtitleAr)) ||
    dict.positioningTagline;

  const siteUrl = process.env.NEXT_PUBLIC_SITE_URL || "https://gulfretail.ai";

  const organizationSchema = {
    "@context": "https://schema.org",
    "@type": "Organization",
    name: "Retail Corp",
    url: siteUrl,
    logo: `${siteUrl}/images/logo.svg`,
  };

  const websiteSchema = {
    "@context": "https://schema.org",
    "@type": "WebSite",
    name: "Retail Corp",
    url: siteUrl,
    potentialAction: {
      "@type": "SearchAction",
      target: {
        "@type": "EntryPoint",
        urlTemplate: `${siteUrl}/${locale}/search?q={search_term_string}`,
      },
      "query-input": "required name=search_term_string",
    },
  };

  return {
    title,
    description,
    openGraph: page?.ogImageUrl
      ? { title, description, images: [{ url: page.ogImageUrl }] }
      : { title, description },
    robots: page && page.isIndexable === false ? { index: false, follow: false } : undefined,
    alternates: {
      canonical: page?.canonicalUrl || `/${locale}`,
      languages: { en: "/en", ar: "/ar" },
    },
    other: {
      "script:ld+json:organization": JSON.stringify(organizationSchema),
      "script:ld+json:website": JSON.stringify(websiteSchema),
    },
  };
}

export default async function LocalizedHomePage({
  params,
}: {
  params: Promise<{ locale: string }>;
}) {
  const { locale: rawLocale } = await params;
  const locale: Locale = isValidLocale(rawLocale) ? rawLocale : "en";
  const dict = getDictionary(locale);
  const isDraft = (await draftMode()).isEnabled;

  const [
    homePageData,
    companyProfile,
    enabledModules,
    businesses,
    brands,
    locations,
    leadership,
    initiatives,
    resources,
    news,
    careers,
  ] = await Promise.all([
    isDraft ? cmsPublicApi.previewPage("home") : cmsPublicApi.getPage("home"),
    cmsPublicApi.getCompanyProfile(),
    cmsPublicApi.getEnabledModules(),
    cmsPublicApi.listBusinesses(),
    cmsPublicApi.listBrands(),
    cmsPublicApi.listLocations(),
    cmsPublicApi.listLeadership(),
    cmsPublicApi.listInitiatives(),
    cmsPublicApi.listResources(),
    cmsPublicApi.listNews(),
    cmsPublicApi.listCareers(),
  ]);

  if (homePageData && homePageData.sections.length > 0) {
    return (
      <>
        <div className="flex min-h-screen flex-col bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
          <LiveContentRefresh isDraftMode={isDraft} currentPath={`/${locale}`} />
          <LocaleHeader locale={locale} enabledModules={enabledModules} />
          <main id="main-content" className="flex-1">
            <PageSectionRenderer
              sections={homePageData.sections}
              context={{
                locale,
                businesses,
                brands,
                news,
                documents: resources,
                leadership,
              }}
            />
          </main>
          <LocaleFooter locale={locale} enabledModules={enabledModules} />
        </div>
      </>
    );
  }

  const cmsValues = Array.isArray(companyProfile?.valuesJson)
    ? companyProfile.valuesJson
        .map((v) => ({
          title: pickLocalized(
            locale,
            typeof v.titleEn === "string" ? v.titleEn : typeof v.title === "string" ? v.title : "",
            typeof v.titleAr === "string" ? v.titleAr : "",
          ),
          desc: pickLocalized(
            locale,
            typeof v.descriptionEn === "string"
              ? v.descriptionEn
              : typeof v.desc === "string"
                ? v.desc
                : "",
            typeof v.descriptionAr === "string" ? v.descriptionAr : "",
          ),
        }))
        .filter((v) => v.title.length > 0)
    : [];

  const coreValues =
    cmsValues.length > 0
      ? cmsValues
      : locale === "ar"
        ? [
            { title: "النزاهة", desc: "الالتزام بأعلى معايير الشفافية والحوكمة المؤسسية." },
            { title: "التميز", desc: "تقديم جودة مستدامة عبر جميع قطاعات الأعمال." },
            { title: "الابتكار", desc: "تطوير حلول رقمية وتشغيلية تواكب المستقبل." },
            { title: "المسؤولية", desc: "خلق قيمة طويلة الأمد للشركاء والمجتمعات." },
          ]
        : [
            { title: "Integrity", desc: "Upholding transparent corporate governance and ethical conduct." },
            { title: "Excellence", desc: "Delivering disciplined operational quality across divisions." },
            { title: "Innovation", desc: "Advancing modern capabilities designed for regional growth." },
            { title: "Responsibility", desc: "Creating enduring value for stakeholders and communities." },
          ];

  return (
    <div className="flex min-h-screen flex-col bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
        <LocaleHeader locale={locale} transparent enabledModules={enabledModules} />
        <main id="main-content" className="-mt-[4.25rem] flex-1">
        {/* 1. Corporate Hero Experience */}
        <section className="corp-hero-backdrop relative overflow-hidden pb-20 pt-32 text-white md:pb-28 md:pt-40">
          <div className="container relative z-10 grid gap-12 lg:grid-cols-[1.2fr_0.8fr] lg:items-center">
            <div>
              <p className="text-sm font-semibold uppercase tracking-[.22em] text-[var(--corp-accent-light,#e9dad0)]">
                {dict.hero.eyebrow}
              </p>
              <h1 className="typo-hero mt-4 tracking-tight">
                {dict.hero.title}
              </h1>
              <p className="typo-body mt-5 max-w-2xl text-white/85">
                {dict.hero.subtitle}
              </p>
              <div className="mt-8 flex flex-wrap gap-4">
                <a
                  href="#business-universe"
                  className="inline-flex items-center gap-2 rounded-md bg-[var(--corp-accent,#b77d5b)] px-6 py-3 text-base font-semibold text-[var(--corp-dark-background,#17232d)] transition-colors hover:bg-[var(--corp-accent-hover,#986347)]"
                >
                  <span>{dict.hero.primaryCta}</span>
                  <ArrowRight className="h-4 w-4 rtl:rotate-180" aria-hidden="true" />
                </a>
                <Link
                  href={localePath(locale, "/partnerships")}
                  className="inline-flex items-center gap-2 rounded-md border border-white/25 px-6 py-3 text-base font-semibold text-white transition-colors hover:border-[var(--corp-accent,#b77d5b)] hover:text-[var(--corp-accent-light,#e9dad0)]"
                >
                  <span>{dict.hero.secondaryCta}</span>
                </Link>
              </div>
            </div>

            <GlassPanel variant="dark" className="p-6 md:p-8">
              <p className="text-sm font-semibold uppercase tracking-[.18em] text-[var(--corp-accent-light,#e9dad0)]">
                {dict.positioningLabel}
              </p>
              <div className="mt-5 grid grid-cols-2 gap-4">
                <div className="rounded-xl border border-white/10 bg-white/5 p-4">
                  <Building2 className="h-5 w-5 text-[var(--corp-accent-light,#e9dad0)]" aria-hidden="true" />
                  <p className="mt-2 text-2xl font-bold">{businesses.length}</p>
                  <p className="text-sm text-white/80">{dict.nav.business}</p>
                </div>
                <div className="rounded-xl border border-white/10 bg-white/5 p-4">
                  <Award className="h-5 w-5 text-[var(--corp-accent-light,#e9dad0)]" aria-hidden="true" />
                  <p className="mt-2 text-2xl font-bold">{brands.length}</p>
                  <p className="text-sm text-white/80">{dict.nav.brands}</p>
                </div>
                <div className="rounded-xl border border-white/10 bg-white/5 p-4">
                  <Globe2 className="h-5 w-5 text-[var(--corp-accent-light,#e9dad0)]" aria-hidden="true" />
                  <p className="mt-2 text-2xl font-bold">{locations.length}</p>
                  <p className="text-sm text-white/80">{dict.nav.gccPresence}</p>
                </div>
                <div className="rounded-xl border border-white/10 bg-white/5 p-4">
                  <Briefcase className="h-5 w-5 text-[var(--corp-accent-light,#e9dad0)]" aria-hidden="true" />
                  <p className="mt-2 text-2xl font-bold">{careers.length}</p>
                  <p className="text-sm text-white/80">{dict.nav.careers}</p>
                </div>
              </div>
            </GlassPanel>
          </div>
        </section>

        {/* 2 & 3. Company Introduction & Organisation Overview */}
        <SectionWrapper>
          <Reveal>
            <div className="grid gap-10 lg:grid-cols-[0.9fr_1.1fr] lg:items-start">
              <div>
                <p className="text-sm font-semibold uppercase tracking-[.2em] text-[var(--corp-primary,#34495e)]">
                  {dict.sections.introEyebrow}
                </p>
                <h2 className="typo-section mt-3 tracking-tight">
                  {dict.sections.introTitle}
                </h2>
              </div>
              <div>
                <p className="typo-body typo-prose text-[var(--corp-body,#59636d)]">
                  {dict.sections.introBody}
                </p>
                <div className="mt-6 flex flex-wrap gap-3">
                  <Link
                    href={localePath(locale, "/company")}
                    className="inline-flex items-center gap-2 rounded-md bg-[var(--corp-accent,#b77d5b)] px-5 py-2.5 text-base font-semibold text-[var(--corp-dark-background,#17232d)] hover:bg-[var(--corp-accent-hover,#986347)]"
                  >
                    <span>{dict.actions.discoverMore}</span>
                    <ArrowRight className="h-4 w-4 rtl:rotate-180" aria-hidden="true" />
                  </Link>
                </div>
              </div>
            </div>
          </Reveal>
        </SectionWrapper>

        {/* 4 & 5. Interactive Business Universe */}
        <div id="business-universe">
          <SectionWrapper bg="surface">
            <Reveal>
              <div className="mb-10 max-w-3xl">
                <p className="text-sm font-semibold uppercase tracking-[.2em] text-[var(--corp-primary,#34495e)]">
                  {dict.nav.business}
                </p>
                <h2 className="typo-section mt-2 tracking-tight">
                  {dict.sections.universeTitle}
                </h2>
                <p className="typo-body typo-prose mt-3 text-[var(--corp-body,#59636d)]">
                  {dict.sections.universeSubtitle}
                </p>
              </div>
              <BusinessUniverse locale={locale} businesses={businesses} />
            </Reveal>
          </SectionWrapper>
        </div>

        {/* 6. Brand Portfolio */}
        <SectionWrapper>
          <Reveal>
            <div className="mb-10 flex flex-wrap items-end justify-between gap-4">
              <div className="max-w-2xl">
                <p className="text-sm font-semibold uppercase tracking-[.2em] text-[var(--corp-primary,#34495e)]">
                  {dict.nav.brands}
                </p>
                <h2 className="typo-section mt-2 tracking-tight">
                  {dict.sections.brandsTitle}
                </h2>
                <p className="typo-body typo-prose mt-3 text-[var(--corp-body,#59636d)]">
                  {dict.sections.brandsSubtitle}
                </p>
              </div>
              <Link
                href={localePath(locale, "/brands")}
                className="inline-flex items-center gap-1.5 text-sm font-semibold text-[var(--corp-primary,#34495e)] transition-colors hover:text-[var(--corp-accent-hover,#986347)] hover:underline"
              >
                <span>{dict.actions.viewAll}</span>
                <ArrowRight className="h-4 w-4 rtl:rotate-180" aria-hidden="true" />
              </Link>
            </div>
            {brands.length === 0 ? (
              <EmptyState
                icon={Award}
                title={dict.empty.brandsTitle}
                description={dict.empty.brandsDesc}
                actionLabel={dict.nav.admin}
                actionHref="/admin/brands"
              />
            ) : (
              <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
                {brands.slice(0, 6).map((brand) => (
                  <GlassCard key={brand.id}>
                    <h3 className="text-lg font-semibold">
                      {pickLocalized(locale, brand.nameEn, brand.nameAr)}
                    </h3>
                    <p className="mt-2 text-sm text-[var(--corp-body,#59636d)]">
                      {pickLocalized(locale, brand.shortDescEn, brand.shortDescAr)}
                    </p>
                    <Link
                      href={localePath(locale, `/brands/${brand.slug}`)}
                      className="mt-4 inline-flex items-center gap-1.5 text-sm font-semibold text-[var(--corp-primary,#34495e)] transition-colors hover:text-[var(--corp-accent-hover,#986347)] hover:underline"
                    >
                      <span>{dict.actions.exploreBrand}</span>
                      <ArrowRight className="h-4 w-4 rtl:rotate-180" aria-hidden="true" />
                    </Link>
                  </GlassCard>
                ))}
              </div>
            )}
          </Reveal>
        </SectionWrapper>

        {/* 7. GCC Regional Footprint */}
        <SectionWrapper bg="muted">
          <Reveal>
            <div className="mb-10 max-w-3xl">
              <p className="text-sm font-semibold uppercase tracking-[.2em] text-[var(--corp-primary,#34495e)]">
                {dict.nav.gccPresence}
              </p>
              <h2 className="mt-2 text-3xl font-bold tracking-tight md:text-4xl">
                {dict.sections.gccTitle}
              </h2>
              <p className="mt-3 text-[var(--corp-body,#59636d)]">
                {dict.sections.gccSubtitle}
              </p>
            </div>
            <GCCExplorer locale={locale} locations={locations} />
          </Reveal>
        </SectionWrapper>

        {/* 8, 9 & 10. Vision, Mission & Core Values */}
        <SectionWrapper>
          <Reveal>
            <div className="mb-10 max-w-2xl">
              <h2 className="text-3xl font-bold tracking-tight md:text-4xl">
                {dict.sections.visionTitle} &amp; {dict.sections.valuesTitle}
              </h2>
            </div>
            <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-4">
              {coreValues.map((val, idx) => {
                const icons = [ShieldCheck, Target, Compass, Gem];
                const IconComp = icons[idx % icons.length];
                return (
                  <GlassFeatureCard
                    key={val.title}
                    icon={<IconComp className="h-5 w-5" aria-hidden="true" />}
                    title={val.title}
                    description={val.desc}
                  />
                );
              })}
            </div>
          </Reveal>
        </SectionWrapper>

        {/* 11, 12, 13 & 14. Leadership, Culture, Sustainability, Intelligence */}
        <SectionWrapper bg="muted">
          <Reveal>
            <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-4">
              <GlassCard>
                <Users className="h-6 w-6 text-[var(--corp-primary,#34495e)]" aria-hidden="true" />
                <h3 className="mt-4 text-lg font-semibold">
                  {dict.sections.leadershipTitle}
                </h3>
                <p className="mt-2 text-sm text-[var(--corp-body,#59636d)]">
                  {leadership.length > 0
                    ? `${leadership.length} published profiles`
                    : dict.empty.leadershipDesc}
                </p>
                <Link
                  href={localePath(locale, "/company/leadership")}
                  className="mt-4 inline-flex items-center gap-1 text-sm font-semibold text-[var(--corp-primary,#34495e)] transition-colors hover:text-[var(--corp-accent-hover,#986347)] hover:underline"
                >
                  <span>{dict.actions.discoverMore}</span>
                  <ArrowRight className="h-4 w-4 rtl:rotate-180" aria-hidden="true" />
                </Link>
              </GlassCard>

              <GlassCard>
                <Layers className="h-6 w-6 text-[var(--corp-primary,#34495e)]" aria-hidden="true" />
                <h3 className="mt-4 text-lg font-semibold">
                  {dict.sections.cultureTitle}
                </h3>
                <p className="mt-2 text-sm text-[var(--corp-body,#59636d)]">
                  {dict.sections.cultureSubtitle}
                </p>
                <Link
                  href={localePath(locale, "/company/culture")}
                  className="mt-4 inline-flex items-center gap-1 text-sm font-semibold text-[var(--corp-primary,#34495e)] transition-colors hover:text-[var(--corp-accent-hover,#986347)] hover:underline"
                >
                  <span>{dict.actions.discoverMore}</span>
                  <ArrowRight className="h-4 w-4 rtl:rotate-180" aria-hidden="true" />
                </Link>
              </GlassCard>

              <GlassCard>
                <Leaf className="h-6 w-6 text-[var(--corp-primary,#34495e)]" aria-hidden="true" />
                <h3 className="mt-4 text-lg font-semibold">
                  {dict.sections.sustainabilityTitle}
                </h3>
                <p className="mt-2 text-sm text-[var(--corp-body,#59636d)]">
                  {initiatives.length > 0
                    ? `${initiatives.length} published initiatives`
                    : dict.empty.sustainabilityDesc}
                </p>
                <Link
                  href={localePath(locale, "/sustainability")}
                  className="mt-4 inline-flex items-center gap-1 text-sm font-semibold text-[var(--corp-primary,#34495e)] transition-colors hover:text-[var(--corp-accent-hover,#986347)] hover:underline"
                >
                  <span>{dict.actions.discoverMore}</span>
                  <ArrowRight className="h-4 w-4 rtl:rotate-180" aria-hidden="true" />
                </Link>
              </GlassCard>

              <GlassCard>
                <FileText className="h-6 w-6 text-[var(--corp-primary,#34495e)]" aria-hidden="true" />
                <h3 className="mt-4 text-lg font-semibold">
                  {dict.sections.resourcesTitle}
                </h3>
                <p className="mt-2 text-sm text-[var(--corp-body,#59636d)]">
                  {resources.length > 0
                    ? `${resources.length} public documents`
                    : dict.empty.resourcesDesc}
                </p>
                <Link
                  href={localePath(locale, "/corporate-resources")}
                  className="mt-4 inline-flex items-center gap-1 text-sm font-semibold text-[var(--corp-primary,#34495e)] transition-colors hover:text-[var(--corp-accent-hover,#986347)] hover:underline"
                >
                  <span>{dict.actions.viewAll}</span>
                  <ArrowRight className="h-4 w-4 rtl:rotate-180" aria-hidden="true" />
                </Link>
              </GlassCard>
            </div>
          </Reveal>
        </SectionWrapper>

        {/* 15 & 16. News & Careers */}
        <SectionWrapper bg="surface">
          <Reveal>
            <div className="grid gap-10 lg:grid-cols-2">
              <div>
                <div className="flex items-center justify-between gap-4">
                  <h2 className="text-2xl font-bold">{dict.sections.newsTitle}</h2>
                  <Link
                    href={localePath(locale, "/news")}
                    className="text-sm font-semibold text-[var(--corp-primary,#34495e)] transition-colors hover:text-[var(--corp-accent-hover,#986347)] hover:underline"
                  >
                    {dict.actions.viewAll}
                  </Link>
                </div>
                <div className="mt-6 space-y-4">
                  {news.length === 0 ? (
                    <EmptyState
                      icon={Newspaper}
                      title={dict.empty.newsTitle}
                      description={dict.empty.newsDesc}
                    />
                  ) : (
                    news.slice(0, 3).map((item) => (
                      <GlassCard key={item.id}>
                        <h3 className="font-semibold">
                          {pickLocalized(locale, item.titleEn, item.titleAr)}
                        </h3>
                        <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
                          {pickLocalized(locale, item.summaryEn, item.summaryAr)}
                        </p>
                      </GlassCard>
                    ))
                  )}
                </div>
              </div>

              <div>
                <div className="flex items-center justify-between gap-4">
                  <h2 className="text-2xl font-bold">{dict.sections.careersTitle}</h2>
                  <Link
                    href={localePath(locale, "/careers")}
                    className="text-sm font-semibold text-[var(--corp-primary,#34495e)] transition-colors hover:text-[var(--corp-accent-hover,#986347)] hover:underline"
                  >
                    {dict.actions.viewAll}
                  </Link>
                </div>
                <div className="mt-6 space-y-4">
                  {careers.length === 0 ? (
                    <EmptyState
                      icon={Briefcase}
                      title={dict.empty.careersTitle}
                      description={dict.empty.careersDesc}
                    />
                  ) : (
                    careers.slice(0, 3).map((job) => (
                      <GlassCard key={job.id}>
                        <h3 className="font-semibold">
                          {pickLocalized(locale, job.titleEn, job.titleAr)}
                        </h3>
                        <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
                          {job.department} —{" "}
                          {pickLocalized(locale, job.locationEn, job.locationAr)}
                        </p>
                      </GlassCard>
                    ))
                  )}
                </div>
              </div>
            </div>
          </Reveal>
        </SectionWrapper>

        {/* 17. Partnership & Enquiry CTA */}
        <SectionWrapper bg="primary">
          <div className="mx-auto max-w-3xl text-center">
            <Handshake className="mx-auto h-10 w-10 text-[var(--corp-primary,#34495e)]" aria-hidden="true" />
            <h2 className="mt-4 text-3xl font-bold tracking-tight text-white md:text-4xl">
              {dict.sections.enquiryTitle}
            </h2>
            <p className="mt-4 text-lg text-white/75">
              {dict.sections.enquirySubtitle}
            </p>
            <div className="mt-8 flex flex-wrap justify-center gap-4">
              <Link
                href={localePath(locale, "/contact")}
                className="inline-flex items-center gap-2 rounded-md bg-[var(--corp-accent,#b77d5b)] px-6 py-3 text-sm font-semibold text-[var(--corp-dark-background,#17232d)] hover:bg-[var(--corp-accent-hover,#986347)]"
              >
                <span>{dict.actions.submitEnquiry}</span>
                <ArrowRight className="h-4 w-4 rtl:rotate-180" aria-hidden="true" />
              </Link>
              <Link
                href={localePath(locale, "/partnerships")}
                className="inline-flex items-center gap-2 rounded-md border border-white/25 px-6 py-3 text-sm font-semibold text-white hover:border-[var(--corp-accent,#b77d5b)]"
              >
                <span>{dict.nav.partnerships}</span>
              </Link>
            </div>
          </div>
        </SectionWrapper>
      </main>

      <LocaleFooter locale={locale} enabledModules={enabledModules} />
    </div>
  );
}
