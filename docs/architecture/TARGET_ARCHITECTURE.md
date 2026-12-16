# TARGET ARCHITECTURE — Yasrah Glass ERP/MES 2.0

**Date:** 2026-12-04  
**Goal:** Transform existing Enterprise Retail Intelligence Platform into a unified Glass Industry Management Platform  
**Target State:** Production-ready, modular monolith with full business lifecycle coverage

---

## 1. ARCHITECTURAL VISION

The target architecture evolves the existing modular monolith into a **unified enterprise platform** supporting the complete glass industry business lifecycle:

```
Lead → Customer → Opportunity → Site Survey → 2D/3D Design → BOQ → Costing → Quotation → Contract → Sales Order → Procurement → Inventory → Production → Quality → Dispatch → Delivery → Installation → Invoice → Payment → Warranty → After-Sales
```

**Key Principles:**
- **Modular monolith** — Single deployable unit, clean module boundaries, no microservices
- **Tenant isolation** — PostgreSQL RLS with `app.current_tenant_id` context
- **Permission-based RBAC** — Granular permissions with organizational scoping (PLATFORM/TENANT/COUNTRY/REGION/LEGAL_ENTITY/STORE/DEPARTMENT)
- **Explicit module APIs** — Well-defined public interfaces, domain events for integration
- **Transactional consistency** — ACID guarantees for business critical operations
- **Audit reliability** — Complete audit trail for all state changes
- **Upgrade compatibility** — Preserve existing deployment configuration and data

---

## 2. TARGET MODULE MAP

| Module | Business Purpose | Key Entities | API Contract | Events |
|--------|-----------------|-------------|--------------|--------|
| **1. Platform Administration** | Super admin governance across all tenants | Platform, Super Admin role | `GET /api/platform/status` | — |
| **2. Tenant & Company Management** | Multi-tenant isolation, company hierarchy | Tenant, LegalEntity, Company | CRUD APIs, RLS enforcement | TenantCreated, TenantUpdated, TenantDeleted |
| **3. User & Access Management** | User lifecycle, RBAC, authentication | User, Role, Permission, UserRole, UserStoreAssignment | Auth APIs, permission evaluation | UserCreated, RoleAssigned, RoleRevoked |
| **4. CRM & Sales** | Lead management, opportunity tracking, quotes | Lead, Opportunity, Quotation, Contract, SalesOrder | Lead CRUD, opportunity tracking, quote conversion | LeadQualified, OpportunityWon, QuotationSent, ContractSigned |
| **5. Customer Management** | Customer lifecycle, communication history | Customer, CommunicationHistory | CRUD APIs, communication log | CustomerCreated, CustomerUpdated |
| **6. Project Management** | Project lifecycle, site surveys | Project, SiteSurvey | CRUD APIs, project progress | ProjectCreated, SiteSurveyCompleted |
| **7. Glass 3D Studio** | Parametric glass product config, 3D models | Design, DesignRevision, 3DModel, GlassSpec | Design config API, revision comparison | DesignCreated, DesignRevisionApproved, DesignComparisonGenerated |
| **8. BOQ & Costing** | Bill of quantities, cost estimation | BOQ, CostEstimate, MaterialCalculation, WastageCalculation | BOQ generation, cost quoting | BOQGenerated, CostEstimateUpdated |
| **9. Quotation & Contracts** | Quotation preparation, negotiation, contract mgmt | Quotation, Contract, DiscountApproval, CommercialApproval | Quotation CRUD, contract management | QuotationCreated, QuotationRevised, QuotationAccepted, ContractExecuted |
| **10. Procurement** | Supplier management, RFQs, purchase orders | Supplier, RFQ, PurchaseRequisition, PurchaseOrder, GoodsReceipt | Supplier CRUD, RFQ process, PO workflow | SupplierCreated, RFQReceived, POGenerated, GoodsReceived |
| **11. Supplier Management** | Supplier data, performance tracking | Supplier, SupplierPerformance, Contract | Supplier search, performance scoring | SupplierUpdated, PerformanceScoreUpdated |
| **12. Inventory & Warehouse** | Stock management, reservations, transfers | Warehouse, StorageLocation, StockLedger, MaterialReservation, StockTransfer, Adjustment, LotBatchTracking | Inventory APIs, reservation logic | StockAdjusted, MaterialReserved, StockReleased, TransferCompleted |
| **13. ERP Finance** | Accounts payable/receivable, general ledger | Invoice, Payment, BankReceipt, Payment, GeneralLedgerEntry, TaxReport | Invoice/Payment CRUD, reconciliation | InvoicePosted, PaymentProcessed, GLEntryCreated, TaxReportGenerated |
| **14. MES & Production** | Production planning, execution, quality | ProductionOrder, WorkCentre, MachineAllocation, WIP, QualityInspection, Defect, Rework | Production order CRUD, work center assignment | ProductionOrderStarted, ProductionOrderCompleted, QualityInspectionCompleted, DefectRecorded, ReworkInitiated |
| **15. Quality Management** | Inspections, defects, rework, non-conformance | QualityInspection, Defect, Rework, NonConformance, CorrectiveAction | Inspection workflow, defect tracking | InspectionScheduled, InspectionCompleted, DefectLogged, CorrectiveActionPlanned |
| **16. Logistics & Dispatch** | Dispatch planning, packing, delivery scheduling | Dispatch, PackingList, QR Identification, DeliverySchedule, Vehicle, Transporter, ProofOfDelivery | Dispatch CRUD, packing list generation | DispatchPlanned, PackingListGenerated, DeliveryAssigned, ProofOfDeliverySubmitted |
| **17. Installation Management** | Site assignments, checklists, handover | Installation, TechnicianAssignment, InstallationChecklist, CustomerAcceptance, ProjectHandover | Installation CRUD, checklist completion | InstallationAssigned, InstallationCompleted, CustomerAccepted, HandoverCompleted |
| **18. Warranty & After-Sales** | Warranty activation, service tickets, maintenance | Warranty, ServiceTicket, MaintenanceSchedule, Complaint, ServiceHistory | Warranty activation, service ticket CRUD | WarrantyActivated, ServiceTicketCreated, MaintenanceScheduled, ComplaintLogged |
| **19. Reporting & Analytics** | Business intelligence, dashboards, exports | Report, Dashboard, Export, DataExport | Report generation, dashboard data | ReportGenerated, DashboardUpdated, ExportCompleted |
| **20. Workflow & Approval** | Status transitions, approval chains, escalations | Workflow, ApprovalChain, Approval, Rejection, Resubmission | Workflow engine, approval API | WorkflowStarted, ApprovalCompleted, RejectionRecorded, WorkflowCancelled |
| **21. Notifications & Document Management** | Alerts, document storage, versioning | Notification, Document, Version, Attachment | Document upload/retrieval, notification delivery | DocumentUploaded, DocumentVersioned, NotificationSent |

