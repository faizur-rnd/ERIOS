"use client";

import React, { useEffect, useState } from "react";
import { Folder, Plus, Trash2, Search, Eye, EyeOff, CheckCircle, XCircle, Loader2, Shield, Lock, Calendar, Settings, ArrowRight, ArrowLeft, Menu, FileText, FolderOpen, Palette, Package, Heart, ShieldCheck, Users2, Square } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type { ApplicationDto, PermissionDto } from "@/types/api";
import { EmptyState } from "@/components/common/EmptyState";
import { LoadingSkeleton } from "@/components/common/LoadingSkeleton";

export default function AdminApplicationsPage() {
  const [applications, setApplications] = useState<ApplicationDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState("");
  const [form, setForm] = useState({
    name: "",
    description: "",
    redirectUris: "",
    postLogoutUris: "",
  });
  const [saving, setSaving] = useState(false);

  const load = async () => {
    setLoading(true);
    const data = await cmsAdminApi.listApplications();
    setApplications(data);
    setLoading(false);
  };

  useEffect(() => {
    load();
  }, []);

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await cmsAdminApi.createApplication({
        name: form.name,
        description: form.description,
        redirectUris: form.redirectUris.split(",").map((s) => s.trim()).filter(Boolean),
        postLogoutUris: form.postLogoutUris.split(",").map((s) => s.trim()).filter(Boolean),
      });
      setForm({ name: "", description: "", redirectUris: "", postLogoutUris: "" });
      await load();
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-8">
      <div>
        <h1 className="text-2xl font-bold">Applications (OAuth Clients)</h1>
        <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
          Manage OAuth clients and API applications.
        </p>
      </div>

      {/* Application Creation Form */}
      <div className="rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6 mb-6">
        <h2 className="font-semibold mb-4">Create New Application</h2>
        <form onSubmit={handleCreate} className="grid gap-4">
          <input
            type="text"
            placeholder="Application Name"
            value={form.name}
            onChange={(e) => setForm({ ...form, name: e.target.value })}
            className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm w-full"
            required
          />
          <textarea
            placeholder="Description"
            value={form.description}
            onChange={(e) => setForm({ ...form, description: e.target.value })}
            className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm w-full h-24 resize-none"
          />
          <input
            type="text"
            placeholder="Redirect URIs (comma-separated)"
            value={form.redirectUris}
            onChange={(e) => setForm({ ...form, redirectUris: e.target.value })}
            className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm w-full"
          />
          <input
            type="text"
            placeholder="Post-Logout Redirect URIs"
            value={form.postLogoutUris}
            onChange={(e) => setForm({ ...form, postLogoutUris: e.target.value })}
            className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm w-full"
          />
          <button
            type="submit"
            className="inline-flex items-center justify-center gap-2 rounded-lg bg-[var(--corp-accent,#b77d5b)] px-4 py-2 text-sm font-semibold text-[var(--corp-deep-slate,#263746)] hover:bg-[var(--corp-accent-hover,#986347)]"
          >
            <Plus className="h-4 w-4" aria-hidden="true" />
            <span>Create Application</span>
          </button>
        </form>
      </div>

      {/* Search and Actions */}
      <div className="flex flex-col sm:flex-row gap-3 mb-4">
        <div className="flex-1 relative">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 text-[var(--corp-secondary,#77838e)]" />
          <input
            type="text"
            placeholder="Search applications..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="pl-8 pr-3 py-2 rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent text-sm w-full"
          />
        </div>
        <button onClick={() => setForm({ name: "", description: "", redirectUris: "", postLogoutUris: "" })} className="hidden">Reset</button>
      </div>

      {/* Applications Table */}
      {loading ? (
        <LoadingSkeleton cards={4} />
      ) : applications.length === 0 ? (
        <EmptyState
          icon={FolderOpen}
          title="No applications found"
          description="Create a new application above or ensure authentication is active."
        />
      ) : (
        <div className="overflow-x-auto rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)]">
          <table className="w-full text-start text-sm">
            <thead className="border-b border-[var(--corp-border,#e5e3df)] text-sm uppercase text-[var(--corp-secondary,#77838e)]">
              <tr>
                <th className="px-4 py-3">Name</th>
                <th className="px-4 py-3">Description</th>
                <th className="px-4 py-3">Redirect URIs</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[var(--corp-border,#e5e3df)]">
              {applications.map((app) => (
                <tr key={app.id}>
                  <td className="px-4 py-3 font-medium text-sm">{app.name}</td>
                  <td className="px-4 py-3 text-sm text-[var(--corp-secondary,#77838e)]">{app.description || "-"}</td>
                  <td className="px-4 py-3 text-sm text-[var(--corp-secondary,#77838e)]">
                    {app.redirectUris?.length > 0
                      ? app.redirectUris.map((uri: string) => (
                          <span key={uri} className="inline-block px-2 py-1 rounded text-[var(--corp-primary,#34495e)] text-xs mr-1 mr-1">
                            {uri}
                          </span>
                        ))
                      : <span>-</span>}
                  </td>
                  <td className="px-4 py-3 text-sm">
                    {app.revoked ? (
                      <span className="text-red-600 text-xs font-medium">Revoked</span>
                    ) : (
                      <span className="text-[var(--corp-success,#10b981)] text-xs font-medium">Active</span>
                    )}
                  </td>
                  <td className="px-4 py-3 text-right">
                    <button className="text-[var(--corp-accent,#b77d5b)] text-xs underline mr-2">Manage</button>
                    <button className="text-red-600 text-xs underline">Revoke</button>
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