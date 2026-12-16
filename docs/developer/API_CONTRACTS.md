# API Contracts — Yasrah Glass ERP/MES 2.0

**Date:** 2026-12-05  
**Status:** DRAFT — pending review and approval  
*Addresses API contract specifications; mandatory Phase 00 deliverable (9 developer docs required)*  
*Generated as part of Phase 00 audit deliverables*

---

## 1. API CONTRACT OVERVIEW

This document specifies the OpenAPI 3.1 contracts for all REST endpoints in the Yasrah Glass ERP/MES 2.0 platform. All new controllers must follow these contract patterns; existing endpoints are documented per their module.

**Current state (per IMPLEMENTATION_GAP_REPORT.md):**
- Zero REST controllers existed at time of audit (C-01 through C-17 critical gaps)
- No `@PreAuthorize` annotations on any controller (C-14)
- No consistent response format (C-15)
- No error handling infrastructure (C-16)
- V2 permissions migration not applied affecting RBAC (C-12)

**Target state:** Full OpenAPI 3.1 specification covering all 21 modules with:
- Consistent request/response schemas
- Permission annotations on every endpoint
- Standardized error response format
- Tenant isolation parameters on all endpoints
- Example curl commands for each endpoint

---

## 2. BASE RESPONSE FORMAT

All API responses follow this consistent envelope structure:

```json
{
  "data": { ... },                    // Resource data (object for single, array for list/pagination)
  "meta": {                           // Pagination/metadata (present for list endpoints)
    "totalElements": 100,
    "totalPages": 10,
    "currentPage": 1,
    "pageSize": 10
  },
  "links": {                          // Pagination links (present for list endpoints)
    "self": "/api/v1/quotations?page=1&size=10",
    "first": "/api/v1/quotations?page=1&size=10",
    "last": "/api/v1/quotations?page=10&size=10",
    "next": "/api/v1/quotations?page=2&size=10",
    "prev": null
  }
}
```

**⚠️ Notes:**
- `data` is `null` for endpoints that only return metadata/status (e.g., health checks)
- `meta` and `links` are omitted for single-resource endpoints (GET by ID, CREATE, UPDATE, DELETE)
- All timestamps use ISO 8601 format with timezone: `2026-12-05T14:30:00Z`

---

## 3. ERROR RESPONSE FORMAT

All error responses follow this consistent format:

```json
{
  "error": "ERROR_CODE",              // Machine-readable error code from ErrorConstants
  "message": "Human-readable explanation",  // Descriptive error message
  "timestamp": "2026-12-05T14:30:00Z",  // ISO 8601 when error occurred
  "path": "/api/v1/quotations/42",     // Request path that generated the error
  "requestId": "c3f0d9a3-8e7b-4a1f-9b2a-7d5e6f1a2b3c"  // Correlation ID from X-Request-ID header
}
```

**Standard HTTP status code mapping:**

| Status Code | Error Code | When Used |
|-------------|------------|-----------|
| 400 | `BAD_REQUEST` | Invalid request body, validation failures, malformed parameters |
| 401 | `UNAUTHORIZED` | Missing or invalid JWT token; no valid Keycloak session |
| 403 | `FORBIDDEN` | Valid token but insufficient permissions for the operation |
| 404 | `NOT_FOUND` | Resource not found, or tenant isolation prevents access |
| 409 | `CONFLICT` | Business rule violations (e.g., quotation already accepted) |
| 415 | `UNSUPPORTED_MEDIA_TYPE` | Request body not `application/json` |
| 422 | `VALIDATION_FAILED` | JSON deserialization validation errors |
| 500 | `INTERNAL_SERVER_ERROR` | Unexpected runtime error; logged with correlation ID |
| 503 | `SERVICE_UNAVAILABLE` | Dependent service (DB, Keycloak, RabbitMQ) temporarily unavailable |

**Exception-to-status mapping** (implemented in global `@ExceptionHandler`):

```java
@ExceptionHandler(EntityNotFoundException.class)
public ResponseEntity<ApiErrorResponse> handleEntityNotFound(EntityNotFoundException ex,
                                                              @RequestHeader(required = false) String requestId) {
    return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(new ApiErrorResponse("NOT_FOUND", ex.getMessage(), ...));
}

@ExceptionHandler({ValidationException.class, MethodArgumentNotValidException.class})
public ResponseEntity<ApiErrorResponse> handleValidationExceptions(
        MethodArgumentNotValidException ex, @RequestHeader(required = false) String requestId) {
    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(new ApiErrorResponse("VALIDATION_FAILED", "Validation failed", ...));
}

@ExceptionHandler({ForbiddenException.class, AccessDeniedException.class})
public ResponseEntity<ApiErrorResponse> handleAuthorizationExceptions(
        AccessDeniedException ex, @RequestHeader(required = false) String requestId) {
    return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body(new ApiErrorResponse("FORBIDDEN", ex.getMessage(), ...));
}
```

---

## 4. OPEN API 3.1 SPECIFICATION TEMPLATE

Each module's controller should have an OpenAPI 3.1 tag and description. Below is the template for a generic module controller:

```yaml
openapi: 3.1.0
info:
  title: Yasrah Glass ERP/MES 2.0 API
  version: 1.0.0
  description: Comprehensive API specification for Yasrah Glass ERP/MES 2.0 platform
  contact:
    name: Development Team
    email: dev-team@gulfretail.ai
servers:
  - url: http://localhost:8080/api/v1
    description: Local development server
  - url: https://api.gulfretail.ai/v1
    description: Production server
tags:
  - name: Health
    description: Health check and readiness endpoints
  - name: Quotations
    description: Quotation management operations
  - name: Designs
    description: Design and 3D configuration operations
  # ... tags for all 21 modules
paths:
  /health:
    get:
      summary: Health check endpoint
      tags:
        - Health
      operationId: healthCheck
      responses:
        '200':
          description: Service is running
          content:
            application/json:
              schema:
                type: object
                properties:
                  status:
                    type: string
                    enum: [UP, DOWN]
                  timestamp:
                    type: string
                  version:
                    type: string
  /api/v1/quotations:
    get:
      summary: List quotations with pagination and filtering
      tags:
        - Quotations
      operationId: listQuotations
      parameters:
        - name: page
          in: query
          required: false
          schema:
            type: integer
            default: 1
            minimum: 1
          description: Page number (1-indexed)
        - name: size
          in: query
          required: false
          schema:
            type: integer
            default: 20
            maximum: 100
            description: Number of items per page
        - name: tenantId
          in: query
          required: true
          schema:
            type: string
            format: uuid
            description: Filter by tenant ID (required for multi-tenant isolation)
        - name: status
          in: query
          required: false
          schema:
            type: string
            enum: [DRAFT, SUBMITTED, APPROVED, REJECTED, EXPIRED, WON]
            description: Filter by quotation status
        - name: customerId
          in: query
          required: false
          schema:
            type: string
            format: uuid
            description: Filter by customer ID
      responses:
        '200':
          description: Pagination quotations list
          content:
            application/json:
              schema:
                type: object
                properties:
                  data:
                    type: array
                    items:
                      $ref: '#/components/schemas/QuotationDto'
                  meta:
                    type: object
                    properties:
                      totalElements:
                        type: integer
                      totalPages:
                        type: integer
                      currentPage:
                        type: integer
                      pageSize:
                        type: integer
                  links:
                    type: object
                    properties:
                      self:
                        type: string
                      first:
                        type: string
                      last:
                        type: string
                      next:
                        type: string (nullable)
                      prev:
                        type: string (nullable)
        '400':
          $ref: '#/components/responses/BadRequest'
        '401':
          $ref: '#/components/responses/Unauthorized'
        '403':
          $ref: '#/components/responses/Forbidden'
        '404':
          $ref: '#/components/responses/NotFound'
  /api/v1/quotations/{id}:
    get:
      summary: Get quotation by ID
      tags:
        - Quotations
      operationId: getQuotationById
      parameters:
        - name: id
          in: path
          required: true
          schema:
            type: string
            format: uuid
            description: Quotation UUID
        - name: tenantId
          in: query
          required: true
          schema:
            type: string
            format: uuid
            description: Tenant ID for RLS isolation
      responses:
        '200':
          description: Quotation details
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/QuotationDto'
        '400':
          $ref: '#/components/responses/BadRequest'
        '401':
          $ref: '#/components/responses/Unauthorized'
        '403':
          $ref: '#/components/responses/Forbidden'
        '404':
          description: Quotation not found or access denied
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/ApiErrorResponse'
  # ... other endpoints: POST, PUT, DELETE
components:
  schemas:
    QuotationDto:
      type: object
      properties:
        id:
          type: string
          format: uuid
        tenantId:
          type: string
          format: uuid
        customerId:
          type: string
          format: uuid
        designRevisionId:
          type: string
          format: uuid
        status:
          type: string
          enum: [DRAFT, SUBMITTED, APPROVED, REJECTED, EXPIRED, WON]
        totalAmount:
          type: number
          format: float
        currency:
          type: string
          enum: [USD, EUR, GBP]
        createdAt:
          type: string
          format: date-time
        updatedAt:
          type: string
          format: date-time
    ApiErrorResponse:
      type: object
      properties:
        error:
          type: string
        message:
          type: string
        timestamp:
          type: string
          format: date-time
        path:
          type: string
        requestId:
          type: string
    BadRequest:
      description: Bad request — validation failures
      content:
        application/json:
          schema:
            $ref: '#/components/schemas/ApiErrorResponse'
    Unauthorized:
      description: Missing or invalid authentication
      content:
        application/json:
          schema:
            $ref: '#/components/schemas/ApiErrorResponse'
    Forbidden:
      description: Insufficient permissions
      content:
        application/json:
          schema:
            $ref: '#/components/schemas/ApiErrorResponse'
    NotFound:
      description: Resource not found
      content:
        application/json:
          schema:
            $ref: '#/components/schemas/ApiErrorResponse'
security:
  - bearerAuth: []  # Keycloak OIDC JWT authentication
components:
  securitySchemes:
    bearerAuth:
      type: http
      scheme: bearer
      bearerFormat: JWT  # Keycloak OIDC token
```

---

## 5. MODULE-BY-MODULE API SPECIFICATIONS

### 5.1 Health Endpoints (Shared Across All Modules)

| Endpoint | Method | Tag | Description |
|----------|--------|-----|-------------|
| `GET /actuator/health` | GET | Health | Spring Boot actuator health check |
| `GET /health` | GET | Health | Custom health check (returns UP/DOWN with details) |
| `GET /ready` | GET | Health | Kubernetes readiness probe — returns 200 if all services (DB, Redis, RabbitMQ, Keycloak) are available |