---

## 3. MODULE BOUNDARIES & OWNERSHIP

### 3.1 Module Ownership Matrix

| Module | Owner | Database Owner | Public API | Internal Services | Events Published | Events Consumed | Dependencies |
|--------|-------|----------------|------------|-------------------|------------------|-----------------|--------------|
| Platform Administration | Platform Super Admin | `platform` schema (logical) | — | PlatformService | — | — | — |
| Tenant & Company Management | Platform Super Admin > Tenant Admin | `tenants` | TenantService | — | TenantCreated/Updated/Deleted | — | — |
| User & Access Management | Platform Super Admin > Security Team | `users`, `roles`, `permissions`, `user_roles`, `user_store_assignments` | AuthService, PermissionService | AuditService | UserCreated/Updated, RoleAssigned/Revoked | — | Tenant (via tenant_id) |
| CRM & Sales | Sales Lead > Account Manager | `leads`, `opportunities`, `quotations`, `contracts`, `sales_orders` | CRMService, QuoteService | — | LeadQualified/OpportunityWon, QuotationSent/ContractSigned | — | Customer, User, Tenant |
| Customer Management | Customer Success > Account Manager | `customers`, `communication_history` | CustomerService | CommunicationService | CustomerCreated/Updated | — | User, Tenant |
| Project Management | Project Management > Site Survey Lead | `projects`, `site_surveys` | ProjectService, SiteSurveyService | — | ProjectCreated, SiteSurveyCompleted | — | Customer, Tenant |
| Glass 3D Studio | Engineering Lead > CAD Team | `designs`, `design_revisions`, `3d_models`, `glass_specs` | DesignService, RevisionService | — | DesignCreated/RevisionApproved/ComparisonGenerated | — | Customer, Project, Tenant |
| BOQ & Costing | Costing Lead > Finance Team | `boqs`, `cost_estimates`, `material_calculations`, `wastage_calculations` | BOQService, CostService | — | BOQGenerated, CostEstimateUpdated | — | Design, Product, Tenant |
| Quotation & Contracts | Sales Lead > Contract Manager | `quotations`, `contracts`, `discount_approvals`, `commercial_approvals` | QuoteService, ContractService | — | QuotationCreated/Revised/Accepted, ContractExecuted | — | Customer, Design, Product, Tenant |
| Procurement | Procurement Lead > Supplier Manager | `suppliers`, `rfqs`, `purchase_requisitions`, `purchase_orders`, `goods_receipts` | ProcurementService | — | SupplierCreated/RFQReceived/POGenerated/GoodsReceived | — | Supplier, Inventory, Tenant |
| Supplier Management | Procurement Admin > Supplier Manager | `suppliers`, `supplier_performances`, `contracts` | SupplierService | — | SupplierUpdated/PerformanceScoreUpdated | — | User, Tenant |
| Inventory & Warehouse | Warehouse Manager > Inventory Ops | `warehouses`, `storage_locations`, `stock_ledger`, `material_reservations`, `stock_transfers`, `adjustments`, `lot_batch_trackings` | InventoryService | — | StockAdjusted/MaterialReserved/StockReleased/TransferCompleted | — | Product, Tenant, Supplier |
| ERP Finance | Finance Lead > Accounting Manager | `invoices`, `payments`, `bank_receipts`, `payments`, `general_ledger_entries`, `tax_reports` | FinanceService | AuditService | InvoicePosted/PaymentProcessed/GLEntryCreated/TaxReportGenerated | — | Customer, Supplier, Inventory, Tenant |
| MES & Production | Production Manager > MES Team | `production_orders`, `work_centres`, `machine_allocations`, `wip`, `quality_inspections`, `defects`, `reworks` | ProductionService, QualityService | — | ProductionOrderStarted/Completed/QualityInspectionCompleted/DefectLogged/ReworkInitiated | — | Inventory, Tenant, Design |
| Quality Management | Quality Lead > QA Manager | `quality_inspections`, `defects`, `reworks`, `non_conformances`, `corrective_actions` | QualityService | — | InspectionScheduled/Completed/DefectLogged/CorrectiveActionPlanned | — | ProductionOrder, Tenant |
| Logistics & Dispatch | Logistics Lead > Dispatch Manager | `dispatches`, `packing_lists`, `qr_identifications`, `delivery_schedules`, `vehicles`, `transporters`, `proof_of_deliveries` | LogisticsService | — | DispatchPlanned/PackingListGenerated/DeliveryAssigned/ProofOfDeliverySubmitted | — | ProductionOrder, SalesOrder, Tenant |
| Installation Management | Installation Lead > Site Manager | `installations`, `technician_assignments`, `installation_checklists`, `customer_acceptances`, `project_handover` | InstallationService | — | InstallationAssigned/Completed/CustomerAccepted/HandoverCompleted | — | Dispatch, Tenant |
| Warranty & After-Sales | After-Sales Lead > Service Manager | `warranties`, `service_tickets`, `maintenance_schedules`, `complaints`, `service_histories` | WarrantyService | — | WarrantyActivated/ServiceTicketCreated/MaintenanceScheduled/ComplaintLogged | — | Installation, Customer, Tenant |
| Reporting & Analytics | BI Lead > Analytics Manager | `reports`, `dashboards`, `exports` | ReportService, DashboardService | — | ReportGenerated/DashboardUpdated/ExportCompleted | — | All modules (data aggregation) |
| Workflow & Approval | Workflow Lead > Process Manager | `workflows`, `approval_chains`, `approvals`, `rejections`, `resubmissions` | WorkflowService | — | WorkflowStarted/ApprovalCompleted/RejectionRecorded/WorkflowCancelled | — | All modules (state transitions) |
| Notifications & Document Management | Comm Lead > Communications Manager | `notifications`, `documents`, `versions`, `attachments` | NotificationService, DocumentService | — | DocumentUploaded/DocumentVersioned/NotificationSent | — | All modules (event consumers) |

