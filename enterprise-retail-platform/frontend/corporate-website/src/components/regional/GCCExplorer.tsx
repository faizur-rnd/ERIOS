"use client";

import React, { useMemo, useState } from "react";
import { MapPin, Building2, Phone, Mail } from "lucide-react";
import { getDictionary, type Locale } from "@/lib/i18n";
import { pickLocalized } from "@/lib/cmsPublicApi";
import type { BusinessLocationDto } from "@/types/cms";
import { GlassCard } from "@/components/common/GlassPanel";
import { EmptyState } from "@/components/common/EmptyState";

const GCC_COUNTRIES = ["SA", "AE", "QA", "KW", "BH", "OM"] as const;
type GccCode = (typeof GCC_COUNTRIES)[number];

interface GCCExplorerProps {
  locale: Locale;
  locations: BusinessLocationDto[];
}

export function GCCExplorer({ locale, locations }: GCCExplorerProps) {
  const dict = getDictionary(locale);
  const [selectedCountry, setSelectedCountry] = useState<GccCode | "ALL">("ALL");

  const filtered = useMemo(() => {
    if (selectedCountry === "ALL") return locations;
    return locations.filter((l) => l.countryCode.toUpperCase() === selectedCountry);
  }, [locations, selectedCountry]);

  const countsByCountry = useMemo(() => {
    const map: Record<string, number> = {};
    for (const loc of locations) {
      const code = loc.countryCode.toUpperCase();
      map[code] = (map[code] || 0) + 1;
    }
    return map;
  }, [locations]);

  return (
    <div className="space-y-8">
      <div className="flex flex-wrap gap-2.5">
        <button
          type="button"
          onClick={() => setSelectedCountry("ALL")}
          className={`rounded-full border px-4 py-2 text-sm font-medium transition-colors ${
            selectedCountry === "ALL"
              ? "border-[var(--corp-accent,#b77d5b)] bg-[var(--corp-accent,#b77d5b)] text-[var(--corp-dark-background,#17232d)]"
              : "border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] text-[var(--corp-body,#59636d)] hover:border-[var(--corp-accent,#b77d5b)]"
          }`}
        >
          {locale === "ar" ? "جميع دول الخليج" : "All GCC"} ({locations.length})
        </button>
        {GCC_COUNTRIES.map((code) => {
          const count = countsByCountry[code] || 0;
          const active = selectedCountry === code;
          return (
            <button
              key={code}
              type="button"
              onClick={() => setSelectedCountry(code)}
              className={`rounded-full border px-4 py-2 text-sm font-medium transition-colors ${
                active
                  ? "border-[var(--corp-accent,#b77d5b)] bg-[var(--corp-accent,#b77d5b)] text-[var(--corp-dark-background,#17232d)]"
                  : "border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] text-[var(--corp-body,#59636d)] hover:border-[var(--corp-accent,#b77d5b)]"
              }`}
            >
              {dict.gccCountries[code]} ({count})
            </button>
          );
        })}
      </div>

      {filtered.length === 0 ? (
        <EmptyState
          icon={MapPin}
          title={dict.empty.locationsTitle}
          description={dict.empty.locationsDesc}
        />
      ) : (
        <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
          {filtered.map((loc) => (
            <GlassCard key={loc.id}>
              <div className="flex items-start justify-between gap-2">
                <span className="inline-flex items-center gap-1.5 rounded-full bg-corp-accent-15 px-3 py-1 text-sm font-semibold text-[var(--corp-primary,#34495e)] dark:text-[var(--corp-accent-light,#e9dad0)]">
                  <MapPin className="h-3.5 w-3.5" aria-hidden="true" />
                  {pickLocalized(locale, loc.countryNameEn, loc.countryNameAr)} — {loc.city}
                </span>
                <span className="text-sm font-medium text-[var(--corp-secondary,#77838e)]">
                  {loc.locationCategory}
                </span>
              </div>
              <h3 className="mt-4 text-lg font-semibold text-[var(--corp-heading,#263442)]">
                {pickLocalized(locale, loc.nameEn, loc.nameAr)}
              </h3>
              {loc.addressEn || loc.addressAr ? (
                <p className="mt-2 text-sm text-[var(--corp-body,#59636d)]">
                  {pickLocalized(locale, loc.addressEn, loc.addressAr)}
                </p>
              ) : null}
              <div className="mt-4 space-y-1.5 border-t border-[var(--corp-border,#e5e3df)] pt-4 text-sm text-[var(--corp-body,#59636d)]">
                {loc.phone ? (
                  <p className="flex items-center gap-2">
                    <Phone className="h-3.5 w-3.5 text-[var(--corp-primary,#34495e)]" aria-hidden="true" />
                    <span dir="ltr">{loc.phone}</span>
                  </p>
                ) : null}
                {loc.email ? (
                  <p className="flex items-center gap-2">
                    <Mail className="h-3.5 w-3.5 text-[var(--corp-primary,#34495e)]" aria-hidden="true" />
                    <span>{loc.email}</span>
                  </p>
                ) : null}
                <p className="flex items-center gap-2 text-[var(--corp-secondary,#77838e)]">
                  <Building2 className="h-3.5 w-3.5" aria-hidden="true" />
                  <span>{loc.countryCode}</span>
                </p>
              </div>
            </GlassCard>
          ))}
        </div>
      )}
    </div>
  );
}
