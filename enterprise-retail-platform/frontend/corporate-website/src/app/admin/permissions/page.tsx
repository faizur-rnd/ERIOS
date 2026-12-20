"use client";

import React, { useEffect, useState } from "react";
import { Lock } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type { PermissionDto } from "@/types/api";
import { EmptyState } from "@/components/common/EmptyState";
import { LoadingSkeleton } from "@/components/common/LoadingSkeleton";

export default function AdminPermissionsPage() {
  const [permissions, setPermissions] = useState<PermissionDto[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    cmsAdminApi.listPermissions().then((data) => {
      setPermissions(data);
      setLoading(false);
    });
  }, []);

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold">Permissions Inventory</h1>
          <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
            Registry of all granular resource-action permissions.
          </p>
        </div>
      </div>

      {loading ? (
        <LoadingSkeleton cards={5} />
      ) : permissions.length === 0 ? (
        <EmptyState
          icon={Lock}
          title="No permissions found"
          description="Permissions are derived from application resources and actions."
        />
      ) : (
        <div className="overflow-x-auto rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)]">
          <table className="w-full text-start text-sm">
            <thead className="border-b border-[var(--corp-border,#e5e3df)] text-sm uppercase text-[var(--corp-secondary,#77838e)]">
              <tr>
                <th className="px-4 py-3">Permission Name</th>
                <th className="px-4 py-3">Resource</th>
                <th className="px-4 py-3">Action</th>
                <th className="px-4 py-3">Description</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[var(--corp-border,#e5e3df)]">
              {permissions.map((perm) => (
                <tr key={perm.id}>
                  <td className="px-4 py-3 font-semibold text-sm">{perm.name}</td>
                  <td className="px-4 py-3 font-mono text-xs text-[var(--corp-primary,#34495e)]">
                    {perm.resource}
                  </td>
                  <td className="px-4 py-3">
                    <span className="inline-flex items-center px-2 py-0.5 rounded text-xs font-mono bg-corp-border-70 text-corp-heading">
                      {perm.action}
                    </span>
                  </td>
                  <td className="px-4 py-3 text-sm text-[var(--corp-secondary,#77838e)]">
                    {perm.description || "—"}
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