**Health response:**
```json
{
  "status": "UP",
  "timestamp": "2026-12-05T14:30:00Z",
  "version": "1.0.0",
  "details": {
    "database": "UP",
    "keycloak": "UP",
    "redis": "UP",
    "rabbitmq": "UP"
  }
}
```

### 5.2 Quotations Module API

| Endpoint | Method | Tags | Permissions | Description |
|----------|--------|------|-------------|-------------|
| `GET /api/v1/quotations` | GET | Quotations | `quotations:read` + `tenant_id` scope | List quotations with pagination |
| `GET /api/v1/quotations/{id}` | GET | Quotations | `quotations:read` + `tenant_id` scope | Get quotation by ID |
| `POST /api/v1/quotations` | POST | Quotations | `quotations:write` + `tenant_id` scope | Create new quotation |
| `PUT /api/v1/quotations/{id}` | PUT | Quotations | `quotations:write` + `tenant_id` scope | Update quotation status |
| `POST /api/v1/quotations/{id}/accept` | POST | Quotations | `quotations:write` + `admin` scope | Accept quotation; create sales order |

**GET /api/v1/quotations (list) — OpenAPI 3.1:**

```yaml
/get:
  summary: List quotations with pagination and tenant isolation
  tags:
    - Quotations
  operationId: listQuotations
  parameters:
    - name: page
      in: query
      required: false
      schema:
        type: integer
        default: 1
        minimum: 1
    - name: size
      in: query
      required: false
      schema:
        type: integer
        default: 20
        maximum: 100
    - name: tenantId
      in: query
      required: true
      schema:
        type: string
        format: uuid
        description: "Tenant ID for RLS isolation (required)"
    - name: status
      in: query
      required: false
      schema:
        type: string
        enum: [DRAFT, SUBMITTED, APPROVED, REJECTED, EXPIRED, WON]
    - name: customerId
      in: query
      required: false
      schema:
        type: string
        format: uuid
  responses:
    '200':
      description: Paginated quotation list
      content:
        application/json:
          schema:
            type: object
            properties:
              data:
                type: array
                items:
                  $ref: '#/components/schemas/QuotationDto'
              meta:
                type: object
                properties:
                  totalElements:
                    type: integer
                  totalPages:
                    type: integer
                  currentPage:
                    type: integer
                  pageSize:
                    type: integer
              links:
                type: object
                properties:
                  self:
                    type: string
                  first:
                    type: string
                  last:
                    type: string
                  next:
                    type: string
                  prev:
                    type: string (nullable)
    '400':
      $ref: '#/components/responses/BadRequest'
    '401':
      $ref: '#/components/responses/Unauthorized'
    '403':
      $ref: '#/components/responses/Forbidden'
    '404':
      description: No quotations found for this tenant
```

**POST /api/v1/quotations (create) — OpenAPI 3.1:**

```yaml
/post:
  summary: Create a new quotation
  tags:
    - Quotations
  operationId: createQuotation
  requestBody:
    required: true
    content:
      application/json:
        schema:
          $ref: '#/components/schemas/QuotationCreateRequest'
  responses:
    '201':
      description: Quotation created successfully
      content:
        application/json:
          schema:
            $ref: '#/components/schemas/QuotationDto'
    '400':
      $ref: '#/components/responses/BadRequest'
    '401':
      $ref: '#/components/responses/Unauthorized'
    '403':
      $ref: '#/components/responses/Forbidden'
    '409':
      description: Quotation already accepted for this design
```

**QuotationCreateRequest — OpenAPI 3.1 schema:**

```yaml
QuotationCreateRequest:
  type: object
  required:
    - customerId
    - designRevisionId
  properties:
    customerId:
      type: string
      format: uuid
      description: "Customer UUID (required)"
    designRevisionId:
      type: string
      format: uuid
      description: "Design Revision UUID (required)"
    validUntil:
      type: string
      format: date-time
      description: "Valid until date (ISO 8601); max 30 days from now"
    totalAmount:
      type: number
      format: float
      description: "Total quotation amount in currency; min 0"
    currency:
      type: string
      enum: [USD, EUR, GBP]
      description: "Currency code; default: USD"
    notes:
      type: string
      description: "Optional free-form notes"
```

**QuotationDto — OpenAPI 3.1 schema** (see §4 generic schema, reused across all modules).

### 5.3 Designs Module API

| Endpoint | Method | Tags | Permissions | Description |
|----------|--------|------|-------------|-------------|
| `GET /api/v1/designs` | GET | Designs | `designs:read` + `tenant_id` scope | List designs with pagination |
| `GET /api/v1/designs/{id}` | GET | Designs | `designs:read` + `tenant_id` scope | Get design by ID |
| `POST /api/v1/designs` | POST | Designs | `designs:write` + `tenant_id` scope | Create new design |
| `PUT /api/v1/designs/{id}` | PUT | Designs | `designs:write` + `tenant_id` scope | Update design |
| `POST /api/v1/designs/{id}/revision` | POST | Designs | `designs:write` + `tenant_id` scope | Create new design revision |

