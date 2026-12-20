"use client";

import React, { useEffect, useState } from "react";
import {
  AlertTriangle,
  CheckCircle,
  Clock,
  Plus,
  Search,
  Shield,
  Users,
  XCircle,
} from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import { LoadingSkeleton } from "@/components/common/LoadingSkeleton";
import { EmptyState } from "@/components/common/EmptyState";

interface AccessReviewDto {
  id: string;
  name: string;
  description?: string;
  scopeType: string;
  scopeId?: string;
  reviewerIds: string[];
  status: "DRAFT" | "ACTIVE" | "COMPLETED" | "CANCELLED";
  dueDate: string;
  createdAt: string;
  completedAt?: string;
  decisions: ReviewDecisionDto[];
}

interface ReviewDecisionDto {
  id: string;
  reviewId: string;
  userId: string;
  userName: string;
  roleId: string;
  roleName: string;
  decision: "APPROVE" | "REVOKE" | "PENDING";
  comment?: string;
  decidedAt?: string;
}

interface UserDto {
  id: string;
  email: string;
  firstName: string;
  lastName: string;
  tenantCode: string;
  tenantName: string;
  roleAssignments?: unknown[];
  storeAssignments?: unknown[];
  createdAt: string;
  updatedAt: string;
  status: string;
}

function getStatusBadge(status: string) {
  const variants: Record<string, { class: string; icon: React.ReactNode }> = {
    DRAFT: {
      class: "border border-corp-default bg-corp-app text-corp-muted",
      icon: <Clock className="mr-1 h-3 w-3" aria-hidden="true" />,
    },
    ACTIVE: {
      class: "border border-corp-info-30 bg-corp-info-10 text-corp-status-info",
      icon: <Shield className="mr-1 h-3 w-3" aria-hidden="true" />,
    },
    COMPLETED: {
      class: "border border-corp-success-30 bg-corp-success-10 text-corp-status-success",
      icon: <CheckCircle className="mr-1 h-3 w-3" aria-hidden="true" />,
    },
    CANCELLED: {
      class: "border border-corp-error-30 bg-corp-error-10 text-corp-status-error",
      icon: <XCircle className="mr-1 h-3 w-3" aria-hidden="true" />,
    },
  };
  return (
    variants[status] || {
      class: "border border-corp-default bg-corp-app text-corp-muted",
      icon: null,
    }
  );
}

