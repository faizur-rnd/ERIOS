"use client";

import React, { useEffect, useMemo, useState } from "react";
import Link from "next/link";
import { Calendar as CalendarIcon, Clock, ExternalLink, FileText, Newspaper } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type { CorporatePageDto, NewsArticleDto } from "@/types/cms";
import { EmptyState } from "@/components/common/EmptyState";
import { LoadingSkeleton } from "@/components/common/LoadingSkeleton";

interface ScheduledItem {
  id: string;
  kind: "PAGE" | "NEWS";
  title: string;
  slug: string;
  status: string;
  scheduledAt?: string;
  publishedAt?: string;
  editHref: string;
}

export default function AdminScheduleCalendarPage() {
  const [pages, setPages] = useState<CorporatePageDto[]>([]);
  const [news, setNews] = useState<NewsArticleDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [filter, setFilter] = useState<"ALL" | "SCHEDULED" | "PUBLISHED">("SCHEDULED");

  useEffect(() => {
    Promise.all([cmsAdminApi.listPages(), cmsAdminApi.listNews()]).then(
      ([p, n]) => {
        setPages(p);
        setNews(n);
        setLoading(false);
      },
    );
  }, []);

  const items = useMemo<ScheduledItem[]>(() => {
    const pageItems: ScheduledItem[] = pages.map((p) => ({
      id: p.id,
      kind: "PAGE",
      title: p.titleEn,
      slug: p.slug,
      status: p.publishingStatus,
      scheduledAt: p.scheduledAt,
      publishedAt: p.publishedAt,
      editHref: `/admin/pages/${p.id}/builder`,
    }));

    const newsItems: ScheduledItem[] = news.map((n) => ({
      id: n.id,
      kind: "NEWS",
      title: n.titleEn,
      slug: n.slug,
      status: n.publishingStatus,
      scheduledAt: n.scheduledAt,
      publishedAt: n.publishedAt,
      editHref: `/admin/news`,
    }));

    return [...pageItems, ...newsItems]
      .filter((item) => {
        if (filter === "SCHEDULED") return item.status === "SCHEDULED";
        if (filter === "PUBLISHED") return item.status === "PUBLISHED";
        return item.status === "SCHEDULED" || item.status === "PUBLISHED";
      })
      .sort((a, b) => {
        const da = new Date(a.scheduledAt || a.publishedAt || 0).getTime();
        const db = new Date(b.scheduledAt || b.publishedAt || 0).getTime();
        return da - db;
      });
  }, [pages, news, filter]);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold">Publication Schedule Calendar</h1>
          <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
            Track upcoming scheduled publications and recent live releases across pages and news.
          </p>
        </div>

        <div className="flex items-center gap-2 rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-1">
          {(["SCHEDULED", "PUBLISHED", "ALL"] as const).map((tab) => (
            <button
              key={tab}
              type="button"
              onClick={() => setFilter(tab)}
              className={`rounded-md px-3 py-1.5 text-xs font-semibold transition-colors ${
                filter === tab
                  ? "bg-[var(--corp-deep-slate,#263746)] text-white"
                  : "text-[var(--corp-secondary,#77838e)] hover:text-[var(--corp-heading,#263442)]"
              }`}
            >
              {tab === "ALL" ? "All Releases" : tab === "SCHEDULED" ? "Scheduled" : "Published"}
            </button>
          ))}
        </div>
      </div>

      {loading ? (
        <LoadingSkeleton cards={4} />
      ) : items.length === 0 ? (
        <EmptyState
          icon={CalendarIcon}
          title={filter === "SCHEDULED" ? "No scheduled publications" : "No releases found"}
          description="Schedule a corporate page or news article from its editor to see it appear on the timeline."
        />
      ) : (
        <div className="space-y-3">
          {items.map((item) => {
            const targetDate = item.scheduledAt || item.publishedAt;
            const dateLabel = targetDate
              ? new Date(targetDate).toLocaleString(undefined, {
                  dateStyle: "medium",
                  timeStyle: "short",
                })
              : "Unscheduled";

            return (
              <div
                key={`${item.kind}-${item.id}`}
                className="flex flex-wrap items-center justify-between gap-4 rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-4"
              >
                <div className="flex items-start gap-3">
                  <div className="grid h-10 w-10 shrink-0 place-items-center rounded-lg bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-deep-slate,#263746)]">
                    {item.kind === "PAGE" ? (
                      <FileText className="h-5 w-5" aria-hidden="true" />
                    ) : (
                      <Newspaper className="h-5 w-5" aria-hidden="true" />
                    )}
                  </div>
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="font-semibold text-[var(--corp-heading,#263442)]">
                        {item.title}
                      </span>
                      <span
                        className={`rounded-full px-2 py-0.5 text-[11px] font-semibold ${
                          item.status === "SCHEDULED"
                            ? "bg-corp-warning-10 text-corp-status-warning"
                            : "bg-corp-success-10 text-corp-status-success"
                        }`}
                      >
                        {item.status}
                      </span>
                    </div>
                    <div className="mt-1 flex items-center gap-3 text-xs text-[var(--corp-secondary,#77838e)]">
                      <span>/{item.slug}</span>
                      <span className="inline-flex items-center gap-1">
                        <Clock className="h-3.5 w-3.5" aria-hidden="true" />
                        {dateLabel}
                      </span>
                    </div>
                  </div>
                </div>

                <Link
                  href={item.editHref}
                  className="inline-flex items-center gap-1.5 rounded-lg border border-[var(--corp-border,#e5e3df)] px-3 py-1.5 text-xs font-medium text-[var(--corp-heading,#263442)] hover:border-[var(--corp-accent,#b77d5b)]"
                >
                  Open Editor
                  <ExternalLink className="h-3.5 w-3.5" aria-hidden="true" />
                </Link>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