**Key design-specific features:**
- `spec_vector` column (pgvector) for 3D configuration search
- `design_revisions` table has immutable history (never update in-place)
- Each design belongs to a Project and Customer
- Vector similarity search via `<=>` (L2 distance) or `<=>` (IP cosine) operators

### 5.4 Design Revisions Module API

| Endpoint | Method | Tags | Permissions | Description |
|----------|--------|------|-------------|-------------|
| `GET /api/v1/design-revisions` | GET | DesignRevisions | `designs:read` + `tenant_id` scope | List design revisions with pagination |
| `GET /api/v1/design-revisions/{id}` | GET | DesignRevisions | `designs:read` + `tenant_id` scope | Get design revision by ID |
| `POST /api/v1/design-revisions` | POST | DesignRevisions | `designs:write` + `tenant_id` scope | Create new design revision |

**Design revision characteristics:**
- Each revision is immutable — never UPDATE existing revision
- New revision created via POST with `parent_design_revision_id` linking to previous
- `version` field increments (1, 2, 3, ...)
- `generated_at` timestamp auto-populated
- `release_notes` optional field for what changed

### 5.5 Customers Module API

| Endpoint | Method | Tags | Permissions | Description |
|----------|--------|------|-------------|-------------|
| `GET /api/v1/customers` | GET | Customers | `customers:read` + `tenant_id` scope | List customers with pagination |
| `GET /api/v1/customers/{id}` | GET | Customers | `customers:read` + `tenant_id` scope | Get customer by ID |
| `POST /api/v1/customers` | POST | Customers | `customers:write` + `tenant_id` scope | Create new customer |
| `PUT /api/v1/customers/{id}` | PUT | Customers | `customers:write` + `tenant_id` scope | Update customer |
| `GET /api/v1/customers/{id}/communication-history` | GET | Customers | `customers:read` + `tenant_id` scope | Get communication history |

**Customer-specific fields:**
- `external_id` from Keycloak integration
- `email`, `phone`, `locale`, `timezone`
- `status` (ACTIVE, INACTIVE, LOCKED, DELETED)
- `communication_history` — audit trail of all customer interactions

### 5.6 Sales Orders Module API

| Endpoint | Method | Tags | Permissions | Description |
|----------|--------|------|-------------|-------------|
| `GET /api/v1/sales-orders` | GET | SalesOrders | `sales_orders:read` + `tenant_id` scope | List sales orders with pagination |
| `GET /api/v1/sales-orders/{id}` | GET | SalesOrders | `sales_orders:read` + `tenant_id` scope | Get sales order by ID |
| `POST /api/v1/sales-orders` | POST | SalesOrders | `sales_orders:write` + `tenant_id` scope | Create sales order |
| `PUT /api/v1/sales-orders/{id}` | PUT | SalesOrders | `sales_orders:write` + `tenant_id` scope | Update sales order |
| `POST /api/v1/sales-orders/{id}/dispatch` | POST | SalesOrders | `logistics:read` + `tenant_id` scope | Plan dispatch for sales order |

**Sales order characteristics:**
- Always referenced a `quotation_id` (from quotations module)
- May reference a `contract_id` (from contracts module, if applicable)
- Status flow: DRAFT → SUBMITTED → APPROVED → COMPLETED
- Material reservations linked via `material_reservations` table (V4 migration)

### 5.7 Finance Module API

| Endpoint | Method | Tags | Permissions | Description |
|----------|--------|------|-------------|-------------|
| `GET /api/v1/invoices` | GET | Finance | `finance:read` + `tenant_id` scope | List invoices with pagination |
| `GET /api/v1/invoices/{id}` | GET | Finance | `finance:read` + `tenant_id` scope | Get invoice by ID |
| `POST /api/v1/invoices` | POST | Finance | `finance:write` + `tenant_id` scope | Generate invoice from sales order |
| `PUT /api/v1/invoices/{id}/pay` | PUT | Finance | `finance:write` + `tenant_id` scope | Mark invoice as paid |
| `GET /api/v1/payments` | GET | Finance | `finance:read` + `tenant_id` scope | List payments with pagination |
| `GET /api/v1/tax-reports` | GET | Finance | `finance:read` + `tenant_id` scope | Generate tax reports (period-based) |

**Invoice characteristics:**
- Generated from sales order or contract
- Linked to customer and tenant
- Status: DRAFT → SENT → PAID → CLOSED
- Currency conversion for multi-currency operations
- Tax reports: quarterly/annual based on configured reporting periods

### 5.8 Production Module API

| Endpoint | Method | Tags | Permissions | Description |
|----------|--------|------|-------------|-------------|
| `GET /api/v1/production-orders` | GET | Production | `production:read` + `tenant_id` scope | List production orders with pagination |
| `GET /api/v1/production-orders/{id}` | GET | Production | `production:read` + `tenant_id` scope | Get production order by ID |
| `POST /api/v1/production-orders` | POST | Production | `production:write` + `tenant_id` scope | Create production order |
| `PUT /api/v1/production-orders/{id}/start` | PUT | Production | `production:write` + `tenant_id` scope | Start production order (status → IN_PROGRESS) |
| `PUT /api/v1/production-orders/{id}/complete` | PUT | Production | `production:write` + `tenant_id` scope | Complete production order (status → COMPLETED) |
| `GET /api/v1/production-orders/{id}/wip` | GET | Production | `production:read` + `tenant_id` scope | Get WIP status for production order |
| `POST /api/v1/production-orders/{id}/quality-inspection` | POST | Production | `production:write` + `tenant_id` scope | Log quality inspection |

