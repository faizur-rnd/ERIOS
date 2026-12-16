# Phase 00 Multi-Store Verification Report

## Status: NOT APPROVED — isolation unverified

The source contains tenant/store assignment entities and a store-context service. Prior review found that store authorization lookups do not consistently constrain by tenant, store ownership is not explicitly compared to the selected tenant, and context switching primarily updates store identifiers rather than the full region/country/legal-entity context. A client-selected store header is only a selector and must be revalidated on every request.

The existing schema has single-tenant `User.tenant`; no Java membership entity was found although a tenant-membership table exists. Single versus multi-tenant membership is an owner decision. Until then, broad multi-membership behavior must not be inferred.

No cross-tenant, assigned-store, unassigned-store, context-switch, cleanup, async, or one-connection pool tests were executed. AI transfer visibility must validate both source and target stores or require an explicit approved cross-store permission. Store-to-region/country/legal-entity relationships and the full table scope matrix still need verification.
