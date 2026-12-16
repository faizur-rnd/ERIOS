# Module Dependency Map — Yasrah Glass ERP/MES 2.0

**Date:** 2026-12-04  
**Purpose:** Visual and structured map of all module interdependencies for the unified platform  
**Scope:** All 21 modules from TARGET_ARCHITECTURE.md with full dependency details

---

## 1. DEPENDENCY TABLE

| From Module | To Module | Dependency Type | Dependency Details | Bidirectional? |
|-------------|-----------|----------------|-------------------|----------------|
| Platform Administration | Tenant & Company Management | database | tenant_id FK on all tenant-scoped tables | No |
| Platform Administration | User & Access Management | database | tenant_id, role assignments | No |
| Tenant & Company Management | User & Access Management | database | legal_entities, companies, user memberships | No |
| User & Access Management | CRM & Sales | database | customer_id, user assignments, tenant scoping | No |
| User & Access Management | Customer Management | database | customer records, communication tracking | No |
| User & Access Management | Project Management | database | project team assignments, site survey leads | No |
| User & Access Management | All other modules | database | user context, tenant context for RLS | No |
| CRM & Sales | Customer Management | database | customer records, bidirectional customer-quotation links | Yes (CRM↔Customer) |
| CRM & Sales | Project Management | database | customer projects, opportunity tracking | Yes (CRM↔Project) |
| CRM & Sales | Glass 3D Studio | database | customer designs, project-linked designs | Yes (CRM↔3D Studio) |
| CRM & Sales | Quotation & Contracts | database | quotations, contracts, sales orders from leads | Yes (CRM↔Quotations) |
| CRM & Sales | Inventory & Warehouse | database | sales orders → purchase requisitions → goods receipts → inventory | Yes (CRM↔Inventory) |
| CRM & Sales | ERP Finance | database | invoices, payments from sales orders | Yes (CRM↔Finance) |
| CRM & Sales | MES & Production | database | sales orders → production orders | Yes (CRM↔MES) |
| CRM & Sales | Logistics & Dispatch | database | production/dispatch orders from sales | Yes (CRM↔Logistics) |
| CRM & Sales | Installation Management | database | installed projects from deliveries | Yes (CRM↔Installation) |
| CRM & Sales | Warranty & After-Sales | database | warranty activations from installations | Yes (CRM↔Warranty) |
| CRM & Sales | Reporting & Analytics | database | aggregated sales data, dashboards | Yes (CRM↔Reporting) |
| CRM & Sales | Workflow & Approval | database | quotation/contract approval workflows | Yes (CRM↔Workflow) |
| Customer Management | User & Access Management | database | customer records, contact assignments | No |
| Customer Management | CRM & Sales | database | bidirectional customer-quotation links | Yes (Customer↔CRM) |
| Customer Management | Tenant & Company Management | database | customer belongs to tenant/company | No |
| Customer Management | Reporting & Analytics | database | customer analytics, dashboards | Yes (Customer↔Reporting) |
| Project Management | User & Access Management | database | project team assignments | No |
| Project Management | Customer Management | database | customer-linked projects | Yes (Project↔Customer) |
| Project Management | Tenant & Company Management | database | projects belong to tenant | No |
| Project Management | Glass 3D Studio | database | project designs, site survey outputs | Yes (Project↔3D Studio) |
| Project Management | Quotation & Contracts | database | project-linked quotes and contracts | Yes (Project↔Quotations) |
| Project Management | Logistics & Dispatch | database | project deliveries, installation planning | Yes (Project↔Logistics) |
| Project Management | Installation Management | database | project handovers, site installations | Yes (Project↔Installation) |
| Project Management | Warranty & After-Sales | database | project warranty activations | Yes (Project↔Warranty) |
| Project Management | Reporting & Analytics | database | project analytics, progress dashboards | Yes (Project↔Reporting) |
| Project Management | Workflow & Approval | database | project workflow approvals | Yes (Project↔Workflow) |
| Glass 3D Studio | User & Access Management | database | design team user assignments | No |
| Glass 3D Studio | Customer Management | database | customer-linked designs | Yes (3D Studio↔Customer) |
| Glass 3D Studio | Project Management | database | project-linked designs | Yes (3D Studio↔Project) |
| Glass 3D Studio | Tenant & Company Management | database | designs belong to tenant | No |
| Glass 3D Studio | Quotation & Contracts | database | design revisions → quotations | Yes (3D Studio↔Quotations) |
| Glass 3D Studio | Inventory & Warehouse | database | material calculations from designs | Yes (3D Studio↔Inventory) |
| Glass 3D Studio | Reporting & Analytics | database | design analytics, cost dashboards | Yes (3D Studio↔Reporting) |
| BOQ & Costing | Glass 3D Studio | database | design revisions → BOQs → cost estimates | Yes (BOQ↔3D Studio) |
| BOQ & Costing | Quotation & Contracts | database | BOQs → quotations → contracts | Yes (BOQ↔Quotations) |
| BOQ & Costing | Inventory & Warehouse | database | material calculations, product tracking | Yes (BOQ↔Inventory) |
| BOQ & Costing | ERP Finance | database | cost estimates → financial planning | Yes (BOQ↔Finance) |
| BOQ & Costing | Reporting & Analytics | database | cost dashboards, ROI analysis | Yes (BOQ↔Reporting) |
| Quotation & Contracts | User & Access Management | database | quotation creators, approvers | No |
| Quotation & Contracts | Customer Management | database | customer-linked quotations | Yes (Quotations↔Customer) |
| Quotation & Contracts | Glass 3D Studio | database | design revisions → quotations | Yes (Quotations↔3D Studio) |
| Quotation & Contracts | Project Management | database | project-linked quotations | Yes (Quotations↔Project) |
| Quotation & Contracts | Tenant & Company Management | database | quotations belong to tenant | No |
| Quotation & Contracts | Procurement | database | quotation-approved → purchase requisitions | Yes (Quotations↔Procurement) |
| Quotation & Contracts | Inventory & Warehouse | database | quoted materials → inventory tracking | Yes (Quotations↔Inventory) |
| Quotation & Contracts | ERP Finance | database | invoices from contracted sales | Yes (Quotations↔Finance) |
| Quotation & Contracts | MES & Production | database | approved designs → production orders | Yes (Quotations↔MES) |
| Quotation & Contracts | Logistics & Dispatch | database | sales orders from quotations → dispatch | Yes (Quotations↔Logistics) |
| Quotation & Contracts | Installation Management | database | delivered installations from orders | Yes (Quotations↔Installation) |
| Quotation & Contracts | Warranty & After-Sales | database | warranties from installed projects | Yes (Quotations↔Warranty) |
| Quotation & Contracts | Reporting & Analytics | database | quotation analytics, sales dashboards | Yes (Quotations↔Reporting) |
| Quotation & Contracts | Workflow & Approval | database | quotation/contract approval chains | Yes (Quotations↔Workflow) |
| Procurement | User & Access Management | database | purchasers, supplier managers | No |
| Procurement | Supplier Management | database | supplier records, RFQs, contracts | Yes (Procurement↔Supplier) |
| Procurement | Inventory & Warehouse | database | purchase orders → goods receipts → stock | Yes (Procurement↔Inventory) |
| Procurement | ERP Finance | database | purchase invoices, payments | Yes (Procurement↔Finance) |
| Procurement | MES & Production | database | production material requirements | Yes (Procurement↔MES) |
| Supplier Management | User & Access Management | database | supplier account managers | No |
| Supplier Management | Procurement | database | bidirectional supplier-procurement links | Yes (Supplier↔Procurement) |
| Supplier Management | ERP Finance | database | supplier payments, invoices | Yes (Supplier↔Finance) |
| Inventory & Warehouse | User & Access Management | database | warehouse managers, staff | No |
| Inventory & Warehouse | Procurement | database | bidirectional inventory-procurement links | Yes (Inventory↔Procurement) |
| Inventory & Warehouse | CRM & Sales | database | inventory allocations from sales orders | Yes (Inventory↔CRM) |
| Inventory & Warehouse | ERP Finance | database | inventory valuations, stock adjustments | Yes (Inventory↔Finance) |
| Inventory & Warehouse | MES & Production | database | material reservations, component tracking | Yes (Inventory↔MES) |
| ERP Finance | User & Access Management | database | accountants, finance managers | No |
| ERP Finance | Procurement | database | bidirectional finance-procurement links | Yes (Finance↔Procurement) |
| ERP Finance | CRM & Sales | database | bidirectional finance-CRM links | Yes (Finance↔CRM) |
| ERP Finance | Customer Management | database | customer receivables, invoices | Yes (Finance↔Customer) |
| ERP Finance | Inventory & Warehouse | database | inventory valuations, cost of goods sold | Yes (Finance↔Inventory) |
| ERP Finance | MES & Production | database | production costs, WIP valuations | Yes (Finance↔MES) |
| ERP Finance | Logistics & Dispatch | database | transportation costs, delivery finances | Yes (Finance↔Logistics) |
| MES & Production | User & Access Management | database | production managers, supervisors | No |
| MES & Production | Inventory & Warehouse | database | bidirectional MES-inventory links | Yes (MES↔Inventory) |
| MES & Production | ERP Finance | database | bidirectional MES-finance links | Yes (MES↔Finance) |
| MES & Production | Quality Management | database | bidirectional MES-quality links | Yes (MES↔Quality) |
| MES & Production | Logistics & Dispatch | database | production → dispatch orders | Yes (MES↔Logistics) |
| MES & Production | Installation Management | database | production completions → installations | Yes (MES↔Installation) |
| MES & Production | Warranty & After-Sales | database | production quality → warranty activations | Yes (MES↔Warranty) |
| MES & Production | Reporting & Analytics | database | production analytics, KPI dashboards | Yes (MES↔Reporting) |
| MES & Production | Workflow & Approval | database | production order approval workflows | Yes (MES↔Workflow) |
| Quality Management | User & Access Management | database | quality managers, auditors | No |
| Quality Management | MES & Production | database | bidirectional quality-MES links | Yes (Quality↔MES) |
| QualityManagement | Reporting & Analytics | database | quality KPIs, defect trends | Yes (Quality↔Reporting) |
| Quality Management | Workflow & Approval | database | quality corrective action workflows | Yes (Quality↔Workflow) |
| Logistics & Dispatch | User & Access Management | database | dispatch managers, planners | No |
| Logistics & Dispatch | MES & Production | database | bidirectional logistics-MES links | Yes (Logistics↔MES) |
| Logistics & Dispatch | CRM & Sales | database | bidirectional logistics-CRM links | Yes (Logistics↔CRM) |
| Logistics & Dispatch | ERP Finance | database | bidirectional logistics-finance links | Yes (Logistics↔Finance) |
| Logistics & Dispatch | Installation Management | database | bidirectional logistics-installation links | Yes (Logistics↔Installation) |
| Logistics & Dispatch | Warranty & After-Sales | database | delivery → warranty activations | Yes (Logistics↔Warranty) |
| Logistics & Dispatch | Reporting & Analytics | database | logistics KPIs, delivery dashboards | Yes (Logistics↔Reporting) |
| Logistics & Dispatch | Workflow & Approval | database | dispatch approval workflows | Yes (Logistics↔Workflow) |
| Installation Management | User & Access Management | database | installation technicians, site managers | No |
| Installation Management | Logistics & Dispatch | database | bidirectional installation-logistics links | Yes (Installation↔Logistics) |
| Installation Management | CRM & Sales | database | bidirectional installation-CRM links | Yes (Installation↔CRM) |
| Installation Management | Tenant & Company Management | database | installations belong to tenant | No |
| Installation Management | Warranty & After-Sales | database | bidirectional installation-warranty links | Yes (Installation↔Warranty) |
| Installation Management | Reporting & Analytics | database | installation analytics, completion rates | Yes (Installation↔Reporting) |
| Installation Management | Workflow & Approval | database | installation approval workflows | Yes (Installation↔Workflow) |
| Warranty & After-Sales | User & Access Management | database | service managers, warranty admins | No |
| Warranty & After-Sales | Installation Management | database | bidirectional warranty-installation links | Yes (Warranty↔Installation) |
| Warranty & After-Sales | CRM & Sales | database | bidirectional warranty-CRM links | Yes (Warranty↔CRM) |
| Warranty & After-Sales | Tenant & Company Management | database | warranties belong to tenant | No |
| Warranty & After-Sales | Reporting & Analytics | database | warranty KPIs, service cost dashboards | Yes (Warranty↔Reporting) |
| Warranty & After-Sales | Workflow & Approval | database | warranty claim approval workflows | Yes (Warranty↔Workflow) |
| Reporting & Analytics | User & Access Management | database | report/dashboard permissions | No |
| Reporting & Analytics | All other modules | database | aggregated data from every module | Yes (Reporting↔All) |
| Workflow & Approval | User & Access Management | database | approvers, permission checks | No |
| Workflow & Approval | All other modules | database | status transitions across modules | Yes (Workflow↔All) |
| Notifications & Document Management | User & Access Management | database | notification recipients, document owners | No |
| Notifications & Document Management | All other modules | database | document uploads, notifications from every module | Yes (Notifications↔All) |

