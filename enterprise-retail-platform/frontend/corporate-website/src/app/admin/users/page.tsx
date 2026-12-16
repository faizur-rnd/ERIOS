"use client";

import React, { useEffect, useState } from "react";
import { User, Users, LogOut, Search, Plus, CheckCircle, XCircle, Loader2, Eye, EyeOff, Shield, Lock, Calendar, Settings, ArrowRight, ArrowLeft, Menu, Trash2, FileText, Folder, Info, Palette, Package, Heart, ShieldCheck, Users2, Square } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type { UserDto, UserContext, UserRoleAssignmentDto, UserStoreAssignmentDto, RoleDto, PermissionDto } from "@/types/api";
import { EmptyState } from "@/components/common/EmptyState";
import { LoadingSkeleton } from "@/components/common/LoadingSkeleton";
import { AlertTriangle } from "lucide-react";

export default function AdminUsersPage() {
  const [users, setUsers] = useState<UserDto[]>([]);
  const [loading, setLoading] = useState(true);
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
    roleId: "",
    scopeType: "TENANT",
    scopeId: "",
  });
  const [usersLoading, setUsersLoading] = useState(false);

  const load = async () => {
    setLoading(true);
    const data = await cmsAdminApi.listUsers();
    setUsers(data);
    setLoading(false);
  };

  useEffect(() => {
    load();
    cmsAdminApi.resolveContext().then(setContext);
  }, []);

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await cmsAdminApi.createUser(form);
      setForm({ firstName: "", lastName: "", email: "", tenantCode: "" });
      await load();
      setShowCreateForm(false);
    } finally {
      setSaving(false);
    }
  };

  const handleAssignRoleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await cmsAdminApi.assignRole(assignForm.userId, {
        roleId: assignForm.roleId,
        scopeType: assignForm.scopeType,
        scopeId: assignForm.scopeId,
      });
      setShowAssignRole(false);
      setAssignForm({ userId: "", roleId: "", scopeType: "TENANT", scopeId: "" });
      await load();
    } finally {
      setSaving(false);
    }
  };

  const handleDeleteUser = async (userId: string) => {
    if (!confirm("Are you sure you want to delete this user?")) return;
    setUsersLoading(true);
    try {
      await cmsAdminApi.deleteUser(userId);
      await load();
    } finally {
      setUsersLoading(false);
    }
  };

  return (
    <div className="space-y-8">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-bold">Users</h1>
        <p className="text-sm text-[var(--corp-body,#59636d)]">
          Manage user accounts and assignments.
        </p>
      </div>

      {/* User Creation Form */}
      {showCreateForm && (
        <div className="rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6 mb-6">
          <h2 className="font-semibold mb-4">Create New User</h2>
          <form onSubmit={handleCreate} className="grid gap-4">
            <input
              type="text"
              placeholder="First Name"
              value={form.firstName}
              onChange={(e) => setForm({ ...form, firstName: e.target.value })}
              className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm w-full"
            />
            <input
              type="text"
              placeholder="Last Name"
              value={form.lastName}
              onChange={(e) => setForm({ ...form, lastName: e.target.value })}
              className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm w-full"
            />
            <input
              type="email"
              placeholder="Email"
              value={form.email}
              onChange={(e) => setForm({ ...form, email: e.target.value })}
              className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm w-full"
            />
            <input
              type="text"
              placeholder="Tenant Code"
              value={form.tenantCode}
              onChange={(e) => setForm({ ...form, tenantCode: e.target.value })}
              className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm w-full"
            />
            <button
              type="submit"
              className="inline-flex items-center justify-center gap-2 rounded-lg bg-[var(--corp-accent,#b77d5b)] px-4 py-2 text-sm font-semibold text-[var(--corp-deep-slate,#263746)] hover:bg-[var(--corp-accent-hover,#986347)]"
            >
              <Plus className="h-4 w-4" aria-hidden="true" />
              <span>Create User</span>
            </button>
          </form>
          <button
            onClick={() => setShowCreateForm(false)}
            className="mt-3 text-[var(--corp-secondary,#77838e)] hover:text-[var(--corp-heading,#263442)]"
          >
            Cancel
          </button>
        </div>
      )}

      {/* Search and Actions */}
      <div className="flex flex-col sm:flex-row gap-3 mb-4">
        <div className="flex-1 relative">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 text-[var(--corp-secondary,#77838e)]" />
          <input
            type="text"
            placeholder="Search users..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="pl-8 pr-3 py-2 rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent text-sm w-full"
          />
        </div>
        <button
          onClick={() => setShowCreateForm(true)}
          className="inline-flex items-center justify-center gap-2 rounded-lg bg-[var(--corp-accent,#b77d5b)] px-4 py-2 text-sm font-semibold text-[var(--corp-deep-slate,#263746)] hover:bg-[var(--corp-accent-hover,#986347)]"
        >
          <Plus className="h-4 w-4" aria-hidden="true" />
          <span>Create User</span>
        </button>
      </div>

      {/* Users Table */}
      {loading ? (
        <LoadingSkeleton cards={5} />
      ) : users.length === 0 ? (
        <EmptyState
          icon={Users}
          title="No users found"
          description="Create a new user above or ensure authentication is active."
        />
      ) : (
        <div className="overflow-x-auto rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)]">
          <table className="w-full text-start text-sm">
            <thead className="border-b border-[var(--corp-border,#e5e3df)] text-sm uppercase text-[var(--corp-secondary,#77838e)]">
              <tr>
                <th className="px-4 py-3">Email</th>
                <th className="px-4 py-3">Full Name</th>
                <th className="px-4 py-3">Tenant</th>
                <th className="px-4 py-3">Roles</th>
                <th className="px-4 py-3">Store Assignments</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[var(--corp-border,#e5e3df)]">
              {users.map((user) => (
                <tr key={user.id}>
                  <td className="px-4 py-3 font-medium text-sm">{user.email}</td>
                  <td className="px-4 py-3 font-medium text-sm">
                    {user.firstName} {user.lastName}
                  </td>
                  <td className="px-4 py-3 text-sm text-[var(--corp-secondary,#77838e)]">
                    {user.tenantCode || "-"}
                  </td>
                  <td className="px-4 py-3 text-sm">
                    {user.roleAssignments && user.roleAssignments.length > 0
                      ? user.roleAssignments.map((r) => (
                          <span
                            key={r.roleId}
                            className="inline-flex items-center gap-1 px-2 rounded text-[var(--corp-accent,#b77d5b)] text-xs font-medium"
                          >
                            {r.roleName}
                          </span>
                        ))
                      : <span className="text-[var(--corp-secondary,#77838e)]">None</span>}
                  </td>
                  <td className="px-4 py-3 text-sm">
                    {user.storeAssignments && user.storeAssignments.length > 0
                      ? user.storeAssignments.map((s) => (
                          <span
                            key={s.storeId}
                            className="inline-flex items-center gap-1 px-2 rounded text-[var(--corp-primary,#34495e)] text-xs font-medium"
                          >
                            {s.roleName || "—"}
                          </span>
                        ))
                      : <span className="text-[var(--corp-secondary,#77838e)]">None</span>}
                  </td>
                  <td className="px-4 py-3 text-right">
                    <button
                      className="text-[var(--corp-accent,#b77d5b)] text-xs underline mr-2"
                    >
                      Manage
                    </button>
                    <button
                      className="text-red-600 text-xs underline"
                      onClick={() => handleDeleteUser(user.id)}
                    >
                      Delete
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* Assign Role Modal */}
      {showAssignRole && context && (
        <div className="fixed inset-0 bg-black/50 backdrop-blur-zsm flex items-center justify-center z-50">
          <div className="bg-[var(--corp-surface,#ffffff)] rounded-xl p-8 w-full max-w-md">
            <h2 className="font-semibold mb-6">Assign Role to User</h2>
            <form onSubmit={handleAssignRoleSubmit} className="grid gap-4">
              <input
                type="hidden"
                value={assignForm.userId}
                onChange={(e) => setAssignForm({ ...assignForm, userId: e.target.value })}
                className="hidden"
              />
              <input
                type="text"
                placeholder="User ID"
                value={assignForm.userId}
                onChange={(e) => setAssignForm({ ...assignForm, userId: e.target.value })}
                className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm w-full"
                readOnly
              />
              <select
                value={assignForm.roleId}
                onChange={(e) => setAssignForm({ ...assignForm, roleId: e.target.value })}
                className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm w-full"
              >
                <option value="">Select a role</option>
                {context.roles?.length > 0
                  ? context.roles.map((r) => (
                      <option key={r.id} value={r.id}>
                        {r.name} ({r.scopeType})
                      </option>
                    ))
                  : <option value="">No roles available</option>}
              </select>
              <select
                value={assignForm.scopeType}
                onChange={(e) => setAssignForm({ ...assignForm, scopeType: e.target.value })}
                className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm w-full"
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
                placeholder="Scope ID"
                value={assignForm.scopeId}
                onChange={(e) => setAssignForm({ ...assignForm, scopeId: e.target.value })}
                className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm w-full"
              />
              <button
                type="submit"
                className="inline-flex items-center justify-center gap-2 rounded-lg bg-[var(--corp-accent,#b77d5b)] px-4 py-2 text-sm font-semibold text-[var(--corp-deep-slate,#263746)] hover:bg-[var(--corp-accent-hover,#986347)]"
              >
                <CheckCircle className="h-4 w-4" aria-hidden="true" />
                <span>Assign Role</span>
              </button>
              <button
                type="button"
                onClick={() => setShowAssignRole(false)}
                className="mt-3 text-[var(--corp-secondary,#77838e)] hover:text-[var(--corp-heading,#263442)]"
              >
                Cancel
              </button>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}