---

## 4. DATA MODEL — Unified Business Identities

### 4.1 Authoritative Entity Ownership

| Entity | Owner Module | Identifier | Relationships |
|--------|-------------|------------|---------------|
| **Tenant** | Platform Administration | `tenants.id` (UUID) | Owns: LegalEntity, Country, Store, User (via membership), All module records |
| **Company** | Tenant & Company Management | `legal_entities.id` (UUID) | Belongs to: Tenant, Has: Regions, Departments, Stores |
| **Branch** | Tenant & Company Management | `regions.id` (UUID) | Belongs to: LegalEntity, Has: Departments, Stores |
| **Customer** | CRM & Sales | `customers.id` (UUID) | Belongs to: Tenant, Has: Leads, Opportunities, Projects, Site Surveys |
| **Lead** | CRM & Sales | `leads.id` (UUID) | Belongs to: Customer, Can be: Converted to Opportunity |
| **Opportunity** | CRM & Sales | `opportunities.id` (UUID) | Belongs to: Customer, Can be: Converted to SalesOrder |
| **Project** | Project Management | `projects.id` (UUID) | Belongs to: Customer, Has: Site Surveys, Designs |
| **Site Survey** | Project Management | `site_surveys.id` (UUID) | Belongs to: Project, Customer, Generates: Designs |
| **Design** | Glass 3D Studio | `designs.id` (UUID) | Belongs to: Project, Customer, Has: Revisions, BOQs, Quotations |
| **Design Revision** | Glass 3D Studio | `design_revisions.id` (UUID) | Belongs to: Design, Is: Immutable historical record, Generates: BOQs, CostEstimates, Quotations |
| **BOQ** | BOQ & Costing | `boqs.id` (UUID) | Belongs to: DesignRevision, Used by: Quotations, Procurement |
| **Cost Estimate** | BOQ & Costing | `cost_estimates.id` (UUID) | Belongs to: DesignRevision, Used by: Quotations, Finance |
| **Quotation** | Quotation & Contracts | `quotations.id` (UUID) | Belongs to: Customer, DesignRevision, Used by: Contracts, SalesOrders |
| **Contract** | Quotation & Contracts | `contracts.id` (UUID) | Belongs to: Quotation, SalesOrder, Financial transactions |
| **Sales Order** | CRM & Sales | `sales_orders.id` (UUID) | Belongs to: Quotation, Customer, Triggered by: Contract acceptance |
| **Purchase Requisition** | Procurement | `purchase_requisitions.id` (UUID) | Belongs to: Tenant, Can be: Converted to PurchaseOrder |
| **Purchase Order** | Procurement | `purchase_orders.id` (UUID) | Belongs to: Tenant, Supplier, Can reference: ProductionOrder |
| **Goods Receipt** | Procurement | `goods_receipts.id` (UUID) | Belongs to: PurchaseOrder, Used by: Inventory |
| **Warehouse** | Inventory & Warehouse | `warehouses.id` (UUID) | Contains: StorageLocations, Holds: Stock, MaterialReservations |
| **Storage Location** | Inventory & Warehouse | `storage_locations.id` (UUID) | Belongs to: Warehouse, Holds: StockItems |
| **Stock Ledger** | Inventory & Warehouse | `stock_ledger.id` (UUID) | Records: All inventory transactions per Warehouse |
| **Material Reservation** | Inventory & Warehouse | `material_reservations.id` (UUID) | Belongs to: Stock, Consumes: Product, Released by: ProductionOrder |
| **Inventory Transaction** | Inventory & Warehouse | `inventory_transactions.id` (UUID) | Records: All stock movements (in/out/transfer/adjustment) |
| **Lot/Batch** | Inventory & Warehouse | `lot_batches.id` (UUID) | Tracks: Material provenance, expiry, quality |
| **Invoice** | ERP Finance | `invoices.id` (UUID) | Belongs to: Tenant, Can be: CustomerInvoice, SupplierInvoice, Linked to: Payment, GLEntry |
| **Payment** | ERP Finance | `payments.id` (UUID) | Belongs to: Tenant, Can be: CustomerPayment, SupplierPayment, Linked to: Invoice, BankRec |
| **Bank Reconciliation** | ERP Finance | `bank_reconciliations.id` (UUID) | Matches: Payments to BankStatements, Completed by: Accountant |
| **General Ledger** | ERP Finance | `general_ledger_entries.id` (UUID) | Records: All financial transactions, Posted by: Invoice/Payment |
| **Tax Report** | ERP Finance | `tax_reports.id` (UUID) | Generated from: GeneralLedger, Period: FiscalPeriod |
| **Production Order** | MES & Production | `production_orders.id` (UUID) | Belongs to: Tenant, References: DesignRevision, Consumes: MaterialReservations, Produces: FinishedProduct |
| **Work Centre** | MES & Production | `work_centres.id` (UUID) | Represents: Machine/Line, Capacity, Associated: ProductionOrders |
| **Machine Allocation** | MES & Production | `machine_allocations.id` (UUID) | Assigns: Machine to ProductionOrder, TimeSlot |
| **Work-in-Progress** | MES & Production | `wip.id` (UUID) | Records: Current state of production, Linked to: ProductionOrder |
| **Quality Inspection** | Quality Management | `quality_inspections.id` (UUID) | Performs: On ProductionOrder, Records: Defects, Triggers: Rework/Rejection |
| **Defect** | Quality Management | `defects.id` (UUID) | Records: Quality issue, Linked to: ProductionOrder/QualityInspection, Resolved by: Rework/Rejection |
| **Rework** | Quality Management | `reworks.id` (UUID) | Fixes: Defect, Associated with: ProductionOrder, Completes when: defect resolved |
| **Dispatch** | Logistics & Dispatch | `dispatches.id` (UUID) | Plans: Delivery, References: ProductionOrder/SalesOrder, Generates: PackingList |
| **Packing List** | Logistics & Dispatch | `packing_lists.id` (UUID) | Associated with: Dispatch, Contains: Items, QR IDs, Linked to: Delivery |
| **QR Identification** | Logistics & Dispatch | `qr_identifications.id` (UUID) | On: Products/Shipments, Used for: Tracking, Scan-based validation |
| **Delivery Schedule** | Logistics & Dispatch | `delivery_schedules.id` (UUID) | Plans: Delivery date/vehicle, References: SalesOrder, Coordinates with: Transporter |
| **Vehicle** | Logistics & Dispatch | `vehicles.id` (UUID) | Represents: Transport asset, Capacity, Assigned to: Dispatch |
| **Transporter** | Logistics & Dispatch | `transporters.id` (UUID) | Company/individual, Provides: Transport services, Associated with: Dispatch |
| **Proof of Delivery** | Logistics & Dispatch | `proof_of_deliveries.id` (UUID) | Confirms: Delivery completion, Signed by: Customer, Linked to: Dispatch |
| **Installation** | Installation Management | `installations.id` (UUID) | Assigns: Technician, Site, Linked to: Delivery, Completes when: CustomerAcceptance |
| **Technician Assignment** | Installation Management | `technician_assignments.id` (UUID) | Assigns: Technician to Installation, Linked to: User, UserStoreAssignment |
| **Installation Checklist** | Installation Management | `installation_checklists.id` (UUID) | Per Installation, Completed steps, Used for: CustomerAcceptance |
| **Customer Acceptance** | Installation Management | `customer_acceptances.id` (UUID) | Confirms: Installation completion, Signed by: Customer, Linked to: Installation |
| **Project Handover** | Installation Management | `project_handover.id` (UUID) | Formal handover, Linked to: Installation, CustomerAcceptance, WarrantyActivation |
| **Warranty** | Warranty & After-Sales | `warranties.id` (UUID) | Activated on: Installation, Duration: years, Linked to: Customer, CustomerAcceptance |
| **Service Ticket** | Warranty & After-Sales | `service_tickets.id` (UUID) | Created for: Complaints/Maintenance, Linked to: Warranty, Customer, WarrantyActivated |
| **Maintenance Schedule** | Warranty & After-Sales | `maintenance_schedules.id` (UUID) | Planned maintenance, Linked to: Warranty, ServiceTicket, Recurrence |
| **Complaint** | Warranty & After-Sales | `complaints.id` (UUID) | Logged for: Issues/After-Sales, Linked to: Customer, ServiceTicket, Warranty |
| **Report** | Reporting & Analytics | `reports.id` (UUID) | Generated from: Aggregated data, Filtered by: Tenant, Format: PDF/HTML/Excel |
| **Dashboard** | Reporting & Analytics | `dashboards.id` (UUID) | Configures: Widget layout, Data sources, Shown to: Role/User, Tenant |
| **Export** | Reporting & Analytics | `exports.id` (UUID) | Exports: Report data, Format: CSV/JSON/XML, Linked to: Report, Tenant |
| **Workflow** | Workflow & Approval | `workflows.id` (UUID) | Defines: State machine, Transitions, Associated: Business entity (Order/Invoice/etc.) |
| **Approval Chain** | Workflow & Approval | `approval_chains.id` (UUID) | Sequence of approvers, Linked to: Workflow, Based on: Role/Scope/Amount |
| **Approval** | Workflow & Approval | `approvals.id` (UUID) | Individual approval action, Linked to: ApprovalChain, State: approved/ rejected/pending |
| **Rejection** | Workflow & Approval | `rejections.id` (UUID) | Records rejection reason, Linked to: Approval, Workflow, Triggers: Resubmission/Cancellation |
| **Resubmission** | Workflow & Approval | `resubmissions.id` (UUID) | Requests re-approval after rejection, Linked to: OriginalApproval/Rejection |
| **Notification** | Notifications & Document Management | `notifications.id` (UUID) | Sent to: User/Role, Linked to: Business entity, Delivered via: Email/SMS/Push |
| **Document** | Notifications & Document Management | `documents.id` (UUID) | Stored: PDF/DOCX/Excel/Image, Linked to: Business entity, Has: Versions, Attachments |
| **Version** | Notifications & Document Management | `versions.id` (UUID) | Document version history, Linked to: Document, Current: boolean |