---

## 2. DEPENDENCY CATEGORIES

### 2.1 Database Dependencies (FK/RLS)
- Foreign key relationships between tables
- Row-Level Security policies scoped by tenant_id
- Shared reference data (countries, currencies, units of measure)
- Audit events shared across modules

### 2.2 Service Dependencies
- API calls between modules
- Domain event publishing/consuming
- Shared services (authentication, permission evaluation)
- Outbox/event bus communication

### 2.3 Tenant Scoping
- All business entities have `tenant_id` column
- RLS policies enforce tenant isolation
- Cross-tenant access requires explicit permission
- Tenant context propagated via ThreadLocal

### 2.4 Organizational Scoping
- LegalEntity → Country → Region → Store → Department hierarchy
- Permissions scoped at each organizational level
- Role assignments at appropriate scope levels

### 2.5 Event Dependencies
- Domain events published when business state changes
- Events consumed by other modules for asynchronous processing
- Event schemas versioned and backward-compatible
- RabbitMQ confirmed delivery for critical events

---

## 3. CORE ENTITY FLOW MAPS

### 3.1 Sales Order Flow
```
Lead → Opportunity → Quotation → Contract → Sales Order → Purchase Requisition → Purchase Order → Goods Receipt → Stock Ledger → Inventory Transaction → Material Reservation → Production Order → Work Centre → Machine Allocation → WIP → Quality Inspection → Defect → Rework → Dispatch → Packing List → QR Identification → Delivery Schedule → Vehicle → Transporter → Proof of Delivery → Installation → Technician Assignment → Installation Checklist → Customer Acceptance → Project Handover → Warranty → Service Ticket → Maintenance Schedule → Complaint
```

