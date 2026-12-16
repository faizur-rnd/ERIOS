# Database Migration Plan — Yasrah Glass ERP/MES 2.0

**Date:** 2026-12-05  
**Purpose:** Sequenced Flyway migration plan from current V1 baseline to full V1-V12+ schema  
**Status:** DRAFT — pending review and approval  
*Generated as part of Phase 00 audit deliverables, required by DATABASE_MIGRATION_PLAN.md and V2_ACCEPTANCE_REPORT.md*

---

## 1. MIGRATION STRATEGY OVERVIEW

### 1.1 Current State
- **Baseline:** V1__initial_schema.sql already applied to databases (16 tables, RLS policies, triggers, functions)
- **Flyway config:** `baseline-on-migrate: true` in pom.xml (default Flyway setting)
- **V2 migration:** V2__permissions_and_roles.sql generated but **never applied** (baseline-on-migrate prevents auto-application)
- **Target:** Full V1-V12+ schema with all 35+ business tables, indexes, triggers, RLS policies, seed data

### 1.2 Migration Principles
- **Data preservation:** No `Flyway clean` — data must survive migration
- **Incremental:** Each migration addsitive; never destructive (except opt-in archive cleanup)
- **Rollback-ready:** Each migration is reversible for non-destructive changes
- **Environment parity:** Same migration sequence applied to local/dev/staging/prod
- **Verification:** `mvn flyway:info` and `mvn flyway:validate` at each step

### 1.3 Version numbering scheme
```
V1__initial_schema.sql    → Already applied (baseline)
V2__permissions_and_roles.sql  → Permission/role infrastructure
V3__core_entities.sql      → Design, quotation, sales order core tables
V4__inventory_warehouse.sql → Warehouse, stock, reservation tables
V5__erp_finance.sql        → Invoice, payment, general ledger tables
V6__mes_production.sql     → Production order, quality, work center tables
V7__logistics_dispatch.sql → Dispatch, packing list, delivery tables
V8__installation_warranty.sql → Installation, warranty, service ticket tables
V9__reporting_analytics.sql → Reports, dashboards, exports
V10__workflow_approval.sql → Workflow chains, approvals, rejections
V11__notifications_docs.sql → Documents, versions, notifications
V12__final_tuning.sql      → Indexes, performance optimization, cleanup
```

---

## 2. MIGRATION SEQUENCE DETAILS

### 2.1 V2__permissions_and_roles.sql — Apply Permission Infrastructure
**Purpose:** Apply the V2 migration that was previously blocked by baseline-on-migrate  
**Depends on:** V1 baseline already applied  
**Changes:**
- Create tables: `permissions`, `roles`, `role_permissions`, `user_roles`, `cross_store_permissions`
- Insert default seed data: 61 permission entries, role definitions with scope mappings, cross-store permission defaults
- Add database functions/procedures for permission resolution if not covered by AuthorizationService

**Flyway command:**
```bash
# Set V1 as baseline (if not already set), then migrate
mvn flyway:baseline    # Sets V1 as baseline if not already
mvn flyway:migrate     # Applies V2 + any subsequent versions
```

**Or explicitly baseline then migrate:**
```bash
# On fresh start where V1 not yet in DB:
mvn flyway:baseline -Dflyway.baselineVersion=1

# On existing DB with V1 already applied:
mvn flyway:migrate    # Applies V2 and beyond
```

**Verification:**
```bash
mvn flyway:info        # Should show V1 baseline, V2 applied, V3-V12 pending
mvn flyway:validate    # Should pass (migrations match current state)
```

**Rollback (non-destructive):**
```bash
mvn flyway:undo        # Undo V2 if needed (before V3 applied)
```

### 2.2 V3__core_entities.sql — Design, Quotation, Sales Order Core
**Purpose:** Create core business entity tables for the glass industry pipeline  
**Depends on:** V2 (permission/role infrastructure)  
**New tables:**
- `designs` — Parametric glass product designs (UUID, tenant_id, version, status, customer_id, project_id)
- `design_revisions` — Immutable design revisions (UUID, design_id, version, release_notes, status)
- `boqs` — Bill of Quantities (UUID, design_revision_id, tenant_id, status, calculated_at)
- `cost_estimates` — Cost estimation records (UUID, boq_id, tenant_id, total_cost, currency, calculated_at)
- `quotations` — Customer quotations (UUID, customer_id, design_revision_id, tenant_id, status, valid_until, total_amount)
- `contracts` — Signed contracts (UUID, quotation_id, tenant_id, status, signed_at, total_amount, terms_conditions)
- `sales_orders` — Sales orders (UUID, contract_id, tenant_id, customer_id, status, order_date, expected_delivery_date)

**Index recommendations:**
- GIN index on `designs.vector_spec` (if parametric geometry stored)
- Partial indexes: `CREATE INDEX ... ON quotations USING btree (tenant_id, status)`
- Foreign keys: `quotations.customer_id → customers.id`, `quotations.design_revision_id → design_revisions.id`

