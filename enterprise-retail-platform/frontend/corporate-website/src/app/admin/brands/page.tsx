"use client";

import React, { useEffect, useState } from "react";
import { Award, Plus } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type { CmsBrandDto } from "@/types/cms";
import { EmptyState } from "@/components/common/EmptyState";
import { LoadingSkeleton } from "@/components/common/LoadingSkeleton";

export default function AdminBrandsPage() {
  const [brands, setBrands] = useState<CmsBrandDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [slug, setSlug] = useState("");
  const [nameEn, setNameEn] = useState("");
  const [nameAr, setNameAr] = useState("");
  const [saving, setSaving] = useState(false);

  const load = async () => {
    setLoading(true);
    const data = await cmsAdminApi.listBrands();
    setBrands(data);
    setLoading(false);
  };

  useEffect(() => {
    load();
  }, []);

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await cmsAdminApi.createBrand({ slug, nameEn, nameAr });
      setSlug("");
      setNameEn("");
      setNameAr("");
      await load();
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-8">
      <div>
        <h1 className="text-2xl font-bold">Brand Management</h1>
        <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
          Manage central brand profiles, logos, and business relationships.
        </p>
      </div>

      <form
        onSubmit={handleCreate}
        className="grid gap-4 rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6 md:grid-cols-4"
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
          placeholder="Brand Name (EN)"
          value={nameEn}
          onChange={(e) => setNameEn(e.target.value)}
          className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
        />
        <input
          type="text"
          dir="rtl"
          placeholder="اسم العلامة (AR)"
          value={nameAr}
          onChange={(e) => setNameAr(e.target.value)}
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
      ) : brands.length === 0 ? (
        <EmptyState
          icon={Award}
          title="No brands found"
          description="Create a brand profile above or authenticate with Keycloak CMS_ADMIN / BRAND_MANAGER role."
        />
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {brands.map((brand) => (
            <div
              key={brand.id}
              className="rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5"
            >
              <div className="flex items-center justify-between">
                <h2 className="font-semibold">{brand.nameEn}</h2>
                <span className="rounded-full bg-corp-accent-15 px-2 py-0.5 text-sm">
                  {brand.publishingStatus}
                </span>
              </div>
              <p className="mt-1 font-mono text-sm text-[var(--corp-secondary,#77838e)]">
                /{brand.slug}
              </p>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
