"use client";

import React, { useEffect, useState } from "react";
import { Building2, Plus } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type { BusinessDivisionDto } from "@/types/cms";
import { EmptyState } from "@/components/common/EmptyState";
import { LoadingSkeleton } from "@/components/common/LoadingSkeleton";

export default function AdminBusinessesPage() {
  const [items, setItems] = useState<BusinessDivisionDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [slug, setSlug] = useState("");
  const [nameEn, setNameEn] = useState("");
  const [nameAr, setNameAr] = useState("");
  const [taglineEn, setTaglineEn] = useState("");
  const [saving, setSaving] = useState(false);

  const load = async () => {
    setLoading(true);
    const data = await cmsAdminApi.listBusinesses();
    setItems(data);
    setLoading(false);
  };

  useEffect(() => {
    load();
  }, []);

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await cmsAdminApi.createBusiness({ slug, nameEn, nameAr, taglineEn });
      setSlug("");
      setNameEn("");
      setNameAr("");
      setTaglineEn("");
      await load();
    } finally {
      setSaving(false);
    }
  };

  const handlePublish = async (id: string) => {
    await cmsAdminApi.publishBusiness(id);
    await load();
  };

  return (
    <div className="space-y-8">
      <div>
        <h1 className="text-2xl font-bold">Business Divisions</h1>
        <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
          Create, manage, and publish independent business divisions.
        </p>
      </div>

      <form
        onSubmit={handleCreate}
        className="grid gap-4 rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6 md:grid-cols-4"
      >
        <input
          type="text"
          required
          placeholder="Slug (e.g. logistics)"
          value={slug}
          onChange={(e) => setSlug(e.target.value)}
          className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
        />
        <input
          type="text"
          required
          placeholder="Name (English)"
          value={nameEn}
          onChange={(e) => setNameEn(e.target.value)}
          className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
        />
        <input
          type="text"
          dir="rtl"
          placeholder="الاسم (عربي)"
          value={nameAr}
          onChange={(e) => setNameAr(e.target.value)}
          className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
        />
        <button
          type="submit"
          disabled={saving}
          className="inline-flex items-center justify-center gap-2 rounded-lg bg-[var(--corp-accent,#b77d5b)] px-4 py-2 text-sm font-semibold text-[var(--corp-deep-slate,#263746)] hover:bg-[var(--corp-accent-hover,#986347)]"
        >
          <Plus className="h-4 w-4" aria-hidden="true" />
          <span>{saving ? "Saving..." : "Create Draft"}</span>
        </button>
      </form>

      {loading ? (
        <LoadingSkeleton cards={3} />
      ) : items.length === 0 ? (
        <EmptyState
          icon={Building2}
          title="No business divisions found"
          description="Create a business division above or authenticate with Keycloak CMS_ADMIN / CMS_EDITOR role."
        />
      ) : (
        <div className="overflow-x-auto rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)]">
          <table className="w-full text-start text-sm">
            <thead className="border-b border-[var(--corp-border,#e5e3df)] text-sm uppercase text-[var(--corp-secondary,#77838e)]">
              <tr>
                <th className="px-4 py-3">Name</th>
                <th className="px-4 py-3">Slug</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[var(--corp-border,#e5e3df)]">
              {items.map((item) => (
                <tr key={item.id}>
                  <td className="px-4 py-3 font-medium">{item.nameEn}</td>
                  <td className="px-4 py-3 font-mono text-sm">{item.slug}</td>
                  <td className="px-4 py-3">
                    <span className="rounded-full bg-corp-accent-15 px-2.5 py-0.5 text-sm font-semibold">
                      {item.publishingStatus}
                    </span>
                  </td>
                  <td className="px-4 py-3">
                    {item.publishingStatus !== "PUBLISHED" ? (
                      <button
                        type="button"
                        onClick={() => handlePublish(item.id)}
                        className="rounded-md bg-[var(--corp-accent,#b77d5b)] px-3 py-1 text-sm font-semibold text-[var(--corp-deep-slate,#263746)]"
                      >
                        Publish
                      </button>
                    ) : (
                      <span className="text-sm text-[var(--corp-success,#10b981)]">
                        Live
                      </span>
                    )}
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