**Seed data:**
- Status enums: DRAFT, SUBMITTED, APPROVED, REJECTED, EXPIRED, WON
- Currency: USD, EUR, GBP (default: USD)

### 2.3 V4__inventory_warehouse.sql — Warehouse & Inventory
**Purpose:** Inventory and warehouse management tables  
**Depends on:** V3 (core entities)  
**New tables:**
- `warehouses` — Warehouse locations (UUID, tenant_id, name, address, capacity, status)
- `storage_locations` — Storage bins/locations within warehouse (UUID, warehouse_id, name, capacity, qr_code)
- `stock_ledger` — Transaction log for all inventory movements (UUID, warehouse_id, product_id, transaction_type, quantity, reference_type, reference_id, occurred_at)
- `material_reservations` — Reservations for production orders (UUID, product_id, quantity, reservation_scope, scope_type, scope_id, reserved_by, expires_at, status)
- `lot_batches` — Lot/batch tracking for provenance and expiry (UUID, product_id, warehouse_id, quantity, manufacture_date, expiry_date, country_of_origin, status)
- `inventory_transactions` — Supplementary transaction log (UUID, warehouse_id, product_id, lot_batch_id, quantity, previous_quantity, new_quantity, adjusted_by, occurred_at, reason)

**Index recommendations:**
- GIN index on `stock_ledger.vector_data` if vector-based product tracking
- Partial indexes: `CREATE INDEX ... ON material_reservations USING btree (scope_type, status) WHERE expires_at > current_timestamp`
- BRIN indexes on large tables (stock_ledger, inventory_transactions) for range queries

**Seed data:**
- Warehouse types: MAIN, REGIONAL, DEPOT, POPUP
- Transaction types: RECEIPT, ISSUE, TRANSFER, ADJUSTMENT, RETURN, EXPIRY
- Reservation scopes: PRODUCTION, QUOTATION, CONTRACT

### 2.4 V5__erp_finance.sql — ERP Finance
**Purpose:** Finance and accounting tables  
**Depends on:** V4 (inventory/warehouse)  
**New tables:**
- `invoices` — Customer/supplier invoices (UUID, tenant_id, customer_id/supplier_id, type, status, total_amount, currency, due_date, issue_date, paid_date, tax_rate, tax_amount, notes)
- `payments` — Payment records (UUID, tenant_id, invoice_id, payment_type, amount, currency, payment_date, bank_account_id, status, reference_number, transaction_id)
- `bank_reconciliations` — Bank statement matching (UUID, tenant_id, payment_id, bank_statement_line_id, matched_at, difference_amount, status, notes)
- `general_ledger_entries` — General ledger postings (UUID, tenant_id, invoice_id/payment_id/bank_rec_id, entry_type, amount, currency, posting_date, description, posted_by)
- `tax_reports` — Period tax summaries (UUID, tenant_id, general_ledger_entry_id, period_start, period_end, tax_type, tax_amount, filing_status, filed_at, filing_authority)

**Index recommendations:**
- Partial indexes: `CREATE INDEX ... ON invoices USING btree (tenant_id, status) WHERE status != 'ARCHIVED'`
- GIN index on `general_ledger_entries.notes` if full-text search needed
- Indexes on `payments.invoice_id`, `payments.payment_date` for reporting queries

**Seed data:**
- Invoice types: SALES_INVOICE, PURCHASE_INVOICE, CREDIT_NOTITUDE, DEBIT_NOTE
- Payment types: BANK_TRANSFER, CREDIT_CARD, CHECK, CASH, WIRE
- Tax types: VAT, GST, SALES_TAX, VALUE_ADDED_TAX
- Payment statuses: PENDING, PROCESSING, COMPLETED, FAILED, REFUNDED

### 2.5 V6__mes_production.sql — MES & Production
**Purpose:** Manufacturing execution and production management tables  
**Depends on:** V5 (ERP finance)  
**New tables:**
- `production_orders` — Production orders (UUID, tenant_id, design_revision_id, customer_id, sales_order_id, status, planned_start_date, planned_completion_date, actual_start_date, actual_completion_date, quantity_planned, quantity_completed, quality_status)
- `work_centres` — Work centers/machine lines (UUID, tenant_id, name, type, capacity_per_hour, status, location)
- `machine_allocations` — Machine assignment to production orders (UUID, production_order_id, work_centre_id, start_time, end_time, duration_minutes, status, operator_id)
- `work_in_progress` — WIP tracking (UUID, production_order_id, work_centre_id, quantity_started, quantity_completed, started_at, completed_at, status, defects_noted)
- `quality_inspections` — Quality inspection records (UUID, production_order_id, inspection_type, passed, defect_count, passed_at, inspected_by, notes, rework_required)
- `defects` — Defect records (UUID, quality_inspection_id, production_order_id, defect_type, severity, description, reported_at, resolved_at, resolution_type, resolved_by)
- `reworks` — Rework/fix records (UUID, defect_id, production_order_id, work_centre_id, start_time, end_time, duration_minutes, completed_at, completed_by, verification_status)

