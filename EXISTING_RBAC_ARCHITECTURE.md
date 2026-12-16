# EXISTING RBAC ARCHITECTURE DOCUMENT
**Date:** 2026-12-14  
**Status:** AUDITED — Comprehensive Multi-Layer RBAC Implemented + **Phases 07-09 Extensions (V34-V41)**

---

## 1. OVERVIEW

The platform implements a **three-layer defense-in-depth authorization system**:
1. **Identity Layer (Keycloak)**: Authentication and top-level role claims (e.g., `PLATFORM_ADMIN`, `TENANT_ADMIN`).
2. **Application Layer (Spring Security)**: Granular permission evaluation via `AuthorizationService.java` and `@PreAuthorize` method security.
3. **Database Layer (PostgreSQL + RLS)**: Strict organizational isolation (Tenant, Country, Region, Legal Entity, Store) enforced at the data engine level.

---

## 2. DATABASE RBAC SCHEMA (V1 - V41)

### 2.1 Core Authorization Tables
The platform has moved beyond simple hardcoded roles into a dynamic registry:
- `permissions`: Granular catalog (e.g., `stores:read`, `inventory:write`, `ai:use`, `subscriptions:read`, `entitlements:grant`).
- `roles`: Tenant-specific and system roles (e.g., `REGIONAL_MANAGER`, `STORE_STAFF`, `BILLING_MANAGER`).
- `role_permissions`: Maps roles to permissions with **Organizational Scopes** (`TENANT`, `COUNTRY`, `REGION`, `STORE`).
- `user_roles`: Assigns users to roles within specific scopes.
- `cross_store_permissions`: Allows temporary or granular access to stores outside a user's primary assignment.

### 2.2 Organization Hierarchy
Full hierarchical enforcement is implemented across:
`Platform` → `Tenant` → `Country` (`legal_entities`) → `Region` → `Store` → `Department`.

### 2.3 Extended Authorization Tables (Phases 07-09)
- `subscription_plans`, `plan_features`, `plan_quotas`: Plan-based feature/quota definitions
- `entitlements`: Tenant-feature grants with expiry
- `quotas`: Rate limits with period types (hourly/daily/weekly/monthly/yearly)
- `usages`: Consumption tracking per period
- `subscriptions`: Subscription state machine (TRIALING/ACTIVE/PAST_DUE/CANCELLED/EXPIRED/PAUSED)
- `invoices`: Invoice lifecycle (DRAFT/OPEN/PAID/VOID/UNCOLLECTIBLE)
- `payments`: Payment processing (PENDING/PROCESSING/SUCCEEDED/FAILED/REFUNDED)

---

## 3. ROW-LEVEL SECURITY (RLS) POLICIES

### 3.1 Extended RLS (V6+, V41)
The system uses session variables populated by `TenantContextFilter.java` for every request:
- `app.current_tenant_id`
- `app.current_user_id`
- `app.current_store_id`
- `app.current_region_id`
- `app.current_country_id`
- `app.current_legal_entity_id`
- `app.current_user_roles`
- `app.current_user_permissions`

### 3.2 Policy Examples
- **Stores**: Users see only assigned stores or stores within their regional/country scope.
- **Inventory**: Restricted to `current_store_id` or stores with explicit `inventory:read` cross-store grants.
- **Audit Logs**: Users see their own events; `AUDITOR` and `ADMIN` roles see all within tenant scope.
- **Entitlements/Quotas/Usage**: Tenant-isolated, PLATFORM_SUPER_ADMIN sees all.
- **Subscriptions/Invoices/Payments**: Tenant-isolated, PLATFORM_SUPER_ADMIN and BILLING_MANAGER see all.

---

## 4. FRONTEND PERMISSION ENFORCEMENT

### 4.1 UI Components
- **`PermissionGate` / `hasPermission`**: Used across `web-app` to conditionally render navigation, buttons, and data views.
- **Zustand Auth Store**: Syncs permissions from JWT claims and the backend `/api/auth/me` endpoint.

### 4.2 Application Scopes
The frontend respects the 7 scope levels designed in the `AUTHORIZATION_MATRIX.md`, ensuring a Store Manager sees a different dashboard than a Regional Auditor.

---

## 5. AUDIT & COMPLIANCE

### 5.1 Audit Registry (V3, V39)
- `audit_events`: Captures `event_type` (LOGIN, ACCESS_DENIED, DATA_EXPORT), `resource_type`, `scope`, `ip_address`, and **`correlation_id`**.
- **Partitioning**: Partitioned by `created_at` for high-performance enterprise retention management.
- **Tamper-Evident**: Triggers log all sensitive configuration changes automatically.

---

## 6. PHASE 07-09 EXTENSIONS

### Phase 07: Entitlement & Quota Engine
- **EntitlementService**: Feature grant/revoke with expiry support
- **Quota Management**: Period-based limits with enforcement actions (DENY/WARN/ALLOW_OVERAGE)
- **Usage Tracking**: Check-and-consume pattern for real-time quota enforcement
- **Plan-Based Provisioning**: Automatic entitlement/quota assignment on subscription changes

### Phase 09: Billing & Subscription Authorization
- **Subscription Permissions**: `subscriptions:read/write/upgrade/cancel/pause`
- **Invoice Permissions**: `invoices:read/write/pay`
- **Payment Permissions**: `payments:read/write/process`
- **Billing Admin Role**: `billing:admin`, `billing:renewals` for platform-level oversight

---

## 7. VERDICT
The RBAC architecture is **Production Ready** and exceeds initial Phase 00 requirements. Phases 07-09 extensions add entitlement, quota, billing, and subscription permissions with full RLS enforcement. No new security architecture is required; current work should focus on populating the `permissions` registry for any new AI modules.
