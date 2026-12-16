# COLOUR SYSTEM AUDIT

## Findings

- The corporate site has isolated `[data-theme="corporate"]` tokens and light/dark Tailwind mappings.
- The admin app is isolated through `[data-theme="admin"]`.
- The corporate token file and live component classes now use the approved gold and charcoal values.
- Previous drift existed in the corporate palette display: `#686868` and `#485563`; both now use `#6B6B6B` and `#4B5563`.
- Admin analytics used purple and green chart colours unrelated to the approved chart series.
- The tenant settings mock used an information blue accent unrelated to admin brand meaning.
- The admin layout previously lacked a real navigation map and theme toggle.

## Remaining validation

- The admin app has existing unrelated TypeScript failures across settings, stores, and suppliers.
- ShopMart has no active application route identified in the current frontend source; its shared token files remain isolated.
