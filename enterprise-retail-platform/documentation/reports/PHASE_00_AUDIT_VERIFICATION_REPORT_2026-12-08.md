# Audit Verification Report ? 2026-12-08

## Change and evidence

The ORM audit JSON column is `event_metadata`; previous service code constructed `AuditEvent(metadata=...)`, queued `event.metadata`, and API responses read `result.metadata`. These accesses could populate a transient Python attribute rather than the mapped database column. The service, queue retry reconstruction, audit response mapping, and list response mapping now use `event_metadata`. A unit assertion verifies metadata is attached to the mapped attribute.

The audit router also imported `app.api.dependencies`, which does not exist. It now imports the authentication dependencies from `app.core.auth`.

Command: `python -m pytest -q` from `ai-service/app` ? exit 0; 30 passed, 0 failed, 380 warnings. This includes the audit unit suite and API authentication tests.

## Not demonstrated

No real audit row insert/read/retry was run against PostgreSQL. Durable audit semantics, queue behavior under database outage, and the selected failure policy remain unverified. The audit endpoint still contains a TODO for platform-admin authorization on global failure policies.
