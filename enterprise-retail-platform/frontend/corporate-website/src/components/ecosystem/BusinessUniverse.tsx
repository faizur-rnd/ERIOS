"use client";

import React, { useState } from "react";
import Link from "next/link";
import { Building2, ArrowRight, Globe2, LayoutGrid, Network, Send } from "lucide-react";
import { getDictionary, localePath, type Locale } from "@/lib/i18n";
import { pickLocalized } from "@/lib/cmsPublicApi";
import type { BusinessDivisionDto } from "@/types/cms";
import { GlassCard, GlassPanel } from "@/components/common/GlassPanel";
import { EmptyState } from "@/components/common/EmptyState";

interface BusinessUniverseProps {
  locale: Locale;
  businesses: BusinessDivisionDto[];
}

export function BusinessUniverse({ locale, businesses }: BusinessUniverseProps) {
  const dict = getDictionary(locale);
  const [mode, setMode] = useState<"visual" | "directory">("visual");
  const [selectedId, setSelectedId] = useState<string | null>(
    businesses[0]?.id ?? null,
  );

  const selected =
    businesses.find((b) => b.id === selectedId) ?? businesses[0] ?? null;

  if (businesses.length === 0) {
    return (
      <EmptyState
        icon={Network}
        title={dict.empty.businessesTitle}
        description={dict.empty.businessesDesc}
        actionLabel={dict.nav.admin}
        actionHref="/admin/businesses"
      />
    );
  }

  return (
    <div className="space-y-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="inline-flex rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-1">
          <button
            type="button"
            onClick={() => setMode("visual")}
            className={`inline-flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-medium transition-colors ${
              mode === "visual"
                ? "bg-[var(--corp-accent,#b77d5b)] text-[var(--corp-dark-background,#17232d)]"
                : "text-[var(--corp-body,#59636d)] hover:text-[var(--corp-heading,#263442)]"
            }`}
          >
            <Network className="h-4 w-4" aria-hidden="true" />
            <span>{dict.actions.visualMode}</span>
          </button>
          <button
            type="button"
            onClick={() => setMode("directory")}
            className={`inline-flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-medium transition-colors ${
              mode === "directory"
                ? "bg-[var(--corp-accent,#b77d5b)] text-[var(--corp-dark-background,#17232d)]"
                : "text-[var(--corp-body,#59636d)] hover:text-[var(--corp-heading,#263442)]"
            }`}
          >
            <LayoutGrid className="h-4 w-4" aria-hidden="true" />
            <span>{dict.actions.directoryMode}</span>
          </button>
        </div>
      </div>

      {mode === "visual" ? (
        <div className="grid gap-8 lg:grid-cols-[1.2fr_1fr] lg:items-start">
          <GlassPanel className="relative overflow-hidden p-6 md:p-8">
            <div className="flex flex-col items-center">
              <div className="flex h-24 w-24 flex-col items-center justify-center rounded-full border-2 border-[var(--corp-accent,#b77d5b)] bg-[var(--corp-deep-slate,#263746)] text-center text-white shadow-lg">
                <Globe2 className="h-6 w-6 text-[var(--corp-accent,#b77d5b)]" aria-hidden="true" />
                <span className="mt-1 text-sm font-semibold uppercase tracking-wider">
                  HQ
                </span>
              </div>

              <div
                aria-hidden="true"
                className="h-8 w-px bg-gradient-to-b from-[var(--corp-accent,#b77d5b)] to-[rgba(183,125,91,0.2)]"
              />

              <div className="grid w-full gap-4 sm:grid-cols-2">
                {businesses.map((biz) => {
                  const isActive = selected?.id === biz.id;
                  const name = pickLocalized(locale, biz.nameEn, biz.nameAr);
                  const tagline = pickLocalized(locale, biz.taglineEn, biz.taglineAr);
                  return (
                    <button
                      key={biz.id}
                      type="button"
                      onClick={() => setSelectedId(biz.id)}
                      className={`group relative rounded-xl border p-4 text-start transition-all ${
                        isActive
                          ? "border-[var(--corp-accent,#b77d5b)] bg-corp-accent-10 shadow-md"
                          : "border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] hover:border-corp-accent-50"
                      }`}
                    >
                      <div className="flex items-center justify-between gap-2">
                        <Building2
                          className={`h-5 w-5 ${
                            isActive
                              ? "text-[var(--corp-primary,#34495e)]"
                              : "text-[var(--corp-secondary,#77838e)]"
                          }`}
                          aria-hidden="true"
                        />
                        <span className="h-2 w-2 rounded-full bg-[var(--corp-accent,#b77d5b)]" />
                      </div>
                      <h3 className="mt-3 text-base font-semibold text-[var(--corp-heading,#263442)]">
                        {name}
                      </h3>
                      {tagline ? (
                        <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
                          {tagline}
                        </p>
                      ) : null}
                    </button>
                  );
                })}
              </div>
            </div>
          </GlassPanel>

          {selected ? (
            <GlassCard className="sticky top-24">
              <p className="text-sm font-semibold uppercase tracking-[.16em] text-[var(--corp-primary,#34495e)]">
                {dict.nav.business}
              </p>
              <h3 className="mt-2 text-2xl font-bold text-[var(--corp-heading,#263442)]">
                {pickLocalized(locale, selected.nameEn, selected.nameAr)}
              </h3>
              <p className="mt-3 text-sm leading-relaxed text-[var(--corp-body,#59636d)]">
                {pickLocalized(
                  locale,
                  selected.introEn || selected.overviewEn,
                  selected.introAr || selected.overviewAr,
                )}
              </p>

              <div className="mt-6 flex flex-wrap gap-3">
                <Link
                  href={localePath(locale, `/business/${selected.slug}`)}
                  className="inline-flex items-center gap-2 rounded-md bg-[var(--corp-accent,#b77d5b)] px-5 py-2.5 text-sm font-semibold text-[var(--corp-dark-background,#17232d)] transition-colors hover:bg-[var(--corp-accent-hover,#986347)]"
                >
                  <span>{dict.actions.exploreBusiness}</span>
                  <ArrowRight className="h-4 w-4 rtl:rotate-180" aria-hidden="true" />
                </Link>
                <Link
                  href={`${localePath(locale, "/contact")}?business=${selected.slug}`}
                  className="inline-flex items-center gap-2 rounded-md border border-[var(--corp-border,#e5e3df)] px-4 py-2.5 text-sm font-medium text-[var(--corp-heading,#263442)] transition-colors hover:border-[var(--corp-accent,#b77d5b)]"
                >
                  <Send className="h-4 w-4" aria-hidden="true" />
                  <span>{dict.actions.submitEnquiry}</span>
                </Link>
              </div>
            </GlassCard>
          ) : null}
        </div>
      ) : (
        <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
          {businesses.map((biz) => (
            <GlassCard key={biz.id} className="flex flex-col justify-between">
              <div>
                <h3 className="text-xl font-semibold text-[var(--corp-heading,#263442)]">
                  {pickLocalized(locale, biz.nameEn, biz.nameAr)}
                </h3>
                <p className="mt-2 text-sm text-[var(--corp-body,#59636d)]">
                  {pickLocalized(locale, biz.taglineEn, biz.taglineAr)}
                </p>
              </div>
              <Link
                href={localePath(locale, `/business/${biz.slug}`)}
                className="mt-6 inline-flex items-center gap-1.5 text-sm font-semibold text-[var(--corp-primary,#34495e)] transition-colors hover:text-[var(--corp-accent-hover,#986347)] hover:underline"
              >
                <span>{dict.actions.exploreBusiness}</span>
                <ArrowRight className="h-4 w-4 rtl:rotate-180" aria-hidden="true" />
              </Link>
            </GlassCard>
          ))}
        </div>
      )}
    </div>
  );
}
