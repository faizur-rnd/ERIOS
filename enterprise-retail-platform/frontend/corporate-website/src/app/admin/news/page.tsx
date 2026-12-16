"use client";

import React, { useEffect, useState } from "react";
import { Newspaper, Plus, Send, Trash2 } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type { NewsArticleDto } from "@/types/cms";
import { EmptyState } from "@/components/common/EmptyState";
import { LoadingSkeleton } from "@/components/common/LoadingSkeleton";

export default function AdminNewsPage() {
  const [articles, setArticles] = useState<NewsArticleDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [slug, setSlug] = useState("");
  const [titleEn, setTitleEn] = useState("");
  const [titleAr, setTitleAr] = useState("");
  const [summaryEn, setSummaryEn] = useState("");

  const load = async () => {
    setLoading(true);
    setArticles(await cmsAdminApi.listNews());
    setLoading(false);
  };

  useEffect(() => {
    load();
  }, []);

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await cmsAdminApi.createNews({ slug, titleEn, titleAr, summaryEn });
      setSlug("");
      setTitleEn("");
      setTitleAr("");
      setSummaryEn("");
      await load();
    } finally {
      setSaving(false);
    }
  };

  const publish = async (id: string) => {
    await cmsAdminApi.publishNews(id);
    await load();
  };

  const remove = async (id: string) => {
    await cmsAdminApi.deleteNews(id);
    await load();
  };

  return (
    <div className="space-y-8">
      <div>
        <h1 className="text-2xl font-bold">News &amp; Insights Management</h1>
        <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
          Author, review, schedule, and publish corporate announcements and articles.
        </p>
      </div>

      <form
        onSubmit={handleCreate}
        className="grid gap-4 rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6 md:grid-cols-5"
      >
        <input
          type="text"
          required
          placeholder="Slug"
          value={slug}
          onChange={(e) => setSlug(e.target.value)}
          className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
        />
        <input
          type="text"
          required
          placeholder="Title (EN)"
          value={titleEn}
          onChange={(e) => setTitleEn(e.target.value)}
          className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
        />
        <input
          type="text"
          dir="rtl"
          placeholder="العنوان (AR)"
          value={titleAr}
          onChange={(e) => setTitleAr(e.target.value)}
          className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
        />
        <input
          type="text"
          placeholder="Summary (EN)"
          value={summaryEn}
          onChange={(e) => setSummaryEn(e.target.value)}
          className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
        />
        <button
          type="submit"
          disabled={saving}
          className="inline-flex items-center justify-center gap-2 rounded-lg bg-[var(--corp-accent,#b77d5b)] px-4 py-2 text-sm font-semibold text-[var(--corp-deep-slate,#263746)]"
        >
          <Plus className="h-4 w-4" aria-hidden="true" />
          <span>{saving ? "Saving..." : "Create Draft"}</span>
        </button>
      </form>

      {loading ? (
        <LoadingSkeleton cards={3} />
      ) : articles.length === 0 ? (
        <EmptyState
          icon={Newspaper}
          title="No articles yet"
          description="Create your first article above. Drafts follow the Draft → Review → Approved → Published lifecycle."
        />
      ) : (
        <div className="space-y-4">
          {articles.map((article) => (
            <div
              key={article.id}
              className="rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5"
            >
              <div className="flex flex-wrap items-center justify-between gap-4">
                <div>
                  <h2 className="font-semibold">{article.titleEn}</h2>
                  <p className="font-mono text-sm text-[var(--corp-secondary,#77838e)]">
                    /{article.slug}
                  </p>
                </div>
                <div className="flex items-center gap-3">
                  <span className="rounded-full bg-corp-accent-15 px-2 py-0.5 text-sm">
                    {article.publishingStatus}
                  </span>
                  {article.publishingStatus !== "PUBLISHED" && (
                    <button
                      onClick={() => publish(article.id)}
                      className="inline-flex items-center gap-1 rounded-lg border border-[var(--corp-border,#e5e3df)] px-3 py-1.5 text-sm font-medium"
                    >
                      <Send className="h-3.5 w-3.5" aria-hidden="true" />
                      Publish
                    </button>
                  )}
                  <button
                    onClick={() => remove(article.id)}
                    aria-label="Delete article"
                    className="inline-flex items-center gap-1 rounded-lg border border-[var(--corp-border,#e5e3df)] px-3 py-1.5 text-sm font-medium"
                  >
                    <Trash2 className="h-3.5 w-3.5" aria-hidden="true" />
                  </button>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