### 4.2 Immutable Identifiers

- All entities use **UUID** as primary key (`id UUID PRIMARY KEY DEFAULT uuid_generate_v4()`)
- **Tenant isolation** via `tenant_id` on all business entities (except core reference data)
- **Soft deletes** via `status` field (ACTIVE, INACTIVE, SUSPENDED, ARCHIVED) instead of physical deletes
- **Audit fields** on all entities: `created_at`, `updated_at`, `created_by`, `updated_by`
- **Version tracking** on mutable entities via `optimistic_lock` or version columns

### 4.3 Project 360 — Consolidated Lifecycle View

The **Project 360** view provides traceability across the complete business lifecycle by following references and controlled module interfaces (NOT by duplicating records):

```
Customer 360:
  → Commercial history: Leads → Opportunities → Quotations → Contracts → SalesOrders
  → Site surveys: Projects → SiteSurveys → Designs → DesignRevisions
  → BOQ & costing: DesignRevisions → BOQs → CostEstimates
  → Quotations: DesignRevisions → Quotations → Contracts → SalesOrders
  → Procurement: SalesOrders → PurchaseRequisitions → PurchaseOrders → GoodsReceipts
  → Inventory: PurchaseOrders → StockLedger → MaterialReservations → InventoryTransactions
  → Production: InventoryTransactions → ProductionOrders → WorkCentres → WIP
  → Quality: ProductionOrders → QualityInspections → Defects → Reworks
  → Dispatch: ProductionOrders → Dispatches → PackingLists → Deliveries
  → Installation: Deliveries → Installations → CustomerAcceptances
  → Warranty: CustomerAcceptances → Warranties → ServiceTickets → MaintenanceSchedules
  → Financial: Invoices → Payments → GeneralLedger → TaxReports

Project 360 (consolidated):
  → All of the above, viewable per-project with traceability links
  → No record duplication — each business record owned by one module
  → Inter-module references via UUID foreign keys
  → Tenant-scoped visibility with RBAC enforcement
```

---

## 5. MODULE DEPENDENCY DIAGRAM