**Index recommendations:**
- Partial indexes: `CREATE INDEX ... ON production_orders USING btree (tenant_id, status) WHERE status IN ('PLANNED', 'IN_PROGRESS', 'COMPLETED')`
- GIN index on `defects.notes` if text search needed
- Indexes on `quality_inspections.production_order_id`, `reworks.defect_id`

**Seed data:**
- Production order statuses: PLANNED, IN_PROGRESS, COMPLETED, CANCELLED, ON_HOLD
- Defect severities: CRITICAL, MAJOR, MINOR, COSMETIC
- Resolution types: REWORK, REPLACE, ADJUST, DOCUMENTATION

### 2.7 V7__logistics_dispatch.sql — Logistics & Dispatch
**Purpose:** Outbound logistics and delivery management tables  
**Depends on:** V6 (MES production)  
**New tables:**
- `dispatches` — Dispatch planning records (UUID, tenant_id, production_order_id/sales_order_id, status, planned_delivery_date, actual_delivery_date, priority, assigned_driver, vehicle_id)
- `packing_lists` — Packing list generation (UUID, dispatch_id, item_description, quantity, weight, volume, qr_identification_id, special_handling_instructions)
- `qr_identifications` — QR code tracking identifiers (UUID, dispatch_id, product_id, batch_number, qr_code_value, scanned_at, scan_location, scan_status)
- `delivery_schedules` — Delivery scheduling (UUID, dispatch_id, vehicle_id, transporter_id, scheduled_date, actual_date, route_notes, customer_signoff)
- `vehicles` — Transport vehicles (UUID, tenant_id, license_plate, capacity, type, status, assigned_driver)
- `transporters` — Transporter companies (UUID, tenant_id, name, contact_info, contract_status, payment_terms, reliability_score)
- `proof_of_deliveries` — Proof of delivery confirmation (UUID, delivery_schedule_id, signed_by, signature_date, signature_method, notes, customer_acceptance)

**Index recommendations:**
- Partial indexes: `CREATE INDEX ... ON dispatches USING btree (tenant_id, status) WHERE status IN ('PLANNED', 'IN_PROGRESS', 'COMPLETED')`
- GIN index on `qr_identifications.qr_code_value` if QR codes need fast lookup
- Indexes on `proof_of_deliveries.delivery_schedule_id`, `delivery_schedules.vehicle_id`

**Seed data:**
- Dispatch statuses: PLANNED, IN_PROGRESS, COMPLETED, CANCELLED
- Vehicle types: TRUCK, VAN, TRAILER, Drone (for small parcels)
- Transporter contract statuss: ACTIVE, EXPIRED, TERMINATED

### 2.7 V8__installation_warranty.sql — Installation & Warranty
**Purpose:** Installation management and warranty service tables  
**Depends on:** V7 (logistics/dispatch)  
**New tables:**
- `installations` — Installation records (UUID, tenant_id, delivery_schedule_id, status, installation_date, completion_date, technician_id, site_address, customer_acceptance_date, acceptance_signed_by)
- `technician_assignments` — Technician-to-installation assignments (UUID, installation_id, user_id, assignment_date, completion_date, status, notes)
- `installation_checklists` — Installation checklists (UUID, installation_id, checklist_type, step_description, completed, completed_at, completed_by)
- `customer_acceptances` — Customer acceptance signatures (UUID, installation_id, accepted_by, acceptance_date, acceptance_method, notes, warranty_activated)
- `project_handovers` — Project handover documentation (UUID, installation_id, handover_date, handover_by, handover_to, status, notes, warranty_activation_date)
- `warranties` — Warranty activation records (UUID, tenant_id, installation_id, customer_id, activation_date, warranty_duration_years, coverage_status, claim_count, last_claimed_at)
- `service_tickets` — Service/maintenance tickets (UUID, tenant_id, customer_id, warranty_id, issue_type, severity, status, created_at, assigned_to, resolved_at, resolution_notes, customer_satisfaction_score)
- `maintenance_schedules` — Planned maintenance (UUID, tenant_id, service_ticket_id, recurrence_type, next_due_date, performed_at, performed_by, notes)

**Index recommendations:**
- Partial indexes: `CREATE INDEX ... ON installations USING btree (tenant_id, status) WHERE status IN ('SCHEDULED', 'IN_PROGRESS', 'COMPLETED')`
- GIN index on `service_tickets.issue_type` if categorical search needed
- Indexes on `warranties.installation_id`, `service_tickets.warranty_id`, `customer_acceptances.installation_id`