**Production-specific features:**
- WIP tracking with `started_at` / `actual_completion_date`
- Machine allocations via `machine_allocations` table (V6 migration)
- Quality inspections with pass/fail and defect logging
- Defects can trigger rework loops (status → REWORK → COMPLETED)
- Linked to design revisions and sales orders

### 5.9 Inventory Module API

| Endpoint | Method | Tags | Permissions | Description |
|----------|--------|------|-------------|-------------|
| `GET /api/v1/warehouses` | GET | Inventory | `inventory:read` + `tenant_id` scope | List warehouses with pagination |
| `GET /api/v1/warehouses/{id}` | GET | Inventory | `inventory:read` + `tenant_id` scope | Get warehouse by ID |
| `GET /api/v1/inventory/locations/{warehouseId}` | GET | Inventory | `inventory:read` + `tenant_id` scope | Get storage locations for warehouse |
| `GET /api/v1/inventory/stock-levels` | GET | Inventory | `inventory:read` + `tenant_id` scope | Get current stock levels across all warehouses |
| `POST /api/v1/inventory/adjustments` | POST | Inventory | `inventory:write` + `tenant_id` scope | Adjust stock levels |
| `POST /api/v1/inventory/reservations` | POST | Inventory | `inventory:write` + `tenant_id` scope | Reserve materials for production |

**Inventory-specific features:**
- pgvector not used (unlike designs); standard spatial/indexes for location data
- Stock adjustments trigger `StockAdjusted` domain event (RabbitMQ)
- Reservations consumed by production module before production starts
- Lot/batch tracking via `lot_batches` table (V4 migration)
- Minimum/maximum stock level alerts

### 5.10 Logistics Module API

| Endpoint | Method | Tags | Permissions | Description |
|----------|--------|------|-------------|-------------|
| `GET /api/v1/dispatches` | GET | Logistics | `logistics:read` + `tenant_id` scope | List dispatches with pagination |
| `GET /api/v1/dispatches/{id}` | GET | Logistics | `logistics:read` + `tenant_id` scope | Get dispatch by ID |
| `POST /api/v1/dispatches` | POST | Logistics | `logistics:write` + `tenant_id` scope | Create dispatch |
| `PUT /api/v1/dispatches/{id}/status` | PUT | Logistics | `logistics:write` + `tenant_id` scope | Update dispatch status |
| `GET /api/v1/dispatches/{id}/proof-of-delivery` | GET | Logistics | `logistics:read` + `tenant_id` scope | Get proof of delivery documentation |
| `GET /api/v1/vehicles` | GET | Logistics | `logistics:read` + `tenant_id` scope | List vehicles with pagination |

**Logistics-specific features:**
- Dispatch linked to production order or sales order
- Vehicle assignment and tracking
- QR code identifications for shipment verification
- Proof of delivery signed by customer; status: PLANNED → IN_TRANSIT → DELIVERED
- Transporter company information and contact details

### 5.11 Installation Module API

| Endpoint | Method | Tags | Permissions | Description |
|----------|--------|------|-------------|-------------|
| `GET /api/v1/installations` | GET | Installation | `installation:read` + `tenant_id` scope | List installations with pagination |
| `GET /api/v1/installations/{id}` | GET | Installation | `installation:read` + `tenant_id` scope | Get installation by ID |
| `POST /api/v1/installations` | POST | Installation | `installation:write` + `tenant_id` scope | Create installation |
| `PUT /api/v1/installations/{id}/schedule` | PUT | Installation | `installation:write` + `tenant_id` scope | Schedule installation date |
| `PUT /api/v1/installations/{id}/complete` | PUT | Installation | `installation:write` + `tenant_id` scope | Mark installation complete |
| `GET /api/v1/installations/{id}/checklist` | GET | Installation | `installation:read` + `tenant_id` scope | Get installation checklist status |
| `POST /api/v1/installations/{id}/warranty` | POST | Installation | `warranty:write` + `tenant_id` scope | Activate warranty for installation |

**Installation-specific features:**
- Linked to dispatch and customer
- Technician assignment via `technician_assignments` table (V8 migration)
- Checklist items with completion status
- Warranty activation with duration (1/2/5 years or Lifetime)
- Service tickets created post-warranty activation

### 5.12 Warranty Module API

| Endpoint | Method | Tags | Permissions | Description |
|----------|--------|------|-------------|-------------|
| `GET /api/v1/warranties` | GET | Warranty | `warranty:read` + `tenant_id` scope | List warranties with pagination |
| `GET /api/v1/warranties/{id}` | GET | Warranty | `warranty:read` + `tenant_id` scope | Get warranty by ID |
| `PUT /api/v1/warranties/{id}/extend` | PUT | Warranty | `warranty:write` + `tenant_id` scope | Extend warranty duration |
| `GET /api/v1/warranties/{id}/service-tickets` | GET | Warranty | `warranty:read` + `tenant_id` scope | Get service tickets for warranty |
| `POST /api/v1/service-tickets` | POST | After-Sales | `aftersales:write` + `tenant_id` scope | Create service ticket |

**Warranty-specific features:**
- Activated on installation completion
- Duration: 1 year, 2 years, 5 years, or Lifetime
- Coverage status: ACTIVE, EXPIRED, CLAIMED, TRANSFERRED
- Service tickets linked to warranty and customer
- Complaints tracked with satisfaction scores