### 3.2 Design & BOQ Flow
```
Design → Design Revision → BOQ → Cost Estimate → Quotation → Contract → Sales Order
                              ↓
                       Inventory Tracking
```

### 3.3 Procurement Flow
```
Supplier → RFQ → Purchase Requisition → Purchase Order → Goods Receipt → Stock Ledger → Inventory Transaction → Material Reservation → Production Order
```

### 3.4 Production Flow
```
Design Revision → Production Order → Work Centre → Machine Allocation → WIP → Quality Inspection → Defect → Rework → Finished Product → Dispatch → Packing List → Delivery → Installation → Customer Acceptance → Warranty → Service Ticket
```

### 3.5 Financial Flow
```
Invoice → Payment → Bank Reconciliation → General Ledger → Tax Report
              ↑
Purchase Order → Goods Receipt → Inventory Transaction → Stock Valuation
```

### 3.6 Warranty Flow
```
Installation → Customer Acceptance → Warranty Activation → Service Ticket → Maintenance Schedule → Complaint → Warranty Claim Resolution
```

---

## 4. MODULE ISOLATION ANALYSIS

### 4.1 Modules with Minimal Dependencies
| Module | Dependent Modules | Isolation Level | Rationale |
|--------|------------------|-----------------|-----------|
| Platform Administration | 3 (Tenant, User, All via tenant context) | Low | Core governance, minimal business data |
| User & Access Management | 5 (Tenant, CRM, Customer, Project, All via user context) | Medium | Security-centric, many cross-module references |
| Reporting & Analytics | 21 (ALL modules) | None | By design — aggregates data from all modules |
| Workflow & Approval | 21 (ALL modules) | None | By design — state transitions across all modules |
| Notifications & Document Management | 21 (ALL modules) | None | By design — consumes events from all modules |

