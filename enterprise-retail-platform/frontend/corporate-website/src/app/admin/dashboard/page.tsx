"use client";

import React, { useEffect, useState } from "react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type { CmsDashboardStatsDto } from "@/types/cms";
import { LoadingSkeleton } from "@/components/common/LoadingSkeleton";
import { EmptyState } from "@/components/common/EmptyState";
import { LayoutDashboard } from "lucide-react";

const STAT_LABELS: { key: keyof CmsDashboardStatsDto; label: string }[] = [
  { key: "totalBusinesses", label: "Total Businesses" },
  { key: "publishedBusinesses", label: "Published Businesses" },
  { key: "totalBrands", label: "Total Brands" },
  { key: "publishedBrands", label: "Published Brands" },
  { key: "corporatePages", label: "Corporate Pages" },
  { key: "newsArticles", label: "News Articles" },
  { key: "activeVacancies", label: "Active Vacancies" },
  { key: "pendingEnquiries", label: "Pending Enquiries" },
  { key: "draftContent", label: "Draft Content" },
  { key: "scheduledPublications", label: "Scheduled Publications" },
];

export default function AdminDashboardPage() {
  const [stats, setStats] = useState<CmsDashboardStatsDto | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    cmsAdminApi.getDashboard().then((data) => {
      setStats(data);
      setLoading(false);
    });
  }, []);

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">
          Command Centre Dashboard
        </h1>
        <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
          Live operational counts from the backend database. No simulated metrics.
        </p>
      </div>

      {loading ? (
        <LoadingSkeleton cards={6} />
      ) : !stats ? (
        <EmptyState
          icon={LayoutDashboard}
          title="Backend CMS API unavailable or requires Keycloak authentication"
          description="Connect an authenticated Keycloak session and ensure the Spring Boot backend is running on port 8080 to view live CMS counts."
        />
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
          {STAT_LABELS.map((item) => (
            <div
              key={item.key}
              className="rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5"
            >
              <p className="text-sm font-medium text-[var(--corp-secondary,#77838e)]">
                {item.label}
              </p>
              <p className="mt-2 text-3xl font-bold text-[var(--corp-heading,#263442)]">
                {stats[item.key]}
              </p>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
