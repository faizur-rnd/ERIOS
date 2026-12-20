"use client";

import React, { useEffect, useState } from "react";
import { CheckCircle2, Clock, History, Send } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type { ContentApprovalDto, ContentRevisionDto, PublishingStatus } from "@/types/cms";

interface PublishingWorkflowProps {
  entityType: string;
  entityId: string;
  currentStatus: PublishingStatus;
  onStatusChanged: (newStatus: PublishingStatus) => void;
}

export function PublishingWorkflow({
  entityType,
  entityId,
  currentStatus,
  onStatusChanged,
}: PublishingWorkflowProps) {
  const [comment, setComment] = useState("");
  const [scheduledAt, setScheduledAt] = useState("");
  const [approvals, setApprovals] = useState<ContentApprovalDto[]>([]);
  const [revisions, setRevisions] = useState<ContentRevisionDto[]>([]);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loadHistory = async () => {
    try {
      const [appList, revList] = await Promise.all([
        cmsAdminApi.getApprovals(entityType, entityId),
        cmsAdminApi.getRevisions(entityType, entityId),
      ]);
      setApprovals(appList);
      setRevisions(revList);
    } catch {
      setError("Failed to load workflow history.");
    }
  };

  useEffect(() => {
    if (entityId) loadHistory();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [entityType, entityId]);

  const trigger = async (target: PublishingStatus) => {
    setBusy(true);
    setError(null);
    try {
      await cmsAdminApi.transitionWorkflow(
        entityType,
        entityId,
        target,
        comment || undefined,
        target === "SCHEDULED" && scheduledAt ? new Date(scheduledAt).toISOString() : undefined,
      );
      onStatusChanged(target);
      setComment("");
      await loadHistory();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Transition failed");
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-5 rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5">
      <div className="flex items-center justify-between">
        <h3 className="font-semibold">Publishing Workflow</h3>
        <span className="rounded-full bg-[var(--corp-accent-15,#f3ece7)] px-3 py-1 text-sm font-bold text-[var(--corp-heading,#263442)]">
          {currentStatus}
        </span>
      </div>

      <textarea
        rows={2}
        placeholder="Reviewer / publisher comment (optional)"
        value={comment}
        onChange={(e) => setComment(e.target.value)}
        className="w-full rounded-md border border-[var(--corp-border,#e5e3df)] bg-transparent p-2.5 text-sm"
      />

      <div className="flex flex-wrap gap-2">
        {currentStatus === "DRAFT" && (
          <button
            type="button"
            disabled={busy}
            onClick={() => trigger("REVIEW")}
            className="inline-flex items-center gap-1.5 rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-1.5 text-sm font-semibold hover:bg-black/5"
          >
            <Send className="h-3.5 w-3.5" />
            Submit for Review
          </button>
        )}
        {currentStatus === "REVIEW" && (
          <>
            <button
              type="button"
              disabled={busy}
              onClick={() => trigger("APPROVED")}
              className="inline-flex items-center gap-1.5 rounded-md bg-corp-status-success px-3 py-1.5 text-sm font-semibold text-white hover:opacity-90"
            >
              <CheckCircle2 className="h-3.5 w-3.5" />
              Approve
            </button>
            <button
              type="button"
              disabled={busy}
              onClick={() => trigger("DRAFT")}
              className="rounded-md border border-corp-error-30 px-3 py-1.5 text-sm font-semibold text-corp-status-error hover:bg-corp-error-10"
            >
              Reject to Draft
            </button>
          </>
        )}
        {(currentStatus === "APPROVED" || currentStatus === "DRAFT") && (
          <button
            type="button"
            disabled={busy}
            onClick={() => trigger("PUBLISHED")}
            className="rounded-md bg-[var(--corp-accent,#b77d5b)] px-3 py-1.5 text-sm font-semibold text-[#17232d]"
          >
            Publish Now
          </button>
        )}
        {currentStatus === "PUBLISHED" && (
          <button
            type="button"
            disabled={busy}
            onClick={() => trigger("DRAFT")}
            className="rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-1.5 text-sm font-semibold"
          >
            Unpublish to Draft
          </button>
        )}
      </div>

      {currentStatus === "APPROVED" && (
        <div className="flex flex-wrap items-center gap-2 pt-2">
          <input
            type="datetime-local"
            value={scheduledAt}
            onChange={(e) => setScheduledAt(e.target.value)}
            className="rounded-md border border-[var(--corp-border,#e5e3df)] bg-transparent px-2.5 py-1.5 text-sm"
          />
          <button
            type="button"
            disabled={busy || !scheduledAt}
            onClick={() => trigger("SCHEDULED")}
            className="inline-flex items-center gap-1.5 rounded-md bg-[var(--corp-primary,#34495e)] px-3 py-1.5 text-sm font-semibold text-white disabled:opacity-50"
          >
            <Clock className="h-3.5 w-3.5" />
            Schedule
          </button>
        </div>
      )}

      {error && <p role="alert" className="text-sm text-corp-status-error">{error}</p>}

      {approvals.length > 0 && (
        <div className="border-t border-[var(--corp-border,#e5e3df)] pt-3">
          <h4 className="text-sm font-semibold uppercase tracking-wider text-[var(--corp-secondary,#77838e)]">
            Approval Trail
          </h4>
          <ul className="mt-2 space-y-1.5 text-sm">
            {approvals.slice(0, 5).map((a) => (
              <li key={a.id} className="flex justify-between gap-2">
                <span>
                  {a.fromStatus} → <strong>{a.toStatus}</strong>
                  {a.comment ? ` — ${a.comment}` : ""}
                </span>
                <span className="text-[var(--corp-secondary,#77838e)]">{a.reviewerName}</span>
              </li>
            ))}
          </ul>
        </div>
      )}

      {revisions.length > 0 && (
        <div className="border-t border-[var(--corp-border,#e5e3df)] pt-3">
          <h4 className="flex items-center gap-1.5 text-sm font-semibold uppercase tracking-wider text-[var(--corp-secondary,#77838e)]">
            <History className="h-3.5 w-3.5" />
            Revisions ({revisions.length})
          </h4>
          <ul className="mt-2 space-y-1 text-sm">
            {revisions.slice(0, 5).map((r) => (
              <li key={r.id} className="flex justify-between">
                <span>
                  v{r.versionNumber}: {r.changeNote || "Saved"}
                </span>
                <span className="text-[var(--corp-secondary,#77838e)]">
                  {new Date(r.createdAt).toLocaleDateString()}
                </span>
              </li>
            ))}
          </ul>
        </div>
      )}
    </div>
  );
}