### 4.2 Modules with Moderate Dependencies
| Module | Dependent Modules | Isolation Level | Rationale |
|--------|------------------|-----------------|-----------|
| CRM & Sales | 14 modules | Medium-High | Core business flow, touches most domains |
| Quotation & Contracts | 13 modules | Medium-High | Sales pipeline core, links sales+procurement+finance |
| Inventory & Warehouse | 9 modules | Medium | Operations hub, links procurement+production+finance |
| MES & Production | 8 modules | Medium-High | Manufacturing core, links inventory+finance+logistics |
| ERP Finance | 8 modules | Medium-High | Financial hub, links all spend+revenue sides |
| Procurement | 6 modules | Medium | Buying pipeline, links supplier+inventory+finance |
| Glass 3D Studio | 5 modules | Low-Medium | Design-centric, links CRM+quotations+inventory |
| Customer Management | 4 modules | Low-Medium | Customer lifecycle, links CRM+sales |
| Project Management | 5 modules | Medium | Project delivery, links CRM+designs+logistics |
| Supplier Management | 3 modules | Low | Supplier data, links procurement+finance |
| Customer Management | 4 modules | Low-Medium | Customer data, links CRM+sales |
| Installation Management | 4 modules | Low-Medium | Site delivery, links logistics+warranty |
| Warranty & After-Sales | 4 modules | Low-Medium | Service lifecycle, links installation+CRM |
| Logistics & Dispatch | 6 modules | Medium-High | Outbound flow, links production+sales+finance |
| BOQ & Costing | 5 modules | Low-Medium | Cost estimation, links design+quotations+finance |
| Tenant & Company Management | 3 modules | Low | Organizational hierarchy, reference data |
| Supplier Management | 3 modules | Low | Supplier data, minimal cross-module |
| User & Access Management | 5 modules | Medium | Security, many cross-module user references |

