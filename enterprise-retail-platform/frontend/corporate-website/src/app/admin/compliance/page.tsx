"use client";

import React, { useCallback, useEffect, useState } from "react";
import { Shield, AlertTriangle, Plus, FileText, ChevronDown, ChevronUp } from "lucide-react";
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
  const [showCreatePolicy, setShowCreatePolicy] = useState(false);
  const [showCreateRisk, setShowCreateRisk] = useState(false);

  const loadData = useCallback(async () => {
    setLoading(true);
    if (activeTab === "policies") {
      const data = await cmsAdminApi.listPolicies?.();
      setPolicies(data ?? []);
    } else {
      const data = await cmsAdminApi.listRisks?.();
      setRisks(data ?? []);
    }
    setLoading(false);
  }, [activeTab]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const getStatusBadge = (status: string) => {
    const variants: Record<string, string> = {
      ACTIVE: "bg-green-100 text-green-800",
      DRAFT: "bg-gray-100 text-gray-700",
      RETIRED: "bg-slate-100 text-slate-700",
      OPEN: "bg-red-100 text-red-800",
      MITIGATING: "bg-amber-100 text-amber-800",
      ACCEPTED: "bg-blue-100 text-blue-800",
      CLOSED: "bg-green-100 text-green-800",
    };
    return variants[status] || "bg-gray-100 text-gray-700";
  };

  const getRiskScoreColor = (score: number) => {
    if (score >= 15) return "text-red-700 bg-red-100";
    if (score >= 10) return "text-amber-700 bg-amber-100";
    if (score >= 5) return "text-yellow-700 bg-yellow-100";
    return "text-green-700 bg-green-100";
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold">Governance &amp; Compliance</h1>
          <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
            Manage policies, risks, and compliance across the organization.
          </p>
        </div>
        <div className="flex items-center gap-2">
          {activeTab === "policies" ? (
            <button
              type="button"
              onClick={() => setShowCreatePolicy(true)}
              className="inline-flex items-center gap-1.5 rounded-md border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-accent,#b77d5b)] px-3 py-2 text-sm font-medium text-white hover:bg-[var(--corp-accent,#b77d5b)]/90"
            >
              <Plus className="h-4 w-4" />
              Create Policy
            </button>
          ) : (
            <button
              type="button"
              onClick={() => setShowCreateRisk(true)}
              className="inline-flex items-center gap-1.5 rounded-md border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-accent,#b77d5b)] px-3 py-2 text-sm font-medium text-white hover:bg-[var(--corp-accent,#b77d5b)]/90"
            >
              <Plus className="h-4 w-4" />
              Create Risk
            </button>
          )}
        </div>
      </div>

      <div className="flex gap-2 border-b border-[var(--corp-border,#e5e3df)]">
        <button
          onClick={() => setActiveTab("policies")}
          className={`px-4 py-2 text-sm font-medium border-b-2 transition-colors ${
            activeTab === "policies"
              ? "border-[var(--corp-accent,#b77d5b)] text-[var(--corp-accent,#b77d5b)]"
              : "border-transparent text-[var(--corp-secondary,#77838e)] hover:text-[var(--corp-heading,#263442)]"
          }`}
        >
          <FileText className="inline h-4 w-4 mr-1.5" />
          Policies
        </button>
        <button
          onClick={() => setActiveTab("risks")}
          className={`px-4 py-2 text-sm font-medium border-b-2 transition-colors ${
            activeTab === "risks"
              ? "border-[var(--corp-accent,#b77d5b)] text-[var(--corp-accent,#b77d5b)]"
              : "border-transparent text-[var(--corp-secondary,#77838e)] hover:text-[var(--corp-heading,#263442)]"
          }`}
        >
          <AlertTriangle className="inline h-4 w-4 mr-1.5" />
          Risks
        </button>
      </div>

      {loading ? (
        <LoadingSkeleton cards={4} />
      ) : activeTab === "policies" ? (
        policies.length === 0 ? (
          <EmptyState
            icon={FileText}
            title="No policies defined"
            description="Create your first governance policy to establish compliance baselines."
            actionLabel="Create Policy"
            onAction={() => setShowCreatePolicy(true)}
          />
        ) : (
          <div className="overflow-x-auto rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)]">
            <table className="w-full text-start text-sm">
              <thead className="border-b border-[var(--corp-border,#e5e3df)] text-sm uppercase text-[var(--corp-secondary,#77838e)]">
                <tr>
                  <th className="px-4 py-3">Code</th>
                  <th className="px-4 py-3">Title</th>
                  <th className="px-4 py-3">Category</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3">Review Due</th>
                  <th className="px-4 py-3 text-right">Created</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[var(--corp-border,#e5e3df)]">
                {policies.map((policy) => (
                  <tr key={policy.id}>
                    <td className="px-4 py-3 font-mono text-xs text-[var(--corp-primary,#34495e)]">{policy.code}</td>
                    <td className="px-4 py-3 font-semibold text-sm">{policy.title}</td>
                    <td className="px-4 py-3 text-sm text-[var(--corp-secondary,#77838e)]">{policy.category}</td>
                    <td className="px-4 py-3">
                      <span className={`inline-flex items-center px-2 py-0.5 rounded text-xs font-medium ${getStatusBadge(policy.status)}`}>
                        {policy.status}
                      </span>
                    </td>
                    <td className="px-4 py-3 text-sm text-[var(--corp-secondary,#77838e)]">
                      {policy.reviewDueAt ? new Date(policy.reviewDueAt).toLocaleDateString() : "—"}
                    </td>
                    <td className="px-4 py-3 text-right text-xs text-[var(--corp-secondary,#77838e)]">
                      {new Date(policy.createdAt).toLocaleDateString()}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )
      ) : (
        risks.length === 0 ? (
          <EmptyState
            icon={AlertTriangle}
            title="No risks identified"
            description="Create risk entries to track and mitigate organizational risks."
            actionLabel="Create Risk"
            onAction={() => setShowCreateRisk(true)}
          />
        ) : (
          <div className="overflow-x-auto rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)]">
            <table className="w-full text-start text-sm">
              <thead className="border-b border-[var(--corp-border,#e5e3df)] text-sm uppercase text-[var(--corp-secondary,#77838e)]">
                <tr>
                  <th className="px-4 py-3">Code</th>
                  <th className="px-4 py-3">Title</th>
                  <th className="px-4 py-3">Category</th>
                  <th className="px-4 py-3">Likelihood</th>
                  <th className="px-4 py-3">Impact</th>
                  <th className="px-4 py-3">Risk Score</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3 text-right">Created</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[var(--corp-border,#e5e3df)]">
                {risks.map((risk) => (
                  <tr key={risk.id}>
                    <td className="px-4 py-3 font-mono text-xs text-[var(--corp-primary,#34495e)]">{risk.code}</td>
                    <td className="px-4 py-3 font-semibold text-sm">{risk.title}</td>
                    <td className="px-4 py-3 text-sm text-[var(--corp-secondary,#77838e)]">{risk.category}</td>
                    <td className="px-4 py-3 text-center">{risk.likelihood}</td>
                    <td className="px-4 py-3 text-center">{risk.impact}</td>
                    <td className="px-4 py-3 text-center">
                      <span className={`inline-flex items-center px-2 py-0.5 rounded text-xs font-semibold ${getRiskScoreColor(risk.riskScore)}`}>
                        {risk.riskScore}
                      </span>
                    </td>
                    <td className="px-4 py-3">
                      <span className={`inline-flex items-center px-2 py-0.5 rounded text-xs font-medium ${getStatusBadge(risk.status)}`}>
                        {risk.status}
                      </span>
                    </td>
                    <td className="px-4 py-3 text-right text-xs text-[var(--corp-secondary,#77838e)]">
                      {new Date(risk.createdAt).toLocaleDateString()}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )
      )}

      {/* Create Policy Modal */}
      {showCreatePolicy && (
        <CreatePolicyModal onClose={() => setShowCreatePolicy(false)} onSuccess={loadData} />
      )}

      {/* Create Risk Modal */}
      {showCreateRisk && (
        <CreateRiskModal onClose={() => setShowCreateRisk(false)} onSuccess={loadData} />
      )}
    </div>
  );
}

function CreatePolicyModal({ onClose, onSuccess }: { onClose: () => void; onSuccess: () => void }) {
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

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      await cmsAdminApi.createPolicy?.(form);
      onSuccess();
      onClose();
    } catch (error) {
      console.error("Failed to create policy:", error);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
      <div className="w-full max-w-2xl rounded-xl bg-white p-6 shadow-xl">
        <h2 className="text-xl font-bold mb-4">Create Policy</h2>
        <form onSubmit={handleSubmit} className="space-y-4">
          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium mb-1">Code *</label>
              <input
                type="text"
                required
                value={form.code}
                onChange={(e) => setForm({ ...form, code: e.target.value })}
                className="w-full rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-sm font-medium mb-1">Title *</label>
              <input
                type="text"
                required
                value={form.title}
                onChange={(e) => setForm({ ...form, title: e.target.value })}
                className="w-full rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium mb-1">Category</label>
              <select
                value={form.category}
                onChange={(e) => setForm({ ...form, category: e.target.value })}
                className="w-full rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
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
              <label className="block text-sm font-medium mb-1">Status</label>
              <select
                value={form.status}
                onChange={(e) => setForm({ ...form, status: e.target.value })}
                className="w-full rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
              >
                <option value="DRAFT">Draft</option>
                <option value="ACTIVE">Active</option>
                <option value="RETIRED">Retired</option>
              </select>
            </div>
          </div>
          <div>
            <label className="block text-sm font-medium mb-1">Review Due Date</label>
            <input
              type="date"
              value={form.reviewDueAt}
              onChange={(e) => setForm({ ...form, reviewDueAt: e.target.value })}
              className="w-full rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label className="block text-sm font-medium mb-1">Description</label>
            <textarea
              value={form.description}
              onChange={(e) => setForm({ ...form, description: e.target.value })}
              rows={3}
              className="w-full rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
            />
          </div>
          <div className="flex justify-end gap-3 pt-4">
            <button type="button" onClick={onClose} className="rounded-md border border-[var(--corp-border,#e5e3df)] px-4 py-2 text-sm font-medium">
              Cancel
            </button>
            <button type="submit" disabled={submitting} className="rounded-md bg-[var(--corp-accent,#b77d5b)] px-4 py-2 text-sm font-medium text-white disabled:opacity-50">
              {submitting ? "Creating..." : "Create Policy"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

function CreateRiskModal({ onClose, onSuccess }: { onClose: () => void; onSuccess: () => void }) {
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

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      await cmsAdminApi.createRisk?.(form);
      onSuccess();
      onClose();
    } catch (error) {
      console.error("Failed to create risk:", error);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
      <div className="w-full max-w-2xl rounded-xl bg-white p-6 shadow-xl">
        <h2 className="text-xl font-bold mb-4">Create Risk</h2>
        <form onSubmit={handleSubmit} className="space-y-4">
          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium mb-1">Code *</label>
              <input
                type="text"
                required
                value={form.code}
                onChange={(e) => setForm({ ...form, code: e.target.value })}
                className="w-full rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-sm font-medium mb-1">Title *</label>
              <input
                type="text"
                required
                value={form.title}
                onChange={(e) => setForm({ ...form, title: e.target.value })}
                className="w-full rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium mb-1">Category</label>
              <select
                value={form.category}
                onChange={(e) => setForm({ ...form, category: e.target.value })}
                className="w-full rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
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
              <label className="block text-sm font-medium mb-1">Status</label>
              <select
                value={form.status}
                onChange={(e) => setForm({ ...form, status: e.target.value })}
                className="w-full rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
              >
                <option value="OPEN">Open</option>
                <option value="MITIGATING">Mitigating</option>
                <option value="ACCEPTED">Accepted</option>
                <option value="CLOSED">Closed</option>
              </select>
            </div>
          </div>
          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium mb-1">Likelihood (1-5)</label>
              <input
                type="number"
                min="1"
                max="5"
                value={form.likelihood}
                onChange={(e) => setForm({ ...form, likelihood: parseInt(e.target.value) })}
                className="w-full rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-sm font-medium mb-1">Impact (1-5)</label>
              <input
                type="number"
                min="1"
                max="5"
                value={form.impact}
                onChange={(e) => setForm({ ...form, impact: parseInt(e.target.value) })}
                className="w-full rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div>
            <label className="block text-sm font-medium mb-1">Description</label>
            <textarea
              value={form.description}
              onChange={(e) => setForm({ ...form, description: e.target.value })}
              rows={3}
              className="w-full rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
            />
          </div>
          <div className="flex justify-end gap-3 pt-4">
            <button type="button" onClick={onClose} className="rounded-md border border-[var(--corp-border,#e5e3df)] px-4 py-2 text-sm font-medium">
              Cancel
            </button>
            <button type="submit" disabled={submitting} className="rounded-md bg-[var(--corp-accent,#b77d5b)] px-4 py-2 text-sm font-medium text-white disabled:opacity-50">
              {submitting ? "Creating..." : "Create Risk"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}