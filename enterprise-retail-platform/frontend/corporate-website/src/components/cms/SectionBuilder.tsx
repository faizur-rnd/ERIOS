"use client";

import React, { useEffect, useState } from "react";
import { ArrowDown, ArrowUp, Copy, Eye, EyeOff, Lock, Plus, Save, Trash2, Unlock } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type { CorporatePageDto, PageSectionDto, SectionType } from "@/types/cms";
import { PublishingWorkflow } from "@/components/cms/PublishingWorkflow";
import { LoadingSkeleton } from "@/components/common/LoadingSkeleton";

const SECTION_TYPES: SectionType[] = [
  "HERO",
  "HERO_SLIDER",
  "RICH_TEXT",
  "IMAGE_TEXT",
  "FEATURE_GRID",
  "BUSINESS_CARDS",
  "BRAND_CARDS",
  "STATISTICS",
  "TIMELINE",
  "TESTIMONIALS",
  "GALLERY",
  "VIDEO",
  "CTA",
  "DOCUMENT_LIBRARY",
  "NEWS_LISTING",
  "CONTACT_SECTION",
  "MAP",
];

export function SectionBuilder({ pageId }: { pageId: string }) {
  const [page, setPage] = useState<CorporatePageDto | null>(null);
  const [sections, setSections] = useState<PageSectionDto[]>([]);
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [localeTab, setLocaleTab] = useState<"en" | "ar">("en");
  const [jsonText, setJsonText] = useState("{}");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState<string | null>(null);

  const load = async () => {
    setLoading(true);
    try {
      const [p, secs] = await Promise.all([
        cmsAdminApi.getPage(pageId),
        cmsAdminApi.listPageSections(pageId),
      ]);
      setPage(p);
      setSections(secs);
      if (secs.length > 0 && !selectedId) {
        setSelectedId(secs[0].id);
        setJsonText(JSON.stringify(secs[0].payloadEn ?? {}, null, 2));
      }
    } catch {
      setMessage("Failed to load page sections.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [pageId]);

  const selected = sections.find((s) => s.id === selectedId) ?? null;

  const selectSection = (sec: PageSectionDto, tab: "en" | "ar" = localeTab) => {
    setSelectedId(sec.id);
    const payload = tab === "ar" ? sec.payloadAr : sec.payloadEn;
    setJsonText(JSON.stringify(payload ?? {}, null, 2));
  };

  const handleAdd = async (type: SectionType) => {
    setMessage(null);
    try {
      const created = await cmsAdminApi.addPageSection(pageId, {
        sectionKey: `${type.toLowerCase()}-${Date.now() % 10000}`,
        sectionType: type,
        isVisible: true,
        displayOrder: sections.length,
        payloadEn: { title: `${type} Section` },
        payloadAr: { title: `قسم ${type}` },
      });
      setSections((prev) => [...prev, created]);
      selectSection(created);
    } catch {
      setMessage("Failed to add section.");
    }
  };

  const handleMove = async (index: number, delta: -1 | 1) => {
    const target = index + delta;
    if (target < 0 || target >= sections.length) return;
    const previous = sections;
    const copy = [...sections];
    [copy[index], copy[target]] = [copy[target], copy[index]];
    setSections(copy);
    try {
      const reordered = await cmsAdminApi.reorderPageSections(
        pageId,
        copy.map((s) => s.id),
      );
      setSections(reordered);
    } catch {
      setSections(previous);
      setMessage("Failed to reorder sections.");
    }
  };

  const handleToggleVisible = async (sec: PageSectionDto) => {
    try {
      const updated = await cmsAdminApi.updatePageSection(pageId, sec.id, {
        ...sec,
        isVisible: !sec.isVisible,
      });
      setSections((prev) => prev.map((s) => (s.id === sec.id ? updated : s)));
    } catch {
      setMessage("Failed to update section visibility.");
    }
  };

  const handleDuplicate = async (sec: PageSectionDto) => {
    try {
      const dup = await cmsAdminApi.duplicatePageSection(pageId, sec.id);
      setSections((prev) => [...prev, dup]);
      selectSection(dup);
    } catch {
      setMessage("Failed to duplicate section.");
    }
  };

  const handleDelete = async (sec: PageSectionDto) => {
    try {
      await cmsAdminApi.deletePageSection(pageId, sec.id);
      setSections((prev) => prev.filter((s) => s.id !== sec.id));
      if (selectedId === sec.id) {
        setSelectedId(null);
        setJsonText("{}");
      }
    } catch {
      setMessage("Failed to delete section.");
    }
  };

  const handleSaveSelected = async () => {
    if (!selected) return;
    setSaving(true);
    setMessage(null);
    try {
      const parsed = JSON.parse(jsonText) as Record<string, unknown>;
      const updated = await cmsAdminApi.updatePageSection(pageId, selected.id, {
        ...selected,
        payloadEn: localeTab === "en" ? parsed : selected.payloadEn,
        payloadAr: localeTab === "ar" ? parsed : selected.payloadAr,
      });
      setSections((prev) => prev.map((s) => (s.id === selected.id ? updated : s)));
      setMessage("Section saved.");
    } catch {
      setMessage("Invalid JSON payload.");
    } finally {
      setSaving(false);
    }
  };

  if (loading) return <LoadingSkeleton cards={3} />;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold">
            Page Builder: {page ? `${page.titleEn} (/${page.slug})` : pageId}
          </h1>
          <p className="text-sm text-[var(--corp-secondary,#77838e)]">
            Add, reorder, duplicate, and edit bilingual EN/AR JSONB section payloads.
          </p>
        </div>
        {message && (
          <span className="rounded-md bg-[var(--corp-accent-15,#f3ece7)] px-3 py-1 text-sm font-semibold">
            {message}
          </span>
        )}
      </div>

      <div className="grid gap-6 lg:grid-cols-[240px_1fr_360px]">
        {/* Left: Palette */}
        <div className="rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-4">
          <h2 className="text-sm font-semibold uppercase tracking-wider text-[var(--corp-secondary,#77838e)]">
            Add Section
          </h2>
          <div className="mt-3 grid gap-1.5">
            {(page?.allowedSectionTypes && page.allowedSectionTypes.length > 0
              ? SECTION_TYPES.filter((t) => page.allowedSectionTypes!.includes(t))
              : SECTION_TYPES
            ).map((type) => (
              <button
                key={type}
                type="button"
                onClick={() => handleAdd(type)}
                className="flex items-center gap-2 rounded-md border border-[var(--corp-border,#e5e3df)] px-2.5 py-1.5 text-start text-sm font-medium hover:border-[var(--corp-accent,#b77d5b)]"
              >
                <Plus className="h-3.5 w-3.5 text-[var(--corp-accent,#b77d5b)]" />
                {type}
              </button>
            ))}
          </div>
        </div>

        {/* Center: Sortable Sections */}
        <div className="space-y-3">
          {sections.length === 0 ? (
            <div className="rounded-xl border border-dashed border-[var(--corp-border,#e5e3df)] p-10 text-center text-sm text-[var(--corp-secondary,#77838e)]">
              No sections yet. Select a section type from the left palette.
            </div>
          ) : (
            sections.map((sec, idx) => (
              <div
                key={sec.id}
                onClick={() => selectSection(sec)}
                className={`cursor-pointer rounded-xl border p-4 transition-all ${
                  selectedId === sec.id
                    ? "border-[var(--corp-accent,#b77d5b)] bg-[var(--corp-surface,#ffffff)] shadow-sm"
                    : "border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)]"
                }`}
              >
                <div className="flex items-center justify-between gap-2">
                  <div>
                    <span className="text-[11px] font-bold uppercase text-[var(--corp-accent,#b77d5b)]">
                      {sec.sectionType}
                    </span>
                    <p className="text-sm font-semibold">{sec.sectionKey}</p>
                  </div>
                  <div className="flex items-center gap-1" onClick={(e) => e.stopPropagation()}>
                    <button
                      type="button"
                      onClick={() => handleMove(idx, -1)}
                      className="rounded p-1 hover:bg-black/5"
                      title="Move up"
                    >
                      <ArrowUp className="h-4 w-4" />
                    </button>
                    <button
                      type="button"
                      onClick={() => handleMove(idx, 1)}
                      className="rounded p-1 hover:bg-black/5"
                      title="Move down"
                    >
                      <ArrowDown className="h-4 w-4" />
                    </button>
                    <button
                      type="button"
                      onClick={() => handleToggleVisible(sec)}
                      className="rounded p-1 hover:bg-black/5"
                      title="Toggle visibility"
                    >
                      {sec.isVisible ? (
                        <Eye className="h-4 w-4" />
                      ) : (
                        <EyeOff className="h-4 w-4 text-corp-secondary" />
                      )}
                    </button>
                    <button
                      type="button"
                      onClick={() => handleDuplicate(sec)}
                      className="rounded p-1 hover:bg-black/5"
                      title="Duplicate"
                    >
                      <Copy className="h-4 w-4" />
                    </button>
                    <button
                      type="button"
                      onClick={async () => {
                        try {
                          const updated = await cmsAdminApi.updatePageSection(pageId, sec.id, {
                            isLocked: !sec.isLocked,
                          });
                          setSections((prev) => prev.map((s) => (s.id === sec.id ? updated : s)));
                        } catch {
                          setMessage("Failed to update lock status.");
                        }
                      }}
                      className="rounded p-1 hover:bg-black/5"
                      title={sec.isLocked ? "Unlock section" : "Lock section"}
                    >
                      {sec.isLocked ? (
                        <Lock className="h-4 w-4 text-corp-status-warning" />
                      ) : (
                        <Unlock className="h-4 w-4 text-corp-secondary" />
                      )}
                    </button>
                    <button
                      type="button"
                      disabled={sec.isLocked}
                      onClick={() => handleDelete(sec)}
                      className="rounded p-1 text-corp-status-error hover:bg-corp-error-10 disabled:opacity-40"
                      title="Delete"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                </div>
              </div>
            ))
          )}
        </div>

        {/* Right: Properties + Workflow */}
        <div className="space-y-6">
          {selected && (
            <div className="rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-4 space-y-3">
              <div className="flex items-center justify-between">
                <h3 className="font-semibold text-sm">Section Payload</h3>
                <div className="flex rounded-md border border-[var(--corp-border,#e5e3df)] text-sm">
                  <button
                    type="button"
                    onClick={() => {
                      setLocaleTab("en");
                      selectSection(selected, "en");
                    }}
                    className={`px-2.5 py-1 ${localeTab === "en" ? "bg-[var(--corp-accent,#b77d5b)] font-semibold text-[#17232d]" : ""}`}
                  >
                    EN
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      setLocaleTab("ar");
                      selectSection(selected, "ar");
                    }}
                    className={`px-2.5 py-1 ${localeTab === "ar" ? "bg-[var(--corp-accent,#b77d5b)] font-semibold text-[#17232d]" : ""}`}
                  >
                    AR
                  </button>
                </div>
              </div>

              <textarea
                rows={14}
                value={jsonText}
                onChange={(e) => setJsonText(e.target.value)}
                className="w-full rounded-md border border-[var(--corp-border,#e5e3df)] bg-transparent p-2.5 font-mono text-sm"
              />

              <button
                type="button"
                disabled={saving}
                onClick={handleSaveSelected}
                className="inline-flex w-full items-center justify-center gap-2 rounded-md bg-[var(--corp-accent,#b77d5b)] px-4 py-2 text-sm font-semibold text-[#17232d]"
              >
                <Save className="h-4 w-4" />
                {saving ? "Saving..." : "Save Section"}
              </button>
            </div>
          )}

          {page && (
            <PublishingWorkflow
              entityType="CORPORATE_PAGE"
              entityId={page.id}
              currentStatus={page.publishingStatus}
              onStatusChanged={(status) => setPage({ ...page, publishingStatus: status })}
            />
          )}
        </div>
      </div>
    </div>
  );
}
