# Competitive Capability Matrix

Status: DRAFT FOR OWNER REVIEW
Caveat: This matrix compares capability *categories*, not vendor-specific claims. No "unique to us" claim is made without verified evidence. Public vendor capabilities should be validated before external use.

## 1. Competitor categories

- Traditional e-commerce platforms (e.g., Shopify, WooCommerce)
- Multi-store / franchise commerce (e.g., BigCommerce multi-storefront, Magento)
- Enterprise commerce suites (e.g., Adobe Commerce, Salesforce Commerce Cloud)
- Headless commerce (e.g., commercetools, Shopify Hydrogen)
- Identity management (e.g., Keycloak, Auth0/Okta, Microsoft Entra ID)
- AI-assisted commerce / retail analytics (e.g., Algolia, Bloomreach, Rebuy)
- Retail operations / analytics (e.g., ERP/POS suites)

## 2. Capability comparison

| Capability | Typical market approach | Our proposed approach | Customer benefit | Evidence required |
|---|---|---|---|---|
| Identity ownership | Vendor-hosted IdP or SSO add-on | Provider-agnostic contract; Keycloak first; native later | Keep existing IdP, avoid lock-in | `IDENTITY_PROVIDER_ABSTRACTION.md`; adapter tests |
| Multi-store governance | Separate storefronts/stores with shared admin | One RBAC model with scoped corporate/store views | Consolidated control, fewer tools | `MULTI_STORE_INTELLIGENCE_DESIGN.md`; scope tests |
| Corporate CMS | Separate marketing CMS | Integrated corporate CMS + store profiles | Brand consistency | CMS tenantization |
| Admin intelligence | Prebuilt dashboards | Grounded metrics with freshness + traceability | Trustworthy decisions | Metric definitions |
| AI copilot | Generic chat assistant | Authorized, tool-grounded, confirm-before-mutate | Safe assistance | Guardrails + audit |
| Semantic product search | Vector search add-on | pgvector within existing Postgres | Lower infra footprint | pgvector implementation |
| Deployment | SaaS-first | Self-host / customer cloud | Data residency | K8s/Helm |
| Multilingual | Add-on localization | Native EN/AR + RTL | Regional fit | Existing locale tests |

## 3. Where we are NOT differentiated (today)

- No transactional commerce engine → not competitive with commerce platforms until M-01 delivered.
- AI is scaffold/mock → no credible AI differentiation yet.
- No deployment artifacts → not enterprise-deployable yet.

## 4. Honest competitive position

Today: a credible **corporate CMS + identity/RBAC foundation**, not a commerce platform. The differentiation strategy depends on delivering the identity abstraction and multi-store intelligence before making commercial claims.

## 5. Validation plan

1. Confirm target customer segments and their must-have capabilities.
2. Obtain current public capability evidence for 3–5 named competitors.
3. Re-score this matrix after Stage B–D delivery.
