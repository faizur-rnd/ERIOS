"use client";

import React, { useEffect, useState } from "react";
import { FileText, Plus, Trash2 } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type { GovernanceDocumentDto } from "@/types/cms";
import { EmptyState } from "@/components/common/EmptyState";
import { LoadingSkeleton } from "@/components/common/LoadingSkeleton";

export default function AdminResourcesPage() {
  const [resources, setResources] = useState<GovernanceDocumentDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [titleEn, setTitleEn] = useState("");
  const [titleAr, setTitleAr] = useState("");
  const [category, setCategory] = useState("");
  const [fileUrl, setFileUrl] = useState("");
  const [fileType, setFileType] = useState("PDF");
  const [version, setVersion] = useState("1.0");

  const load = async () => {
    setLoading(true);
    setResources(await cmsAdminApi.listResources());
    setLoading(false);
  };

  useEffect(() => {
    load();
  }, []);

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await cmsAdminApi.createResource({
        titleEn,
        titleAr,
        category,
        fileUrl,
        fileType,
        version,
        languageCode: "en",
        accessLevel: "PUBLIC",
        publishingStatus: "DRAFT",
      });
      setTitleEn("");
      setTitleAr("");
      setCategory("");
      setFileUrl("");
      setFileType("PDF");
      setVersion("1.0");
      await load();
    } finally {
      setSaving(false);
    }
  };

  const remove = async (id: string) => {
    await cmsAdminApi.deleteResource(id);
    await load();
  };

  return (
    <div className="space-y-8">
      <div>
        <h1 className="text-2xl font-bold">Corporate Intelligence Resources</h1>
        <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
          Manage annual reports, governance documents, policies, and public corporate filings.
        </p>
      </div>

      <form
        onSubmit={handleCreate}
        className="grid gap-4 rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6 md:grid-cols-3 lg:grid-cols-7"
      >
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
          required
          placeholder="Category"
          value={category}
          onChange={(e) => setCategory(e.target.value)}
          className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
        />
        <input
          type="url"
          required
          placeholder="File URL"
          value={fileUrl}
          onChange={(e) => setFileUrl(e.target.value)}
          className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
        />
        <input
          type="text"
          required
          placeholder="File Type"
          value={fileType}
          onChange={(e) => setFileType(e.target.value.toUpperCase())}
          className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
        />
        <input
          type="text"
          placeholder="Version"
          value={version}
          onChange={(e) => setVersion(e.target.value)}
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
      ) : resources.length === 0 ? (
        <EmptyState
          icon={FileText}
          title="No resources yet"
          description="Create a governance document above. Only documents marked PUBLIC and PUBLISHED are exposed publicly."
        />
      ) : (
        <div className="space-y-4">
          {resources.map((resource) => (
            <div
              key={resource.id}
              className="flex flex-wrap items-center justify-between gap-4 rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5"
            >
              <div>
                <h2 className="font-semibold">{resource.titleEn}</h2>
                <p className="text-sm text-[var(--corp-secondary,#77838e)]">
                  {resource.category} · v{resource.version} · {resource.fileType}
                </p>
              </div>
              <div className="flex items-center gap-3">
                <span className="rounded-full bg-corp-accent-15 px-2 py-0.5 text-sm">
                  {resource.publishingStatus}
                </span>
                <a
                  href={resource.fileUrl}
                  target="_blank"
                  rel="noreferrer"
                  className="rounded-lg border border-[var(--corp-border,#e5e3df)] px-3 py-1.5 text-sm font-medium"
                >
                  Open
                </a>
                <button
                  onClick={() => remove(resource.id)}
                  aria-label="Delete resource"
                  className="inline-flex items-center gap-1 rounded-lg border border-[var(--corp-border,#e5e3df)] px-3 py-1.5 text-sm font-medium"
                >
                  <Trash2 className="h-3.5 w-3.5" aria-hidden="true" />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
