# Security Policy

## Reporting a Vulnerability

If you discover a security vulnerability in this platform, please report it
responsibly. **Do not open a public GitHub issue.**

Instead, email the maintainers with:

- A description of the vulnerability
- Steps to reproduce the issue
- Affected components/modules
- Any known impact or exploit scenarios

You should receive an acknowledgement within 3 business days. We will work
with you to understand and address the issue before any public disclosure.

## Supported Versions

Security fixes are applied to the latest version of `main` only.

## Security Architecture

This platform implements defence-in-depth:

- **Authentication**: Keycloak OIDC with short-lived JWTs
- **Authorization**: Multi-layer RBAC with PostgreSQL Row-Level Security (RLS)
- **Tenant isolation**: Every query is scoped by tenant context enforced at
  the database layer, not only in application code
- **Secrets**: Never committed to the repository; all configuration is
  injected via environment variables (`.env` files are gitignored)
- **Audit**: Security-relevant events are recorded in tamper-evident audit
  tables with tenant and correlation context
- **AI guardrails**: AI services cannot modify permissions, roles, or
  tenant security configuration

## Dependency Scanning

The backend build includes the OWASP Dependency-Check Maven plugin
(`mvn dependency-check:check`). Frontend and Python dependencies should be
kept current via Dependabot alerts.
