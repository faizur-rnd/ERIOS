# Corporate Website and Frontend Verification ? 2026-12-08

- Corporate website Jest: `npm test -- --runInBand` from `frontend/corporate-website` ? exit 0; 1 suite, 5 tests passed.
- Corporate website type check: `npm run type-check` ? exit 0.
- Web app type check: `npm run type-check` ? exit 0.
- Corporate website production build: `npm run build` ? exit 0; Next.js 15.5.29; emits existing `<img>` optimization warnings.
- Web app production build: `npm run build` ? exit 0; Next.js 15.5.29.

These commands verify compilation, type checks, and the five corporate helper tests. They do not establish API integration, authentication lifecycle, tenant/store context propagation, permission-aware navigation, cross-platform contracts, or browser E2E behavior. The web-app Jest tests, API contract tests, and E2E suites were not run.
