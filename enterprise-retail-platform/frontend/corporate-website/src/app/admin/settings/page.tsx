"use client";

import React, { useEffect, useState } from "react";
import { ShieldCheck } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type { CmsAuditLogDto } from "@/types/cms";

export default function AdminSettingsPage() {
  const [logs, setLogs] = useState<CmsAuditLogDto[]>([]);

  useEffect(() => {
    cmsAdminApi.listAuditLogs().then(setLogs);
  }, []);

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold">Settings &amp; Audit Trail</h1>
        <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
          Keycloak RBAC roles and administrative audit logs.
        </p>
      </div>

      <div className="rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6">
        <div className="flex items-center gap-2">
          <ShieldCheck className="h-5 w-5 text-[var(--corp-primary,#34495e)]" aria-hidden="true" />
          <h2 className="font-semibold">Recent CMS Audit Logs ({logs.length})</h2>
        </div>
        {logs.length === 0 ? (
          <p className="mt-3 text-sm text-[var(--corp-secondary,#77838e)]">
            No audit events recorded or authentication required.
          </p>
        ) : (
          <ul className="mt-4 divide-y divide-[var(--corp-border,#e5e3df)] text-sm">
            {logs.map((log) => (
              <li key={log.id} className="py-2.5 flex justify-between gap-4">
                <span>
                  <strong>{log.action}</strong> — {log.entityType}
                </span>
                <span className="text-sm text-[var(--corp-secondary,#77838e)]">
                  {log.actorName || "system"}
                </span>
              </li>
            ))}
          </ul>
        )}
      </div>
    </div>
  );
}
