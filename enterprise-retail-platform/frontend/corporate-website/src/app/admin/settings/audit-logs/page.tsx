"use client";

import React, { useEffect, useState } from "react";
import { Download } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type { CmsAuditLogDto } from "@/types/cms";
import { LoadingSkeleton } from "@/components/common/LoadingSkeleton";
import { EmptyState } from "@/components/common/EmptyState";

export default function AdminAuditLogsPage() {
  const [logs, setLogs] = useState<CmsAuditLogDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [entityFilter, setEntityFilter] = useState("");

  useEffect(() => {
    cmsAdminApi.listAuditLogs().then((data) => {
      setLogs(data);
      setLoading(false);
    });
  }, []);

  const filtered = logs.filter((l) =>
    entityFilter ? l.entityType.toLowerCase().includes(entityFilter.toLowerCase()) : true,
  );

  const exportCsv = () => {
    const header = "timestamp,actor,action,entityType,entityId\n";
    const rows = filtered
      .map((l) => `${l.createdAt},${l.actorName ?? ""},${l.action},${l.entityType},${l.entityId ?? ""}`)
      .join("\n");
    const blob = new Blob([header + rows], { type: "text/csv;charset=utf-8;" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = "cms-audit-logs.csv";
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold">CMS Audit Logs</h1>
          <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
            Last 100 audited CMS actions across content, publishing, media, and enquiries.
          </p>
        </div>
        <div className="flex items-center gap-3">
          <input
            type="search"
            placeholder="Filter by entity type..."
            value={entityFilter}
            onChange={(e) => setEntityFilter(e.target.value)}
            className="rounded-md border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] px-3 py-2 text-sm"
          />
          <button
            type="button"
            onClick={exportCsv}
            className="inline-flex items-center gap-1.5 rounded-md border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] px-3 py-2 text-sm font-medium"
          >
            <Download className="h-4 w-4" />
            Export CSV
          </button>
        </div>
      </div>

      {loading ? (
        <LoadingSkeleton cards={3} />
      ) : filtered.length === 0 ? (
        <EmptyState
          title="No audit logs recorded"
          description="Actions performed in the CMS Command Centre will appear here."
        />
      ) : (
        <div className="overflow-x-auto rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)]">
          <table className="w-full text-start text-sm">
            <thead className="border-b border-[var(--corp-border,#e5e3df)] text-sm uppercase text-[var(--corp-secondary,#77838e)]">
              <tr>
                <th className="px-4 py-3">Timestamp</th>
                <th className="px-4 py-3">Actor</th>
                <th className="px-4 py-3">Action</th>
                <th className="px-4 py-3">Entity Type</th>
                <th className="px-4 py-3">Entity ID</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[var(--corp-border,#e5e3df)]">
              {filtered.map((log) => (
                <tr key={log.id}>
                  <td className="px-4 py-3 text-sm">{new Date(log.createdAt).toLocaleString()}</td>
                  <td className="px-4 py-3 font-medium">{log.actorName || "system"}</td>
                  <td className="px-4 py-3 font-mono text-sm">{log.action}</td>
                  <td className="px-4 py-3 text-sm">{log.entityType}</td>
                  <td className="px-4 py-3 font-mono text-sm">{log.entityId ?? "—"}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