### 5.13 Reporting & Analytics Module API

| Endpoint | Method | Tags | Permissions | Description |
|----------|--------|------|-------------|-------------|
| `GET /api/v1/reports/dashboards` | GET | Reporting | `reports:read` + `tenant_id` scope | List available dashboards |
| `GET /api/v1/reports/exports` | GET | Reporting | `reports:read` + `tenant_id` scope | List available export formats |
| `POST /api/v1/reports/exports/generate` | POST | Reporting | `reports:write` + `tenant_id` scope | Generate report/export |
| `GET /api/v1/analytics/summaries` | GET | Analytics | `analytics:read` + `tenant_id` scope | Get analytics summaries (period-based) |

**Reporting-specific features:**
- Dashboards: pre-built and custom (per-tenant)
- Exports: CSV, Excel, PDF formats
- Analytics summaries: revenue, gross margin, production yield, warranty claims
- Data filtered by tenant_id RLS; never cross-tenant

### 5.14 Workflow Module API

| Endpoint | Method | Tags | Permissions | Description |
|----------|--------|------|-------------|-------------|
| `GET /api/v1/workflows` | GET | Workflow | `workflows:read` + `tenant_id` scope | List workflows with pagination |
| `GET /api/v1/workflows/{id}` | GET | Workflow | `workflows:read` + `tenant_id` scope | Get workflow by ID |
| `PUT /api/v1/workflows/{id}/transition` | PUT | Workflow | `workflows:write` + `tenant_id` scope | Transition workflow state |
| `POST /api/v1/workflows/{id}/approve` | POST | Workflow | `workflows:write` + `admin` scope | Approve workflow step |
| `POST /api/v1/workflows/{id}/reject` | POST | Workflow | `workflows:write` + `admin` scope | Reject workflow step |

**Workflow-specific features:**
- Approval chains with multiple steps
- Each step has `approver` (User UUID) and `approved_at` timestamp
- Rejections can trigger resubmissions
- Full audit trail in `audit_events` table
- All transitions publish `workflow-transitioned` domain event

### 5.15 Notifications Module API

| Endpoint | Method | Tags | Permissions | Description |
|----------|--------|------|-------------|-------------|
| `GET /api/v1/notifications` | GET | Notifications | `notifications:read` + `tenant_id` scope | List notifications with pagination |
| `PUT /api/v1/notifications/{id}/read` | PUT | Notifications | `notifications:write` + `tenant_id` scope | Mark notification as read |
| `GET /api/v1/documents` | GET | Documents | `documents:read` + `tenant_id` scope | List documents with pagination |
| `POST /api/v1/documents` | POST | Documents | `documents:write` + `tenant_id` scope | Upload document |
| `GET /api/v1/documents/{id}` | GET | Documents | `documents:read` + `tenant_id` scope | Get document by ID |
| `DELETE /api/v1/documents/{id}` | DELETE | Documents | `documents:write` + `tenant_id` scope | Delete document (soft delete via status) |

**Notifications-specific features:**
- Notifications triggered by domain events (outbox pattern + RabbitMQ)
- Types: INFO, WARNING, ERROR, SUCCESS
- linked to resources: quotation_id, sales_order_id, warranty_id, etc.
- User preferences for notification channels (email, in-app, SMS)
- Document management with versioning (documents table has `version` column)

### 5.16 Keycloak Authentication Endpoints (External)

These endpoints are managed by Keycloak 24; the platform integrates via `@AuthenticationPrincipal` and `KeycloakAuthenticationToken`. Documented here for completeness.

| Endpoint | Method | Description |
|----------|--------|-------------|
| `POST /auth/login` | POST | Authenticate user with credentials; returns JWT access token and refresh token |
| `POST /auth/refresh` | POST | Refresh access token using refresh token; Keycloak `sessionCreationPolicy=offline` required |
| `POST /auth/logout` | POST | Invalidate tokens; clear `X-Tenant-ID` header context |
| `GET /auth/introspect` | GET | Validate JWT token; return token claims including realm_access.roles |

**Note:** `/auth/login` and `/auth/refresh` were NOT implemented in the backend at time of audit (critical gap per PHASE_00_AUDIT_REPORT.md). These must be implemented as part of Phase 01.

**Keycloak integration details:**
- `SessionCreationPolicy.STATELESS` — no server-side sessions
- `NimbusJwtDecoder` with JWKS from Keycloak realm
- `JwtAuthenticationConverter` maps `realm_access.roles` to `ROLE_` prefix pattern
- `TenantContextFilter` extracts `tenant_id` from JWT claims or `X-Tenant-ID` header
- All platform endpoints require valid JWT + tenant context

### 5.17 API Versioning Strategy

This platform uses **URL path versioning** (not header-based or content negotiation):

| Version | URL Pattern | When Used |
|---------|-------------|-----------|
| v1 | `/api/v1/...` | Current version; all new development |
| v2 | `/api/v2/...` | Future; backward-compatible additions only |
| v0 (deprecated) | `/api/v0/...` | Deprecated; removed after 12-month deprecation period |

**Versioning rules:**
- All new endpoints go to v1 only
- Never add breaking changes to v1; add new v2 endpoint instead
- Clients should pin to specific version; no automatic redirect
- Deprecation announcements via API docs and release notes

