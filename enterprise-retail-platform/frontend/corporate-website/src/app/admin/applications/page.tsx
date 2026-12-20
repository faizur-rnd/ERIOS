"use client";

import React, { useEffect, useMemo, useState } from "react";
import { AlertTriangle, FolderOpen, Pencil, Plus, Search, Trash2, X } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type { ApplicationDto } from "@/types/api";
import { EmptyState } from "@/components/common/EmptyState";
import { LoadingSkeleton } from "@/components/common/LoadingSkeleton";

export default function AdminApplicationsPage() {
  const [applications, setApplications] = useState<ApplicationDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [search, setSearch] = useState("");
  const [form, setForm] = useState({
    name: "",
    description: "",
    redirectUris: "",
    postLogoutUris: "",
  });
  const [saving, setSaving] = useState(false);
  const [editing, setEditing] = useState<ApplicationDto | null>(null);
  const [editForm, setEditForm] = useState({
    name: "",
    description: "",
    redirectUris: "",
  });
  const [confirmDelete, setConfirmDelete] = useState<ApplicationDto | null>(null);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await cmsAdminApi.listApplications();
      setApplications(data);
    } catch {
      setError("Failed to load OAuth applications.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    if (!q) return applications;
    return applications.filter(
      (app) =>
        app.name.toLowerCase().includes(q) ||
        (app.clientId && app.clientId.toLowerCase().includes(q)) ||
        (app.description && app.description.toLowerCase().includes(q)),
    );
  }, [applications, search]);

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setError(null);
    try {
      const generatedClientId = `app-${form.name.toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/^-|-$/g, "")}-${Date.now().toString(36)}`;
      await cmsAdminApi.createApplication({
        clientId: generatedClientId,
        name: form.name.trim(),
        description: form.description.trim(),
        redirectUris: form.redirectUris.split(",").map((s) => s.trim()).filter(Boolean),
        postLogoutUris: form.postLogoutUris.split(",").map((s) => s.trim()).filter(Boolean),
      });
      setForm({ name: "", description: "", redirectUris: "", postLogoutUris: "" });
      await load();
    } catch {
      setError("Failed to register application. Verify permissions and input values.");
    } finally {
      setSaving(false);
    }
  };

  const openEdit = (app: ApplicationDto) => {
    setEditing(app);
    setEditForm({
      name: app.name,
      description: app.description ?? "",
      redirectUris: (app.redirectUris ?? []).join(", "),
    });
  };

  const handleUpdate = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!editing) return;
    setSaving(true);
    setError(null);
    try {
      await cmsAdminApi.updateApplication(editing.id, {
        name: editForm.name.trim(),
        description: editForm.description.trim(),
        redirectUris: editForm.redirectUris.split(",").map((s) => s.trim()).filter(Boolean),
      });
      setEditing(null);
      await load();
    } catch {
      setError("Failed to update application.");
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (app: ApplicationDto) => {
    setSaving(true);
    setError(null);
    try {
      await cmsAdminApi.deleteApplication(app.id);
      setConfirmDelete(null);
      await load();
    } catch {
      setError("Failed to delete application. System clients cannot be removed.");
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-8">
      <div>
        <h1 className="text-2xl font-bold text-corp-heading">Applications (OAuth Clients)</h1>
        <p className="mt-1 text-sm text-corp-secondary">
          Manage OAuth clients and API applications.
        </p>
      </div>

      {error ? (
        <div
          role="alert"
          className="flex items-center gap-2 rounded-lg border border-corp-error-30 bg-corp-error-10 px-4 py-3 text-sm text-corp-status-error"
        >
          <AlertTriangle className="h-4 w-4 shrink-0" aria-hidden="true" />
          <span>{error}</span>
        </div>
      ) : null}

      <div className="rounded-xl border border-corp-border bg-corp-surface p-6">
        <h2 className="mb-4 font-semibold text-corp-heading">Create New Application</h2>
        <form onSubmit={handleCreate} className="grid gap-4">
          <input
            type="text"
            placeholder="Application Name"
            value={form.name}
            onChange={(e) => setForm({ ...form, name: e.target.value })}
            className="w-full rounded-lg border border-corp-border bg-transparent px-3 py-2 text-sm text-corp-heading"
            required
          />
          <textarea
            placeholder="Description"
            value={form.description}
            onChange={(e) => setForm({ ...form, description: e.target.value })}
            className="h-24 w-full resize-none rounded-lg border border-corp-border bg-transparent px-3 py-2 text-sm text-corp-heading"
          />
          <input
            type="text"
            placeholder="Redirect URIs (comma-separated)"
            value={form.redirectUris}
            onChange={(e) => setForm({ ...form, redirectUris: e.target.value })}
            className="w-full rounded-lg border border-corp-border bg-transparent px-3 py-2 text-sm text-corp-heading"
          />
          <input
            type="text"
            placeholder="Post-Logout Redirect URIs"
            value={form.postLogoutUris}
            onChange={(e) => setForm({ ...form, postLogoutUris: e.target.value })}
            className="w-full rounded-lg border border-corp-border bg-transparent px-3 py-2 text-sm text-corp-heading"
          />
          <button
            type="submit"
            disabled={saving}
            className="inline-flex items-center justify-center gap-2 rounded-lg bg-corp-accent px-4 py-2 text-sm font-semibold text-white hover:opacity-95 disabled:opacity-50"
          >
            <Plus className="h-4 w-4" aria-hidden="true" />
            <span>{saving ? "Creating..." : "Create Application"}</span>
          </button>
        </form>
      </div>

      <div className="relative">
        <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-corp-secondary" aria-hidden="true" />
        <input
          type="text"
          placeholder="Search applications by name, client ID, or description..."
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          className="w-full rounded-lg border border-corp-border bg-corp-surface py-2 pl-9 pr-3 text-sm text-corp-heading"
        />
      </div>

      {loading ? (
        <LoadingSkeleton cards={4} />
      ) : filtered.length === 0 ? (
        <EmptyState
          icon={FolderOpen}
          title={search ? "No matching applications" : "No applications found"}
          description={search ? "Try clearing the search filter." : "Create a new application above or ensure authentication is active."}
        />
      ) : (
        <div className="overflow-x-auto rounded-xl border border-corp-border bg-corp-surface">
          <table className="w-full text-start text-sm">
            <thead className="border-b border-corp-border text-xs uppercase text-corp-secondary">
              <tr>
                <th className="px-4 py-3">Name / Client ID</th>
                <th className="px-4 py-3">Description</th>
                <th className="px-4 py-3">Redirect URIs</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-corp-border">
              {filtered.map((app) => (
                <tr key={app.id}>
                  <td className="px-4 py-3">
                    <div className="text-sm font-medium text-corp-heading">{app.name}</div>
                    <div className="font-mono text-xs text-corp-secondary">{app.clientId}</div>
                  </td>
                  <td className="px-4 py-3 text-sm text-corp-secondary">{app.description || "-"}</td>
                  <td className="px-4 py-3 text-sm text-corp-secondary">
                    {app.redirectUris?.length > 0
                      ? app.redirectUris.map((uri: string) => (
                          <span key={uri} className="mr-1 inline-block rounded bg-corp-border-70 px-2 py-0.5 text-xs text-corp-heading">
                            {uri}
                          </span>
                        ))
                      : <span>-</span>}
                  </td>
                  <td className="px-4 py-3 text-sm">
                    {app.revoked ? (
                      <span className="text-xs font-medium text-corp-status-error">Revoked</span>
                    ) : (
                      <span className="text-xs font-medium text-corp-status-success">Active</span>
                    )}
                  </td>
                  <td className="px-4 py-3 text-right">
                    <div className="inline-flex items-center gap-3">
                      <button
                        type="button"
                        onClick={() => openEdit(app)}
                        className="inline-flex items-center gap-1 text-xs font-medium text-corp-accent hover:underline"
                      >
                        <Pencil className="h-3.5 w-3.5" aria-hidden="true" />
                        Edit
                      </button>
                      <button
                        type="button"
                        onClick={() => setConfirmDelete(app)}
                        className="inline-flex items-center gap-1 text-xs font-medium text-corp-status-error hover:underline"
                      >
                        <Trash2 className="h-3.5 w-3.5" aria-hidden="true" />
                        Delete
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {editing ? (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4"
          role="dialog"
          aria-modal="true"
          aria-labelledby="edit-app-title"
        >
          <div className="w-full max-w-lg rounded-xl border border-corp-border bg-corp-surface p-6 shadow-xl">
            <div className="flex items-center justify-between">
              <h3 id="edit-app-title" className="text-lg font-semibold text-corp-heading">
                Edit Application
              </h3>
              <button
                type="button"
                aria-label="Close modal"
                onClick={() => setEditing(null)}
                className="rounded p-1 text-corp-secondary hover:text-corp-heading"
              >
                <X className="h-5 w-5" aria-hidden="true" />
              </button>
            </div>
            <form onSubmit={handleUpdate} className="mt-4 space-y-4">
              <input
                type="text"
                required
                placeholder="Application Name"
                value={editForm.name}
                onChange={(e) => setEditForm({ ...editForm, name: e.target.value })}
                className="w-full rounded-lg border border-corp-border bg-corp-surface px-3 py-2 text-sm text-corp-heading"
              />
              <textarea
                rows={3}
                placeholder="Description"
                value={editForm.description}
                onChange={(e) => setEditForm({ ...editForm, description: e.target.value })}
                className="w-full rounded-lg border border-corp-border bg-corp-surface px-3 py-2 text-sm text-corp-heading"
              />
              <input
                type="text"
                placeholder="Redirect URIs (comma-separated)"
                value={editForm.redirectUris}
                onChange={(e) => setEditForm({ ...editForm, redirectUris: e.target.value })}
                className="w-full rounded-lg border border-corp-border bg-corp-surface px-3 py-2 text-sm text-corp-heading"
              />
              <div className="flex justify-end gap-2">
                <button
                  type="button"
                  onClick={() => setEditing(null)}
                  className="rounded-lg border border-corp-border px-4 py-2 text-sm font-medium text-corp-heading"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={saving}
                  className="rounded-lg bg-corp-accent px-4 py-2 text-sm font-semibold text-white disabled:opacity-50"
                >
                  Save Changes
                </button>
              </div>
            </form>
          </div>
        </div>
      ) : null}

      {confirmDelete ? (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4"
          role="dialog"
          aria-modal="true"
          aria-labelledby="delete-app-title"
        >
          <div className="w-full max-w-md rounded-xl border border-corp-border bg-corp-surface p-6 shadow-xl">
            <h3 id="delete-app-title" className="text-lg font-semibold text-corp-heading">
              Delete application &ldquo;{confirmDelete.name}&rdquo;?
            </h3>
            <p className="mt-2 text-sm text-corp-secondary">
              Integrations using client ID <span className="font-mono">{confirmDelete.clientId}</span> will immediately stop working.
            </p>
            <div className="mt-6 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setConfirmDelete(null)}
                className="rounded-lg border border-corp-border px-4 py-2 text-sm font-medium text-corp-heading"
              >
                Cancel
              </button>
              <button
                type="button"
                disabled={saving}
                onClick={() => void handleDelete(confirmDelete)}
                className="rounded-lg bg-corp-status-error px-4 py-2 text-sm font-semibold text-white disabled:opacity-50"
              >
                Delete Application
              </button>
            </div>
          </div>
        </div>
      ) : null}
    </div>
  );
}