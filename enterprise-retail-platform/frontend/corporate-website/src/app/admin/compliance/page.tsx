"use client";

import React, { useCallback, useEffect, useState } from "react";
import { AlertTriangle, FileText, Plus, Search } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import { LoadingSkeleton } from "@/components/common/LoadingSkeleton";
import { EmptyState } from "@/components/common/EmptyState";

interface PolicyDto {
  id: string;
  code: string;
  title: string;
  category: string;
  status: string;
  ownerUserId?: string;
  reviewDueAt?: string;
  description?: string;
  createdAt: string;
}

interface RiskDto {
  id: string;
  code: string;
  title: string;
  category: string;
  likelihood: number;
  impact: number;
  riskScore: number;
  status: string;
  ownerUserId?: string;
  description?: string;
  createdAt: string;
}

export default function AdminCompliancePage() {
  const [activeTab, setActiveTab] = useState<"policies" | "risks">("policies");
  const [policies, setPolicies] = useState<PolicyDto[]>([]);
  const [risks, setRisks] = useState<RiskDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [searchTerm, setSearchTerm] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [showCreatePolicy, setShowCreatePolicy] = useState(false);
  const [showCreateRisk, setShowCreateRisk] = useState(false);

  const loadData = useCallback(async () => {
    setLoading(true);
    setErrorMsg(null);
    try {
      if (activeTab === "policies") {
        const data = await cmsAdminApi.listPolicies?.();
        setPolicies(data ?? []);
      } else {
        const data = await cmsAdminApi.listRisks?.();
        setRisks(data ?? []);
      }
    } catch {
      setErrorMsg(
        `Unable to load ${activeTab}. Verify backend connectivity and permissions.`,
      );
    } finally {
      setLoading(false);
    }
  }, [activeTab]);

  useEffect(() => {
    setStatusFilter("ALL");
    loadData();
  }, [loadData]);

  const getStatusBadge = (status: string) => {
    const variants: Record<string, string> = {
      ACTIVE: "border border-corp-success-30 bg-corp-success-10 text-corp-status-success",
      DRAFT: "border border-corp-default bg-corp-app text-corp-muted",
      RETIRED: "border border-corp-default bg-corp-app text-corp-muted",
      OPEN: "border border-corp-error-30 bg-corp-error-10 text-corp-status-error",
      MITIGATING: "border border-corp-warning-30 bg-corp-warning-10 text-corp-status-warning",
      ACCEPTED: "border border-corp-info-30 bg-corp-info-10 text-corp-status-info",
      CLOSED: "border border-corp-success-30 bg-corp-success-10 text-corp-status-success",
    };
    return variants[status] || "border border-corp-default bg-corp-app text-corp-muted";
  };

  const getRiskScoreColor = (score: number) => {
    if (score >= 15) return "border border-corp-error-30 bg-corp-error-10 text-corp-status-error";
    if (score >= 10) return "border border-corp-warning-30 bg-corp-warning-10 text-corp-status-warning";
    if (score >= 5) return "border border-corp-accent-30 bg-corp-accent-10 text-corp-brand-accent";
    return "border border-corp-success-30 bg-corp-success-10 text-corp-status-success";
  };

  const q = searchTerm.trim().toLowerCase();
  const filteredPolicies = policies.filter((p) => {
    const matchesStatus = statusFilter === "ALL" || p.status === statusFilter;
    const matchesSearch =
      !q ||
      p.code.toLowerCase().includes(q) ||
      p.title.toLowerCase().includes(q) ||
      p.category.toLowerCase().includes(q);
    return matchesStatus && matchesSearch;
  });

  const filteredRisks = risks.filter((r) => {
    const matchesStatus = statusFilter === "ALL" || r.status === statusFilter;
    const matchesSearch =
      !q ||
      r.code.toLowerCase().includes(q) ||
      r.title.toLowerCase().includes(q) ||
      r.category.toLowerCase().includes(q);
    return matchesStatus && matchesSearch;
  });

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-corp-heading">
            Governance &amp; Compliance
          </h1>
          <p className="mt-1 text-sm text-corp-body">
            Manage policies, risks, and compliance across the organization.
          </p>
        </div>
        <div className="flex items-center gap-2">
          {activeTab === "policies" ? (
            <button
              type="button"
              onClick={() => setShowCreatePolicy(true)}
              className="inline-flex items-center gap-1.5 rounded-md bg-[var(--corp-accent,#b77d5b)] px-3.5 py-2 text-sm font-medium text-white hover:opacity-90"
            >
              <Plus className="h-4 w-4" aria-hidden="true" />
              Create Policy
            </button>
          ) : (
            <button
              type="button"
              onClick={() => setShowCreateRisk(true)}
              className="inline-flex items-center gap-1.5 rounded-md bg-[var(--corp-accent,#b77d5b)] px-3.5 py-2 text-sm font-medium text-white hover:opacity-90"
            >
              <Plus className="h-4 w-4" aria-hidden="true" />
              Create Risk
            </button>
          )}
        </div>
      </div>

      <div className="flex gap-2 border-b border-corp-default">
        <button
          type="button"
          onClick={() => setActiveTab("policies")}
          className={`border-b-2 px-4 py-2 text-sm font-medium transition-colors ${
            activeTab === "policies"
              ? "border-[var(--corp-accent,#b77d5b)] text-[var(--corp-accent,#b77d5b)]"
              : "border-transparent text-corp-muted hover:text-corp-heading"
          }`}
        >
          <FileText className="mr-1.5 inline h-4 w-4" aria-hidden="true" />
          Policies
        </button>
        <button
          type="button"
          onClick={() => setActiveTab("risks")}
          className={`border-b-2 px-4 py-2 text-sm font-medium transition-colors ${
            activeTab === "risks"
              ? "border-[var(--corp-accent,#b77d5b)] text-[var(--corp-accent,#b77d5b)]"
              : "border-transparent text-corp-muted hover:text-corp-heading"
          }`}
        >
          <AlertTriangle className="mr-1.5 inline h-4 w-4" aria-hidden="true" />
          Risks
        </button>
      </div>

      {errorMsg ? (
        <div
          role="alert"
          className="flex items-center gap-2 rounded-lg border border-corp-error-30 bg-corp-error-10 px-4 py-3 text-sm text-corp-status-error"
        >
          <AlertTriangle className="h-4 w-4 shrink-0" aria-hidden="true" />
          <span>{errorMsg}</span>
        </div>
      ) : null}

      <div className="flex flex-wrap items-center gap-3">
        <div className="relative min-w-[220px] max-w-sm flex-1">
          <Search
            className="pointer-events-none absolute start-3 top-1/2 h-4 w-4 -translate-y-1/2 text-corp-muted"
            aria-hidden="true"
          />
          <input
            type="search"
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            placeholder={`Search ${activeTab}...`}
            className="w-full rounded-md border border-corp-default bg-corp-surface py-2 ps-9 pe-3 text-sm text-corp-heading"
          />
        </div>
        <select
          aria-label="Filter by status"
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
          className="rounded-md border border-corp-default bg-corp-surface px-3 py-2 text-sm text-corp-heading"
        >
          <option value="ALL">All Statuses</option>
          {activeTab === "policies" ? (
            <>
              <option value="DRAFT">Draft</option>
              <option value="ACTIVE">Active</option>
              <option value="RETIRED">Retired</option>
            </>
          ) : (
            <>
              <option value="OPEN">Open</option>
              <option value="MITIGATING">Mitigating</option>
              <option value="ACCEPTED">Accepted</option>
              <option value="CLOSED">Closed</option>
            </>
          )}
        </select>
      </div>

      {loading ? (
        <LoadingSkeleton cards={4} />
      ) : activeTab === "policies" ? (
        filteredPolicies.length === 0 ? (
          <EmptyState
            icon={FileText}
            title={policies.length === 0 ? "No policies defined" : "No matching policies"}
            description={
              policies.length === 0
                ? "Create your first governance policy to establish compliance baselines."
                : "Adjust your search or status filter."
            }
            actionLabel={policies.length === 0 ? "Create Policy" : undefined}
            onAction={policies.length === 0 ? () => setShowCreatePolicy(true) : undefined}
          />
        ) : (
          <div className="overflow-x-auto rounded-xl border border-corp-default bg-corp-surface">
            <table className="w-full text-start text-sm">
              <thead className="border-b border-corp-default text-xs uppercase text-corp-muted">
                <tr>
                  <th className="px-4 py-3 text-start">Code</th>
                  <th className="px-4 py-3 text-start">Title</th>
                  <th className="px-4 py-3 text-start">Category</th>
                  <th className="px-4 py-3 text-start">Status</th>
                  <th className="px-4 py-3 text-start">Review Due</th>
                  <th className="px-4 py-3 text-end">Created</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[var(--corp-border,#e5e3df)]">
                {filteredPolicies.map((policy) => (
                  <tr key={policy.id}>
                    <td className="px-4 py-3 font-mono text-xs text-corp-brand-primary">
                      {policy.code}
                    </td>
                    <td className="px-4 py-3 text-sm font-semibold text-corp-heading">
                      {policy.title}
                    </td>
                    <td className="px-4 py-3 text-sm text-corp-muted">{policy.category}</td>
                    <td className="px-4 py-3">
                      <span
                        className={`inline-flex items-center rounded px-2 py-0.5 text-xs font-medium ${getStatusBadge(policy.status)}`}
                      >
                        {policy.status}
                      </span>
                    </td>
                    <td className="px-4 py-3 text-sm text-corp-muted">
                      {policy.reviewDueAt
                        ? new Date(policy.reviewDueAt).toLocaleDateString()
                        : "—"}
                    </td>
                    <td className="px-4 py-3 text-end text-xs text-corp-muted">
                      {new Date(policy.createdAt).toLocaleDateString()}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )
      ) : filteredRisks.length === 0 ? (
        <EmptyState
          icon={AlertTriangle}
          title={risks.length === 0 ? "No risks identified" : "No matching risks"}
          description={
            risks.length === 0
              ? "Create risk entries to track and mitigate organizational risks."
              : "Adjust your search or status filter."
          }
          actionLabel={risks.length === 0 ? "Create Risk" : undefined}
          onAction={risks.length === 0 ? () => setShowCreateRisk(true) : undefined}
        />
      ) : (
        <div className="overflow-x-auto rounded-xl border border-corp-default bg-corp-surface">
          <table className="w-full text-start text-sm">
            <thead className="border-b border-corp-default text-xs uppercase text-corp-muted">
              <tr>
                <th className="px-4 py-3 text-start">Code</th>
                <th className="px-4 py-3 text-start">Title</th>
                <th className="px-4 py-3 text-start">Category</th>
                <th className="px-4 py-3 text-center">Likelihood</th>
                <th className="px-4 py-3 text-center">Impact</th>
                <th className="px-4 py-3 text-center">Risk Score</th>
                <th className="px-4 py-3 text-start">Status</th>
                <th className="px-4 py-3 text-end">Created</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[var(--corp-border,#e5e3df)]">
              {filteredRisks.map((risk) => (
                <tr key={risk.id}>
                  <td className="px-4 py-3 font-mono text-xs text-corp-brand-primary">
                    {risk.code}
                  </td>
                  <td className="px-4 py-3 text-sm font-semibold text-corp-heading">
                    {risk.title}
                  </td>
                  <td className="px-4 py-3 text-sm text-corp-muted">{risk.category}</td>
                  <td className="px-4 py-3 text-center">{risk.likelihood}</td>
                  <td className="px-4 py-3 text-center">{risk.impact}</td>
                  <td className="px-4 py-3 text-center">
                    <span
                      className={`inline-flex items-center rounded px-2 py-0.5 text-xs font-semibold ${getRiskScoreColor(risk.riskScore)}`}
                    >
                      {risk.riskScore}
                    </span>
                  </td>
                  <td className="px-4 py-3">
                    <span
                      className={`inline-flex items-center rounded px-2 py-0.5 text-xs font-medium ${getStatusBadge(risk.status)}`}
                    >
                      {risk.status}
                    </span>
                  </td>
                  <td className="px-4 py-3 text-end text-xs text-corp-muted">
                    {new Date(risk.createdAt).toLocaleDateString()}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {showCreatePolicy ? (
        <CreatePolicyModal onClose={() => setShowCreatePolicy(false)} onSuccess={loadData} />
      ) : null}

      {showCreateRisk ? (
        <CreateRiskModal onClose={() => setShowCreateRisk(false)} onSuccess={loadData} />
      ) : null}
    </div>
  );
}

function CreatePolicyModal({
  onClose,
  onSuccess,
}: {
  onClose: () => void;
  onSuccess: () => void;
}) {
  const [form, setForm] = useState({
    code: "",
    title: "",
    category: "GENERAL",
    status: "DRAFT",
    ownerUserId: "",
    reviewDueAt: "",
    description: "",
  });
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    setFormError(null);
    try {
      await cmsAdminApi.createPolicy?.(form);
      onSuccess();
      onClose();
    } catch (error: unknown) {
      const msg =
        (error as { response?: { data?: { message?: string } } })?.response?.data?.message ||
        "Failed to create policy. Please check your inputs and permissions.";
      setFormError(msg);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
      <div className="max-h-[85vh] w-full max-w-2xl overflow-y-auto rounded-xl border border-corp-default bg-corp-surface p-6 text-corp-heading shadow-xl">
        <h2 className="mb-4 text-xl font-bold">Create Policy</h2>
        {formError ? (
          <div
            role="alert"
            className="mb-4 flex items-center gap-2 rounded-lg border border-corp-error-30 bg-corp-error-10 px-3 py-2 text-sm text-corp-status-error"
          >
            <AlertTriangle className="h-4 w-4 shrink-0" aria-hidden="true" />
            <span>{formError}</span>
          </div>
        ) : null}
        <form onSubmit={handleSubmit} className="space-y-4">
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-sm font-medium">Code *</label>
              <input
                type="text"
                required
                value={form.code}
                onChange={(e) => setForm({ ...form, code: e.target.value })}
                className="w-full rounded-md border border-corp-default bg-corp-surface px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-sm font-medium">Title *</label>
              <input
                type="text"
                required
                value={form.title}
                onChange={(e) => setForm({ ...form, title: e.target.value })}
                className="w-full rounded-md border border-corp-default bg-corp-surface px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-sm font-medium">Category</label>
              <select
                value={form.category}
                onChange={(e) => setForm({ ...form, category: e.target.value })}
                className="w-full rounded-md border border-corp-default bg-corp-surface px-3 py-2 text-sm"
              >
                <option value="GENERAL">General</option>
                <option value="SECURITY">Security</option>
                <option value="PRIVACY">Privacy</option>
                <option value="OPERATIONAL">Operational</option>
                <option value="FINANCIAL">Financial</option>
                <option value="REGULATORY">Regulatory</option>
              </select>
            </div>
            <div>
              <label className="mb-1 block text-sm font-medium">Status</label>
              <select
                value={form.status}
                onChange={(e) => setForm({ ...form, status: e.target.value })}
                className="w-full rounded-md border border-corp-default bg-corp-surface px-3 py-2 text-sm"
              >
                <option value="DRAFT">Draft</option>
                <option value="ACTIVE">Active</option>
                <option value="RETIRED">Retired</option>
              </select>
            </div>
          </div>
          <div>
            <label className="mb-1 block text-sm font-medium">Review Due Date</label>
            <input
              type="date"
              value={form.reviewDueAt}
              onChange={(e) => setForm({ ...form, reviewDueAt: e.target.value })}
              className="w-full rounded-md border border-corp-default bg-corp-surface px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label className="mb-1 block text-sm font-medium">Description</label>
            <textarea
              value={form.description}
              onChange={(e) => setForm({ ...form, description: e.target.value })}
              rows={3}
              className="w-full rounded-md border border-corp-default bg-corp-surface px-3 py-2 text-sm"
            />
          </div>
          <div className="flex justify-end gap-3 pt-4">
            <button
              type="button"
              onClick={onClose}
              className="rounded-md border border-corp-default px-4 py-2 text-sm font-medium"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={submitting}
              className="rounded-md bg-[var(--corp-accent,#b77d5b)] px-4 py-2 text-sm font-medium text-white disabled:opacity-50"
            >
              {submitting ? "Creating..." : "Create Policy"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

function CreateRiskModal({
  onClose,
  onSuccess,
}: {
  onClose: () => void;
  onSuccess: () => void;
}) {
  const [form, setForm] = useState({
    code: "",
    title: "",
    category: "OPERATIONAL",
    likelihood: 1,
    impact: 1,
    status: "OPEN",
    ownerUserId: "",
    description: "",
  });
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const clampRating = (raw: string) => {
    const parsed = parseInt(raw, 10);
    if (!Number.isFinite(parsed)) return 1;
    return Math.min(5, Math.max(1, parsed));
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    setFormError(null);
    try {
      await cmsAdminApi.createRisk?.(form);
      onSuccess();
      onClose();
    } catch (error: unknown) {
      const msg =
        (error as { response?: { data?: { message?: string } } })?.response?.data?.message ||
        "Failed to create risk entry. Please check your inputs and permissions.";
      setFormError(msg);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
      <div className="max-h-[85vh] w-full max-w-2xl overflow-y-auto rounded-xl border border-corp-default bg-corp-surface p-6 text-corp-heading shadow-xl">
        <h2 className="mb-4 text-xl font-bold">Create Risk</h2>
        {formError ? (
          <div
            role="alert"
            className="mb-4 flex items-center gap-2 rounded-lg border border-corp-error-30 bg-corp-error-10 px-3 py-2 text-sm text-corp-status-error"
          >
            <AlertTriangle className="h-4 w-4 shrink-0" aria-hidden="true" />
            <span>{formError}</span>
          </div>
        ) : null}
        <form onSubmit={handleSubmit} className="space-y-4">
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-sm font-medium">Code *</label>
              <input
                type="text"
                required
                value={form.code}
                onChange={(e) => setForm({ ...form, code: e.target.value })}
                className="w-full rounded-md border border-corp-default bg-corp-surface px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-sm font-medium">Title *</label>
              <input
                type="text"
                required
                value={form.title}
                onChange={(e) => setForm({ ...form, title: e.target.value })}
                className="w-full rounded-md border border-corp-default bg-corp-surface px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-sm font-medium">Category</label>
              <select
                value={form.category}
                onChange={(e) => setForm({ ...form, category: e.target.value })}
                className="w-full rounded-md border border-corp-default bg-corp-surface px-3 py-2 text-sm"
              >
                <option value="OPERATIONAL">Operational</option>
                <option value="STRATEGIC">Strategic</option>
                <option value="FINANCIAL">Financial</option>
                <option value="COMPLIANCE">Compliance</option>
                <option value="REPUTATIONAL">Reputational</option>
                <option value="TECHNOLOGY">Technology</option>
              </select>
            </div>
            <div>
              <label className="mb-1 block text-sm font-medium">Status</label>
              <select
                value={form.status}
                onChange={(e) => setForm({ ...form, status: e.target.value })}
                className="w-full rounded-md border border-corp-default bg-corp-surface px-3 py-2 text-sm"
              >
                <option value="OPEN">Open</option>
                <option value="MITIGATING">Mitigating</option>
                <option value="ACCEPTED">Accepted</option>
                <option value="CLOSED">Closed</option>
              </select>
            </div>
          </div>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-sm font-medium">Likelihood (1-5)</label>
              <input
                type="number"
                min="1"
                max="5"
                value={form.likelihood}
                onChange={(e) => setForm({ ...form, likelihood: clampRating(e.target.value) })}
                className="w-full rounded-md border border-corp-default bg-corp-surface px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-sm font-medium">Impact (1-5)</label>
              <input
                type="number"
                min="1"
                max="5"
                value={form.impact}
                onChange={(e) => setForm({ ...form, impact: clampRating(e.target.value) })}
                className="w-full rounded-md border border-corp-default bg-corp-surface px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div>
            <label className="mb-1 block text-sm font-medium">Description</label>
            <textarea
              value={form.description}
              onChange={(e) => setForm({ ...form, description: e.target.value })}
              rows={3}
              className="w-full rounded-md border border-corp-default bg-corp-surface px-3 py-2 text-sm"
            />
          </div>
          <div className="flex justify-end gap-3 pt-4">
            <button
              type="button"
              onClick={onClose}
              className="rounded-md border border-corp-default px-4 py-2 text-sm font-medium"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={submitting}
              className="rounded-md bg-[var(--corp-accent,#b77d5b)] px-4 py-2 text-sm font-medium text-white disabled:opacity-50"
            >
              {submitting ? "Creating..." : "Create Risk"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}