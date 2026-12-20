"use client";

import React, { useEffect, useState } from "react";
import { FolderOpen, Trash2 } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type { MediaAssetDto } from "@/types/cms";
import { EmptyState } from "@/components/common/EmptyState";
import { LoadingSkeleton } from "@/components/common/LoadingSkeleton";
import { MediaUploader } from "@/components/cms/MediaUploader";

export default function AdminMediaPage() {
  const [assets, setAssets] = useState<MediaAssetDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState("");

  useEffect(() => {
    cmsAdminApi.listMedia().then((data) => {
      setAssets(data);
      setLoading(false);
    });
  }, []);

  const handleDelete = async (id: string) => {
    await cmsAdminApi.deleteMedia(id);
    setAssets((prev) => prev.filter((a) => a.id !== id));
  };

  const filtered = assets.filter((a) =>
    a.originalName.toLowerCase().includes(search.trim().toLowerCase()),
  );

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold">Media Library</h1>
          <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
            Centralised MinIO / S3-backed media assets with bilingual alt text and metadata.
          </p>
        </div>
        <input
          type="search"
          placeholder="Search files..."
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          className="rounded-md border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] px-3 py-2 text-sm"
        />
      </div>

      <MediaUploader onUploaded={(asset) => setAssets((prev) => [asset, ...prev])} />

      {loading ? (
        <LoadingSkeleton cards={3} />
      ) : filtered.length === 0 ? (
        <EmptyState
          icon={FolderOpen}
          title="No media assets uploaded"
          description="Upload images, logos, or PDF documents using the uploader above."
        />
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {filtered.map((asset) => (
            <div
              key={asset.id}
              className="flex flex-col justify-between rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-4"
            >
              <div>
                <p className="truncate font-medium text-sm">{asset.originalName}</p>
                <p className="mt-1 text-sm text-[var(--corp-secondary,#77838e)]">
                  {asset.mimeType} • {asset.category}
                </p>
                <p className="mt-1 text-sm text-[var(--corp-secondary,#77838e)]">
                  {(asset.fileSize / 1024).toFixed(1)} KB
                </p>
              </div>
              <div className="mt-3 flex items-center justify-between border-t border-[var(--corp-border,#e5e3df)] pt-2">
                <a
                  href={asset.publicUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="text-sm font-semibold text-[var(--corp-accent,#b77d5b)] hover:underline"
                >
                  Open URL
                </a>
                <button
                  type="button"
                  onClick={() => handleDelete(asset.id)}
                  className="rounded p-1 text-corp-status-error hover:bg-corp-error-10"
                  title="Delete asset"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
