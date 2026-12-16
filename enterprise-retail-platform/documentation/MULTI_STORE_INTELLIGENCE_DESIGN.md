# Multi-Store Intelligence Design

Status: DESIGN. Depends on a confirmed data source (ERP/POS/order feed); until then live metrics are BLOCKED.

## 1. Objective

A unified multi-store control experience: corporate administrators get a consolidated view; store users see only what their memberships and permissions allow.

## 2. Authorization model (existing, authoritative)

- `AuthorizationService` with scope types `PLATFORM, TENANT, COUNTRY, REGION, LEGAL_ENTITY, STORE, DEPARTMENT`.
- `canAccessStore` checks tenant ownership first, then store→region→country→legal-entity→cross-store→role fallback.
- Store context header is a **selector**, revalidated on every request.
- Frontend-only isolation is prohibited.

## 3. Intelligence views

| View | Audience | Data | Status |
|---|---|---|---|
| Executive overview | Tenant/platform admins | Aggregated sales, orders, stock health | BLOCKED on data source |
| Store performance comparison | Corporate/store managers | Per-store KPIs | BLOCKED on data source |
| Inventory health | Store/inventory roles | Low/out-of-stock, slow movers | BLOCKED (no inventory module) |
| Operational exceptions | Operations | Alerts, approval queues | PARTIAL (CMS approvals exist) |
| Store locator (public) | Anonymous | Published stores | IMPLEMENTED |

## 4. Metric governance

Every metric must define:
- Name and formula
- Source table/feed
- Freshness window (e.g., "updated hourly")
- Scope (tenant/store)
- Authorization requirement

Dashboards must display freshness indicators. Stale or unverified data must be labeled, never presented as real-time.

## 5. Data source dependency

The platform currently has **no sales/orders data**. Multi-store intelligence requires one of:
1. ERP/POS integration (platform's stated purpose), or
2. A minimal order/sales ingestion contract (CSV/API).

Until the owner confirms a source, Stage D will define the contract and metric catalog but will **not** fabricate data.

## 6. Acceptance criteria

- [ ] Corporate users see only authorized stores.
- [ ] Store users cannot access other stores by changing request parameters.
- [ ] Store and corporate analytics share consistent metric definitions.
- [ ] Revoked membership takes effect per documented session/authorization policy.
- [ ] Freshness indicators present on every dashboard.
