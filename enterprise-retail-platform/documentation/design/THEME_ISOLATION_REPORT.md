# THEME ISOLATION REPORT

The three visual systems are isolated by application-level `data-theme` selectors:

- Corporate: `data-theme="corporate"`
- Admin: `data-theme="admin"`
- ShopMart: `data-theme="shopmart"`

Each application imports only its own design-system index. The corporate and admin theme values remain separate from Tailwind semantic variables.