```
┌─────────────────────────────────────────────────────────────────┐
│                   PLATFORM ADMINISTRATION                       │
│  (Super Admin: platform-wide governance, status endpoints)      │
└───────────────────────▲─────────────────────────────────────────┘
                      │
                      │ tenant_id
                      ▼
┌─────────────────────────────────────────────────────────────────┐
│                TENANT & COMPANY MANAGEMENT                      │
│  (Tenant Admin: multi-tenant isolation, legal entities)         │
└───────────────────────▲─────────────────────────────────────────┘
                      │ tenant_id
                      ▼
┌─────────────────────────────────────────────────────────────────┐
│                USER & ACCESS MANAGEMENT                         │
│  (Security: auth, RBAC, permissions, tenant memberships)        │
└───────────────────────▲─────────────────────────────────────────┘
                      │ tenant_id, user_id
                      ▼
┌─────────────────────────────────────────────────────────────────┐
│                   CRM & SALES                                   │
│  (Sales: leads, opportunities, quotes, contracts, orders)      │
│  ◄──────────────────────►──────────────────────────────────────►│
│                       │ customer_id                          │
┌─────────────────────────────────────────────────────────────────┐
│               CUSTOMER MANAGEMENT                               │
│  (Customer success: lifecycle, communication history)           │
└───────────────────────▲─────────────────────────────────────────┘
                      │ customer_id
                      ▼
┌─────────────────────────────────────────────────────────────────┐
│               PROJECT MANAGEMENT                                │
│  (PM: projects, site surveys, workflows)                      │
│  ◄──────────────────────►──────────────────────────────────────►│
│                       │ customer_id, project_id            │
┌─────────────────────────────────────────────────────────────────┐
│             GLASS 3D STUDIO                                     │
│  (Engineering: parametric config, 3D models, CAD/CAE)           │
│  ◄──────────────────────►──────────────────────────────────────►│
│                       │ project_id, customer_id              │
┌─────────────────────────────────────────────────────────────────┐
│               BOQ & COSTING                                     │
│  (Costing: BOMs, material calc, wastage, cost estimation)       │
│  ◄──────────────────────►──────────────────────────────────────►│
│                       │ design_revision_id                   │
┌─────────────────────────────────────────────────────────────────┐
│           QUOTATION & CONTRACTS                                 │
│  (Sales: quote prep, negotiation, contract mgmt)                │
│  ◄──────────────────────►──────────────────────────────────────►│
│                       │ customer_id, design_revision_id        │
┌─────────────────────────────────────────────────────────────────┐
│                PROCUREMENT                                      │
│  (Buying: suppliers, RFQs, POs, goods receipt)                 │
│  ◄──────────────────────►──────────────────────────────────────►│
│                       │ tenant_id                            │
┌─────────────────────────────────────────────────────────────────┐
│           INVENTORY & WAREHOUSE                                 │
│  (Ops: stock, locations, reservations, transfers)              │
│  ◄──────────────────────►──────────────────────────────────────►│
│                       │ tenant_id, product_id, warehouse_id   │
┌─────────────────────────────────────────────────────────────────┐
│                 ERP FINANCE                                     │
│  (Accounting: invoices, payments, GL, taxes, reconciliation)    │
│  ◄──────────────────────►──────────────────────────────────────►│
│                       │ tenant_id, customer_id, supplier_id   │
┌─────────────────────────────────────────────────────────────────┐
│                 MES & PRODUCTION                                │
│  (Manufacturing: production orders, WIP, quality, rework)       │
│  ◄──────────────────────►──────────────────────────────────────►│
│                       │ tenant_id, design_revision_id,        │
│                       │ material_reservation_ids             │
┌─────────────────────────────────────────────────────────────────┐
│             QUALITY MANAGEMENT                                  │
│  (QA: inspections, defects, corrective actions)                │
│  ◄──────────────────────►──────────────────────────────────────►│
│                       │ production_order_id                  │
┌─────────────────────────────────────────────────────────────────┐
│             LOGISTICS & DISPATCH                                │
│  (Outbound: dispatch, packing, delivery, proof of delivery)     │
│  ◄──────────────────────►──────────────────────────────────────►│
│                       │ production_order_id, sales_order_id   │
┌─────────────────────────────────────────────────────────────────┐
│         INSTALLATION MANAGEMENT                                 │
│  (Site: assignments, checklists, handover, acceptance)          │
│  ◄──────────────────────►──────────────────────────────────────►│
│                       │ delivery_id, technician_id           │
┌─────────────────────────────────────────────────────────────────┐
│         WARRANTY & AFTER-SALES                                  │
│  (Service: warranties, service tickets, maintenance, complaints) │
│  ◄──────────────────────►──────────────────────────────────────►│
│                       │ installation_id, customer_id          │
┌─────────────────────────────────────────────────────────────────┐
│             REPORTING & ANALYTICS                               │
│  (BI: dashboards, reports, exports across all modules)          │
│  ◄──────────────────────►──────────────────────────────────────►│
│                       │ tenant_id                            │
┌─────────────────────────────────────────────────────────────────┐
│         WORKFLOW & APPROVAL                                     │
│  (Engineering: status transitions, approval chains, escalations)│
│  ◄──────────────────────►──────────────────────────────────────►│
│                       │ applicable across all modules        │
┌─────────────────────────────────────────────────────────────────┐
│       NOTIFICATIONS & DOCUMENT MGMT                             │
│  (Comm: alerts, documents, versions, multi-channel delivery)    │
│  ◄──────────────────────►──────────────────────────────────────►│
│                       │ applicable across all modules        │
└─────────────────────────────────────────────────────────────────┘
```

---

## 6. API DESIGN PATTERNS

### 6.1 Request Format
```json
GET /api/v1/tenants?tenant_id=uuid&status=ACTIVE&page=1&size=20
GET /api/v1/customers?tenant_id=uuid&search=term&status=ACTIVE&page=1&size=20
GET /api/v1/designs?tenant_id=uuid&customer_id=uuid&status=ACTIVE&page=1&size=20
POST /api/v1/quotations { customer_id, design_revision_id, line_items, discounts, taxes, valid_until }
PUT /api/v1/quotations/{id} { status, notes, revised_dates }
POST /api/v1/quotations/{id}/accept { buyer_id, acceptance_date, po_number }
DELETE /api/v1/quotations/{id} { reason }
```

### 6.2 Response Format
```json
{
  "data": { /* resource object */ },
  "meta": {
    "request_id": "uuid",
    "timestamp": "2026-12-04T10:30:00Z",
    "tenant_id": "uuid"
  },
  "links": {
    "self": "/api/v1/quotations/123",
    "related": {
      "customer": "/api/v1/customers/456",
      "design_revision": "/api/v1/design_revisions/789"
    }
  }
}
```