**Seed data:**
- Installation statuses: SCHEDULED, IN_PROGRESS, COMPLETED, CANCELLED
- Warranty durations: 1 year, 2 years, 5 years, Lifetime
- Severity levels: LOW, MEDIUM, HIGH, CRITICAL
- Recurrence types: ONE_TIME, MONTHLY, QUARTERLY, ANNUAL

### 2.8 V9__reporting_analytics.sql — Reporting & Analytics
**Purpose:** Business intelligence and reporting tables  
**Depends on:** V8 (installation/warranty)  
**New tables:**
- `reports` — Generated reports (UUID, tenant_id, report_type, title, description, format, template, data_filter, generated_at, generated_by, file_path, expires_at)
- `dashboards` — Dashboard configurations (UUID, tenant_id, title, description, layout_config, widget_config, is_default, is_public, last_refreshed)
- `exports` — Data exports (UUID, tenant_id, report_id, export_type, format, file_path, record_count, exported_at, exported_by, expires_at)

**Index recommendations:**
- Partial indexes: `CREATE INDEX ... ON reports USING btree (tenant_id, report_type) WHERE expires_at > current_timestamp`
- GIN index on `dashboards.layout_config` if JSON layout structures need search
- Indexes on `exports.export_type`, `exports.format`, `exports.expired_at` for cleanup queries

**Seed data:**
- Report types: SALES_SUMMARY, INVENTORY_STATUS, FINANCIAL_PERFORMANCE, PRODUCTION_KPI, QUALITY_METRICS, WARRANTY_ANALYSIS
- Dashboard layouts: MONITOR, OVERVIEW, DETAILED, EXPORT_FOCUS
- Export formats: CSV, JSON, XML, Excel

### 2.9 V10__workflow_approval.sql — Workflow & Approval
**Purpose:** Status transition engine and approval chain tables  
**Depends on:** V9 (reporting/analytics)  
**New tables:**
- `workflows` — State machines for business entities (UUID, tenant_id, entity_type, entity_id, current_state, previous_state, transition_history, started_at, completed_at, triggered_by)
- `approval_chains` — Approval sequence definitions (UUID, tenant_id, name, description, entity_type, entity_id, required_approvals, completed_approvals, status, created_at, created_by)
- `approvals` — Individual approval actions (UUID, tenant_id, approval_chain_id, approver_id, status, approved_at, rejection_reason, comments, vote)
- `rejections` — Recorded rejections (UUID, tenant_id, approval_chain_id, rejected_by, rejection_reason, rejected_at, escalated_to, escalated_at)
- `resubmissions` — Re-submission requests after rejection (UUID, tenant_id, original_approval_id, new_approver_id, rejection_id, status, requested_at, requested_by, approved_at, completed_at)

**Index recommendations:**
- Partial indexes: `CREATE INDEX ... ON workflows USING btree (tenant_id, entity_type, current_state) WHERE current_state IS NOT NULL`
- GIN index on `approval_chains.name` if text search needed
- Indexes on `approvals.approval_chain_id`, `rejections.approval_chain_id`, `resubmissions.original_approval_id`

**Seed data:**
- Entity types: QUOTATION, CONTRACT, SALES_ORDER, PRODUCTION_ORDER, INVOICE, PAYMENT, WAREHOUSE_STOCK, DESIGN_REVISION
- Workflow statuses: DRAFT, PENDING, APPROVED, REJECTED, RESUBMITTED, COMPLETED
- Approval statuses: PENDING, APPROVED, REJECTED, ESCALATED, RESUBMITTED

### 2.10 V11__notifications_docs.sql — Notifications & Document Management
**Purpose:** Communication and document management tables  
**Depends on:** V10 (workflow/approval)  
**New tables:**
- `notifications` — User notifications (UUID, tenant_id, user_id/role_id, title, message, type, status, related_entity_type, related_entity_id, created_at, read_at, action_url, expires_at)
- `documents` — Stored documents (UUID, tenant_id, name, description, storage_path, storage_type, version, is_current, created_at, created_by, expires_at, metadata_json)
- `versions` — Document version history (UUID, document_id, version_number, storage_path, change_description, changed_at, changed_by, is_current)
- `attachments` — Entity attachments (UUID, tenant_id, name, storage_path, storage_type, linked_entity_type, linked_entity_id, file_size, mime_type, created_at, created_by)

**Index recommendations:**
- Partial indexes: `CREATE INDEX ... ON notifications USING btree (tenant_id, status, read_at) WHERE read_at IS NULL`
- GIN index on `documents.metadata_json` if JSON metadata needs full-text search
- Indexes on `notifications.user_id`, `notifications.type`, `notifications.expires_at`

**Seed data:**
- Notification types: INFO, WARNING, ERROR, SUCCESS, APPROVAL_REQUIRED, DEADLINE_APPROACHING
- Document types: CONTRACT, DESIGN_DRAWING, SPECIFICATION, PHOTO, VIDEO, OTHER
- Statuses: UNREAD, READ, ARCHIVED, DISMISSED

