"use client";

import React, { useEffect, useState } from "react";
import { Shield, Plus } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type { RoleDto } from "@/types/api";
import { EmptyState } from "@/components/common/EmptyState";
import { LoadingSkeleton } from "@/components/common/LoadingSkeleton";

export default function AdminRolesPage() {
  const [roles, setRoles] = useState<RoleDto[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    cmsAdminApi.listRoles().then((data) => {
      setRoles(data);
      setLoading(false);
    });
  }, []);

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold">Roles &amp; Scopes</h1>
          <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
            Universal RBAC role definitions and organizational scope hierarchies.
          </p>
        </div>
      </div>

      {loading ? (
        <LoadingSkeleton cards={4} />
      ) : roles.length === 0 ? (
        <EmptyState
          icon={Shield}
          title="No roles found"
          description="Roles define permissions across Platform, Tenant, Country, Region, Legal Entity, Store, and Department scopes."
        />
      ) : (
        <div className="overflow-x-auto rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)]">
          <table className="w-full text-start text-sm">
            <thead className="border-b border-[var(--corp-border,#e5e3df)] text-sm uppercase text-[var(--corp-secondary,#77838e)]">
              <tr>
                <th className="px-4 py-3">Role Name</th>
                <th className="px-4 py-3">Scope Type</th>
                <th className="px-4 py-3">Description</th>
                <th className="px-4 py-3 text-right">Created At</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[var(--corp-border,#e5e3df)]">
              {roles.map((role) => (
                <tr key={role.id}>
                  <td className="px-4 py-3 font-semibold text-sm">{role.name}</td>
                  <td className="px-4 py-3">
                    <span className="inline-flex items-center px-2 py-0.5 rounded text-xs font-medium bg-[var(--corp-accent,#b77d5b)]/15 text-[var(--corp-accent,#b77d5b)]">
                      {role.scopeType}
                    </span>
                  </td>
                  <td className="px-4 py-3 text-sm text-[var(--corp-secondary,#77838e)]">
                    {role.description || "—"}
                  </td>
                  <td className="px-4 py-3 text-right text-xs text-[var(--corp-secondary,#77838e)]">
                    {new Date(role.createdAt).toLocaleDateString()}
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
