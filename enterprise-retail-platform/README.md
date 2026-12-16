# Enterprise Retail Intelligence Platform

[![CI](https://img.shields.io/badge/CI-GitHub_Actions-blue)](.github/workflows/ci.yml)
[![Java](https://img.shields.io/badge/Java-21-orange)](backend/retail-platform/pom.xml)
[![Next.js](https://img.shields.io/badge/Next.js-15-black)](frontend/)
[![License](https://img.shields.io/badge/License-Proprietary-red)](LICENSE)

A multi-tenant, multi-company, multi-country, multi-store enterprise retail
intelligence platform. It sits above existing ERP, POS, inventory, procurement
and warehouse systems, connecting their data and adding analytics, AI
assistance, forecasting and controlled operational workflows.

## Architecture

The platform follows a **modular Java monolith plus independently deployable
AI services** architecture:

- **Frontend**: Next.js 15 with React 18, TypeScript, Tailwind CSS
- **Backend**: Spring Boot 3.3 with Java 21
- **AI Service**: Python FastAPI with OpenAI, pgvector, Redis
- **Database**: PostgreSQL 15 with pgvector for vector search
- **Cache / Messaging**: Redis 7 and RabbitMQ 3
- **Object Storage**: S3-compatible (Cloudflare R2 or any S3 provider)
- **Identity**: Keycloak 24 (OIDC)
- **Metrics**: Prometheus via Spring Actuator / Micrometer

## Project Structure

```
enterprise-retail-platform/
├── frontend/
│   ├── corporate-website/     # Public corporate site with CMS (port 3001)
│   │   └── src/app/admin/     # CMS admin interface, page builder
│   ├── shopmart/              # Storefront demo (port 3002)
│   └── shared/                # Shared design system, permissions, API client
│
├── backend/
│   └── retail-platform/       # Spring Boot application
│       └── src/main/java/com/retail/platform/
│           ├── tenancy/       # Tenant isolation (RLS, context)
│           ├── organization/  # Countries, entities, regions, stores
│           ├── catalog/       # Products, categories, brands
│           ├── inventory/     # Stock, transfers, counts
│           ├── procurement/   # Suppliers, purchase orders
│           ├── identity/      # Users, roles, permissions
│           └── security/      # OAuth2, audit, authorization
│
├── ai-service/
│   └── app/                   # FastAPI service (ingestion, retrieval,
│                              # forecasting, agents, audit)
│
├── infrastructure/
│   └── docker/                # Docker Compose, Dockerfiles, Keycloak realm
│
├── tests/
│   └── e2e/                   # Playwright end-to-end tests
│
├── documentation/             # Architecture, design docs, reports
├── .github/workflows/ci.yml   # CI pipeline
└── README.md
```

## Technology Stack

| Layer | Technology |
|-------|-----------|
| Frontend | Next.js 15, React 18, TypeScript, Tailwind CSS |
| UI | Radix UI, shadcn-style components |
| Backend | Java 21, Spring Boot 3.3, Spring Security, Spring Data JPA |
| Database | PostgreSQL 15, pgvector for vector search |
| Vector Search | pgvector, hybrid search (vector + keyword) |
| AI Service | Python 3.11+, FastAPI, OpenAI SDK |
| Cache | Redis 7 |
| Messaging | RabbitMQ 3 |
| Identity | Keycloak 24 (OIDC) |
| Object Storage | S3-compatible API |
| Metrics | Prometheus (Actuator / Micrometer) |
| Deployment | Docker, Docker Compose |
| Testing | JUnit 5, Testcontainers, Jest, Playwright, pytest |

## Key Features

- **Multi-tenant isolation** via PostgreSQL Row-Level Security (RLS) and tenant context
- **Enterprise hierarchy**: Platform → Tenant → Country → Legal Entity → Region → Store
- **Country configuration**: Saudi Arabia, UAE, Qatar, Kuwait, Bahrain, Oman with currency, timezone, language, tax
- **AI-powered**: RAG knowledge retrieval, conversational assistant, demand forecasting
- **Controlled AI**: Guardrails on actions — AI cannot modify permissions or tenant security
- **Full audit trail**: All business operations logged with tenant and correlation context
- **Document management**: PDF/DOCX/Excel/Image ingestion with OCR and embedding
- **Multi-currency, multi-tax**: Per-country configuration with automatic tax calculation
- **Role-based access control**: Granular permissions per tenant, store, department

## Getting Started

### Prerequisites

- Docker and Docker Compose
- Java 21 JDK and Maven 3.9+
- Python 3.11+
- Node.js 20+
- OpenAI API key (optional — enables AI features)

### 1. Configure secrets

```bash
cp .env.example .env
# edit .env and replace every "change-me" value
# generate secrets with: openssl rand -hex 32
```

### 2. Start infrastructure

```bash
docker compose --env-file .env -f infrastructure/docker/docker-compose.yml up -d
```

This starts PostgreSQL (5435), Redis, RabbitMQ, Keycloak (8081) and pgAdmin.
Database roles and extensions are initialized automatically from
`infrastructure/docker/init-sql/`.

### 3. Start the backend

```bash
cd backend/retail-platform
mvn spring-boot:run
```

Flyway applies all migrations on first boot. API is served on `http://localhost:8080`.

### 4. Start the AI service (optional)

```bash
cd ai-service/app
python -m venv .venv && source .venv/bin/activate
pip install -e '.[dev]'
uvicorn app.main:app --reload --port 8001
```

### 5. Start the frontend

```bash
cd frontend/corporate-website
npm install
npm run dev
```

- Corporate website with CMS: <http://localhost:3001>
- Storefront demo: `cd frontend/shopmart && npm run dev` → <http://localhost:3002>

### 6. Sign in

Access Keycloak at <http://localhost:8081> (credentials from `.env`) to
create realms, users and clients, then log in to the corporate website at
<http://localhost:3001>. The CMS admin interface is available at `/admin`.

## Development

Common tasks are orchestrated from the repository root:

```bash
npm run install:all     # install all frontend dependencies
npm run lint            # lint all frontend packages
npm run type-check      # TypeScript checks across packages
npm run test            # unit tests (Jest)
npm run build           # build all frontend packages
npm run backend:test    # Maven test suite
npm run e2e             # Playwright end-to-end tests
```

See [CONTRIBUTING.md](CONTRIBUTING.md) for the full workflow and PR checklist.

## Testing

| Suite | Location | Command |
|-------|----------|---------|
| Backend unit/integration | `backend/retail-platform/src/test` | `mvn -B test` |
| Frontend unit | `frontend/*/src/__tests__` | `npm test` |
| E2E | `tests/e2e/tests` | `npm run e2e` |
| AI service | `ai-service/app/tests` | `pytest` |

## Documentation

- [`documentation/`](documentation/) — architecture, design and product docs
- [`documentation/reports/`](documentation/reports/) — phase verification reports
- [`documentation/design/`](documentation/design/) — design system audits
- [`SECURITY.md`](SECURITY.md) — vulnerability reporting and security architecture
- [`CONTRIBUTING.md`](CONTRIBUTING.md) — development workflow

## License

Proprietary — all rights reserved. See [LICENSE](LICENSE).