### 2.11 V12__final_tuning.sql — Indexes & Performance Optimization
**Purpose:** Performance tuning indexes, statistics, cleanup  
**Depends on:** V11 (notifications/docs)  
**Changes:**
- Add GIN indexes on pgvector columns across all tables with vector data
- Add BRIN indexes on large transactional tables (stock_ledger, inventory_transactions, general_ledger_entries, quality_inspections, defects, dispatches)
- Add function-based indexes for common query patterns (tenant_id + status, tenant_id + entity_type, etc.)
- Update table statistics via `ANALYZE`
- Cleanup: remove any temporary/seeding data that should not persist
- Verify RLS policies are active and correct on all new tables

**Verification steps:**
```bash
# Run ANALYZE to update statistics
mvn flyway:info

# Check RLS policies on all tables
psql -U postgres -d retail_platform -c "SELECT polname, polcmd, polqual FROM pg_policy ORDER BY polname;"

# Verify all expected tables exist
psql -U postgres -d retail_platform -c "\dt +"

# Validate Flyway schema match
mvn flyway:validate
```

---

## 3. MIGRATION EXECUTION PLAN

### 3.1 Phase 01 — Foundation Migration (Weeks 1-2)
**Execute in order:** V2 → V3 → V4

| Step | Migration | Command | Verification |
|------|-----------|---------|-------------|
| 1 | V2__permissions_and_roles.sql | `mvn flyway:migrate` | `mvn flyway:info` shows V1 baseline, V2 applied |
| 2 | V3__core_entities.sql | Add to flyway.conf or migration location, then `mvn flyway:migrate` | New tables visible in `\dt+` |
| 3 | V4__inventory_warehouse.sql | Add to migration location, then `mvn flyway:migrate` | Warehouse/inventory tables created |

**Exit criteria:**
- V1-V4 all applied successfully
- No data loss verified (compare row counts before/after if applicable)
- RLS policies active on all new tables
- Flyway validate passes

### 3.2 Phase 02 — ERP & MES Migration (Weeks 3-4)
**Execute in order:** V5 → V6 → V7

| Step | Migration | Command | Verification |
|------|-----------|---------|-------------|
| 1 | V5__erp_finance.sql | `mvn flyway:migrate` | Finance tables created, indexes present |
| 2 | V6__mes_production.sql | `mvn flyway:migrate` | MES production tables created, FK relationships valid |
| 3 | V7__logistics_dispatch.sql | `mvn flyway:migrate` | Dispatch/logistics tables created, RLS policies active |

**Exit criteria:**
- V5-V7 all applied successfully
- Foreign key integrity verified (no orphaned references)
- Performance indexes created and validated
- Rollback tested for V6 (flyway:undo then re-migrate)

### 3.3 Phase 03 — Logistics & Warranty Migration (Weeks 5-6)
**Execute in order:** V8 → V9 → V10

| Step | Migration | Command | Verification |
|------|-----------|---------|-------------|
| 1 | V8__installation_warranty.sql | `mvn flyway:migrate` | Installation/warranty tables created |
| 2 | V9__reporting_analytics.sql | `mvn flyway:migrate` | Reporting/analytics tables created |
| 3 | V10__workflow_approval.sql | `mvn flyway:migrate` | Workflow/approval tables created |

**Exit criteria:**
- V8-V10 all applied successfully
- Approval workflow chains valid (can create, approve, reject)
- Dashboard/reporting tables have sample data or are empty but structurally sound
- Notification/templates infrastructure present

### 3.4 Phase 04 — Notifications & Final Tuning (Weeks 7-8)
**Execute in order:** V11 → V12

| Step | Migration | Command | Verification |
|------|-----------|---------|-------------|
| 1 | V11__notifications_docs.sql | `mvn flyway:migrate` | Notification/document tables created |
| 2 | V12__final_tuning.sql | `mvn flyway:migrate` | Indexes added, statistics updated, RLS verified |

**Exit criteria:**
- V11-V12 all applied successfully
- All RLS policies active on all 61+ tables (verify with pg_policy query)
- GIN/BRIN indexes created and ANALYZE run
- No failed migrations in Flyway history
- Performance baseline established (query timing before/after indexes)

### 3.5 Complete Migration Sequence Summary

```
Current state:    V1 only (16 tables, RLS policies, triggers, functions)
Target state:     V12 (61+ tables with full business lifecycle coverage)
Migration path:   V1 → V2 → V3 → V4 → V5 → V6 → V7 → V8 → V9 → V10 → V11 → V12
Estimated duration: 8 weeks (4 phases × 2 weeks each)
Rollback strategy: flyway:undo per step (non-destructive) or flyway:baseline reset to prior version
Risk level: LOW (all migrations additive, data-preserving)
```

---

## 4. MIGRATION ENVIRONMENTS

