# AUTHORIZATION MATRIX
**Date:** 2026-12-14  
**Status:** AUDITED — Fully Implemented (V2-V6 Migrations & Services) + **Phases 07-09 Extensions (V34-V41)**

---

## 1. OVERVIEW

The authorization matrix is fully implemented in the database (migrations V2-V6, V34, V41) and enforced via `AuthorizationService.java` with method-level security (`@PreAuthorize`).

---

## 2. SCOPE HIERARCHY (7 Levels)

```
PLATFORM (Level 0)          → Platform Super Admin
  └── TENANT (Level 1)      → Corporate Admin, Tenant Admin
      └── COUNTRY (Level 2) → Country Manager
          └── REGION (Level 3) → Regional Manager
              └── LEGAL_ENTITY (Level 4) → Group Admin
                  └── STORE (Level 5) → Store Manager, Store Employee
                      └── DEPARTMENT (Level 6) → Inventory/Procurement/Finance Manager
```

---

## 3. PERMISSION CATALOG (100+ Permissions)

### Core Permissions (26)
| Category | Permissions |
|----------|-------------|
| Tenants | `tenants:read`, `tenants:write` |
| Users | `users:read`, `users:write` |
| Stores | `stores:read`, `stores:write` |
| Products | `products:read`, `products:write` |
| Inventory | `inventory:read`, `inventory:write` |
| Procurement | `procurement:read`, `procurement:write` |
| Suppliers | `suppliers:read`, `suppliers:write` |
| Analytics | `analytics:read`, `analytics:write` |
| AI | `ai:read`, `ai:write` |
| Documents | `documents:read`, `documents:write` |
| Workflows | `workflows:read`, `workflows:write` |
| Admin | `admin:read`, `admin:write` |

### AI Module Permissions (50+)
`ai_assistant:view/use/configure/admin`, `knowledge:view/create/edit/publish/admin`, `forecasting:view/run/configure/admin`, `inventory:intelligence:view/adjust/transfer/admin`, `procurement:intelligence:view/create_po/approve_po/admin`, `executive:view/export/configure`, `store_ops:view/manage_tasks/manage_shifts/admin`, `agents:view/trigger/configure/admin`, `integrations:view/configure/test/admin`, `audit:view/export/configure/admin`.

### Entitlement & Quota Permissions (Phase 07)
| Category | Permissions |
|----------|-------------|
| Entitlements | `entitlements:read`, `entitlements:write`, `entitlements:grant`, `entitlements:revoke` |
| Quotas | `quotas:read`, `quotas:write`, `quotas:consume` |
| Usage | `usage:read`, `usage:write` |
| Plans | `plans:read`, `plans:write` |

### Billing & Subscription Permissions (Phase 09)
| Category | Permissions |
|----------|-------------|
| Subscriptions | `subscriptions:read`, `subscriptions:write`, `subscriptions:upgrade`, `subscriptions:cancel`, `subscriptions:pause` |
| Invoices | `invoices:read`, `invoices:write`, `invoices:pay` |
| Payments | `payments:read`, `payments:write`, `payments:process` |
| Billing Admin | `billing:admin`, `billing:renewals` |

---

## 4. ROLE DEFINITIONS (16 Roles)

| Role | Scope | Key Permissions |
|------|-------|-----------------|
| **Platform Super Admin** | PLATFORM | All 100+ permissions across all tenants |
| **Platform Auditor** | PLATFORM | Read-only across all tenants |
| **Platform Billing Admin** | PLATFORM | Billing admin across all tenants |
| **Corporate Administrator** | TENANT | Full tenant administration incl. billing |
| **Group Administrator** | LEGAL_ENTITY | Entity-scoped full access |
| **Tenant Administrator** | TENANT | Legacy alias for Corporate Admin |
| **Country Manager** | COUNTRY | Full operational control in country |
| **Regional Manager** | REGION | Full operational control in region |
| **Store Manager** | STORE | Full store operations |
| **Store Employee** | STORE | Daily operations (limited write) |
| **Inventory Manager** | DEPARTMENT | Inventory intelligence across scope |
| **Procurement Manager** | DEPARTMENT | Procurement intelligence across scope |
| **Finance Manager** | DEPARTMENT | Financial reporting/approvals, invoices, payments |
| **Billing Manager** | TENANT | Subscription, invoice, payment management |
| **Analyst** | VARIABLE | Cross-store read for reporting |
| **Auditor** | VARIABLE | Read-only audit access |

---

## 5. ENFORCEMENT LAYERS

1. **Database (RLS)**: `role_permissions` table maps roles to permissions with `scope_type`/`scope_id`. RLS policies (`V6`, `V41`) enforce `has_cross_store_access()` and session-variable context on all tables including entitlements, quotas, usages, subscriptions, invoices, payments.
2. **Application (`AuthorizationService.java`)**: Evaluates permission grants, resolves organizational scope, validates cross-store access.
3. **API (`SecurityExpressions`)**: `@PreAuthorize("@authz.hasPermission(authentication, 'stores:write', #storeId)")` on all controllers.

---

## 6. VERDICT
Authorization matrix is **complete and enforced**. All 100+ permissions and 16 roles are defined in the permission registry and backed by RLS.
