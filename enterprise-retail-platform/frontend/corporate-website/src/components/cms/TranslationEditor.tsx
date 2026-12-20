"use client";

import React, { useEffect, useState } from "react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type { TranslationItemDto, TranslationStatus } from "@/types/cms";
import { LoadingSkeleton } from "@/components/common/LoadingSkeleton";
import { EmptyState } from "@/components/common/EmptyState";
import { Globe } from "lucide-react";

export function TranslationEditor() {
  const [items, setItems] = useState<TranslationItemDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [filterType, setFilterType] = useState<string>("ALL");
  const [filterStatus, setFilterStatus] = useState<string>("ALL");

  const load = async () => {
    setLoading(true);
    const data = await cmsAdminApi.getTranslationStatus();
    setItems(data);
    setLoading(false);
  };

  useEffect(() => {
    load();
  }, []);

  const updateStatus = async (item: TranslationItemDto, status: TranslationStatus) => {
    await cmsAdminApi.updateTranslationStatus(item.entityType, item.entityId, status);
    setItems((prev) =>
      prev.map((x) => (x.entityId === item.entityId ? { ...x, translationStatusAr: status } : x)),
    );
  };

  const filtered = items.filter((item) => {
    if (filterType !== "ALL" && item.entityType !== filterType) return false;
    if (filterStatus !== "ALL" && item.translationStatusAr !== filterStatus) return false;
    return true;
  });

  const completedCount = items.filter((i) => i.translationStatusAr === "COMPLETED").length;
  const pct = items.length > 0 ? Math.round((completedCount / items.length) * 100) : 0;

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-4 rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5">
        <div>
          <p className="text-sm font-semibold uppercase tracking-wider text-[var(--corp-secondary,#77838e)]">
            Arabic (ar) Completeness
          </p>
          <p className="mt-1 text-2xl font-bold">
            {pct}% ({completedCount} / {items.length})
          </p>
        </div>
        <div className="flex flex-wrap gap-3">
          <select
            value={filterType}
            onChange={(e) => setFilterType(e.target.value)}
            className="rounded-md border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
          >
            <option value="ALL">All Entity Types</option>
            <option value="CORPORATE_PAGE">Corporate Pages</option>
            <option value="BUSINESS_DIVISION">Businesses</option>
            <option value="CMS_BRAND">Brands</option>
            <option value="NEWS_ARTICLE">News Articles</option>
          </select>
          <select
            value={filterStatus}
            onChange={(e) => setFilterStatus(e.target.value)}
            className="rounded-md border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
          >
            <option value="ALL">All Statuses</option>
            <option value="NOT_STARTED">Not Started</option>
            <option value="IN_PROGRESS">In Progress</option>
            <option value="COMPLETED">Completed</option>
          </select>
        </div>
      </div>

      {loading ? (
        <LoadingSkeleton cards={3} />
      ) : filtered.length === 0 ? (
        <EmptyState
          icon={Globe}
          title="No translatable items match"
          description="Create pages, businesses, brands, or news articles to manage their Arabic translations."
        />
      ) : (
        <div className="overflow-x-auto rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)]">
          <table className="w-full text-start text-sm">
            <thead className="border-b border-[var(--corp-border,#e5e3df)] text-sm uppercase text-[var(--corp-secondary,#77838e)]">
              <tr>
                <th className="px-4 py-3">Type</th>
                <th className="px-4 py-3">English (en)</th>
                <th className="px-4 py-3">Arabic (ar)</th>
                <th className="px-4 py-3">Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[var(--corp-border,#e5e3df)]">
              {filtered.map((item) => (
                <tr key={`${item.entityType}-${item.entityId}`}>
                  <td className="px-4 py-3 text-sm font-semibold">{item.entityType}</td>
                  <td className="px-4 py-3 font-medium">{item.titleEn}</td>
                  <td className="px-4 py-3" dir="rtl">
                    {item.titleAr || <span className="text-sm italic text-corp-status-warning">Pending</span>}
                  </td>
                  <td className="px-4 py-3">
                    <select
                      value={item.translationStatusAr}
                      onChange={(e) =>
                        updateStatus(item, e.target.value as TranslationStatus)
                      }
                      className="rounded border border-[var(--corp-border,#e5e3df)] bg-transparent px-2 py-1 text-sm"
                    >
                      <option value="NOT_STARTED">NOT_STARTED</option>
                      <option value="IN_PROGRESS">IN_PROGRESS</option>
                      <option value="COMPLETED">COMPLETED</option>
                    </select>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