### 4.1 Local Development
**Setup:**
```bash
# Ensure V1 is the baseline
mvn flyway:baseline    # If not already baseline

# Migrate through all versions
mvn flyway:migrate     # Applies V2 through current highest version

# To add new migration:
# 1. Create Vnn__description.sql in src/main/resources/db/migration/
# 2. Run mvn flyway:migrate (applies only new version)
```

**Flyway config (pom.xml):**
```xml
<plugin>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-maven-plugin</artifactId>
    <version>10.18.1</version>
    <configuration>
        <url>jdbc:postgresql://localhost:5435/retail_platform</url>
        <user>postgres</user>
        <password>postgres</password>
        <baselineOnMigrate>true</baselineOnMigrate>
        <schemas>
            <schema>public</schema>
        </schemas>
    </configuration>
</plugin>
```

### 4.2 Staging Environment
**Setup:**
- Same docker-compose.yml services (postgres, redis, rabbitmq, keycloak)
- Separate PostgreSQL database (or schema within same DB)
- Run migration sequence against staging DB after local validation

**Command sequence:**
```bash
# On staging host (or via docker exec)
docker exec -it retail-platform-postgres bash
# Inside PostgreSQL container:
psql -U postgres -c "SELECT version();"
# Then from host:
mvn flyway:migrate -Dflyway.url=jdbc:postgresql://<staging-postgres-host>:5432/retail_platform -Dflyway.user=postgres -Dflyway.password=<password>
```

### 4.3 Production Environment
**Setup:**
- Production PostgreSQL database (separate from staging/local)
- Backup before migration (point-in-time recovery snapshot)
- Scheduled maintenance window

**Production migration sequence:**
```bash
# 1. Full backup
pg_dump -U postgres -d retail_platform > retail_platform_backup_$(date +%Y%m%d).sql

# 2. Verify V1 baseline
mvn flyway:info    # Confirm V1 is baseline

# 3. Phase 01: V2
mvn flyway:migrate -Dflyway.url=jdbc:postgresql://prod-pg-host:5432/retail_platform -Dflyway.user=prod_user -Dflyway.password=<prod_password>

# 4. Phase 02: V3-V4
# (repeat migrate command with new migrations added to classpath)

# 5. Continue through all phases...

# 6. Final validation
mvn flyway:info
mvn flyway:validate
pg_dump -U postgres -d retail_platform > production_backup_final_$(date +%Y%m%d).sql
```

**Production safety measures:**
- Minimum 2 independent backups before migration
- Migration executed during low-traffic window (typically weekend 02:00-04:00)
- Rollback procedure documented and team briefed
- Monitoring enabled (pg_stat_activity, Flyway error alerts)
- Staging environment migration validated first (mandatory)

---

## 5. RLS POLICY MIGRATION CONSIDERATIONS

### 5.1 Automated Policy Generation
All business tables must have RLS policies that enforce tenant isolation via `app.current_tenant_id`. The migration plan includes automated policy generation:

```sql
-- Template for RLS policy on any business table
CREATE POLICY tenant_isolation ON table_name
USING (tenant_id = current_setting('app.current_tenant_id', true)::uuid);

-- Additional scope-specific policies (applied in later migrations)
CREATE POLICY store_isolation ON table_name
USING (store_id = current_setting('app.current_store_id', true)::uuid);
CREATE POLICY region_isolation ON table_name
USING (region_id = current_setting('app.current_region_id', true)::uuid);
```

### 5.2 Policy Application Order
1. **V1:** 11 original RLS policies (tenant-level only, documented in V1__initial_schema.sql)
2. **V2-V4:** Add store_id, region_id columns + policies where module requires org-level scoping
3. **V5-V8:** Add legal_entity_id, country_id policies as module boundaries expand
4. **V9-V12:** Finalize all scope-level policies (DEPARTMENT level for large organizations)

### 5.3 Policy Verification After Each Migration
```sql
-- List all RLS policies
SELECT schemaname, tablename, policyname, permissive, roles, cmd, qual 
FROM pg_policy 
ORDER BY tablename, policyname;

-- Verify policy coverage for each table
SELECT 
    t.tablename,
    CASE WHEN p.policyname IS NOT NULL THEN 'YES' ELSE 'NO' END AS has_rls_policy
FROM pg_tables t
LEFT JOIN pg_policy p ON t.tablename = p.tablename AND t.schemaname = p.schemaname
WHERE t.tablename NOT IN ('_diagrams', 'spatial_ref_sys', 'geometry_columns', 'geography_columns')
ORDER BY t.tablename;
```

---

## 6. SEED DATA MIGRATION

### 6.1 V2 Seed Data (Permissions & Roles)
The V2__permissions_and_roles.sql already contains seed data:
- 61 permission entries with codes and descriptions
- Role definitions: OWNER, ADMIN, MANAGER, STAFF, VIEWER
- Scope mappings for each role
- Cross-store permission defaults

