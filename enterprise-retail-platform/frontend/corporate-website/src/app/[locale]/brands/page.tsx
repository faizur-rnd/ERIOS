import React from "react";
import Link from "next/link";
import { ArrowRight, Award, ExternalLink } from "lucide-react";
import { getDictionary, isValidLocale, localePath, type Locale } from "@/lib/i18n";
import { cmsPublicApi, pickLocalized } from "@/lib/cmsApi";
import { LocaleHeader } from "@/components/layout/LocaleHeader";
import { LocaleFooter } from "@/components/layout/LocaleFooter";
import { SectionWrapper } from "@/components/content/SectionWrapper";
import { GlassCard } from "@/components/common/GlassPanel";
import { EmptyState } from "@/components/common/EmptyState";

export const dynamic = "force-dynamic";

export default async function BrandsPage({
  params,
}: {
  params: Promise<{ locale: string }>;
}) {
  const { locale: rawLocale } = await params;
  const locale: Locale = isValidLocale(rawLocale) ? rawLocale : "en";
  const dict = getDictionary(locale);
  const brands = await cmsPublicApi.listBrands();

  return (
    <div className="flex min-h-screen flex-col bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
      <LocaleHeader locale={locale} />
      <main id="main-content" className="flex-1">
        <SectionWrapper bg="surface">
          <div className="mb-10 max-w-3xl">
            <p className="text-sm font-semibold uppercase tracking-[.2em] text-[var(--corp-primary,#34495e)]">
              {dict.nav.brands}
            </p>
            <h1 className="mt-2 text-3xl font-bold tracking-tight md:text-5xl">
              {dict.sections.brandsTitle}
            </h1>
            <p className="mt-4 text-lg text-[var(--corp-body,#59636d)]">
              {dict.sections.brandsSubtitle}
            </p>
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
              {brands.map((brand) => (
                <GlassCard key={brand.id} className="flex flex-col justify-between">
                  <div>
                    <h2 className="text-xl font-semibold">
                      {pickLocalized(locale, brand.nameEn, brand.nameAr)}
                    </h2>
                    <p className="mt-2 text-sm text-[var(--corp-body,#59636d)]">
                      {pickLocalized(
                        locale,
                        brand.shortDescEn || brand.descriptionEn,
                        brand.shortDescAr || brand.descriptionAr,
                      )}
                    </p>
                  </div>
                  <div className="mt-6 flex items-center justify-between gap-4">
                    <Link
                      href={localePath(locale, `/brands/${brand.slug}`)}
                      className="inline-flex items-center gap-1.5 text-sm font-semibold text-[var(--corp-primary,#34495e)] transition-colors hover:text-[var(--corp-accent-hover,#986347)] hover:underline"
                    >
                      <span>{dict.actions.exploreBrand}</span>
                      <ArrowRight className="h-4 w-4 rtl:rotate-180" aria-hidden="true" />
                    </Link>
                    {brand.websiteUrl ? (
                      <a
                        href={brand.websiteUrl}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="inline-flex items-center gap-1 text-sm text-[var(--corp-secondary,#77838e)] hover:text-[var(--corp-accent-hover,#986347)]"
                      >
                        <ExternalLink className="h-3.5 w-3.5" aria-hidden="true" />
                      </a>
                    ) : null}
                  </div>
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
