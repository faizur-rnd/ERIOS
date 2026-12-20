"use client";

import React, { useEffect, useState } from "react";
import { Lock, Plus, SlidersHorizontal, Trash2 } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type { CmsModuleDto } from "@/types/cms";
import { EmptyState } from "@/components/common/EmptyState";
import { LoadingSkeleton } from "@/components/common/LoadingSkeleton";

export default function AdminModulesPage() {
  const [modules, setModules] = useState<CmsModuleDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [showForm, setShowForm] = useState(false);
  const [moduleKey, setModuleKey] = useState("");
  const [moduleNameEn, setModuleNameEn] = useState("");
  const [moduleNameAr, setModuleNameAr] = useState("");
  const [routePath, setRoutePath] = useState("");
  const [requiredRole, setRequiredRole] = useState("CMS_EDITOR");

  const load = async () => {
    setLoading(true);
    const data = await cmsAdminApi.listModules();
    setModules(data);
    setLoading(false);
  };

  useEffect(() => {
    load();
  }, []);

  const handleToggle = async (mod: CmsModuleDto) => {
    if (mod.isCore && mod.isEnabled) return;
    setError(null);
    try {
      const updated = await cmsAdminApi.toggleModule(mod.id, !mod.isEnabled);
      setModules((prev) => prev.map((m) => (m.id === mod.id ? updated : m)));
    } catch (err: unknown) {
      setError(
        err instanceof Error ? err.message : "Failed to update module status.",
      );
    }
  };

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    try {
      const created = await cmsAdminApi.createModule({
        moduleKey: moduleKey.trim(),
        moduleNameEn: moduleNameEn.trim(),
        moduleNameAr: moduleNameAr.trim() || undefined,
        routePath: routePath.trim() || undefined,
        requiredRole: requiredRole.trim() || undefined,
        isEnabled: true,
        displayOrder: modules.length + 1,
      });
      setModules((prev) => [...prev, created]);
      setModuleKey("");
      setModuleNameEn("");
      setModuleNameAr("");
      setRoutePath("");
      setShowForm(false);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : "Failed to create module.");
    }
  };

  const handleDelete = async (mod: CmsModuleDto) => {
    if (mod.isCore) return;
    setError(null);
    try {
      await cmsAdminApi.deleteModule(mod.id);
      setModules((prev) => prev.filter((m) => m.id !== mod.id));
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : "Failed to delete module.");
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold">CMS Module Management</h1>
          <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
            Enable or disable public and admin CMS modules. Disabling a module hides its navigation links and gates its routes.
          </p>
        </div>
        <button
          type="button"
          onClick={() => setShowForm((s) => !s)}
          className="inline-flex items-center gap-2 rounded-lg bg-[var(--corp-deep-slate,#263746)] px-4 py-2 text-sm font-semibold text-white hover:bg-[var(--corp-accent,#b77d5b)] hover:text-[var(--corp-deep-slate,#263746)]"
        >
          <Plus className="h-4 w-4" aria-hidden="true" />
          Add Custom Module
        </button>
      </div>

      {error ? (
        <div role="alert" className="rounded-lg border border-corp-error-30 bg-corp-error-10 px-4 py-3 text-sm text-corp-status-error">
          {error}
        </div>
      ) : null}

      {showForm ? (
        <form
          onSubmit={handleCreate}
          className="grid gap-4 rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5 sm:grid-cols-2 lg:grid-cols-5"
        >
          <input
            type="text"
            required
            placeholder="module-key"
            value={moduleKey}
            onChange={(e) => setModuleKey(e.target.value)}
            className="rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
          />
          <input
            type="text"
            required
            placeholder="Name (EN)"
            value={moduleNameEn}
            onChange={(e) => setModuleNameEn(e.target.value)}
            className="rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
          />
          <input
            type="text"
            placeholder="Name (AR)"
            value={moduleNameAr}
            onChange={(e) => setModuleNameAr(e.target.value)}
            className="rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
          />
          <input
            type="text"
            placeholder="/admin/custom"
            value={routePath}
            onChange={(e) => setRoutePath(e.target.value)}
            className="rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
          />
          <div className="flex gap-2">
            <input
              type="text"
              placeholder="Role"
              value={requiredRole}
              onChange={(e) => setRequiredRole(e.target.value)}
              className="w-full rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
            />
            <button
              type="submit"
              className="shrink-0 rounded-md bg-[var(--corp-accent,#b77d5b)] px-4 py-2 text-sm font-semibold text-[#17232d]"
            >
              Save
            </button>
          </div>
        </form>
      ) : null}

      {loading ? (
        <LoadingSkeleton cards={4} />
      ) : modules.length === 0 ? (
        <EmptyState
          icon={SlidersHorizontal}
          title="No CMS modules registered"
          description="Run database migration V9 or create a custom module to manage feature flags."
        />
      ) : (
        <div className="overflow-x-auto rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)]">
          <table className="w-full text-start text-sm">
            <thead className="border-b border-[var(--corp-border,#e5e3df)] bg-[var(--corp-background,#f3f1ed)] text-xs uppercase tracking-wider text-[var(--corp-secondary,#77838e)]">
              <tr>
                <th className="px-4 py-3">Module Key</th>
                <th className="px-4 py-3">Name (EN / AR)</th>
                <th className="px-4 py-3">Route</th>
                <th className="px-4 py-3">Required Role</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3 text-end">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[var(--corp-border,#e5e3df)]">
              {modules.map((mod) => (
                <tr key={mod.id} className="hover:bg-black/[0.015]">
                  <td className="px-4 py-3 font-mono text-xs font-medium">
                    {mod.moduleKey}
                    {mod.isCore ? (
                      <span className="ms-2 inline-flex items-center gap-1 rounded bg-corp-border-70 px-1.5 py-0.5 text-[10px] font-semibold text-corp-heading">
                        <Lock className="h-2.5 w-2.5" aria-hidden="true" />
                        Core
                      </span>
                    ) : null}
                  </td>
                  <td className="px-4 py-3">
                    <div className="font-medium text-[var(--corp-heading,#263442)]">
                      {mod.moduleNameEn}
                    </div>
                    {mod.moduleNameAr ? (
                      <div className="text-xs text-[var(--corp-secondary,#77838e)]">
                        {mod.moduleNameAr}
                      </div>
                    ) : null}
                  </td>
                  <td className="px-4 py-3 font-mono text-xs text-[var(--corp-secondary,#77838e)]">
                    {mod.routePath || "—"}
                  </td>
                  <td className="px-4 py-3 text-xs">
                    {mod.requiredRole ? (
                      <span className="rounded bg-[var(--corp-background,#f3f1ed)] px-2 py-0.5 font-medium">
                        {mod.requiredRole}
                      </span>
                    ) : (
                      "—"
                    )}
                  </td>
                  <td className="px-4 py-3">
                    <button
                      type="button"
                      role="switch"
                      aria-checked={mod.isEnabled}
                      disabled={mod.isCore && mod.isEnabled}
                      title={
                        mod.isCore
                          ? "Core modules cannot be disabled"
                          : mod.isEnabled
                            ? "Disable module"
                            : "Enable module"
                      }
                      onClick={() => handleToggle(mod)}
                      className={`relative inline-flex h-6 w-11 items-center rounded-full transition-colors disabled:cursor-not-allowed disabled:opacity-60 ${
                        mod.isEnabled ? "bg-corp-status-success" : "bg-corp-border-70"
                      }`}
                    >
                      <span
                        className={`inline-block h-4 w-4 transform rounded-full bg-white transition-transform ${
                          mod.isEnabled
                            ? "translate-x-6 rtl:translate-x-1"
                            : "translate-x-1 rtl:translate-x-6"
                        }`}
                      />
                    </button>
                  </td>
                  <td className="px-4 py-3 text-end">
                    {!mod.isCore ? (
                      <button
                        type="button"
                        onClick={() => handleDelete(mod)}
                        aria-label={`Delete ${mod.moduleNameEn}`}
                        className="rounded p-1.5 text-corp-secondary hover:bg-corp-error-10 hover:text-corp-status-error"
                      >
                        <Trash2 className="h-4 w-4" aria-hidden="true" />
                      </button>
                    ) : null}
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