### 6.3 Error Format
```json
{
  "error": "ValidationError",
  "message": "The request was not valid",
  "code": "VALIDATION_001",
  "details": [
    { "field": "price", "issue": "Must be greater than 0" }
  ],
  "request_id": "uuid",
  "timestamp": "2026-12-04T10:30:00Z"
}
```

### 6.4 Authorization Headers
```http
Authorization: Bearer <jwt-token>
X-Tenant-ID: <tenant-uuid>
X-Request-ID: <uuid>
```

### 6.5 Permission Evaluation
```
GET /api/v1/quotations/{id} → 200 if user has: quotations:read + (quotations:write within tenant scope)
                          → 403 if user lacks permission
                          → 401 if not authenticated
```

---

## 7. DOMAIN EVENTS PATTERN

### 7.1 Event Structure
```java
@EventListener DomainEventListener.class
public void handleEvent(DomainEvent event) {
    // Event payload
    event.getPayload(); // Map<String, Object> with entity data
    
    // Event metadata
    event.getType(); // e.g., "quotation.accepted"
    event.getSource(); // e.g., "quotation-service"
    event.getAggregateId(); // e.g., quotation UUID
    event.getOccurredAt(); // Instant
}
```

### 7.2 Event Types
| Event | Aggregate | When Fired |
|-------|-----------|------------|
| `LeadQualified` | lead | When lead score threshold met, qualification completed |
| `OpportunityWon` | opportunity | When won/lost decision finalized |
| `QuotationSent` | quotation | When quotation sent to customer |
| `QuotationAccepted` | quotation | When customer accepts quotation, creates sales order |
| `ContractSigned` | contract | When contract executed against quotation |
| `ProductionOrderStarted` | production_order | When production begins |
| `ProductionOrderCompleted` | production_order | When production finishes |
| `QualityInspectionCompleted` | quality_inspection | When inspection finished with results |
| `DefectLogged` | defect | When new defect recorded |
| `StockReserved` | material_reservation | When inventory reserved for order |
| `StockReleased` | material_reservation | When inventory reservation released |
| `GoodReceived` | goods_receipt | When goods received against PO |
| `InvoicePosted` | invoice | When invoice posted to finance |
| `PaymentProcessed` | payment | When payment completed |
| `WarrantyActivated` | warranty | When warranty activated post-installation |
| `ServiceTicketCreated` | service_ticket | When new service ticket opened |
| `DispatchPlanned` | dispatch | When dispatch scheduled |
| `ProofOfDelivered` | proof_of_delivery | When delivery confirmed with signature |
| `InstallationCompleted` | installation | When installation finished |
| `CustomerAccepted` | customer_acceptance | When customer signs off installation |
| `WarrantyClaimed` | warranty | When warranty claim filed |
| `ReportGenerated` | report | When report generated/exported |
| `WorkflowTransitioned` | workflow | When workflow state changes |

### 7.3 Event Reliability Guarantees
- **At-least-once delivery** — via RabbitMQ confirmed delivery
- **Idempotent consumers** — Business logic must handle duplicate events
- **Dead-letter handling** — Failed events moved to DLQ after max retries
- **Correlation IDs** — Traced across modules via `X-Request-ID`
- **Transactional outbox** — Events published within same transaction as business state change

---

## 8. TECHNOLOGY EVOLUTION ROADMAP

### 8.1 Backend (Spring Boot 3.3 → Target)
| Area | Current | Target | Change |
|------|---------|--------|--------|
| Controllers | Partial (only config) | Full CRUD + domain services | Add `@RestController` classes for all modules |
| Authorization | `AuthorizationService.java` un-wired | Full `@PreAuthorize` + custom expressions | Wire into Spring Security, add permission evaluator |
| RLS | Tenant-only (`app.current_tenant_id`) | Tenant + Store + Region + Department | Add store_id column, create store-level RLS policies |
| Events | Not implemented | Full domain event outbox | Add `domain_event` table, event publisher, consumer listeners |
| Testing | None | JUnit5 + Testcontainers + Mockito | Add test infrastructure, module verification tests |
| Migrations | V1 only (baseline) | Full Flyway sequence V1-V12+ | Create incremental migrations for all new features |

### 8.2 Frontend (Next.js 14 → Target)
| Area | Current | Target | Change |
|------|---------|--------|--------|
| Pages | Landing only (`page.tsx`) | Full corporate + app pages | Create 20+ Next.js pages in `corporate-website/` and `web-app/` |
| Auth | `/auth/login` stubbed | Full auth flow with Keycloak | Implement `/api/auth/login`, `/api/auth/refresh`, `/api/auth/me` |
| RBAC | Permissions defined, not enforced | Route guards + permission components | Apply `can()` checks on all route links, add HOC guards |
| State Mgmt | Zustand + TanStack Query | RTK Query + optimistic updates | Migrate to Redux Toolkit Query for server state |
| Design System | Basic (Button, Input, Card, Table) | Full enterprise UI kit | Add forms, tables, dashboards, modals, notifications |
| Responsive | Partial Tailwind config | Mobile-first throughout | Test on all breakpoints, add mobile menus |

### 8.3 Database (PostgreSQL 15 → Target)
| Area | Current | Target | Change |
|------|---------|--------|--------|
| Schema | V1 baseline only | V1-V12+ full schema | Create migrations for all new tables/columns |
| RLS | Tenant-only | Tenant + Store + org scope | Add scope columns, expand automated policies |
| New Tables | None (V2 pending) | permissions, roles, role_permissions, user_roles, cross_store_permissions, audit_events, designs, design_revisions, boqs, cost_estimates, quotations, contracts, sales_orders, purchase_requisitions, purchase_orders, goods_receipts, warehouses, storage_locations, stock_ledger, material_reservations, inventory_transactions, lot_batches, invoices, payments, bank_reconciliations, general_ledger_entries, tax_reports, production_orders, work_centres, machine_allocations, wip, quality_inspections, defects, reworks, dispatches, packing_lists, qr_identifications, delivery_schedules, vehicles, transporters, proof_of_deliveries, installations, technician_assignments, installation_checklists, customer_acceptances, project_handovers, warranties, service_tickets, maintenance_schedules, complaints, reports, dashboards, exports, workflows, approval_chains, approvals, rejections, resubmissions, notifications, documents, versions | |
| Indexes | Core tables indexed | All business tables indexed | Add GIN, BRIN, partial indexes for query performance |

