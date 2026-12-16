# MULTI-STORE ARCHITECTURE DOCUMENT
**Date:** 2026-12-14  
**Status:** AUDITED — Comprehensive Multi-Store Hierarchy & RLS Enforced  

---

## 1. OVERVIEW

The platform implements a **hierarchical multi-tenant, multi-store architecture** designed for global retail operations. The hierarchy is fully supported from the database (RLS) through to the application services and UI context.

### 1.1 Hierarchy Structure
`Platform` → `Tenant` → `Country` (`legal_entities`) → `Region` → `Store` → `Department`.

---

## 2. STORE ENTITY & LIFECYCLE

### 2.1 Store Types
- **PHYSICAL**: Brick-and-mortar retail locations.
- **DIGITAL**: E-commerce / Online store endpoints.
- **WAREHOUSE**: Distribution and fulfillment centers.
- **POPUP**: Temporary retail locations.
- **FRANCHISE**: Partner-operated locations.

### 2.2 Store Status
The platform manages stores through a full lifecycle: `OPENING` → `ACTIVE` ↔ `RENOVATING` / `INACTIVE` → `CLOSING` → `CLOSED`.

---

## 3. USER-STORE CONTEXT & ASSIGNMENTS

### 3.1 Context Resolution
Requests carry context via `X-Tenant-ID` and `X-Store-ID` headers (or JWT claims). The `TenantContextFilter.java` and `AuthorizationService.java` resolve the user's effective permissions based on their assignments:
- **Direct Assignment**: User is explicitly assigned to a store (e.g., Cashier).
- **Hierarchical Assignment**: User is assigned at a Region or Country level (e.g., Regional Manager).
- **Cross-Store Grants**: Temporary or granular access via `cross_store_permissions`.

### 3.2 Assignment Roles
- `MANAGER`: Full store operational control.
- `SUPERVISOR`: Shift and inventory oversight.
- `STAFF`: Transactional and operational tasks.
- `VIEWER`: Read-only access for auditing/analytics.

---

## 4. DATA ISOLATION & RLS (V6+)

The platform utilizes **Advanced Row Level Security (RLS)** to ensure data isolation beyond the tenant level:
- **Inventory & Sales**: Filtered by `current_store_id` unless the user has cross-store or regional/country scope.
- **Products**: Available based on legal entity and country distribution rules.
- **Regions/Countries**: Only accessible to users with corresponding organizational assignments.

---

## 5. REPOSITORY STATUS

- **Database**: 34 migrations (V1-V34) providing complete schema and RLS support.
- **Backend**: Fully implemented Java entities, repositories, and services for all hierarchical levels.
- **Frontend**: Dashboard includes a **Store Selector** component that respects user assignments and organizational boundaries.
- **AI Integration**: AI Service respects `tenant_id` and `store_id` context for all RAG and forecasting operations.

---

## 6. VERDICT
The multi-store architecture is **fully implemented** and ready for production deployment. Future work should focus on integrating with specific external ERP/POS systems via the `pos_config` and `erp_config` JSONB registries.
