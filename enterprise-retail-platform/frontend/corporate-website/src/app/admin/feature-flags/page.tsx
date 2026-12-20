"use client";

import React, { useCallback, useEffect, useState } from "react";
import { Flag, Plus, RotateCcw } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type { FeatureFlagViewDto } from "@/types/api";
import { EmptyState } from "@/components/common/EmptyState";
import { LoadingSkeleton } from "@/components/common/LoadingSkeleton";

export default function AdminFeatureFlagsPage() {
  const [flags, setFlags] = useState<FeatureFlagViewDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [showCreateForm, setShowCreateForm] = useState(false);

  const [flagKey, setFlagKey] = useState("");
  const [name, setName] = useState("");
  const [category, setCategory] = useState("PLATFORM");
  const [description, setDescription] = useState("");
  const [reasonDrafts, setReasonDrafts] = useState<Record<string, string>>({});

  const loadFlags = useCallback(async () => {
    setLoading(true);
    setError(null);
    const data = await cmsAdminApi.listFeatureFlags();
    setFlags(data);
    setLoading(false);
  }, []);

  useEffect(() => {
    loadFlags();
  }, [loadFlags]);

  const handleToggleTenant = async (flag: FeatureFlagViewDto) => {
    setError(null);
    try {
      const nextEnabled = !flag.effectiveEnabled;
      const reason =
        reasonDrafts[flag.flagKey]?.trim() ||
        `Updated via admin console (${nextEnabled ? "enabled" : "disabled"})`;
      const updated = await cmsAdminApi.setTenantFeatureFlag(flag.flagKey, {
        enabled: nextEnabled,
        rolloutPercentage: nextEnabled ? 100 : 0,
        reason,
      });
      setFlags((prev) =>
        prev.map((item) => (item.flagKey === flag.flagKey ? updated : item)),
      );
    } catch (err: unknown) {
      setError(
        err instanceof Error ? err.message : "Failed to update tenant feature flag.",
      );
    }
  };

  const handleResetTenantOverride = async (flag: FeatureFlagViewDto) => {
    setError(null);
    try {
      await cmsAdminApi.resetTenantFeatureFlag(flag.flagKey);
      await loadFlags();
    } catch (err: unknown) {
      setError(
        err instanceof Error ? err.message : "Failed to reset tenant override.",
      );
    }
  };

  const handleCreateGlobal = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    try {
      await cmsAdminApi.createFeatureFlag({
        flagKey: flagKey.trim().toLowerCase(),
        name: name.trim(),
        category,
        description: description.trim() || undefined,
        defaultEnabled: false,
        rolloutPercentage: 0,
        environmentScope: "ALL",
      });
      setFlagKey("");
      setName("");
      setDescription("");
      setShowCreateForm(false);
      await loadFlags();
    } catch (err: unknown) {
      setError(
        err instanceof Error
          ? err.message
          : "Only Platform Super Admins can register new global flags.",
      );
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold">Feature Flags &amp; Rollout Control</h1>
          <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
            Manage server-enforced, default-off capabilities per tenant with auditable override tracking.
          </p>
        </div>
        <button
          type="button"
          onClick={() => setShowCreateForm((s) => !s)}
          className="inline-flex items-center gap-2 rounded-lg bg-[var(--corp-deep-slate,#263746)] px-4 py-2 text-sm font-semibold text-white hover:bg-[var(--corp-accent,#b77d5b)] hover:text-[var(--corp-deep-slate,#263746)]"
        >
          <Plus className="h-4 w-4" aria-hidden="true" />
          Register Flag
        </button>
      </div>

      {error ? (
        <div
          role="alert"
          className="rounded-lg border border-corp-error-30 bg-corp-error-10 px-4 py-3 text-sm text-corp-status-error"
        >
          {error}
        </div>
      ) : null}

      {showCreateForm ? (
        <form
          onSubmit={handleCreateGlobal}
          className="grid gap-4 rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5 sm:grid-cols-2 lg:grid-cols-4"
        >
          <input
            type="text"
            required
            placeholder="domain.feature_name"
            value={flagKey}
            onChange={(e) => setFlagKey(e.target.value)}
            className="rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm font-mono"
          />
          <input
            type="text"
            required
            placeholder="Display Name"
            value={name}
            onChange={(e) => setName(e.target.value)}
            className="rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
          />
          <select
            value={category}
            onChange={(e) => setCategory(e.target.value)}
            aria-label="Flag category"
            className="rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
          >
            <option value="PLATFORM">PLATFORM</option>
            <option value="AI">AI</option>
            <option value="ANALYTICS">ANALYTICS</option>
            <option value="BILLING">BILLING</option>
            <option value="COMMERCE">COMMERCE</option>
            <option value="SECURITY">SECURITY</option>
          </select>
          <div className="flex gap-2">
            <input
              type="text"
              placeholder="Description"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              className="w-full rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
            />
            <button
              type="submit"
              className="shrink-0 rounded-md bg-[var(--corp-accent,#b77d5b)] px-4 py-2 text-sm font-semibold text-[#17232d]"
            >
              Create
            </button>
          </div>
        </form>
      ) : null}

      {loading ? (
        <LoadingSkeleton cards={4} />
      ) : flags.length === 0 ? (
        <EmptyState
          icon={Flag}
          title="No feature flags found"
          description="Ensure migration V48 is applied and your role has feature-flags:read permission."
        />
      ) : (
        <div className="overflow-x-auto rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)]">
          <table className="w-full text-start text-sm">
            <thead className="border-b border-[var(--corp-border,#e5e3df)] bg-[var(--corp-background,#f3f1ed)] text-xs uppercase tracking-wider text-[var(--corp-secondary,#77838e)]">
              <tr>
                <th className="px-4 py-3">Flag Key</th>
                <th className="px-4 py-3">Category</th>
                <th className="px-4 py-3">Default</th>
                <th className="px-4 py-3">Audit Reason</th>
                <th className="px-4 py-3">Effective State</th>
                <th className="px-4 py-3 text-end">Reset</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[var(--corp-border,#e5e3df)]">
              {flags.map((flag) => (
                <tr key={flag.id} className="hover:bg-black/[0.015]">
                  <td className="px-4 py-3">
                    <div className="font-mono text-xs font-semibold text-[var(--corp-heading,#263442)]">
                      {flag.flagKey}
                    </div>
                    <div className="text-xs font-medium">{flag.name}</div>
                    {flag.description ? (
                      <div className="mt-0.5 max-w-md text-xs text-[var(--corp-secondary,#77838e)]">
                        {flag.description}
                      </div>
                    ) : null}
                  </td>
                  <td className="px-4 py-3">
                    <span className="rounded bg-[var(--corp-background,#f3f1ed)] px-2 py-0.5 text-xs font-medium">
                      {flag.category}
                    </span>
                  </td>
                  <td className="px-4 py-3 text-xs">
                    {flag.defaultEnabled ? "Enabled" : "Disabled (Safe)"}
                    {flag.hasTenantOverride ? (
                      <span className="ms-2 rounded bg-corp-warning-10 px-1.5 py-0.5 text-[10px] font-semibold text-corp-status-warning">
                        Override
                      </span>
                    ) : null}
                  </td>
                  <td className="px-4 py-3">
                    <input
                      type="text"
                      aria-label={`Change reason for ${flag.flagKey}`}
                      placeholder={flag.reason || "Reason for override..."}
                      value={reasonDrafts[flag.flagKey] ?? ""}
                      onChange={(e) =>
                        setReasonDrafts((prev) => ({
                          ...prev,
                          [flag.flagKey]: e.target.value,
                        }))
                      }
                      className="w-48 rounded border border-[var(--corp-border,#e5e3df)] px-2 py-1 text-xs"
                    />
                  </td>
                  <td className="px-4 py-3">
                    <button
                      type="button"
                      role="switch"
                      aria-checked={flag.effectiveEnabled}
                      aria-label={`Toggle ${flag.flagKey}`}
                      onClick={() => handleToggleTenant(flag)}
                      className={`relative inline-flex h-6 w-11 items-center rounded-full transition-colors ${
                        flag.effectiveEnabled ? "bg-corp-status-success" : "bg-corp-border-70"
                      }`}
                    >
                      <span
                        className={`inline-block h-4 w-4 transform rounded-full bg-white transition-transform ${
                          flag.effectiveEnabled
                            ? "translate-x-6 rtl:translate-x-1"
                            : "translate-x-1 rtl:translate-x-6"
                        }`}
                      />
                    </button>
                  </td>
                  <td className="px-4 py-3 text-end">
                    {flag.hasTenantOverride ? (
                      <button
                        type="button"
                        onClick={() => handleResetTenantOverride(flag)}
                        title="Revert to global default"
                        aria-label={`Reset ${flag.flagKey} to default`}
                        className="rounded p-1.5 text-corp-secondary hover:bg-corp-border-70 hover:text-corp-heading"
                      >
                        <RotateCcw className="h-4 w-4" aria-hidden="true" />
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
