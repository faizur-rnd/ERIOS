"use client";

import React, { useEffect, useState } from "react";
import Link from "next/link";
import { FileEdit, Plus, Trash2 } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type { CorporatePageDto } from "@/types/cms";
import { EmptyState } from "@/components/common/EmptyState";
import { LoadingSkeleton } from "@/components/common/LoadingSkeleton";

export default function AdminPagesListPage() {
  const [pages, setPages] = useState<CorporatePageDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [showCreate, setShowCreate] = useState(false);
  const [slug, setSlug] = useState("");
  const [titleEn, setTitleEn] = useState("");
  const [titleAr, setTitleAr] = useState("");
  const [pageType, setPageType] = useState("STANDARD");

  const load = async () => {
    setLoading(true);
    setPages(await cmsAdminApi.listPages());
    setLoading(false);
  };

  useEffect(() => {
    load();
  }, []);

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!slug.trim() || !titleEn.trim()) return;
    await cmsAdminApi.createPage({
      slug: slug.trim().toLowerCase(),
      titleEn: titleEn.trim(),
      titleAr: titleAr.trim() || undefined,
      pageType,
      isIndexable: true,
    });
    setSlug("");
    setTitleEn("");
    setTitleAr("");
    setShowCreate(false);
    await load();
  };

  const handleDelete = async (id: string) => {
    await cmsAdminApi.deletePage(id);
    setPages((prev) => prev.filter((p) => p.id !== id));
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold">Corporate Pages</h1>
          <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
            Manage CMS corporate pages, SEO metadata, and open the visual Section Builder.
          </p>
        </div>
        <button
          type="button"
          onClick={() => setShowCreate((v) => !v)}
          className="inline-flex items-center gap-2 rounded-md bg-[var(--corp-accent,#b77d5b)] px-4 py-2 text-sm font-semibold text-[#17232d]"
        >
          <Plus className="h-4 w-4" />
          New Page
        </button>
      </div>

      {showCreate && (
        <form
          onSubmit={handleCreate}
          className="rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5 space-y-4"
        >
          <div className="grid gap-3 sm:grid-cols-4">
            <input
              required
              placeholder="Slug (e.g. home, company)"
              value={slug}
              onChange={(e) => setSlug(e.target.value)}
              className="rounded-md border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
            />
            <input
              required
              placeholder="Title (EN)"
              value={titleEn}
              onChange={(e) => setTitleEn(e.target.value)}
              className="rounded-md border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
            />
            <input
              dir="rtl"
              placeholder="Title (AR)"
              value={titleAr}
              onChange={(e) => setTitleAr(e.target.value)}
              className="rounded-md border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
            />
            <select
              value={pageType}
              onChange={(e) => setPageType(e.target.value)}
              className="rounded-md border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
            >
              <option value="STANDARD">STANDARD</option>
              <option value="HOME">HOME</option>
              <option value="LANDING">LANDING</option>
            </select>
          </div>
          <button
            type="submit"
            className="rounded-md bg-[var(--corp-primary,#34495e)] px-4 py-2 text-sm font-semibold text-white"
          >
            Create Draft Page
          </button>
        </form>
      )}

      {loading ? (
        <LoadingSkeleton cards={3} />
      ) : pages.length === 0 ? (
        <EmptyState
          title="No corporate pages yet"
          description="Create your first corporate page (such as 'home' or 'company') and build its sections."
        />
      ) : (
        <div className="overflow-x-auto rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)]">
          <table className="w-full text-start text-sm">
            <thead className="border-b border-[var(--corp-border,#e5e3df)] text-sm uppercase text-[var(--corp-secondary,#77838e)]">
              <tr>
                <th className="px-4 py-3">Title</th>
                <th className="px-4 py-3">Slug</th>
                <th className="px-4 py-3">Type</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3">AR Translation</th>
                <th className="px-4 py-3 text-end">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[var(--corp-border,#e5e3df)]">
              {pages.map((p) => (
                <tr key={p.id}>
                  <td className="px-4 py-3 font-medium">{p.titleEn}</td>
                  <td className="px-4 py-3 font-mono text-sm">/{p.slug}</td>
                  <td className="px-4 py-3 text-sm">{p.pageType}</td>
                  <td className="px-4 py-3 text-sm font-semibold">{p.publishingStatus}</td>
                  <td className="px-4 py-3 text-sm">{p.translationStatusAr}</td>
                  <td className="px-4 py-3 text-end">
                    <div className="inline-flex items-center gap-2">
                      <Link
                        href={`/admin/pages/${p.id}/builder`}
                        className="inline-flex items-center gap-1 rounded-md bg-[var(--corp-accent-15,#f3ece7)] px-2.5 py-1 text-sm font-semibold text-[var(--corp-heading,#263442)]"
                      >
                        <FileEdit className="h-3.5 w-3.5" />
                        Builder
                      </Link>
                      <button
                        type="button"
                        onClick={() => handleDelete(p.id)}
                        className="rounded p-1 text-corp-status-error hover:bg-corp-error-10"
                        title="Delete page"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    </div>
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
