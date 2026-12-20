"use client";

import React, { useEffect, useMemo, useState } from "react";
import { AlertTriangle, CheckCircle, Plus, Search, Users } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type { UserContext, UserDto } from "@/types/api";
import { EmptyState } from "@/components/common/EmptyState";
import { LoadingSkeleton } from "@/components/common/LoadingSkeleton";

export default function AdminUsersPage() {
  const [users, setUsers] = useState<UserDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [context, setContext] = useState<UserContext | null>(null);
  const [search, setSearch] = useState("");
  const [form, setForm] = useState({
    firstName: "",
    lastName: "",
    email: "",
    tenantCode: "",
  });
  const [saving, setSaving] = useState(false);
  const [showCreateForm, setShowCreateForm] = useState(false);
  const [showAssignRole, setShowAssignRole] = useState(false);
  const [assignForm, setAssignForm] = useState({
    userId: "",
    userEmail: "",
    roleId: "",
    scopeType: "TENANT",
    scopeId: "",
  });
  const [confirmDeleteUser, setConfirmDeleteUser] = useState<UserDto | null>(null);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await cmsAdminApi.listUsers();
      setUsers(data);
    } catch {
      setError("Failed to load users.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
    cmsAdminApi.resolveContext().then(setContext).catch(() => setContext(null));
  }, []);

  const filteredUsers = useMemo(() => {
    const q = search.trim().toLowerCase();
    if (!q) return users;
    return users.filter(
      (u) =>
        u.email.toLowerCase().includes(q) ||
        `${u.firstName ?? ""} ${u.lastName ?? ""}`.toLowerCase().includes(q) ||
        (u.tenantCode ?? "").toLowerCase().includes(q),
    );
  }, [users, search]);

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await cmsAdminApi.createUser(form);
      setForm({ firstName: "", lastName: "", email: "", tenantCode: "" });
      await load();
      setShowCreateForm(false);
    } catch {
      setError("Failed to create user. Verify email uniqueness and permissions.");
    } finally {
      setSaving(false);
    }
  };

  const openManageRole = (user: UserDto) => {
    setAssignForm({
      userId: user.id,
      userEmail: user.email,
      roleId: "",
      scopeType: "TENANT",
      scopeId: context?.tenant?.id ?? "",
    });
    setShowAssignRole(true);
  };

  const handleAssignRoleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!assignForm.roleId) {
      setError("Please select a role to assign.");
      return;
    }
    setSaving(true);
    setError(null);
    try {
      await cmsAdminApi.assignRole(assignForm.userId, {
        roleId: assignForm.roleId,
        scopeType: assignForm.scopeType,
        scopeId: assignForm.scopeId || undefined,
      });
      setShowAssignRole(false);
      setAssignForm({ userId: "", userEmail: "", roleId: "", scopeType: "TENANT", scopeId: "" });
      await load();
    } catch {
      setError("Failed to assign role.");
    } finally {
      setSaving(false);
    }
  };

  const handleDeleteUser = async (userId: string) => {
    setSaving(true);
    setError(null);
    try {
      await cmsAdminApi.deleteUser(userId);
      setConfirmDeleteUser(null);
      await load();
    } catch {
      setError("Failed to delete user.");
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-8">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <h1 className="text-2xl font-bold text-corp-heading">Users</h1>
          <p className="text-sm text-corp-secondary">
            Manage user accounts, role assignments, and store scopes.
          </p>
        </div>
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

      {showCreateForm && (
        <div className="rounded-xl border border-corp-border bg-corp-surface p-6">
          <h2 className="mb-4 font-semibold text-corp-heading">Create New User</h2>
          <form onSubmit={handleCreate} className="grid gap-4 sm:grid-cols-2">
            <input
              type="text"
              required
              placeholder="First Name"
              value={form.firstName}
              onChange={(e) => setForm({ ...form, firstName: e.target.value })}
              className="w-full rounded-lg border border-corp-border bg-transparent px-3 py-2 text-sm text-corp-heading"
            />
            <input
              type="text"
              required
              placeholder="Last Name"
              value={form.lastName}
              onChange={(e) => setForm({ ...form, lastName: e.target.value })}
              className="w-full rounded-lg border border-corp-border bg-transparent px-3 py-2 text-sm text-corp-heading"
            />
            <input
              type="email"
              required
              placeholder="Email"
              value={form.email}
              onChange={(e) => setForm({ ...form, email: e.target.value })}
              className="w-full rounded-lg border border-corp-border bg-transparent px-3 py-2 text-sm text-corp-heading"
            />
            <input
              type="text"
              placeholder="Tenant Code"
              value={form.tenantCode}
              onChange={(e) => setForm({ ...form, tenantCode: e.target.value })}
              className="w-full rounded-lg border border-corp-border bg-transparent px-3 py-2 text-sm text-corp-heading"
            />
            <div className="flex items-center gap-2 sm:col-span-2">
              <button
                type="submit"
                disabled={saving}
                className="inline-flex items-center justify-center gap-2 rounded-lg bg-corp-accent px-4 py-2 text-sm font-semibold text-white hover:opacity-95 disabled:opacity-50"
              >
                <Plus className="h-4 w-4" aria-hidden="true" />
                <span>{saving ? "Creating..." : "Create User"}</span>
              </button>
              <button
                type="button"
                onClick={() => setShowCreateForm(false)}
                className="rounded-lg border border-corp-border px-4 py-2 text-sm text-corp-secondary hover:text-corp-heading"
              >
                Cancel
              </button>
            </div>
          </form>
        </div>
      )}

      <div className="flex flex-col gap-3 sm:flex-row">
        <div className="relative flex-1">
          <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-corp-secondary" aria-hidden="true" />
          <input
            type="text"
            placeholder="Search users by name, email, or tenant..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="w-full rounded-lg border border-corp-border bg-corp-surface py-2 pl-9 pr-3 text-sm text-corp-heading"
          />
        </div>
        <button
          type="button"
          onClick={() => setShowCreateForm(true)}
          className="inline-flex items-center justify-center gap-2 rounded-lg bg-corp-accent px-4 py-2 text-sm font-semibold text-white hover:opacity-95"
        >
          <Plus className="h-4 w-4" aria-hidden="true" />
          <span>Create User</span>
        </button>
      </div>

      {loading ? (
        <LoadingSkeleton cards={5} />
      ) : filteredUsers.length === 0 ? (
        <EmptyState
          icon={Users}
          title={search ? "No matching users" : "No users found"}
          description={search ? "Try clearing the search filter." : "Create a new user above or ensure authentication is active."}
        />
      ) : (
        <div className="overflow-x-auto rounded-xl border border-corp-border bg-corp-surface">
          <table className="w-full text-start text-sm">
            <thead className="border-b border-corp-border text-xs uppercase text-corp-secondary">
              <tr>
                <th className="px-4 py-3">Email</th>
                <th className="px-4 py-3">Full Name</th>
                <th className="px-4 py-3">Tenant</th>
                <th className="px-4 py-3">Roles</th>
                <th className="px-4 py-3">Store Assignments</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-corp-border">
              {filteredUsers.map((user) => (
                <tr key={user.id}>
                  <td className="px-4 py-3 text-sm font-medium text-corp-heading">{user.email}</td>
                  <td className="px-4 py-3 text-sm font-medium text-corp-heading">
                    {user.firstName} {user.lastName}
                  </td>
                  <td className="px-4 py-3 text-sm text-corp-secondary">
                    {user.tenantCode || "-"}
                  </td>
                  <td className="px-4 py-3 text-sm">
                    {user.roleAssignments && user.roleAssignments.length > 0
                      ? user.roleAssignments.map((r, idx) => (
                          <span
                            key={`${r.roleId}-${idx}`}
                            className="mr-1 inline-flex items-center rounded bg-corp-accent-10 px-2 py-0.5 text-xs font-medium text-corp-accent"
                          >
                            {r.roleName}
                          </span>
                        ))
                      : <span className="text-corp-secondary">None</span>}
                  </td>
                  <td className="px-4 py-3 text-sm">
                    {user.storeAssignments && user.storeAssignments.length > 0
                      ? user.storeAssignments.map((s) => (
                          <span
                            key={s.id || s.storeId}
                            className="mr-1 inline-flex items-center rounded bg-corp-border-70 px-2 py-0.5 text-xs font-medium text-corp-heading"
                          >
                            {s.storeCode || s.roleName || s.storeId}
                          </span>
                        ))
                      : <span className="text-corp-secondary">None</span>}
                  </td>
                  <td className="px-4 py-3 text-right">
                    <div className="inline-flex items-center gap-3">
                      <button
                        type="button"
                        onClick={() => openManageRole(user)}
                        className="text-xs font-medium text-corp-accent hover:underline"
                      >
                        Manage Roles
                      </button>
                      <button
                        type="button"
                        className="text-xs font-medium text-corp-status-error hover:underline"
                        onClick={() => setConfirmDeleteUser(user)}
                      >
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

      {showAssignRole && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-sm"
          role="dialog"
          aria-modal="true"
          aria-labelledby="assign-role-title"
        >
          <div className="w-full max-w-md rounded-xl border border-corp-border bg-corp-surface p-6 shadow-xl">
            <h2 id="assign-role-title" className="mb-1 text-lg font-semibold text-corp-heading">
              Assign Role to User
            </h2>
            <p className="mb-5 text-xs text-corp-secondary">{assignForm.userEmail || assignForm.userId}</p>
            <form onSubmit={handleAssignRoleSubmit} className="grid gap-4">
              <select
                required
                value={assignForm.roleId}
                onChange={(e) => setAssignForm({ ...assignForm, roleId: e.target.value })}
                className="w-full rounded-lg border border-corp-border bg-corp-surface px-3 py-2 text-sm text-corp-heading"
              >
                <option value="">Select a role</option>
                {context?.roles && context.roles.length > 0 ? (
                  context.roles.map((r) => (
                    <option key={r.id} value={r.id}>
                      {r.name} ({r.scopeType})
                    </option>
                  ))
                ) : (
                  <option value="" disabled>
                    No roles available
                  </option>
                )}
              </select>
              <select
                value={assignForm.scopeType}
                onChange={(e) => setAssignForm({ ...assignForm, scopeType: e.target.value })}
                className="w-full rounded-lg border border-corp-border bg-corp-surface px-3 py-2 text-sm text-corp-heading"
              >
                <option value="TENANT">TENANT</option>
                <option value="COUNTRY">COUNTRY</option>
                <option value="REGION">REGION</option>
                <option value="LEGAL_ENTITY">LEGAL_ENTITY</option>
                <option value="STORE">STORE</option>
                <option value="DEPARTMENT">DEPARTMENT</option>
              </select>
              <input
                type="text"
                placeholder="Scope ID (optional for tenant)"
                value={assignForm.scopeId}
                onChange={(e) => setAssignForm({ ...assignForm, scopeId: e.target.value })}
                className="w-full rounded-lg border border-corp-border bg-corp-surface px-3 py-2 text-sm text-corp-heading"
              />
              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setShowAssignRole(false)}
                  className="rounded-lg border border-corp-border px-4 py-2 text-sm text-corp-heading"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={saving}
                  className="inline-flex items-center justify-center gap-2 rounded-lg bg-corp-accent px-4 py-2 text-sm font-semibold text-white disabled:opacity-50"
                >
                  <CheckCircle className="h-4 w-4" aria-hidden="true" />
                  <span>Assign Role</span>
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {confirmDeleteUser && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4"
          role="dialog"
          aria-modal="true"
          aria-labelledby="delete-user-title"
        >
          <div className="w-full max-w-md rounded-xl border border-corp-border bg-corp-surface p-6 shadow-xl">
            <h3 id="delete-user-title" className="text-lg font-semibold text-corp-heading">
              Delete user &ldquo;{confirmDeleteUser.email}&rdquo;?
            </h3>
            <p className="mt-2 text-sm text-corp-secondary">
              This will revoke their access and remove their role assignments.
            </p>
            <div className="mt-6 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setConfirmDeleteUser(null)}
                className="rounded-lg border border-corp-border px-4 py-2 text-sm font-medium text-corp-heading"
              >
                Cancel
              </button>
              <button
                type="button"
                disabled={saving}
                onClick={() => void handleDeleteUser(confirmDeleteUser.id)}
                className="rounded-lg bg-corp-status-error px-4 py-2 text-sm font-semibold text-white disabled:opacity-50"
              >
                Delete User
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}