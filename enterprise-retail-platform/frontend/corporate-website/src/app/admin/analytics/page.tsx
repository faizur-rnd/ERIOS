"use client";

import React, { useCallback, useEffect, useMemo, useState } from "react";
import { BarChart3, RefreshCw } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type {
  AnalyticsOrgScopesDto,
  ScopedAnalyticsSummaryDto,
} from "@/types/api";
import { EmptyState } from "@/components/common/EmptyState";
import { LoadingSkeleton } from "@/components/common/LoadingSkeleton";

type ScopeType = "TENANT" | "COUNTRY" | "REGION" | "LEGAL_ENTITY" | "STORE";

export default function AdminAnalyticsPage() {
  const [scopes, setScopes] = useState<AnalyticsOrgScopesDto | null>(null);
  const [scopeType, setScopeType] = useState<ScopeType>("TENANT");
  const [scopeId, setScopeId] = useState<string>("");
  const [startDate, setStartDate] = useState<string>(() => {
    const d = new Date();
    d.setDate(d.getDate() - 30);
    return d.toISOString().slice(0, 10);
  });
  const [endDate, setEndDate] = useState<string>(() =>
    new Date().toISOString().slice(0, 10),
  );
  const [summary, setSummary] = useState<ScopedAnalyticsSummaryDto | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    cmsAdminApi.getAnalyticsOrgScopes().then((data) => {
      setScopes(data);
    });
  }, []);

  const availableEntities = useMemo(() => {
    if (!scopes) return [];
    switch (scopeType) {
      case "COUNTRY":
        return scopes.countries;
      case "REGION":
        return scopes.regions;
      case "LEGAL_ENTITY":
        return scopes.legalEntities;
      case "STORE":
        return scopes.stores;
      default:
        return [];
    }
  }, [scopes, scopeType]);

  const fetchSummary = useCallback(async () => {
    if (scopeType !== "TENANT" && !scopeId) {
      return;
    }
    setLoading(true);
    setError(null);
    try {
      const data = await cmsAdminApi.getScopedAnalyticsSummary({
        scopeType,
        scopeId: scopeType === "TENANT" ? undefined : scopeId,
        startDate,
        endDate,
      });
      setSummary(data);
    } catch (err: unknown) {
      setError(
        err instanceof Error
          ? err.message
          : "Access denied or unable to load scoped analytics.",
      );
      setSummary(null);
    } finally {
      setLoading(false);
    }
  }, [scopeType, scopeId, startDate, endDate]);

  useEffect(() => {
    fetchSummary();
  }, [fetchSummary]);

  const handleScopeTypeChange = (nextType: ScopeType) => {
    setScopeType(nextType);
    if (nextType === "TENANT") {
      setScopeId("");
      return;
    }
    const candidates =
      nextType === "COUNTRY"
        ? scopes?.countries
        : nextType === "REGION"
          ? scopes?.regions
          : nextType === "LEGAL_ENTITY"
            ? scopes?.legalEntities
            : scopes?.stores;
    setScopeId(candidates && candidates.length > 0 ? candidates[0].id : "");
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold">Multi-Tenant &amp; Org-Scoped Analytics</h1>
          <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
            Operational revenue, order velocity, and store benchmarking enforced by server-side tenant and org-hierarchy authorization.
          </p>
        </div>
        <button
          type="button"
          onClick={fetchSummary}
          className="inline-flex items-center gap-2 rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] px-3 py-2 text-sm font-medium hover:border-[var(--corp-accent,#b77d5b)]"
        >
          <RefreshCw className="h-4 w-4" aria-hidden="true" />
          Refresh
        </button>
      </div>

      <div className="grid gap-3 rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-4 sm:grid-cols-2 lg:grid-cols-4">
        <div>
          <label htmlFor="scope-type" className="block text-xs font-medium text-[var(--corp-secondary,#77838e)]">
            Hierarchy Scope
          </label>
          <select
            id="scope-type"
            value={scopeType}
            onChange={(e) => handleScopeTypeChange(e.target.value as ScopeType)}
            className="mt-1 w-full rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
          >
            <option value="TENANT">All Accessible Tenant Stores</option>
            <option value="COUNTRY">Country</option>
            <option value="REGION">Region</option>
            <option value="LEGAL_ENTITY">Legal Entity</option>
            <option value="STORE">Single Store</option>
          </select>
        </div>

        <div>
          <label htmlFor="scope-entity" className="block text-xs font-medium text-[var(--corp-secondary,#77838e)]">
            Target Unit
          </label>
          <select
            id="scope-entity"
            disabled={scopeType === "TENANT"}
            value={scopeId}
            onChange={(e) => setScopeId(e.target.value)}
            className="mt-1 w-full rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm disabled:opacity-50"
          >
            {scopeType === "TENANT" ? (
              <option value="">All Accessible Stores</option>
            ) : availableEntities.length === 0 ? (
              <option value="">No units available</option>
            ) : (
              availableEntities.map((item) => (
                <option key={item.id} value={item.id}>
                  {item.code} — {item.name}
                </option>
              ))
            )}
          </select>
        </div>

        <div>
          <label htmlFor="start-date" className="block text-xs font-medium text-[var(--corp-secondary,#77838e)]">
            Start Date
          </label>
          <input
            id="start-date"
            type="date"
            value={startDate}
            onChange={(e) => setStartDate(e.target.value)}
            className="mt-1 w-full rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
          />
        </div>

        <div>
          <label htmlFor="end-date" className="block text-xs font-medium text-[var(--corp-secondary,#77838e)]">
            End Date
          </label>
          <input
            id="end-date"
            type="date"
            value={endDate}
            onChange={(e) => setEndDate(e.target.value)}
            className="mt-1 w-full rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
          />
        </div>
      </div>

      {error ? (
        <div role="alert" className="rounded-lg border border-corp-error-30 bg-corp-error-10 px-4 py-3 text-sm text-corp-status-error">
          {error}
        </div>
      ) : null}

      {loading ? (
        <LoadingSkeleton cards={4} />
      ) : !summary ? (
        <EmptyState
          icon={BarChart3}
          title="No analytics data for this scope"
          description="Select an authorized organizational unit or date range with operational order activity."
        />
      ) : (
        <div className="space-y-6">
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <div className="rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5">
              <div className="text-xs uppercase tracking-wider text-[var(--corp-secondary,#77838e)]">
                Scoped Revenue
              </div>
              <div className="mt-2 text-2xl font-bold">
                ${Number(summary.totalRevenue || 0).toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
              </div>
            </div>
            <div className="rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5">
              <div className="text-xs uppercase tracking-wider text-[var(--corp-secondary,#77838e)]">
                Completed Orders
              </div>
              <div className="mt-2 text-2xl font-bold">{summary.totalOrders}</div>
            </div>
            <div className="rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5">
              <div className="text-xs uppercase tracking-wider text-[var(--corp-secondary,#77838e)]">
                Average Order Value
              </div>
              <div className="mt-2 text-2xl font-bold">
                ${Number(summary.averageOrderValue || 0).toFixed(2)}
              </div>
            </div>
            <div className="rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5">
              <div className="text-xs uppercase tracking-wider text-[var(--corp-secondary,#77838e)]">
                Authorized Stores
              </div>
              <div className="mt-2 text-2xl font-bold">{summary.accessibleStoreCount}</div>
              <div className="mt-1 text-[11px] text-[var(--corp-secondary,#77838e)]">
                Generated {new Date(summary.generatedAt).toLocaleString()}
              </div>
            </div>
          </div>

          <div className="grid gap-6 lg:grid-cols-2">
            <div className="rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5">
              <h2 className="text-sm font-semibold uppercase tracking-wider text-[var(--corp-secondary,#77838e)]">
                Store Performance Comparison
              </h2>
              {summary.storeComparisons.length === 0 ? (
                <p className="mt-4 text-sm text-[var(--corp-secondary,#77838e)]">
                  No store-attributed orders recorded in this period.
                </p>
              ) : (
                <table className="mt-3 w-full text-start text-sm">
                  <thead className="border-b border-[var(--corp-border,#e5e3df)] text-xs text-[var(--corp-secondary,#77838e)]">
                    <tr>
                      <th className="py-2">Store</th>
                      <th className="py-2 text-end">Orders</th>
                      <th className="py-2 text-end">AOV</th>
                      <th className="py-2 text-end">Revenue</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-[var(--corp-border,#e5e3df)]">
                    {summary.storeComparisons.map((row) => (
                      <tr key={row.storeId}>
                        <td className="py-2 font-medium">
                          {row.storeCode} — {row.storeName}
                        </td>
                        <td className="py-2 text-end">{row.orderCount}</td>
                        <td className="py-2 text-end">${Number(row.averageOrderValue || 0).toFixed(2)}</td>
                        <td className="py-2 text-end font-semibold">${Number(row.revenue || 0).toFixed(2)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>

            <div className="rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5">
              <h2 className="text-sm font-semibold uppercase tracking-wider text-[var(--corp-secondary,#77838e)]">
                Top Products in Scope
              </h2>
              {summary.topProducts.length === 0 ? (
                <p className="mt-4 text-sm text-[var(--corp-secondary,#77838e)]">
                  No line-item sales recorded in this period.
                </p>
              ) : (
                <table className="mt-3 w-full text-start text-sm">
                  <thead className="border-b border-[var(--corp-border,#e5e3df)] text-xs text-[var(--corp-secondary,#77838e)]">
                    <tr>
                      <th className="py-2">Product</th>
                      <th className="py-2 text-end">Units</th>
                      <th className="py-2 text-end">Revenue</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-[var(--corp-border,#e5e3df)]">
                    {summary.topProducts.map((item) => (
                      <tr key={item.name}>
                        <td className="py-2 font-medium">{item.name}</td>
                        <td className="py-2 text-end">{item.quantity}</td>
                        <td className="py-2 text-end font-semibold">${Number(item.value || 0).toFixed(2)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