export default function AdminAccessReviewsPage() {
  const [reviews, setReviews] = useState<AccessReviewDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [searchTerm, setSearchTerm] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [showCreate, setShowCreate] = useState(false);
  const [selectedReview, setSelectedReview] = useState<AccessReviewDto | null>(null);

  useEffect(() => {
    loadReviews();
  }, []);

  const loadReviews = async () => {
    setLoading(true);
    setErrorMsg(null);
    try {
      const data = await cmsAdminApi.listAccessReviews?.();
      setReviews(data ?? []);
    } catch {
      setReviews([]);
      setErrorMsg("Unable to load access reviews. Verify backend connectivity and permissions.");
    } finally {
      setLoading(false);
    }
  };

  const getProgress = (review: AccessReviewDto) => {
    if (review.decisions.length === 0) return 0;
    const decided = review.decisions.filter((d) => d.decision !== "PENDING").length;
    return Math.round((decided / review.decisions.length) * 100);
  };

  const filteredReviews = reviews.filter((r) => {
    const matchesStatus = statusFilter === "ALL" || r.status === statusFilter;
    const q = searchTerm.trim().toLowerCase();
    const matchesSearch =
      !q ||
      r.name.toLowerCase().includes(q) ||
      r.scopeType.toLowerCase().includes(q) ||
      (r.description?.toLowerCase().includes(q) ?? false);
    return matchesStatus && matchesSearch;
  });

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-corp-heading">Access Reviews</h1>
          <p className="mt-1 text-sm text-corp-body">
            Periodic review of user access rights and role assignments for compliance.
          </p>
        </div>
        <button
          type="button"
          onClick={() => setShowCreate(true)}
          className="inline-flex items-center gap-1.5 rounded-md bg-[var(--corp-accent,#b77d5b)] px-3.5 py-2 text-sm font-medium text-white hover:opacity-90"
        >
          <Plus className="h-4 w-4" aria-hidden="true" />
          Create Review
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
        <div className="relative flex-1 min-w-[220px] max-w-sm">
          <Search className="pointer-events-none absolute start-3 top-1/2 h-4 w-4 -translate-y-1/2 text-corp-muted" aria-hidden="true" />
          <input
            type="search"
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            placeholder="Search reviews or scopes..."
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
          <option value="DRAFT">Draft</option>
          <option value="ACTIVE">Active</option>
          <option value="COMPLETED">Completed</option>
          <option value="CANCELLED">Cancelled</option>
        </select>
      </div>

      {loading ? (
        <LoadingSkeleton cards={4} />
      ) : filteredReviews.length === 0 ? (
        <EmptyState
          icon={Shield}
          title={reviews.length === 0 ? "No access reviews scheduled" : "No matching access reviews"}
          description={
            reviews.length === 0
              ? "Create access reviews to periodically validate user permissions and role assignments."
              : "Adjust your search or status filter to view reviews."
          }
          actionLabel={reviews.length === 0 ? "Create Review" : undefined}
          onAction={reviews.length === 0 ? () => setShowCreate(true) : undefined}
        />
      ) : (
        <div className="overflow-x-auto rounded-xl border border-corp-default bg-corp-surface">
          <table className="w-full text-start text-sm">
            <thead className="border-b border-corp-default text-xs uppercase text-corp-muted">
              <tr>
                <th className="px-4 py-3 text-start">Review Name</th>
                <th className="px-4 py-3 text-start">Scope</th>
                <th className="px-4 py-3 text-start">Reviewers</th>
                <th className="px-4 py-3 text-start">Status</th>
                <th className="px-4 py-3 text-start">Progress</th>
                <th className="px-4 py-3 text-start">Due Date</th>
                <th className="px-4 py-3 text-end">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[var(--corp-border,#e5e3df)]">
              {filteredReviews.map((review) => {
                const statusInfo = getStatusBadge(review.status);
                const progress = getProgress(review);
                const isOverdue =
                  new Date(review.dueDate) < new Date() && review.status !== "COMPLETED";

                return (
                  <tr key={review.id}>
                    <td className="px-4 py-3 text-sm font-semibold text-corp-heading">
                      {review.name}
                    </td>
                    <td className="px-4 py-3 text-sm text-corp-muted">
                      {review.scopeType}{" "}
                      {review.scopeId ? `(${review.scopeId.slice(0, 8)}...)` : ""}
                    </td>
                    <td className="px-4 py-3 text-sm">
                      <span className="inline-flex items-center rounded bg-corp-accent-15 px-2 py-0.5 text-xs font-medium text-corp-brand-accent">
                        {review.reviewerIds.length} reviewer(s)
                      </span>
                    </td>
                    <td className="px-4 py-3">
                      <span
                        className={`inline-flex items-center rounded px-2 py-0.5 text-xs font-medium ${statusInfo.class}`}
                      >
                        {statusInfo.icon}
                        {review.status}
                      </span>
                    </td>
                    <td className="px-4 py-3">
                      <div className="w-32">
                        <div className="h-2 overflow-hidden rounded-full bg-corp-app">
                          <div
                            className={`h-full transition-all ${
                              progress === 100
                                ? "bg-corp-status-success"
                                : progress > 0
                                  ? "bg-[var(--corp-accent,#b77d5b)]"
                                  : "bg-[var(--corp-border,#e5e3df)]"
                            }`}
                            style={{ width: `${progress}%` }}
                          />
                        </div>
                        <span className="text-xs text-corp-muted">{progress}%</span>
                      </div>
                    </td>
                    <td className="px-4 py-3">
                      <span
                        className={`text-sm ${
                          isOverdue ? "font-medium text-corp-status-error" : "text-corp-muted"
                        }`}
                      >
                        {new Date(review.dueDate).toLocaleDateString()}
                        {isOverdue ? (
                          <AlertTriangle className="ms-1 inline h-3.5 w-3.5" aria-hidden="true" />
                        ) : null}
                      </span>
                    </td>
                    <td className="px-4 py-3 text-end">
                      <button
                        type="button"
                        onClick={() => setSelectedReview(review)}
                        className="inline-flex items-center gap-1.5 rounded-md border border-corp-default bg-corp-surface px-3 py-1.5 text-sm font-medium text-corp-heading hover:border-[var(--corp-accent,#b77d5b)]"
                      >
                        <Users className="h-4 w-4" aria-hidden="true" />
                        Details
                      </button>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}

      {showCreate ? (
        <CreateReviewModal onClose={() => setShowCreate(false)} onSuccess={loadReviews} />
      ) : null}

      {selectedReview ? (
        <ReviewDetailsModal
          review={selectedReview}
          onClose={() => setSelectedReview(null)}
          onUpdate={loadReviews}
        />
      ) : null}
    </div>
  );
}

function CreateReviewModal({
  onClose,
  onSuccess,
}: {
  onClose: () => void;
  onSuccess: () => void;
}) {
  const [form, setForm] = useState({
    name: "",
    description: "",
    scopeType: "TENANT",
    scopeId: "",
    reviewerIds: [] as string[],
    dueDate: "",
  });
  const [users, setUsers] = useState<UserDto[]>([]);
  const [loadingUsers, setLoadingUsers] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  useEffect(() => {
    loadUsers();
  }, []);

  const loadUsers = async () => {
    try {
      const data = await cmsAdminApi.listUsers?.();
      setUsers(data ?? []);
    } catch {
      setUsers([]);
    } finally {
      setLoadingUsers(false);
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setFormError(null);
    if (form.reviewerIds.length === 0) {
      setFormError("Please select at least one reviewer before creating this review.");
      return;
    }
    setSubmitting(true);
    try {
      await cmsAdminApi.createAccessReview?.(form);
      onSuccess();
      onClose();
    } catch (error: unknown) {
      const msg =
        (error as { response?: { data?: { message?: string } } })?.response?.data?.message ||
        "Failed to create access review. Please verify permissions and try again.";
      setFormError(msg);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
      <div className="max-h-[85vh] w-full max-w-2xl overflow-y-auto rounded-xl border border-corp-default bg-corp-surface p-6 text-corp-heading shadow-xl">
        <h2 className="mb-4 text-xl font-bold">Create Access Review</h2>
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
          <div>
            <label className="mb-1 block text-sm font-medium">Review Name *</label>
            <input
              type="text"
              required
              value={form.name}
              onChange={(e) => setForm({ ...form, name: e.target.value })}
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
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-sm font-medium">Scope Type</label>
              <select
                value={form.scopeType}
                onChange={(e) => setForm({ ...form, scopeType: e.target.value })}
                className="w-full rounded-md border border-corp-default bg-corp-surface px-3 py-2 text-sm"
              >
                <option value="PLATFORM">Platform</option>
                <option value="TENANT">Tenant</option>
                <option value="COUNTRY">Country</option>
                <option value="REGION">Region</option>
                <option value="LEGAL_ENTITY">Legal Entity</option>
                <option value="STORE">Store</option>
                <option value="DEPARTMENT">Department</option>
              </select>
            </div>
            <div>
              <label className="mb-1 block text-sm font-medium">Scope ID (optional)</label>
              <input
                type="text"
                value={form.scopeId}
                onChange={(e) => setForm({ ...form, scopeId: e.target.value })}
                className="w-full rounded-md border border-corp-default bg-corp-surface px-3 py-2 text-sm"
                placeholder="Leave blank for current context"
              />
            </div>
          </div>
          <div>
            <label className="mb-1 block text-sm font-medium">Reviewers *</label>
            {loadingUsers ? (
              <div className="text-sm text-corp-muted">Loading users...</div>
            ) : users.length === 0 ? (
              <div className="text-sm text-corp-muted">No users available to assign as reviewers.</div>
            ) : (
              <div className="max-h-40 space-y-2 overflow-y-auto rounded-md border border-corp-default p-3">
                {users.map((user) => (
                  <label key={user.id} className="flex cursor-pointer items-center gap-2">
                    <input
                      type="checkbox"
                      checked={form.reviewerIds.includes(user.id)}
                      onChange={(e) =>
                        setForm({
                          ...form,
                          reviewerIds: e.target.checked
                            ? [...form.reviewerIds, user.id]
                            : form.reviewerIds.filter((id) => id !== user.id),
                        })
                      }
                      className="rounded border-corp-default"
                    />
                    <span className="text-sm">
                      {user.firstName} {user.lastName} ({user.email})
                    </span>
                  </label>
                ))}
              </div>
            )}
          </div>
          <div>
            <label className="mb-1 block text-sm font-medium">Due Date *</label>
            <input
              type="date"
              required
              value={form.dueDate}
              onChange={(e) => setForm({ ...form, dueDate: e.target.value })}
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
              {submitting ? "Creating..." : "Create Review"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

function ReviewDetailsModal({
  review,
  onClose,
  onUpdate,
}: {
  review: AccessReviewDto;
  onClose: () => void;
  onUpdate: () => void;
}) {
  const [decisions, setDecisions] = useState<ReviewDecisionDto[]>(review.decisions);
  const [submitting, setSubmitting] = useState<string | null>(null);
  const [commentById, setCommentById] = useState<Record<string, string>>({});
  const [actionError, setActionError] = useState<string | null>(null);

  const handleDecision = async (decisionId: string, decision: "APPROVE" | "REVOKE") => {
    setSubmitting(decisionId);
    setActionError(null);
    const comment = commentById[decisionId]?.trim() || undefined;
    try {
      await cmsAdminApi.submitReviewDecision?.(decisionId, { decision, comment });
      setDecisions((prev) =>
        prev.map((d) =>
          d.id === decisionId
            ? { ...d, decision, comment, decidedAt: new Date().toISOString() }
            : d,
        ),
      );
      onUpdate();
    } catch (error: unknown) {
      const msg =
        (error as { response?: { data?: { message?: string } } })?.response?.data?.message ||
        "Failed to submit review decision. Please try again.";
      setActionError(msg);
    } finally {
      setSubmitting(null);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
      <div className="max-h-[85vh] w-full max-w-4xl overflow-y-auto rounded-xl border border-corp-default bg-corp-surface p-6 text-corp-heading shadow-xl">
        <div className="mb-6 flex items-center justify-between">
          <div>
            <h2 className="text-xl font-bold">{review.name}</h2>
            <p className="mt-1 text-sm text-corp-muted">{review.description}</p>
          </div>
          <button
            type="button"
            aria-label="Close details modal"
            onClick={onClose}
            className="text-corp-muted hover:text-corp-heading"
          >
            <XCircle className="h-6 w-6" aria-hidden="true" />
          </button>
        </div>

        {actionError ? (
          <div
            role="alert"
            className="mb-4 flex items-center gap-2 rounded-lg border border-corp-error-30 bg-corp-error-10 px-3 py-2 text-sm text-corp-status-error"
          >
            <AlertTriangle className="h-4 w-4 shrink-0" aria-hidden="true" />
            <span>{actionError}</span>
          </div>
        ) : null}

        <div className="mb-6 grid grid-cols-1 gap-4 rounded-lg bg-corp-app p-4 sm:grid-cols-3">
          <div>
            <p className="text-xs text-corp-muted">Scope</p>
            <p className="font-medium">{review.scopeType}</p>
          </div>
          <div>
            <p className="text-xs text-corp-muted">Due Date</p>
            <p className="font-medium">{new Date(review.dueDate).toLocaleDateString()}</p>
          </div>
          <div>
            <p className="text-xs text-corp-muted">Status</p>
            <span
              className={`inline-flex items-center rounded px-2 py-0.5 text-xs font-medium ${getStatusBadge(review.status).class}`}
            >
              {review.status}
            </span>
          </div>
        </div>

        <h3 className="mb-4 text-lg font-semibold">Review Decisions</h3>

        {decisions.length === 0 ? (
          <div className="py-8 text-center text-corp-muted">
            No role assignments to review for this scope.
          </div>
        ) : (
          <div className="space-y-3">
            {decisions.map((decision) => (
              <div
                key={decision.id}
                className="rounded-lg border border-corp-default p-4"
              >
                <div className="flex flex-wrap items-start justify-between gap-4">
                  <div className="flex-1 min-w-[200px]">
                    <div className="mb-1 flex items-center gap-2">
                      <span className="font-medium">{decision.userName}</span>
                      <span className="text-sm text-corp-muted">({decision.roleName})</span>
                    </div>
                    <p className="text-sm text-corp-muted">
                      Subject User ID: <span className="font-mono text-xs">{decision.userId}</span> • Decision: {decision.decision}
                    </p>
                    {decision.comment ? (
                      <p className="mt-1 text-sm italic text-corp-body">
                        &ldquo;{decision.comment}&rdquo;
                      </p>
                    ) : null}
                    {decision.decision === "PENDING" ? (
                      <input
                        type="text"
                        placeholder="Optional justification comment..."
                        value={commentById[decision.id] ?? ""}
                        onChange={(e) =>
                          setCommentById((prev) => ({ ...prev, [decision.id]: e.target.value }))
                        }
                        className="mt-2 w-full max-w-md rounded-md border border-corp-default bg-corp-surface px-2.5 py-1.5 text-xs"
                      />
                    ) : null}
                  </div>
                  <div className="flex items-center gap-2">
                    {decision.decision === "PENDING" ? (
                      <>
                        <button
                          type="button"
                          disabled={submitting === decision.id}
                          onClick={() => handleDecision(decision.id, "APPROVE")}
                          className="rounded-md border border-corp-success-30 bg-corp-success-10 px-3 py-1.5 text-sm font-medium text-corp-status-success hover:opacity-90 disabled:opacity-50"
                        >
                          {submitting === decision.id ? "Saving..." : "Approve"}
                        </button>
                        <button
                          type="button"
                          disabled={submitting === decision.id}
                          onClick={() => handleDecision(decision.id, "REVOKE")}
                          className="rounded-md border border-corp-error-30 bg-corp-error-10 px-3 py-1.5 text-sm font-medium text-corp-status-error hover:opacity-90 disabled:opacity-50"
                        >
                          {submitting === decision.id ? "Saving..." : "Revoke"}
                        </button>
                      </>
                    ) : decision.decision === "APPROVE" ? (
                      <span className="inline-flex items-center rounded border border-corp-success-30 bg-corp-success-10 px-2 py-0.5 text-xs font-medium text-corp-status-success">
                        <CheckCircle className="mr-1 h-3 w-3" aria-hidden="true" />
                        Approved
                      </span>
                    ) : (
                      <span className="inline-flex items-center rounded border border-corp-error-30 bg-corp-error-10 px-2 py-0.5 text-xs font-medium text-corp-status-error">
                        <XCircle className="mr-1 h-3 w-3" aria-hidden="true" />
                        Revoked
                      </span>
                    )}
                  </div>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}