### 4.3 Modules Requiring Refactoring for Better Isolation
| Module | Issue | Refactoring Recommendation |
|--------|-------|---------------------------|
| CRM & Sales | Direct references to 14 other modules | Extract domain events, use repository interfaces |
| MES & Production | Tight coupling with Inventory for material tracking | Introduce Material Reservation API |
| ERP Finance | Direct references to all spend/revenue modules | Use financial event bus, aggregate services |
| Logistics & Dispatch | Direct references to production+sales modules | Introduce dispatch commands, event-driven updates |
| Quotation & Contracts | Direct references to design+procurement+finance | Use quotation events for downstream propagation |

---

## 5. BIDIRECTIONAL DEPENDENCY SUMMARY

| Connected Pair | Direction | Frequency | Criticality |
|----------------|-----------|-----------|-------------|
| CRM ↔ Customer | Bidirectional | High (customer-centric operations) | Critical |
| CRM ↔ Project | Bidirectional | Medium-High (project-linked opportunities) | High |
| CRM ↔ Quotation | Bidirectional | High (sales pipeline) | Critical |
| Inventory ↔ Procurement | Bidirectional | High (stock receive from PO) | Critical |
| MES ↔ Inventory | Bidirectional | High (material reservations) | Critical |
| Finance ↔ All modules | Bidirectional | Critical (financial transactions from every module) | Critical |
| Quotation ↔ 3D Studio | Bidirectional | Medium (design→quotation pipeline) | High |
| Installation ↔ Logistics | Bidirectional | Medium (delivery→installation) | High |
| Warranty ↔ Installation | Bidirectional | Medium-High (warranty from installation) | High |
| Reporting ↔ All | Bidirectional | Critical (aggregated analytics) | Critical |
| Workflow ↔ All | Bidirectional | Critical (state transitions) | Critical |
| Notifications ↔ All | Bidirectional | High (event-driven alerts) | High |