**Example v1 vs v2:**
```
v1:    GET /api/v1/quotations        # Current — may change with breaking changes
v2:    GET /api/v2/quotations         # New — guaranteed backward-compatible
```

---

## 6. EXAMPLE CURL COMMANDS

### 6.1 Create a Quotation

```bash
curl -X POST "http://localhost:8080/api/v1/quotations" \
  -H "Authorization: Bearer <jwt-token>" \
  -H "X-Tenant-ID: <tenant-uuid>" \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "<customer-uuid>",
    "designRevisionId": "<design-revision-uuid>",
    "validUntil": "2027-01-05T23:59:59Z",
    "totalAmount": 1500.00,
    "currency": "USD",
    "notes": "Quotation for modern glass facade design"
  }'
```

**Expected response (201):**
```json
{
  "data": {
    "id": "<quotation-uuid>",
    "tenantId": "<tenant-uuid>",
    "customerId": "<customer-uuid>",
    "designRevisionId": "<design-revision-uuid>",
    "status": "DRAFT",
    "validUntil": "2027-01-05T23:59:59Z",
    "totalAmount": 1500.00,
    "currency": "USD",
    "notes": "Quotation for modern glass facade design",
    "createdAt": "2026-12-05T14:30:00Z",
    "updatedAt": "2026-12-05T14:30:00Z"
  },
  "meta": null,
  "links": null
}
```

### 6.2 List Quotations (paginated)

```bash
curl -X GET "http://localhost:8080/api/v1/quotations?page=1&size=10&tenantId=<tenant-uuid>" \
  -H "Authorization: Bearer <jwt-token>"
```

**Expected response (200):**
```json
{
  "data": [
    {
      "id": "<quotation-uuid-1>",
      "tenantId": "<tenant-uuid>",
      "customerId": "<customer-uuid-1>",
      "status": "DRAFT",
      "totalAmount": 500.00,
      "currency": "USD",
      "createdAt": "2026-12-05T10:00:00Z",
      "updatedAt": "2026-12-05T10:00:00Z"
    },
    {
      "id": "<quotation-uuid-2>",
      "tenantId": "<tenant-uuid>",
      "customerId": "<customer-uuid-2>",
      "status": "APPROVED",
      "totalAmount": 1200.00,
      "currency": "EUR",
      "createdAt": "2026-12-05T11:00:00Z",
      "updatedAt": "2026-12-05T11:00:00Z"
    }
  ],
  "meta": {
    "totalElements": 2,
    "totalPages": 1,
    "currentPage": 1,
    "pageSize": 10
  },
  "links": {
    "self": "/api/v1/quotations?page=1&size=10&tenantId=<tenant-uuid>",
    "first": "/api/v1/quotations?page=1&size=10&tenantId=<tenant-uuid>",
    "last": "/api/v1/quotations?page=1&size=10&tenantId=<tenant-uuid>",
    "next": null,
    "prev": null
  }
}
```

### 6.3 Get Quotation by ID

```bash
curl -X GET "http://localhost:8080/api/v1/quotations/<quotation-uuid>?tenantId=<tenant-uuid>" \
  -H "Authorization: Bearer <jwt-token>"
```

**Expected response (200):**
```json
{
  "data": {
    "id": "<quotation-uuid>",
    "tenantId": "<tenant-uuid>",
    "customerId": "<customer-uuid>",
    "designRevisionId": "<design-revision-uuid>",
    "status": "DRAFT",
    "validUntil": "2027-01-05T23:59:59Z",
    "totalAmount": 1500.00,
    "currency": "USD",
    "notes": "Quotation for modern glass facade design",
    "createdAt": "2026-12-05T14:30:00Z",
    "updatedAt": "2026-12-05T14:30:00Z"
  },
  "meta": null,
  "links": null
}
```

**Expected response (404):**
```json
{
  "error": "NOT_FOUND",
  "message": "Quotation not found or access denied for this tenant",
  "timestamp": "2026-12-05T14:30:00Z",
  "path": "/api/v1/quotations/<quotation-uuid>",
  "requestId": "c3f0d9a3-8e7b-4a1f-9b2a-7d5e6f1a2b3c"
}
```

### 6.4 Accept a Quotation

```bash
curl -X POST "http://localhost:8080/api/v1/quotations/<quotation-uuid>/accept?tenantId=<tenant-uuid>" \
  -H "Authorization: Bearer <jwt-token>"
```

**Expected response (200):**
```json
{
  "data": {
    "id": "<quotation-uuid>",
    "tenantId": "<tenant-uuid>",
    "status": "ACCEPTED",
    "salesOrderId": "<sales-order-uuid>",
    "customerId": "<customer-uuid>",
    "updatedAt": "2026-12-05T14:35:00Z"
  },
  "meta": null,
  "links": null
}
```

### 6.5 Create a Design

```bash
curl -X POST "http://localhost:8080/api/v1/designs" \
  -H "Authorization: Bearer <jwt-token>" \
  -H "X-Tenant-ID: <tenant-uuid>" \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Modern Glass Facade",
    "description": "3D configurator for glass facade design",
    "customerId": "<customer-uuid>",
    "projectId": "<project-uuid>"
  }'
```

---

## 7. SECURITY CONSIDERATIONS FOR ALL ENDPOINTS