**Apply V2 seed data as part of Phase 01 migration.**

### 6.2 Subsequent Seed Data
Each migration V3-V12 may include module-specific seed data:

| Migration | Seed Data Type | Example |
|-----------|---------------|---------|
| V3 | Status enums | Design status: DRAFT, SUBMITTED, APPROVED, REJECTED, EXPIRED, WON |
| V4 | Warehouse types | MAIN, REGIONAL, DEPOT, POPUP |
| V5 | Invoice types | SALES_INVOICE, PURCHASE_INVOICE, CREDIT_NOTE, DEBIT_NOTE |
| V6 | Production order statuses | PLANNED, IN_PROGRESS, COMPLETED, CANCELLED, ON_HOLD |
| V7 | Dispatch statuses | PLANNED, IN_PROGRESS, COMPLETED, CANCELLED |
| V8 | Installation statuses | SCHEDULED, IN_PROGRESS, COMPLETED, CANCELLED |
| V9 | Report types | SALES_SUMMARY, INVENTORY_STATUS, FINANCIAL_PERFORMANCE, etc. |
| V10 | Workflow entity types | QUOTATION, CONTRACT, SALES_ORDER, PRODUCTION_ORDER, etc. |
| V10 | Notification types | INFO, WARNING, ERROR, SUCCESS, APPROVAL_REQUIRED, etc. |
| V12 | Index/performance cleanup | No seed data, infrastructure only |

### 6.2 Seed Data Verification
```sql
-- Check V2 seed data
SELECT COUNT(*) FROM permissions;
SELECT COUNT(*) FROM roles;
SELECT permission_code, scope_type FROM permissions ORDER BY permission_code;

-- Check role permissions
SELECT r.role_name, p.permission_code 
FROM role_permissions rp 
JOIN roles r ON rp.role_id = r.role_id 
JOIN permissions p ON rp.permission_id = p.permission_id 
ORDER BY r.role_name, p.permission_code;
```

---

## 7. ROLLBACK PROCEDURES

### 7.1 Non-Destructive Rollback (flyway:undo)
```bash
# Rollback single migration (before next one is applied)
mvn flyway:undo

# Rollback to specific version
# flyway:undo stops at the first undoable migration going backwards
# To target specific version, repeat flyway:undo until desired version reached
```

**Limitations:**
- `flyway:undo` only works if the migration is non-destructive
- DDL changes (CREATE TABLE, CREATE INDEX) are generally undoable
- Data modifications (INSERT, UPDATE) may not be fully reversible
- Cannot undo if data has been modified by subsequent migrations

### 7.2 Reset to Baseline (flyway:baseline)
```bash
# Reset baseline to a specific version
mvn flyway:baseline -Dflyway.baselineVersion=1

# This treats V1 as the baseline again, and subsequent migrations
# can be re-applied from V2 onward
```

**Use case:** Fresh start from V1 baseline after testing or errors

### 7.3 Full Data Export + Re-migrate (Disaster Recovery)
```bash
# 1. Export all data
pg_dump -U postgres -d retail_platform > backup_$(date +%Y%m%d_%H%M%S).sql

# 2. Drop and recreate database (if severely corrupted)
dropdb -U postgres retail_platform
createdb -U postgres retail_platform

# 3. Re-apply from V1 baseline
mvn flyway:baseline -Dflyway.baselineVersion=1
mvn flyway:migrate    # Applies V2 through current highest
```

**Use case:** Database corruption, incompatible migration, or when schema evolution goes wrong

### 7.4 Rollback Test Plan
| Migration | Rollback Test | Expected Outcome |
|-----------|--------------|-----------------|
| V2 | `flyway:undo` after V2, before V3 | V2 tables dropped, V1 schema intact, data preserved where possible |
| V5 | `flyway:undo` after V5, before V6 | Finance tables dropped, V1-V4 intact |
| V8 | `flyway:undo` after V8, before V9 | Installation/warranty tables dropped, V1-V7 intact |
| V12 | `flyway:info` check (may not be undoable if latest) | Verify migration history, document manual reconciliation if needed |

**Mandatory:** Test rollback procedure on local development database before applying to staging or production.

---

## 8. MIGRATION MONITORING & TROUBLESHOOTING

### 8.1 Pre-Migration Checklist
- [ ] All team members notified of migration window
- [ ] Latest database backup verified (restore test passed)
- [ ] Staging environment migration completed successfully
- [ ] Flyway baseline confirmed (V1 baseline verified)
- [ ] No active transactions on target database
- [ ] Read-only mode enabled for application during migration window
- [ ] Rollback procedure documented and team briefed
- [ ] Monitoring tools active (pg_stat_activity, Flyway logs)

### 8.2 Common Migration Issues & Fixes

