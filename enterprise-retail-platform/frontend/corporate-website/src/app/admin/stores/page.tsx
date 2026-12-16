"use client";

import React, { useEffect, useState } from "react";
import { Plus, Store } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type { CmsStoreProfileDto } from "@/types/cms";

export default function AdminStoresPage() {
  const [stores, setStores] = useState<CmsStoreProfileDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [slug, setSlug] = useState("");
  const [nameEn, setNameEn] = useState("");
  const [nameAr, setNameAr] = useState("");
  const [storefrontUrl, setStorefrontUrl] = useState("");
  const [logoUrl, setLogoUrl] = useState("");
  const [shortDescEn, setShortDescEn] = useState("");

  const load = async () => {
    setLoading(true);
    setStores(await cmsAdminApi.listStoreProfiles());
    setLoading(false);
  };

  useEffect(() => {
    void load();
  }, []);

  const handleCreate = async (event: React.FormEvent) => {
    event.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await cmsAdminApi.createStoreProfile({
        slug,
        nameEn,
        nameAr,
        storefrontUrl,
        logoUrl,
        shortDescEn,
        brandingJson: {},
        contentJson: {},
        publishingStatus: "DRAFT",
        translationStatusAr: "NOT_STARTED",
        displayOrder: stores.length,
      });
      setSlug("");
      setNameEn("");
      setNameAr("");
      setStorefrontUrl("");
      setLogoUrl("");
      setShortDescEn("");
      await load();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to create store.");
    } finally {
      setSaving(false);
    }
  };

  const togglePublish = async (store: CmsStoreProfileDto) => {
    setError(null);
    try {
      const updated =
        store.publishingStatus === "PUBLISHED"
          ? await cmsAdminApi.unpublishStoreProfile(store.id)
          : await cmsAdminApi.publishStoreProfile(store.id);
      setStores((current) => current.map((item) => (item.id === store.id ? updated : item)));
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to update store.");
    }
  };

  const removeStore = async (store: CmsStoreProfileDto) => {
    if (!window.confirm(`Delete ${store.nameEn}?`)) return;
    try {
      await cmsAdminApi.deleteStoreProfile(store.id);
      setStores((current) => current.filter((item) => item.id !== store.id));
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to delete store.");
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold">Store Management</h1>
        <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
          Create configurable storefront profiles and publish them to the public stores page.
        </p>
      </div>

      {error ? (
        <div role="alert" className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
          {error}
        </div>
      ) : null}

      <form onSubmit={handleCreate} className="grid gap-4 rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5 md:grid-cols-2 lg:grid-cols-3">
        <input required placeholder="Slug" value={slug} onChange={(e) => setSlug(e.target.value)} className="rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm" />
        <input required placeholder="Store name (EN)" value={nameEn} onChange={(e) => setNameEn(e.target.value)} className="rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm" />
        <input placeholder="Store name (AR)" dir="rtl" value={nameAr} onChange={(e) => setNameAr(e.target.value)} className="rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm" />
        <input required type="url" placeholder="https://store.example.com" value={storefrontUrl} onChange={(e) => setStorefrontUrl(e.target.value)} className="rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm" />
        <input type="url" placeholder="Logo URL" value={logoUrl} onChange={(e) => setLogoUrl(e.target.value)} className="rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm" />
        <input placeholder="Short description" value={shortDescEn} onChange={(e) => setShortDescEn(e.target.value)} className="rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm" />
        <button type="submit" disabled={saving} className="inline-flex items-center justify-center gap-2 rounded-md bg-[var(--corp-accent,#b77d5b)] px-4 py-2 text-sm font-semibold text-[var(--corp-deep-slate,#263746)] md:col-span-2 lg:col-span-3">
          <Plus className="h-4 w-4" aria-hidden="true" />
          {saving ? "Saving..." : "Create Store"}
        </button>
      </form>

      {loading ? (
        <div className="text-sm text-[var(--corp-secondary,#77838e)]">Loading stores...</div>
      ) : stores.length === 0 ? (
        <div className="rounded-xl border border-[var(--corp-border,#e5e3df)] px-6 py-12 text-center">
          <Store className="mx-auto h-8 w-8 text-[var(--corp-secondary,#77838e)]" aria-hidden="true" />
          <p className="mt-3 font-semibold">No store profiles found</p>
        </div>
      ) : (
        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          {stores.map((store) => (
            <article key={store.id} className="rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5">
              <div className="flex items-start justify-between gap-3">
                <div>
                  <h2 className="font-semibold">{store.nameEn}</h2>
                  <p className="mt-1 font-mono text-xs text-[var(--corp-secondary,#77838e)]">/{store.slug}</p>
                </div>
                <span className="rounded-full bg-[var(--corp-pale-copper,#e9dad0)] px-2 py-1 text-xs font-semibold">
                  {store.publishingStatus}
                </span>
              </div>
              <a href={store.storefrontUrl} target="_blank" rel="noreferrer" className="mt-4 block truncate text-sm text-[var(--corp-accent,#b77d5b)] hover:underline">
                {store.storefrontUrl}
              </a>
              <div className="mt-5 flex gap-2">
                <button type="button" onClick={() => void togglePublish(store)} className="rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-1.5 text-xs font-semibold hover:border-[var(--corp-accent,#b77d5b)]">
                  {store.publishingStatus === "PUBLISHED" ? "Unpublish" : "Publish"}
                </button>
                <button type="button" onClick={() => void removeStore(store)} className="rounded-md border border-red-200 px-3 py-1.5 text-xs font-semibold text-red-700 hover:bg-red-50">
                  Delete
                </button>
              </div>
            </article>
          ))}
        </div>
      )}
    </div>
  );
}