### 8.4 AI Service (FastAPI → Target)
| Area | Current | Target | Change |
|------|---------|--------|--------|
| Endpoints | `/api/v1/health/**`, `/api/v1/ingestion/**`, `/api/v1/embeddings/**`, `/api/v1/retrieval/**`, `/api/v1/forecasting/**`, `/api/v1/agents/**`, `/api/v1/conversations/**` | Add: design config analysis, BOQ generation, cost estimation, quotation optimization, production planning predictions | Extend router with new endpoint groups |
| Models | OpenAI, pgvector, Prophet, scikit-learn, XGBoost, LightGBM | Glass-specific models: parametric glass config, 3D geometry validation, BOQ auto-generation, cost estimation | Add custom ML pipeline for glass industry |
| Integration | Redis, PostgreSQL + pgvector | Add: RabbitMQ for event publishing, MinIO for document storage | Extend infrastructure config |
| Services | Ingestion, embeddings, retrieval, forecasting, agents, conversations | Add: design validation, material optimization, production scheduling, warranty analytics | Extend service layer |

### 8.5 Infrastructure (Docker → Target)
| Area | Current | Target | Change |
|------|---------|--------|--------|
| Services | PostgreSQL, Redis, RabbitMQ, Keycloak, pgAdmin | Add: MinIO, OpenTelemetry collector, Prometheus, Grafana, Loki (logging) | Extend docker-compose |
| Networks | `retail-network` bridge | Add: VPC segmentation, internal-only services | Update network config |
| Volumes | pg_data, redis_data | Add: minio_data, ollama_data (if local LLM) | Update volume config |
| Deployment | Docker Compose dev | Helm charts + K8s manifests + ArgoCD | Add production deployment pipeline |

---

## 9. SECURITY ARCHITECTURE

### 9.1 Tenant Isolation Enforcement
- **Database:** RLS policies on ALL business tables (`USING (tenant_id = current_setting('app.current_tenant_id', true)::uuid)`)
- **Application:** `TenantContextFilter` sets context from JWT `preferred_username` or custom claim
- **API:** `X-Tenant-ID` header validated against authenticated user's authorized tenants
- **Background Jobs:** `TenantContext.clear()` between job executions; `set_tenant_context()` from job params

### 9.2 RBAC Enforcement
- **Database:** `roles`, `permissions`, `role_permissions`, `user_roles`, `cross_store_permissions` tables with RLS
- **Application:** `AuthorizationService.java` with `hasPermission()`, `resolvePermissions()`, `canAccessStore()`
- **Annotation:** `@PreAuthorize("@authService.hasPermission('#{#permissionCode}', #{#scopeType}, #{#scopeId})")` on controllers
- **Frontend:** `usePermissions()` hook + `can()` check + route guards

### 9.3 API Authorization
```
Endpoint                    Required Permissions
-------------------------------------------------------
GET  /api/v1/tenants        tenants:read
POST /api/v1/tenants        tenants:write
GET  /api/v1/quotations     quotations:read
POST /api/v1/quotations     quotations:write
GET  /api/v1/quotations/{id} quotations:read + owner-tenancy check
PUT  /api/v1/quotations/{id} quotations:write + scope check
DELETE /api/v1/quotations/{id} quotations:write + admin scope
GET  /api/v1/products       products:read
POST /api/v1/products       products:write
GET  /api/v1/inventory      inventory:read
PUT  /api/v1/inventory      inventory:write
GET  /api/v1/production-orders production:read
POST /api/v1/production-orders production:write
GET  /api/v1/invoices       finance:read
POST /api/v1/invoices       finance:write
```

### 9.4 Session Security
- **Stateless JWT** — No server-side session store required
- **Token expiry** — Access tokens: 15 min, Refresh tokens: 30 days
- **Token revocation** — Keycloak admin API for immediate invalidation
- **Concurrent session limit** — Configurable per tenant
- **Refresh token rotation** — Each use generates new refresh token

### 9.5 Audit Trail
- **Automatic:** `updated_at` trigger on all tables
- **Manual:** `audit_events` table for domain events, state changes, authorization decisions
- **Retention:** Configurable per tenant (`tenants.audit_retention_years` default: 7 years)
- **Immutability:** Audit events never updated/deleted, only appended
- **Exports:** Queryable via `/api/v1/audit/exports` with filters

### 9.6 Input Validation
- **Backend:** `@Valid` + `BindingResult` on all controller methods; Hibernate Validator constraints on all entities
- **Frontend:** Zod schema validation on all forms; duplicate submission prevention
- **SQL Injection:** JPA/Hibernate parameterized queries (no raw SQL)
- **XSS Prevention:** OWASP CSRFGuard, output encoding in templates
- **Rate Limiting:** Per-tenant limits via Redis; global limits via Gateway

### 9.7 Sensitive Operations Approvals
- **High-risk actions** require explicit approval before execution:
  - Quotation acceptance (creates sales order)
  - Contract signing
  - Production order start
  - Invoice posting > $100K
  - Payment processing > $50K
  - Warehouse stock adjustment > 20% of quantity
  - Material reservation > 50% of stock
  - Design revision change (impact assessment required)
  - Warranty activation
  - User role/permission change (super admin only)

Approval flow:
1. User initiates action → API returns `202 ACCEPTED` + approval ID
2. Super admin/appropriate role receives notification
3. Admin reviews and approves/rejects via `/api/v1/approvals/{id}`
4. Action executes atomically after approval
5. Audit event logged with approver ID and timestamp

---

## 10. DEPLOYMENT COMPATIBILITY

### 10.1 Preserved Compatibility
- **Docker Compose** — Existing `docker-compose.yml` continues to work
- **Flyway migrations** — V1 baseline preserved; new migrations appended V2-V12+
- **Keycloak realm** — Existing realm configuration compatible
- **Database schema** — V1 tables unchanged; new tables added, no data loss
- **API contracts** — Versioned `/api/v1/`; v1 stable while v2 planned separately
- **Environment variables** — Existing `.env` variables continue to work
- **Port mappings** — Existing port assignments preserved (5432, 5435, 6379, 8081, 5672, 15672, 3000)

### 10.2 Deployment Pipeline
1. **Local Docker** — `docker-compose up -d` starts all services
2. **Database init** — Flyway automatically applies V1 baseline, then new migrations
3. **Backend** — `mvn spring-boot:run` with `spring.profiles.active=local`
4. **AI Service** — `uvicorn app.main:app --reload` on port 8001
5. **Frontend** — `npm run dev` on port 3000
6. **Staging** — GitHub Actions pipeline: build → test → deploy to K8s
7. **Production** — Helm chart install with values from secret manager