---

## 6. DEPENDENCY CYCLE DETECTION

### 6.1 Identified Cycles
| Cycle | Modules Involved | Impact | Resolution |
|-------|-----------------|--------|------------|
| Cycle 1 | CRM ↔ Customer ↔ CRM | Bidirectional customer-opportunity links | Use event-driven approach: CustomerCreated → OpportunityQualified, avoid direct FK both ways |
| Cycle 2 | Procurement ↔ Inventory ↔ Procurement | Stock receive vs. material reservation | Introduce GoodsReceived event, have Procurement listen, Inventory publish |
| Cycle 3 | Finance ↔ CRM ↔ Finance | Invoice→sales order→invoice cycle | Use financial events only, no direct FK across module boundaries |
| Cycle 4 | Installation ↔ Logistics ↔ Installation | Delivery→installation→delivery cycle | Use dispatch completion events, have Logistics publish, Installation consume |

### 6.2 Cycle-Breaking Strategy
- **Event sourcing pattern**: All business state changes published as events
- **Consumer-only references**: Modules reference events, not direct FKs across boundaries
- **Aggregate services**: Summary data served by dedicated read models
- **Versioned APIs**: API contracts versioned to allow independent evolution

### 6.3 Recommended Cycle Resolution
```
1. Identify all direct FKs crossing module boundaries
2. Replace with domain events where state change needs propagation
3. Introduce aggregate read models for cross-module queries
4. Use repository interfaces, not concrete implementations across modules
5. Validate with integration tests that no circular DB dependencies exist
```

---

## 7. MODULE ONBOARDING GUIDE

### 7.1 New Module Integration Steps
1. **Define module boundary** — Which entities, which scope levels
2. **Create database schema** — Tables, columns, RLS policies, triggers
3. **Implement authorization** — Permission codes, role mappings, scope checking
4. **Add domain events** — What events publish, what events consume
5. **Implement REST controllers** — CRUD APIs, permission-annotated endpoints
6. **Update dependency map** — Add new module, map all dependencies
7. **Update target architecture** — Reflect new module in TARGET_ARCHITECTURE.md
8. **Add testing** — Unit tests, integration tests, end-to-end tests
9. **Document API contracts** — OpenAPI/Swagger specification
10. **Update deployment pipeline** — Docker, Helm, K8s manifests

### 7.2 Module Interface Standards
- **All API responses** include `meta.request_id`, `meta.timestamp`, `meta.tenant_id`
- **All error responses** follow consistent error format (error, message, code, details, request_id, timestamp)
- **All permission checks** use `AuthorizationService.hasPermission(permissionCode, scopeType, scopeId)`
- **All RLS policies** use `app.current_tenant_id` context variable
- **All domain events** follow event schema: `{type, aggregateId, payload, occurredAt, source}`
- **All queries** filtered by tenant_id unless explicitly cross-tenant authorized

