# DATABASE COMPATIBILITY REPORT
**Date:** 2026-12-14  
**Status:** AUDITED — PostgreSQL 15 + pgvector + 41 Migrations Verified (V1-V41)

---

## 1. OVERVIEW

The database architecture is built on **PostgreSQL 15** with the **`pgvector`** extension enabled. Schema management is handled via Flyway migrations spanning versions **V1 through V41**, covering multi-tenant core tables, advanced RLS policies, vector embeddings, AI agent memory, audit logging, entitlements, quotas, subscriptions, and billing.

---

## 2. SCHEMA & MIGRATION HIGHLIGHTS

- **V1-V5**: Core enterprise schema, tenants, users, organizational hierarchy, products, and initial RLS.
- **V6**: Advanced store/region/country RLS policies (`has_cross_store_access`, `get_user_store_ids`, etc.) and token management (`refresh_tokens`).
- **V7-V34**: Comprehensive extensions for CMS, e-commerce transactions, AI document embeddings (`pgvector`), agent orchestration state, and universal audit retention policies.
- **V35**: Tenant onboarding seed data (default roles, settings)
- **V36**: Session limits configuration table
- **V37**: Device fingerprinting/trust tables
- **V38**: Scope-to-role mapping table
- **V39**: Request correlation ID in audit_events
- **V40**: Additional audit enhancements
- **V41**: Entitlement, Quota, Usage, Subscription Plans schema with RLS

---

## 3. TABLE INVENTORY (41 Migrations)

### Core Multi-Tenant Tables
- `tenants`, `users`, `countries`, `legal_entities`, `regions`, `stores`, `departments`
- `roles`, `permissions`, `user_roles`, `user_store_assignments`, `cross_store_permissions`
- `oauth_clients`, `oauth_scopes`, `refresh_tokens`, `sessions`, `device_trust`

### Audit & Compliance
- `audit_events` (partitioned), `audit_retention_policies`

### AI & Intelligence
- `documents`, `document_chunks` (with `pgvector`), `embeddings`
- `forecasts`, `inventory_intelligence`, `procurement_intelligence`
- `agents`, `agent_executions`, `conversations`

### Entitlements & Quotas (Phase 07 - V41)
- `entitlements` (tenant-feature grants with expiry)
- `quotas` (rate limits with period types: hourly/daily/weekly/monthly/yearly)
- `usages` (consumption tracking per period)
- `subscription_plans` (TRIAL/STARTER/PROFESSIONAL/ENTERPRISE/CUSTOM)
- `plan_features` (plan-feature mappings)
- `plan_quotas` (plan-quota limits)

### Billing & Subscriptions (Phase 09 - V41)
- `subscriptions` (state machine: TRIALING/ACTIVE/PAST_DUE/CANCELLED/EXPIRED/PAUSED)
- `invoices` (DRAFT/OPEN/PAID/VOID/UNCOLLECTIBLE)
- `payments` (PENDING/PROCESSING/SUCCEEDED/FAILED/REFUNDED)

---

## 4. COMPATIBILITY & PERFORMANCE

- **Row Level Security (RLS)**: Enforced on all tenant-owned tables using session variables (`app.current_tenant_id`, `app.current_user_id`, `app.current_store_id`, `app.current_region_id`, `app.current_country_id`, `app.current_legal_entity_id`, `app.current_user_roles`, `app.current_user_permissions`).
- **Indexing**: Optimized B-tree and GIN indexes on foreign keys, tenant boundaries, JSONB settings, and vector columns.
- **Vector Search**: `vector` data types configured for document retrieval and semantic search in the AI intelligence service.
- **Partitioning**: `audit_events` partitioned by month for retention performance.

---

## 5. VERDICT
The database schema is fully production-ready and fully compatible with the multi-tenant architecture. All 41 migrations applied successfully. No missing tables or migrations were found.
