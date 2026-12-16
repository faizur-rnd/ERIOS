"use client";

import React, { useEffect, useState } from "react";
import { Users, Shield, Calendar, Plus, CheckCircle, AlertTriangle, Clock, XCircle } from "lucide-react";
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

export default function AdminAccessReviewsPage() {
  const [reviews, setReviews] = useState<AccessReviewDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [showCreate, setShowCreate] = useState(false);
  const [selectedReview, setSelectedReview] = useState<AccessReviewDto | null>(null);

  useEffect(() => {
    loadReviews();
  }, []);

  const loadReviews = async () => {
    setLoading(true);
    try {
      const data = await cmsAdminApi.listAccessReviews?.();
      setReviews(data ?? []);
    } catch {
      setReviews([]);
    } finally {
      setLoading(false);
    }
  };

  const getStatusBadge = (status: string) => {
    const variants: Record<string, { class: string; icon: React.ReactNode }> = {
      DRAFT: { class: "bg-gray-100 text-gray-700", icon: <Clock className="h-3 w-3 mr-1" /> },
      ACTIVE: { class: "bg-blue-100 text-blue-800", icon: <Shield className="h-3 w-3 mr-1" /> },
      COMPLETED: { class: "bg-green-100 text-green-800", icon: <CheckCircle className="h-3 w-3 mr-1" /> },
      CANCELLED: { class: "bg-red-100 text-red-800", icon: <XCircle className="h-3 w-3 mr-1" /> },
    };
    return variants[status] || { class: "bg-gray-100 text-gray-700", icon: null };
  };

  const getProgress = (review: AccessReviewDto) => {
    if (review.decisions.length === 0) return 0;
    const decided = review.decisions.filter((d) => d.decision !== "PENDING").length;
    return Math.round((decided / review.decisions.length) * 100);
  };

  const handleViewDetails = (review: AccessReviewDto) => {
    setSelectedReview(review);
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold">Access Reviews</h1>
          <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
            Periodic review of user access rights and role assignments for compliance.
          </p>
        </div>
        <button
          type="button"
          onClick={() => setShowCreate(true)}
          className="inline-flex items-center gap-1.5 rounded-md border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-accent,#b77d5b)] px-3 py-2 text-sm font-medium text-white hover:bg-[var(--corp-accent,#b77d5b)]/90"
        >
          <Plus className="h-4 w-4" />
          Create Review
        </button>
      </div>

      {loading ? (
        <LoadingSkeleton cards={4} />
      ) : reviews.length === 0 ? (
        <EmptyState
          icon={Shield}
          title="No access reviews scheduled"
          description="Create access reviews to periodically validate user permissions and role assignments."
          actionLabel="Create Review"
          onAction={() => setShowCreate(true)}
        />
      ) : (
        <div className="overflow-x-auto rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)]">
          <table className="w-full text-start text-sm">
            <thead className="border-b border-[var(--corp-border,#e5e3df)] text-sm uppercase text-[var(--corp-secondary,#77838e)]">
              <tr>
                <th className="px-4 py-3">Review Name</th>
                <th className="px-4 py-3">Scope</th>
                <th className="px-4 py-3">Reviewers</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3">Progress</th>
                <th className="px-4 py-3">Due Date</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[var(--corp-border,#e5e3df)]">
              {reviews.map((review) => {
                const statusInfo = getStatusBadge(review.status);
                const progress = getProgress(review);
                const isOverdue = new Date(review.dueDate) < new Date() && review.status !== "COMPLETED";

                return (
                  <tr key={review.id}>
                    <td className="px-4 py-3 font-semibold text-sm">{review.name}</td>
                    <td className="px-4 py-3 text-sm text-[var(--corp-secondary,#77838e)]">
                      {review.scopeType} {review.scopeId ? `(${review.scopeId.slice(0, 8)}...)` : ""}
                    </td>
                    <td className="px-4 py-3 text-sm">
                      <span className="inline-flex items-center px-2 py-0.5 rounded text-xs font-medium bg-[var(--corp-accent,#b77d5b)]/15 text-[var(--corp-accent,#b77d5b)]">
                        {review.reviewerIds.length} reviewer(s)
                      </span>
                    </td>
                    <td className="px-4 py-3">
                      <span className={`inline-flex items-center px-2 py-0.5 rounded text-xs font-medium ${statusInfo.class}`}>
                        {statusInfo.icon}
                        {review.status}
                      </span>
                    </td>
                    <td className="px-4 py-3">
                      <div className="w-32">
                        <div className="h-2 bg-[var(--corp-border,#e5e3df)] rounded-full overflow-hidden">
                          <div
                            className={`h-full transition-all ${
                              progress === 100 ? "bg-green-500" : progress > 0 ? "bg-[var(--corp-accent,#b77d5b)]" : "bg-gray-300"
                            }`}
                            style={{ width: `${progress}%` }}
                          />
                        </div>
                        <span className="text-xs text-[var(--corp-secondary,#77838e)]">{progress}%</span>
                      </div>
                    </td>
                    <td className="px-4 py-3">
                      <span className={`text-sm ${isOverdue && review.status !== "COMPLETED" ? "text-red-600 font-medium" : "text-[var(--corp-secondary,#77838e)]"}`}>
                        {new Date(review.dueDate).toLocaleDateString()}
                        {isOverdue && review.status !== "COMPLETED" && (
                          <AlertTriangle className="inline h-3.5 w-3.5 ml-1" />
                        )}
                      </span>
                    </td>
                    <td className="px-4 py-3 text-right">
                      <button
                        onClick={() => handleViewDetails(review)}
                        className="inline-flex items-center gap-1.5 rounded-md border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] px-3 py-1.5 text-sm font-medium text-[var(--corp-heading,#263442)] hover:border-[var(--corp-accent,#b77d5b)]"
                      >
                        <Users className="h-4 w-4" />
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

      {/* Create Review Modal */}
      {showCreate && (
        <CreateReviewModal onClose={() => setShowCreate(false)} onSuccess={loadReviews} />
      )}

      {/* Review Details Modal */}
      {selectedReview && (
        <ReviewDetailsModal
          review={selectedReview}
          onClose={() => setSelectedReview(null)}
          onUpdate={loadReviews}
        />
      )}
    </div>
  );
}

function CreateReviewModal({ onClose, onSuccess }: { onClose: () => void; onSuccess: () => void }) {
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
    setSubmitting(true);
    try {
      await cmsAdminApi.createAccessReview?.(form);
      onSuccess();
      onClose();
    } catch (error) {
      console.error("Failed to create review:", error);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
      <div className="w-full max-w-2xl rounded-xl bg-white p-6 shadow-xl max-h-[80vh] overflow-y-auto">
        <h2 className="text-xl font-bold mb-4">Create Access Review</h2>
        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="block text-sm font-medium mb-1">Review Name *</label>
            <input
              type="text"
              required
              value={form.name}
              onChange={(e) => setForm({ ...form, name: e.target.value })}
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
          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium mb-1">Scope Type</label>
              <select
                value={form.scopeType}
                onChange={(e) => setForm({ ...form, scopeType: e.target.value })}
                className="w-full rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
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
              <label className="block text-sm font-medium mb-1">Scope ID (optional)</label>
              <input
                type="text"
                value={form.scopeId}
                onChange={(e) => setForm({ ...form, scopeId: e.target.value })}
                className="w-full rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
                placeholder="Leave blank for current context"
              />
            </div>
          </div>
          <div>
            <label className="block text-sm font-medium mb-1">Reviewers *</label>
            {loadingUsers ? (
              <div className="text-sm text-[var(--corp-secondary,#77838e)]">Loading users...</div>
            ) : (
              <div className="space-y-2">
                {users.map((user) => (
                  <label key={user.id} className="flex items-center gap-2 cursor-pointer">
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
                      className="rounded border-[var(--corp-border,#e5e3df)]"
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
            <label className="block text-sm font-medium mb-1">Due Date *</label>
            <input
              type="date"
              required
              value={form.dueDate}
              onChange={(e) => setForm({ ...form, dueDate: e.target.value })}
              className="w-full rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-sm"
            />
          </div>
          <div className="flex justify-end gap-3 pt-4">
            <button type="button" onClick={onClose} className="rounded-md border border-[var(--corp-border,#e5e3df)] px-4 py-2 text-sm font-medium">
              Cancel
            </button>
            <button type="submit" disabled={submitting} className="rounded-md bg-[var(--corp-accent,#b77d5b)] px-4 py-2 text-sm font-medium text-white disabled:opacity-50">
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

  const handleDecision = async (decisionId: string, decision: "APPROVE" | "REVOKE", comment?: string) => {
    setSubmitting(decisionId);
    try {
      await cmsAdminApi.submitReviewDecision?.(decisionId, { decision, comment });
      setDecisions((prev) =>
        prev.map((d) =>
          d.id === decisionId ? { ...d, decision, comment, decidedAt: new Date().toISOString() } : d
        )
      );
    } catch (error) {
      console.error("Failed to submit decision:", error);
    } finally {
      setSubmitting(null);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
      <div className="w-full max-w-4xl rounded-xl bg-white p-6 shadow-xl max-h-[80vh] overflow-y-auto">
        <div className="flex items-center justify-between mb-6">
          <div>
            <h2 className="text-xl font-bold">{review.name}</h2>
            <p className="text-sm text-[var(--corp-secondary,#77838e)] mt-1">{review.description}</p>
          </div>
          <button onClick={onClose} className="text-[var(--corp-secondary,#77838e)] hover:text-[var(--corp-heading,#263442)]">
            <XCircle className="h-6 w-6" />
          </button>
        </div>

        <div className="grid grid-cols-3 gap-4 mb-6 p-4 bg-[var(--corp-background,#f3f1ed)] rounded-lg">
          <div>
            <p className="text-xs text-[var(--corp-secondary,#77838e)]">Scope</p>
            <p className="font-medium">{review.scopeType}</p>
          </div>
          <div>
            <p className="text-xs text-[var(--corp-secondary,#77838e)]">Due Date</p>
            <p className="font-medium">{new Date(review.dueDate).toLocaleDateString()}</p>
          </div>
          <div>
            <p className="text-xs text-[var(--corp-secondary,#77838e)]">Status</p>
            <span className={`inline-flex items-center px-2 py-0.5 rounded text-xs font-medium ${getStatusBadge(review.status).class}`}>
              {review.status}
            </span>
          </div>
        </div>

        <h3 className="text-lg font-semibold mb-4">Review Decisions</h3>

        {decisions.length === 0 ? (
          <div className="text-center py-8 text-[var(--corp-secondary,#77838e)]">
            No role assignments to review for this scope.
          </div>
        ) : (
          <div className="space-y-3">
            {decisions.map((decision) => (
              <div key={decision.id} className="border border-[var(--corp-border,#e5e3df)] rounded-lg p-4">
                <div className="flex items-start justify-between gap-4">
                  <div className="flex-1">
                    <div className="flex items-center gap-2 mb-1">
                      <span className="font-medium">{decision.userName}</span>
                      <span className="text-sm text-[var(--corp-secondary,#77838e)]">({decision.roleName})</span>
                    </div>
                    <p className="text-sm text-[var(--corp-secondary,#77838e)]">
                      Reviewer: {decision.userId} • Decision: {decision.decision}
                    </p>
                    {decision.comment && (
                      <p className="text-sm mt-1 text-[var(--corp-body,#59636d)] italic">"{decision.comment}"</p>
                    )}
                  </div>
                  <div className="flex items-center gap-2">
                    {decision.decision === "PENDING" ? (
                      <>
                        <button
                          disabled={submitting === decision.id}
                          onClick={() => handleDecision(decision.id, "APPROVE")}
                          className="rounded-md bg-green-100 px-3 py-1.5 text-sm font-medium text-green-700 hover:bg-green-200 disabled:opacity-50"
                        >
                          {submitting === decision.id ? "Approving..." : "Approve"}
                        </button>
                        <button
                          disabled={submitting === decision.id}
                          onClick={() => handleDecision(decision.id, "REVOKE")}
                          className="rounded-md bg-red-100 px-3 py-1.5 text-sm font-medium text-red-700 hover:bg-red-200 disabled:opacity-50"
                        >
                          {submitting === decision.id ? "Revoking..." : "Revoke"}
                        </button>
                      </>
                    ) : decision.decision === "APPROVE" ? (
                      <span className="inline-flex items-center px-2 py-0.5 rounded text-xs font-medium bg-green-100 text-green-800">
                        <CheckCircle className="h-3 w-3 mr-1" />
                        Approved
                      </span>
                    ) : (
                      <span className="inline-flex items-center px-2 py-0.5 rounded text-xs font-medium bg-red-100 text-red-800">
                        <XCircle className="h-3 w-3 mr-1" />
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

function getStatusBadge(status: string) {
  const variants: Record<string, { class: string; icon: React.ReactNode }> = {
    DRAFT: { class: "bg-gray-100 text-gray-700", icon: <Clock className="h-3 w-3 mr-1" /> },
    ACTIVE: { class: "bg-blue-100 text-blue-800", icon: <Shield className="h-3 w-3 mr-1" /> },
    COMPLETED: { class: "bg-green-100 text-green-800", icon: <CheckCircle className="h-3 w-3 mr-1" /> },
    CANCELLED: { class: "bg-red-100 text-red-800", icon: <XCircle className="h-3 w-3 mr-1" /> },
  };
  return variants[status] || { class: "bg-gray-100 text-gray-700", icon: null };
}