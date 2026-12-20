import React from "react";
import { create } from "zustand";

export type Permission =
  | "tenants:read"
  | "tenants:write"
  | "users:read"
  | "users:write"
  | "stores:read"
  | "stores:write"
  | "products:read"
  | "products:write"
  | "inventory:read"
  | "inventory:write"
  | "procurement:read"
  | "procurement:write"
  | "suppliers:read"
  | "suppliers:write"
  | "analytics:read"
  | "analytics:write"
  | "ai:read"
  | "ai:write"
  | "documents:read"
  | "documents:write"
  | "workflows:read"
  | "workflows:write"
  | "admin:read"
  | "admin:write";

export interface Role {
  id: string;
  name: string;
  description: string;
  permissions: Permission[];
}

export const ROLES: Record<string, Role> = {
  OWNER: {
    id: "OWNER",
    name: "Owner",
    description: "Full access to all resources",
    permissions: [
      "tenants:read", "tenants:write",
      "users:read", "users:write",
      "stores:read", "stores:write",
      "products:read", "products:write",
      "inventory:read", "inventory:write",
      "procurement:read", "procurement:write",
      "suppliers:read", "suppliers:write",
      "analytics:read", "analytics:write",
      "ai:read", "ai:write",
      "documents:read", "documents:write",
      "workflows:read", "workflows:write",
      "admin:read", "admin:write",
    ],
  },
  ADMIN: {
    id: "ADMIN",
    name: "Administrator",
    description: "Administrative access within tenant",
    permissions: [
      "users:read", "users:write",
      "stores:read", "stores:write",
      "products:read", "products:write",
      "inventory:read", "inventory:write",
      "procurement:read", "procurement:write",
      "suppliers:read", "suppliers:write",
      "analytics:read", "analytics:write",
      "ai:read", "ai:write",
      "documents:read", "documents:write",
      "workflows:read", "workflows:write",
    ],
  },
  MANAGER: {
    id: "MANAGER",
    name: "Manager",
    description: "Management access for assigned stores/departments",
    permissions: [
      "stores:read", "stores:write",
      "products:read", "products:write",
      "inventory:read", "inventory:write",
      "procurement:read", "procurement:write",
      "suppliers:read",
      "analytics:read",
      "ai:read",
      "documents:read", "documents:write",
      "workflows:read", "workflows:write",
    ],
  },
  STAFF: {
    id: "STAFF",
    name: "Staff",
    description: "Operational access for daily tasks",
    permissions: [
      "stores:read",
      "products:read",
      "inventory:read", "inventory:write",
      "procurement:read",
      "analytics:read",
      "ai:read",
      "documents:read",
    ],
  },
  VIEWER: {
    id: "VIEWER",
    name: "Viewer",
    description: "Read-only access",
    permissions: [
      "stores:read",
      "products:read",
      "inventory:read",
      "analytics:read",
      "ai:read",
      "documents:read",
    ],
  },
};

export interface PermissionState {
  permissions: Permission[];
  roles: string[];
  isLoaded: boolean;

  // Actions
  setPermissions: (permissions: Permission[]) => void;
  setRoles: (roles: string[]) => void;
  hasPermission: (permission: Permission) => boolean;
  hasAnyPermission: (permissions: Permission[]) => boolean;
  hasAllPermissions: (permissions: Permission[]) => boolean;
  hasRole: (role: string) => boolean;
  hasAnyRole: (roles: string[]) => boolean;
  loadFromToken: (token: string) => void;
}

export const usePermissionStore = create<PermissionState>((set, get) => ({
  permissions: [],
  roles: [],
  isLoaded: false,

  setPermissions: (permissions) => set({ permissions, isLoaded: true }),
  setRoles: (roles) => set({ roles }),

  hasPermission: (permission) => get().permissions.includes(permission),

  hasAnyPermission: (permissions) =>
    permissions.some((p) => get().permissions.includes(p)),

  hasAllPermissions: (permissions) =>
    permissions.every((p) => get().permissions.includes(p)),

  hasRole: (role) => get().roles.includes(role),

  hasAnyRole: (roles) => roles.some((r) => get().roles.includes(r)),

  loadFromToken: (token) => {
    try {
      const parts = token.split(".");
      if (parts.length < 2) {
        set({ permissions: [], roles: [], isLoaded: true });
        return;
      }
      const b64 = parts[1].replace(/-/g, "+").replace(/_/g, "/");
      const padded = b64.padEnd(Math.ceil(b64.length / 4) * 4, "=");
      const payload = JSON.parse(atob(padded));
      const realmRoles: string[] = Array.isArray(payload.realm_access?.roles)
        ? payload.realm_access.roles
        : [];
      const directRoles: string[] = Array.isArray(payload.roles) ? payload.roles : [];
      const roles = Array.from(new Set([...realmRoles, ...directRoles])).map((r) =>
        String(r).replace(/^ROLE_/, "")
      );
      const permissions: Permission[] = Array.isArray(payload.permissions)
        ? payload.permissions
        : [];
      set({ permissions, roles, isLoaded: true });
    } catch {
      set({ permissions: [], roles: [], isLoaded: true });
    }
  },
}));

// React hook for permission checking
export function usePermissions() {
  const { hasPermission, hasAnyPermission, hasAllPermissions, hasRole, hasAnyRole } =
    usePermissionStore();

  return {
    can: hasPermission,
    canAny: hasAnyPermission,
    canAll: hasAllPermissions,
    is: hasRole,
    isAny: hasAnyRole,
  };
}

// Higher-order component for permission-based rendering
export function withPermission<P extends object>(
  Component: React.ComponentType<P>,
  permission: Permission
) {
  return function WithPermissionComponent(props: P) {
    const { can } = usePermissions();
    if (!can(permission)) {
      return null;
    }
    return <Component {...props} />;
  };
}