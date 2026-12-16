# AI Commerce and Copilot Architecture

Status: DESIGN. Current AI service is a non-functional scaffold; this document defines a safe target. Commerce assistant is deferred with the commerce core.

## 1. Current state (evidence)

- `ai-service` endpoints compile but keep state in per-request dicts; search returns empty across calls (`services/retrieval.py:39-40`).
- No authentication; `tenant_id` is caller-supplied (`endpoints/retrieval.py:17,45`).
- Forecasting is random mock (`services/forecasting.py`).
- pgvector declared but unused; embedding dim mismatch 1536 (DB) vs 3072 (config).
- Web-app AI assistant is a `setTimeout` simulation (`ai-assistant/page.tsx:115-144`).

## 2. Target capabilities

### A. AI Business Copilot (build first)
Answers questions such as: underperforming stores, fast-selling products, stock risk, promotion effectiveness, operational exceptions.

### B. AI Commerce Assistant (deferred)
Natural-language shopping over the real catalog — deferred until commerce core exists.

## 3. Data boundary (mandatory)

```
Frontend → backend (JWT, DB RBAC) → backend AI gateway → ai-service (service token)
```
- AI never queries raw tables with caller-supplied scope.
- Backend exposes authorized, read-only metric/tool endpoints.
- The AI service calls them with a token carrying user/tenant/store scope.
- Every answer cites data source and freshness.

## 4. Guardrails

- No fabricated stock, price, delivery, or order data.
- High-impact actions (price/inventory/orders/users/permissions) require explicit confirmation + backend authorization.
- Graceful fallback when AI is unavailable (deterministic message, no fake answer).
- Audit every AI data access and action.

## 5. Persistence and models

- Persist documents/chunks/embeddings in pgvector; align dimensions (choose one: 1536 or 3072) across DDL, config, and code.
- Forecasts must be trained and evaluated; until then label outputs as **estimates** with confidence and data-quality notes.
- No silent mock fallback in production; mock mode is dev-only and explicit.

## 6. Acceptance criteria

- [ ] AI service rejects unauthenticated calls.
- [ ] Tenant/store scope is derived from the token, never the body.
- [ ] Copilot answers trace to authorized backend metrics.
- [ ] No fabricated operational data; fallback works.
- [ ] Sensitive actions require confirmation and authorization.
- [ ] AI access is auditable.
