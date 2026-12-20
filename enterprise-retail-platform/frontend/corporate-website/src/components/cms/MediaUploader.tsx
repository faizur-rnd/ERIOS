"use client";

import React, { useState } from "react";
import { Upload } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type { MediaAssetDto } from "@/types/cms";

const MAX_BYTES = 52_428_800;
const ALLOWED_TYPES = new Set([
  "application/pdf",
  "application/msword",
  "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
  "image/jpeg",
  "image/png",
  "text/csv",
  "application/vnd.ms-excel",
  "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
]);

interface MediaUploaderProps {
  onUploaded: (asset: MediaAssetDto) => void;
}

export function MediaUploader({ onUploaded }: MediaUploaderProps) {
  const [file, setFile] = useState<File | null>(null);
  const [category, setCategory] = useState("GENERAL");
  const [altTextEn, setAltTextEn] = useState("");
  const [altTextAr, setAltTextAr] = useState("");
  const [captionEn, setCaptionEn] = useState("");
  const [captionAr, setCaptionAr] = useState("");
  const [uploading, setUploading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleFileSelect = (selected: File | null) => {
    setError(null);
    if (!selected) {
      setFile(null);
      return;
    }
    if (selected.size > MAX_BYTES) {
      setError("File exceeds maximum allowed size of 50MB.");
      return;
    }
    if (!ALLOWED_TYPES.has(selected.type)) {
      setError(`Unsupported file type: ${selected.type || "unknown"}`);
      return;
    }
    setFile(selected);
  };

  const handleUpload = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!file) return;
    setUploading(true);
    setError(null);
    try {
      const asset = await cmsAdminApi.uploadMedia(file, {
        category,
        altTextEn,
        altTextAr,
        captionEn,
        captionAr,
      });
      onUploaded(asset);
      setFile(null);
      setAltTextEn("");
      setAltTextAr("");
      setCaptionEn("");
      setCaptionAr("");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Upload failed");
    } finally {
      setUploading(false);
    }
  };

  return (
    <form
      onSubmit={handleUpload}
      className="rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5 space-y-4"
    >
      <div className="flex items-center justify-between">
        <h2 className="font-semibold">Upload Media Asset</h2>
        <span className="text-sm text-[var(--corp-secondary,#77838e)]">
          Max 50MB • PDF, DOC/X, XLS/X, CSV, JPG, PNG
        </span>
      </div>

      <label className="flex cursor-pointer flex-col items-center justify-center rounded-lg border-2 border-dashed border-[var(--corp-border,#e5e3df)] p-6 text-center hover:border-[var(--corp-accent,#b77d5b)]">
        <Upload className="h-6 w-6 text-[var(--corp-accent,#b77d5b)]" />
        <span className="mt-2 text-sm font-medium">
          {file ? `${file.name} (${(file.size / 1024).toFixed(1)} KB)` : "Click to select a file"}
        </span>
        <input
          type="file"
          className="hidden"
          onChange={(e) => handleFileSelect(e.target.files?.[0] ?? null)}
        />
      </label>

      <div className="grid gap-3 sm:grid-cols-3">
        <select
          value={category}
          onChange={(e) => setCategory(e.target.value)}
          className="rounded-md border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
        >
          <option value="GENERAL">General</option>
          <option value="BRANDING">Branding</option>
          <option value="HERO">Hero Banner</option>
          <option value="DOCUMENT">Document</option>
          <option value="NEWS">News</option>
        </select>
        <input
          type="text"
          placeholder="Alt Text (EN)"
          value={altTextEn}
          onChange={(e) => setAltTextEn(e.target.value)}
          className="rounded-md border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
        />
        <input
          type="text"
          dir="rtl"
          placeholder="النص البديل (AR)"
          value={altTextAr}
          onChange={(e) => setAltTextAr(e.target.value)}
          className="rounded-md border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
        />
      </div>

      <div className="grid gap-3 sm:grid-cols-2">
        <input
          type="text"
          placeholder="Caption (EN)"
          value={captionEn}
          onChange={(e) => setCaptionEn(e.target.value)}
          className="rounded-md border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
        />
        <input
          type="text"
          dir="rtl"
          placeholder="التعليق (AR)"
          value={captionAr}
          onChange={(e) => setCaptionAr(e.target.value)}
          className="rounded-md border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
        />
      </div>

      {error && <p role="alert" className="text-sm font-medium text-corp-status-error">{error}</p>}

      <button
        type="submit"
        disabled={!file || uploading}
        className="rounded-md bg-[var(--corp-accent,#b77d5b)] px-4 py-2 text-sm font-semibold text-[#17232d] disabled:opacity-50"
      >
        {uploading ? "Uploading..." : "Upload to Media Library"}
      </button>
    </form>
  );
}