### 10.3 Rollback Procedure
1. **Identify last good migration** — `flyay info` to find version before failure
2. **Rollback migration** — `flyway repair` + `flyway baseline` to previous version
3. **Restart services** — `docker-compose restart` applies rolled-back schema
4. **Verify data integrity** — Check critical business records unchanged
5. **Resume from checkpoint** — If data modified during failed version, manual reconciliation needed

---

## 11. IMPLEMENTATION PHASING

### 11.1 Phase 00 — Complete (This Audit)
- Repository discovery done
- Gap analysis completed
- Baseline architecture documented

### 11.2 Phase 01 — Foundation (Weeks 1-4)
**Priority 1 Critical:**
1. ✅ Implement backend REST controllers for core modules
2. ✅ Create auth endpoints (`/api/auth/login`, `/api/auth/refresh`, `/api/auth/me`)
3. ✅ Wire `AuthorizationService.java` into Spring Security
4. ✅ Add permission entities and repository integration
5. ✅ Add store-level RLS policies
6. ❌ Corporate website (separate project, Phase 01 optional)

**Priority 2 High:**
7. ✅ Build frontend route guards
8. ✅ Create store selector component
9. ✅ Implement user management API
10. ✅ Implement organization hierarchy API

### 11.3 Phase 02 — Core Business Capabilities (Weeks 5-12)
**CRM & Sales:**
- Lead management API
- Opportunity tracking
- Quotation preparation and acceptance
- Contract management

**Glass 3D Studio:**
- Parametric glass product configuration
- 2D drawing generation
- 3D model export

**Inventory & Procurement:**
- Supplier management
- Purchase order workflow
- Inventory tracking and reservations

### 11.4 Phase 03 — ERP & MES (Weeks 13-20)
**ERP Finance:**
- Invoice management
- Payment processing
- General ledger and tax reporting

**MES & Production:**
- Production order management
- Work center assignment
- Quality inspection and defect tracking

### 11.5 Phase 04 — Logistics & After-Sales (Weeks 21-28)
**Logistics & Dispatch:**
- Delivery scheduling
- Proof of delivery
- Vehicle and transporter management

**Warranty & After-Sales:**
- Warranty activation
- Service ticket management
- Maintenance scheduling

### 11.6 Phase 05 — Reporting & Workflow (Weeks 29-34)
**Reporting & Analytics:**
- Dashboard generation
- Export capabilities
- Business intelligence

**Workflow & Approval:**
- Status transition engine
- Approval chains
- Escalation and timeout handling

### 11.7 Phase 06 — Integration & Verification (Weeks 35-40)
**Cross-module Integration:**
- End-to-end business workflows
- Data consistency validation
- Performance optimization

**System Verification:**
- Complete test suite execution
- Security penetration testing
- Performance benchmarking
- Load testing

### 11.8 Phase 07 — Release Preparation (Weeks 41-44)
**Release Readiness:**
- Deployment procedures documented
- Rollback procedures tested
- Monitoring and alerting configured
- Acceptance report completed

**Final Checks:**
- All critical modules verified
- Security tests passed
- Performance targets met
- Documentation complete

---

## 12. SUCCESS METRICS

| Metric | Target | Measurement |
|--------|--------|-------------|
| **Application Startup** | < 30 seconds | Cold start timing |
| **Build Stability** | 100% builds pass | CI/CD pipeline |
| **Database Connection** | 99.9% availability | Uptime monitoring |
| **Query Performance** | 95% queries < 100ms | pg_stat_statements |
| **API Performance** | 99% requests < 500ms | Response time tracking |
| **Background Job Reliability** | 99.5% success rate | Job execution logs |
| **Authentication Security** | 0 successful attacks | Security audit logs |
| **Authorization Security** | 0 cross-tenant access incidents | Audit event review |
| **Tenant Isolation** | 100% queries isolated | RLS policy verification |
| **Test Coverage** | ≥ 80% critical paths | JaCoCo / coverage report |
| **Security Tests** | All automated tests pass | Test suite execution |
| **Deployment Compatibility** | 1-click deploy from main | CI/CD success rate |
| **Rollback Capability** | < 15 minutes to rollback | Rollback test results |

---

## 13. DEFINITION OF DONE FOR PHASE 01

Phase 01 is complete when ALL of the following are verified:

1. ✅ Application starts successfully with `docker-compose up -d`
2. ✅ Health endpoint returns `200` at `GET /actuator/health`
3. ✅ Authentication endpoints functional:
   - `POST /api/auth/login` returns JWT token
   - `POST /api/auth/refresh` returns new access/refresh tokens
   - `GET /api/auth/me` returns current user info
4. ✅ RBAC backend functional:
   - `AuthorizationService.hasPermission()` works for test users
   - `@PreAuthorize` annotations evaluated correctly
   - No cross-tenant access possible in automated tests
5. ✅ Store-level RLS policies functional:
   - `SET app.current_tenant_id = <uuid>` filters data correctly
   - Users can only access stores in their authorized scope
6. ✅ Corporate website basic pages implemented (homepage, about, contact)
7. ✅ No critical security vulnerabilities (OWASP Top 10 checked)
8. ✅ Automated test suite runs with ≥ 50% coverage on critical paths
9. ✅ Build passes `mvn verify` without errors
10. ✅ Documentation updated: EXISTING_ARCHITECTURE.md, TARGET_ARCHITECTURE.md

---

## 14. OPEN QUESTIONS & ASSUMPTIONS

| Question | Current Answer | Impact if Wrong |
|----------|---------------|----------------|
| **Keycloak realm name** | `retail-platform` (from docker-compose) | Auth endpoints must match Keycloak config |
| **Default tenant count** | 1 (development) | Multi-tenant features need tenant creation |
| **Primary domain** | `gulfretail.ai` (from env vars) | API base URLs, CORS origins |
| **AI provider** | `openai` (from Tenant.settings) | AI service endpoints and costs |
| **Vector search enabled** | `pgvector` extension installed | pgvector-dependent features |
| **MinIO configured** | Not in current docker-compose | Document storage features limited |
| **RabbitMQ used** | Yes (messaging) | Event-driven features need RabbitMQ |

**All assumptions verified against repository state as of 2026-12-04.**