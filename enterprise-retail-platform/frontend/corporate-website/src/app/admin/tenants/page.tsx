"use client";

import React, { useEffect, useState } from "react";
import { Plus } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type { TenantDto } from "@/types/api";
import { EmptyState } from "@/components/common/EmptyState";
import { LoadingSkeleton } from "@/components/common/LoadingSkeleton";

export default function AdminTenantsPage() {
  const [items, setItems] = useState<TenantDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [form, setForm] = useState({
    code: "",
    name: "",
    displayName: "",
    description: "",
  });
  const [saving, setSaving] = useState(false);

  const load = async () => {
    setLoading(true);
    const data = await cmsAdminApi.listTenants();
    setItems(data);
    setLoading(false);
  };

  useEffect(() => {
    load();
  }, []);

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await cmsAdminApi.createTenant(form);
      setForm({ code: "", name: "", displayName: "", description: "" });
      await load();
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-8">
      <div>
        <h1 className="text-2xl font-bold">Tenants</h1>
        <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
          Manage tenant organizations and onboarding.
        </p>
      </div>

      <form
        onSubmit={handleCreate}
        className="grid gap-4 rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6 md:grid-cols-4"
      >
        <input
          type="text"
          required
          placeholder="Tenant Code"
          value={form.code}
          onChange={(e) => setForm({ ...form, code: e.target.value })}
          className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
        />
        <input
          type="text"
          required
          placeholder="Tenant Name (English)"
          value={form.name}
          onChange={(e) => setForm({ ...form, name: e.target.value })}
          className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
        />
        <input
          type="text"
          dir="rtl"
          placeholder="اسم المستأجر (العربية)"
          value={form.displayName}
          onChange={(e) => setForm({ ...form, displayName: e.target.value })}
          className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
        />
        <textarea
          placeholder="Description"
          value={form.description}
          onChange={(e) => setForm({ ...form, description: e.target.value })}
          className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm h-24 resize-none"
        />
        <button
          type="submit"
          disabled={saving}
          className="inline-flex items-center justify-center gap-2 rounded-lg bg-[var(--corp-accent,#b77d5b)] px-4 py-2 text-sm font-semibold text-[var(--corp-deep-slate,#263746)] hover:bg-[var(--corp-accent-hover,#986347)]"
        >
          <Plus className="h-4 w-4" aria-hidden="true" />
          <span>{saving ? "Creating..." : "Create Tenant"}</span>
        </button>
      </form>

      {loading ? (
        <LoadingSkeleton cards={3} />
      ) : items.length === 0 ? (
        <EmptyState
          icon={Plus}
          title="No tenants found"
          description="Create a new tenant above or authenticate with Keycloak CMS_ADMIN / CMS_EDITOR role."
        />
      ) : (
        <div className="overflow-x-auto rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)]">
          <table className="w-full text-start text-sm">
            <thead className="border-b border-[var(--corp-border,#e5e3df)] text-sm uppercase text-[var(--corp-secondary,#77838e)]">
              <tr>
                <th className="px-4 py-3">Code</th>
                <th className="px-4 py-3">Name</th>
                <th className="px-4 py-3">Display Name</th>
                <th className="px-4 py-3">Description</th>
                <th className="px-4 py-3">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[var(--corp-border,#e5e3df)]">
              {items.map((item) => (
                <tr key={item.id}>
                  <td className="px-4 py-3 font-mono text-sm">{item.code}</td>
                  <td className="px-4 py-3 font-medium">{item.name}</td>
                  <td className="px-4 py-3">{item.displayName}</td>
                  <td className="px-4 py-3 text-sm text-[var(--corp-secondary,#77838e)]">{item.description || "-"}</td>
                  <td className="px-4 py-3">
                    <button className="text-[var(--corp-accent,#b77d5b)] text-sm underline">Manage</button>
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