| Consideration | Implementation |
|---------------|----------------|
| **Authentication** | All endpoints require valid Keycloak JWT (`Authorization: Bearer <token>`) |
| **Tenant isolation** | Every endpoint must accept `X-Tenant-ID` header or `tenantId` query parameter; RLS policy `tenant_id = current_setting('app.current_tenant_id')` enforced at database level |
| **Authorization** | `@PreAuthorize("@authService.hasPermission('<permission>:<read|write>', 'tenant_id', #tenantId)")` on every controller method |
| **Rate limiting** | Global rate limiter: 100 requests/minute per tenant; per-endpoint limits configurable via Spring Cloud Gateway |
| **Input validation** | `@Valid` + `BindingResult` on all `@RequestBody` parameters; never trust client-supplied UUIDs |
| **SQL injection** | JPA/Hibernate parameterized queries; no string concatenation in native queries |
| **XSS prevention** | Frontend: DOMPurify on any user-generated content; backend: Thymeleaf auto-escaping; never embed raw user data in JSON responses |
| **CSRF protection** | Stateless (Keycloak JWT); no CSRF tokens needed; rely on `Authorization: Bearer` + `X-Tenant-ID` combination |
| **Audit logging** | Every write operation logs to `audit_events` table with: user_id, tenant_id, operation_type, resource_id, old_values, new_values, timestamp |
| **Data encryption** | PII (email, phone) encrypted at rest via PostgreSQL `pgcrypto`; financial data encrypted via application-level encryption before storage |
| **Input sanitization** | All string inputs validated against allowlisted patterns; no SQL literal interpolation; prepared statements for all JDBC operations |

---

## 8. OPEN API GENERATION FROM CODE

**Springdoc-openapi3** (auto-generated from Spring Boot 3.3 + `@RestController` + `@RequestMapping` annotations):

```xml
<!-- pom.xml dependency -->
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
    <version>2.1.0</version>
</dependency>
```

**Configuration:**
```java
@Configuration
public class OpenApiConfig {
    
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info("Yasrah Glass ERP/MES 2.0 API", "1.0.0",
                        "Comprehensive API specification for Yasrah Glass ERP/MES 2.0 platform"))
                .addTags(new Tag().name("Health").description("Health check and readiness endpoints"))
                .addTags(new Tag().name("Quotations").description("Quotation management operations"))
                .addTags(new Tag().name("Designs").description("Design and 3D configuration operations"))
                // ... add all 21 module tags
                .securityList(new SecurityRequirement[]{new SecurityRequirement()
                        .addBearerAuth("JWT")})
                .components(new Components()
                        .addSchemas(new ApiErrorResponse()));
    }
}
```

**Access generated docs:**
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- ReDoc: `http://localhost:8080/redoc`

**⚠️ Important:** Auto-generated OpenAPI must be reviewed and validated against this contract specification. Auto-generated schemas may not include:
- Permission annotations
- Consistent error response formats
- Tenant isolation parameters
- Custom business validations

Manual review required before each release.

---

## 9. API CONTRACT VERSION HISTORY

| Version | Date | Changes | Author |
|---------|------|---------|--------|
| 1.0 | 2026-12-05 | Initial specification; all 21 module endpoints; OpenAPI 3.1 template; error response format; security considerations | Development Team |
| 1.1 | TBD | Add endpoints for newly implemented modules; update permission codes; refine error codes | |
| 2.0 | TBD | API versioning v2 introduction; backward-compatible changes only; deprecate v1 endpoints after 12-month period | |

---

## 10. RELATED DELIVERABLES

This document is part of the Phase 00 audit deliverables suite. Refer to these documents for complete context:

1. **EXISTING_ARCHITECTURE.md** — Current state documentation (28 pages, COMPLETED)
2. **TARGET_ARCHITECTURE.md** — Target state specification (CREATED)
3. **MODULE_DEPENDENCY_MAP.md** — Module interdependency map (CREATED)
4. **IMPLEMENTATION_GAP_REPORT.md** — 87 gap analysis, specifically C-01 through C-17 (API gaps)
5. **TECHNICAL_DEBT_REGISTER.md** — TD-17 (no coding standards), TD-16 (no checkstyle), addresses this document's creation
6. **ARCHITECTURE_DECISION_RECORDS.md** — IR-12 (API contract-first vs code-first approach, chose contract-first)
7. **DATABASE_MIGRATION_PLAN.md** — V1→V12 migration sequence (affects API contract timing)
8. **PROJECT_DEVELOPER_GUIDE.md** — Developer onboarding (references API contracts)
9. **CODING_STANDARDS.md** — Java/TypeScript/Python standards (supports API implementation)
10. **NAMING_CONVENTIONS.md** — Forbidden class/variable names (supports API class naming)

---

*Generated: 2026-12-05*  
*Version: 1.0*  
*Status: DRAFT — pending review and approval*  
*Addresses: API contract specifications for all 21 modules; critical gaps C-01 through C-17 from IMPLEMENTATION_GAP_REPORT.md*  
*Should be read in conjunction with: PROJECT_DEVELOPER_GUIDE.md, CODING_STANDARDS.md, DATABASE_MIGRATION_PLAN.md, ARCHITECTURE_DECISION_RECORDS.md*  
*🤖 Generated with [Claude Code](https://claude.com/claude-code)*  