### 7.3 Module Exit Criteria
A module is considered "done" when:
- ✅ All CRUD APIs implemented with permission annotations
- ✅ RLS policies functional and tested
- ✅ Domain events defined and publishing infrastructure in place
- ✅ AuthorizationService integration tested
- ✅ Frontend route guards implemented with `can()` checks
- ✅ API contracts documented (OpenAPI 3.1)
- ✅ Unit test coverage ≥ 80% for critical paths
- ✅ Integration tests passing for all external module interfaces
- ✅ Performance benchmarks met (see SUCCESS_METRICS.md)
- ✅ Documentation complete (EXISTING_ARCHITECTURE.md + TARGET_ARCHITECTURE.md sections)

---

## 8. CHANGE IMPACT ANALYSIS

### 8.1 High-Impact Changes
| Change Type | Affected Modules | Ripple Effect |
|-------------|-----------------|---------------|
| Adding new entity | All modules with references | Update dependency map, add FK/RLS, update events, update API contracts |
| Changing permission code | All modules using that permission | Update AuthorizationService, update frontend guards, update role mappings |
| Adding new scope level | All modules with that scope | Update ScopeType enum, update RLS policies, update permission checks |
| Changing tenant isolation | All business tables | Update RLS policies, update tenant context propagation, audit all queries |
| Modifying domain event schema | All consuming modules | Update event handlers, potentially break consumers, coordinate versioning |

### 8.2 Medium-Impact Changes
| Change Type | Affected Modules | Ripple Effect |
|-------------|-----------------|---------------|
| Adding new API endpoint | Related modules | Update API contracts, update frontend types, update documentation |
| Changing entity field name | All modules using that field | Update DTOs, update mappers, update queries, update tests |
| Adding new reference data | Modules using reference data | Update enum/constants, update validations, update documentation |
| Modifying event payload structure | Consuming modules | Update event handlers, coordinate schema versioning |

### 8.3 Low-Impact Changes
| Change Type | Affected Modules | Ripple Effect |
|-------------|-----------------|---------------|
| Adding new utility method | Single module | Internal only, no ripple effect |
| Changing internal implementation | Single module | As long as API contract preserved |
| Updating documentation | All teams | Informational only |

---

## 9. VERSIONING STRATEGY

### 9.1 API Versioning
- **URL versioning**: `/api/v1/...` — stable, backward-compatible
- **Deprecation policy**: v1 deprecated after 12 months of v2 release
- **Breaking changes**: Major version bump, migration guide provided
- **Non-breaking changes**: Minor version bump, backward compatible

### 9.2 Database Schema Versioning
- **Flyway migrations**: V1 (baseline), V2-V12+ incremental
- **Migration order**: Determined by dependency order, not sequential numbering
- **Baseline-on-migrate**: V1 treated as baseline, new migrations applied on top
- **Rollback**: Supported for non-destructive changes, data-loss migrations require manual steps

### 9.3 Event Schema Versioning
- **Event type prefix**: `v1.`, `v2.` for versioned events
- **Backward compatibility**: Old consumers can handle new events (extra fields ignored)
- **Forward compatibility**: New consumers can handle old events (default values)
- **Schema registry**: Optional — use JSON Schema with evolution settings

### 9.4 Frontend Versioning
- **Next.js middleware**: Redirect based on Accept-Version header
- **Feature flags**: Gradual rollout of new UI patterns
- **A/B testing**: New UI variants served via feature flag system

---

## 10. REFERENCES

- TARGET_ARCHITECTURE.md — Full target architecture specification
- EXISTING_ARCHITECTURE.md — Current state documentation
- AUTHORIZATION_MATRIX.md — RBAC permission mappings (referenced but not fully read)
- SECURITY_GAP_ANALYSIS.md — Security gaps identified in Phase 00
- PHASE_00_AUDIT_REPORT.md — Full Phase 00 audit findings

---

*Generated: 2026-12-04*  
*Status: DRAFT — pending review and approval*  
*Version: 1.0*  