| Issue | Cause | Fix |
|-------|-------|-----|
| Migration fails on V2 | V1 baseline not set | `mvn flyway:baseline` first, then `mvn flyway:migrate` |
| RLS policies not activating | `enable_postgres_rls` not enabled | `SELECT pg_catalog.enable_postgres_rls();` or restart PostgreSQL |
| Foreign key constraint violation | Insert order incorrect | Reorder migration statements; use `mvn flyway:migrate` with clean sequence |
| Index creation fails | pgvector extension not loaded | Ensure `CREATE EXTENSION vector;` runs before migration (V1 already includes this) |
| Seed data duplicates | Migration re-run | `flyway:repair` if metadata corrupted; otherwise investigate why version not tracked |
| Application crashes after migration | New columns not in entity classes | Add new columns to Java entities; re-run `mvn spring-boot:run` |

### 8.3 Post-Migration Validation
```bash
# 1. Verify Flyway version status
mvn flyway:info

# 2. Check all tables exist
psql -U postgres -d retail_platform -c "\dt +"

# 3. Verify RLS on all tables
psql -U postgres -d retail_platform -c "SELECT tablename, policyname FROM pg_policy ORDER BY tablename;"

# 4. Test tenant isolation
psql -U postgres -d retail_platform -c "
SET app.current_tenant_id = '00000000-0000-0000-0000-00000001'::uuid;
SELECT COUNT(*) FROM quotations WHERE tenant_id = current_setting('app.current_tenant_id', true)::uuid;
SET app.current_tenant_id = DEFAULT;
"

# 5. Run application health checks
mvn spring-boot:run -Dspring.profiles.active=local
# Verify: app starts, health endpoint returns 200, auth works
```

---

## 9. FLYWAY CONFIGURATION REFERENCE

### 9.1 pom.xml Flyway Plugin (Existing)
```xml
<plugin>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-maven-plugin</artifactId>
    <version>10.18.1</version>
    <configuration>
        <url>jdbc:postgresql://localhost:5435/retail_platform</url>
        <user>postgres</user>
        <password>postgres</password>
        <baselineOnMigrate>true</baselineOnMigrate>
        <schemas>
            <schema>public</schema>
        </schemas>
        <places>
            <place>
                <class>com.retail.platform.config.FlywayMigrationScanner</class>
            </place>
        </places>
    </configuration>
    <dependencies>
        <dependency>
            <groupId>com.postgresql</groupId>
            <artifactId>postgresql</artifactId>
            <version>42.7.5</version>
        </dependency>
    </dependencies>
</plugin>
```

### 9.2 flyway.conf (Optional, for environment-specific settings)
```properties
# flyway.conf placed in src/main/resources/db/migration/
flyway.url=jdbc:postgresql://localhost:5435/retail_platform
flyway.user=postgres
flyway.password=postgres
flyway.baseline-on-migrate=true
flyway.schemas=public
flyway.locations=classpath:db/migration
flyway.out-of-order=false
flyway.validate-on-migrate=true
```

### 9.3 Migration Naming Convention Enforcement
- **Pattern:** `Vnn__description.sql` (V + 2-digit version + double underscore + description)
- **Examples:** V1__initial_schema.sql, V2__permissions_and_roles.sql, V3__core_entities.sql
- **Wildcards:** `*` matches one segment, `**` matches any depth (e.g., `V2__*.sql` matches all V2 migrations)
- **Prohibited:** `V1__` and `V2__` names already taken; new migrations must increment version number
- **Validation:** `mvn flyway:validate` checks migration flyway schema metadata matches actual DB state

---

## 10. RELATED DELIVERABLES

This plan is part of the Phase 00 audit deliverables suite:

1. **EXISTING_ARCHITECTURE.md** — Current state documentation (COMPLETED)
2. **TARGET_ARCHITECTURE.md** — Target state specification (CREATED)
3. **MODULE_DEPENDENCY_MAP.md** — Module interdependency map (CREATED)
4. **IMPLEMENTATION_GAP_REPORT.md** — Gap analysis between current and target (CREATED)
5. **TECHNICAL_DEBT_REGISTER.md** — Technical debt items (CREATED)
6. **ARCHITECTURE_DECISION_RECORDS.md** — Architectural decisions (CREATED)
7. **V2_ACCEPTANCE_REPORT.md** — V2 migration acceptance (to be created)
8. **TENANT_ISOLATION_AND_RBAC.md** — Tenant/RBAC design (to be created, references RLS)
9. **CODE_STANDARDS.md** — Naming conventions and patterns (to be created)
10. **NAMING_CONVENTIONS.md** — Naming anti-patterns (to be created)

---

*Generated: 2026-12-05*  
*Status: DRAFT — pending review and approval*  
*Version: 1.0*  
*Migration phases: 4 × 2 weeks = 8 weeks total*  
*Migration versions: V1 (baseline) → V12 (target)*  
*Tables: V1 = 16 | V12 ≈ 61+ business tables*  