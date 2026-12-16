# Approved Design Tokens

This document records the officially approved colour tokens for all three design systems. These values are LOCKED and must not be changed.

---

## SYSTEM A — CORPORATE WEBSITE

**Identity:** Premium Charcoal, Champagne Gold and White
**Theme Attribute:** `data-theme="corporate"`

### Core Brand Colours

| Token | HEX | HSL | Usage |
|-------|-----|-----|-------|
| `--corp-primary` | `#1F1F1F` | `0 0% 12%` | Primary brand colour, headings, primary buttons text |
| `--corp-secondary` | `#6B6B6B` | `0 0% 42%` | Secondary text, borders, disabled states |
| `--corp-gold` | `#D4AF37` | `45 64% 52%` | Primary accent, CTA buttons, highlights |
| `--corp-gold-hover` | `#B7951E` | `45 64% 42%` | Button hover state |
| `--corp-gold-active` | `#BA6D0F` | `35 64% 35%` | Button active/pressed state |
| `--corp-gold-light` | `#E8D48A` | `45 64% 72%` | Subtle gold accents, borders |

### Light Mode Surfaces

| Token | HEX | HSL | Usage |
|-------|-----|-----|-------|
| `--corp-background` | `#FAFAFA` | `0 0% 98%` | Main page background (65% target) |
| `--corp-surface` | `#FFFFFF` | `0 0% 100%` | Card surfaces, elevated elements |
| `--corp-heading` | `#1F1F1F` | `0 0% 12%` | Main headings |
| `--corp-body` | `#4B5563` | `215 14% 34%` | Body text |
| `--corp-border` | `#E5E7EB` | `220 13% 91%` | Borders, dividers |

### Dark Mode Surfaces

| Token | HEX | HSL | Usage |
|-------|-----|-----|-------|
| `--corp-dark-background` | `#171717` | `0 0% 9%` | Main page background |
| `--corp-dark-surface` | `#222222` | `0 0% 14%` | Card surfaces |
| `--corp-dark-elevated` | `#2D2D2D` | `0 0% 18%` | Elevated surfaces, modals |
| `--corp-dark-border` | `#3D3D3D` | `0 0% 23%` | Borders, dividers |
| `--corp-on-dark` | `#FFFFFF` | `0 0% 100%` | Text on dark backgrounds |

### Semantic Status Colours

| Token | HEX | HSL | Usage |
|-------|-----|-----|-------|
| `--corp-success` | `#10B981` | `142 71% 45%` | Success states, positive indicators |
| `--corp-warning` | `#F59E0B` | `38 92% 50%` | Warning states, attention needed |
| `--corp-error` | `#EF4444` | `0 84% 60%` | Error states, destructive actions |
| `--corp-information` | `#3B82F6` | `221 83% 53%` | Information indicators only (NOT dominant brand) |

### Focus
| Token | HEX | HSL |
|-------|-----|-----|
| `--focus-color` | `#B7951E` | `45 64% 42%` |

### Button Specifications

| Variant | Background | Hover | Active | Text |
|---------|------------|-------|--------|------|
| Primary (Gold) | `#D4AF37` | `#B7951E` | `#BA6D0F` | `#1F1F1F` |
| Secondary (Charcoal) | `#1F1F1F` | `#333333` | `#000000` | `#FFFFFF` |
| Outline | Transparent | `#FAFAFA` | `#F0F0F0` | `#1F1F1F` |

### Colour Distribution Target (Visual)

- **65%** White and light neutral backgrounds (`#FAFAFA`, `#FFFFFF`)
- **20%** Charcoal and dark neutral surfaces (`#1F1F1F`, `#222222`)
- **10%** Supporting grey typography and borders (`#6B6B6B`, `#4B5563`, `#E5E7EB`)
- **5%** Champagne gold accents (`#D4AF37`)

### Gold Application Rules

**DO apply gold to:**
- Primary CTA buttons
- Important highlights
- Small decorative details
- Premium section accents
- Selected navigation indicators

**DO NOT:**
- Turn every section gold
- Use gold as main page background
- Replace approved palette with emerald
- Introduce unnecessary purple, blue, or mint green
- Change corporate brand identity

---

## SYSTEM B — SHOPMART E-COMMERCE

**Identity:** Multicolour Commercial and Customer Experience
**Theme Attribute:** `data-theme="shopmart"`

### Core Brand Colours

| Token | HEX | HSL | Purpose |
|-------|-----|-----|---------|
| `--shop-primary` | `#E85D55` | `4 76% 62%` | Main brand, shopping CTAs (Coral) |
| `--shop-primary-hover` | `#D94C45` | `4 76% 56%` | Primary button hover |
| `--shop-primary-active` | `#BF403A` | `4 76% 49%` | Primary button active |
| `--shop-secondary` | `#72558D` | `272 23% 44%` | Secondary actions (Plum) |
| `--shop-secondary-hover` | `#604477` | `272 23% 37%` | Secondary button hover |
| `--shop-secondary-active` | `#503866` | `272 23% 31%` | Secondary button active |
| `--shop-tangerine` | `#F28C38` | `24 87% 58%` | Promotions (Orange) |
| `--shop-sunshine` | `#F2C14E` | `45 87% 62%` | Offers and highlights (Yellow) |
| `--shop-leaf` | `#669B69` | `121 21% 50%` | Positive actions (Green) |
| `--shop-berry` | `#A85D83` | `316 32% 51%` | Lifestyle/category accents (Berry) |

### Light Mode Surfaces

| Token | HEX | HSL | Usage |
|-------|-----|-----|-------|
| `--shop-background` | `#FFF9F5` | `30 100% 98%` | Main page background |
| `--shop-surface` | `#FFFFFF` | `0 0% 100%` | Card surfaces |
| `--shop-secondary-surface` | `#F7F0EB` | `24 33% 95%` | Secondary surfaces |
| `--shop-heading` | `#282321` | `15 9% 14%` | Main headings |
| `--shop-body` | `#655C57` | `19 8% 37%` | Body text |
| `--shop-muted` | `#91857E` | `19 8% 53%` | Muted text |
| `--shop-border` | `#EAE0DA` | `24 22% 89%` | Borders, dividers |

### Dark Mode Surfaces

| Token | HEX | HSL | Usage |
|-------|-----|-----|-------|
| `--shop-background` | `#201B1B` | `0 8% 12%` | Main page background |
| `--shop-surface` | `#2B2423` | `12 10% 16%` | Card surfaces |
| `--shop-elevated` | `#362D2B` | `12 10% 19%` | Elevated surfaces |
| `--shop-heading` | `#FFF6F1` | `20 100% 97%` | Main headings |
| `--shop-body` | `#D1C2BB` | `20 15% 70%` | Body text |
| `--shop-muted` | `#A89992` | `15 15% 70%` | Muted text |
| `--shop-border` | `#493B37` | `12 10% 26%` | Borders, dividers |

### Dark Mode Buttons

| Token | HEX | HSL | Usage |
|-------|-----|-----|-------|
| `--shop-primary` | `#E85D55` | `4 76% 62%` | Primary button |
| `--shop-secondary` | `#A68AC0` | `272 23% 71%` | Secondary button |
| `--shop-tangerine` | `#F2A052` | `29 84% 63%` | Promotional button |

### Category Colours

| Category | Token | HEX | HSL |
|----------|-------|-----|-----|
| Fashion | `--category-fashion` | `#E85D55` | `4 76% 62%` |
| Electronics | `--category-electronics` | `#F28C38` | `24 87% 58%` |
| Home & Living | `--category-home` | `#F2C14E` | `45 87% 62%` |
| Lifestyle | `--category-lifestyle` | `#669B69` | `121 21% 50%` |
| Specialty | `--category-specialty` | `#72558D` | `272 23% 44%` |
| Beauty & Personal Care | `--category-beauty` | `#A85D83` | `316 32% 51%` |

### Promotional Colours

| Promotion | Token | HEX | HSL |
|-----------|-------|-----|-----|
| Sale | `--promo-sale` | `#C9473E` | `4 76% 51%` |
| Limited-Time Offers | `--promo-limited` | `#E58B27` | `24 87% 52%` |
| Discount Badges | `--promo-discount` | `#A85D83` | `316 32% 51%` |
| Free Delivery | `--promo-delivery` | `#477D50` | `121 21% 39%` |
| New Arrivals | `--promo-new` | `#72558D` | `272 23% 44%` |
| Best Sellers | `--promo-bestseller` | `#B88A27` | `45 58% 44%` |

### Status Colours

| Token | HEX | HSL | Usage |
|-------|-----|-----|-------|
| `--shop-success` | `#477D50` | `121 21% 39%` | Success/positive actions |

### Button Specifications

| Variant | Default | Hover | Active |
|---------|---------|-------|--------|
| Shop Now (Primary) | `#E85D55` | `#D94C45` | `#BF403A` |
| Secondary | `#72558D` | `#604477` | `#503866` |
| Promotional | `#F28C38` | `#DE7626` | `#C9661F` |
| Success | `#477D50` | `#396B43` | `#305B39` |

### Colour Distribution Target (Visual)

- **65%** Neutral backgrounds and surfaces (`#FFF9F5`, `#FFFFFF`, `#F7F0EB`)
- **15%** Primary Coral (`#E85D55`)
- **8%** Secondary Plum (`#72558D`)
- **12%** Combined supporting accents (distributed across Orange, Yellow, Green, Berry)

**Application Rules:**
- Coral establishes primary commercial identity
- Plum establishes secondary actions
- Orange/Yellow emphasize offers and promotions
- Green communicates positive shopping actions
- Berry supports lifestyle/category elements
- Neutral surfaces maintain readability
- Do NOT display all six colours with equal prominence

### Multi-Storefront Support

Store themes must be configurable per storefront. Example configurations:

| Store | Primary | Secondary | Accent |
|-------|---------|-----------|--------|
| Store A | Coral | Orange | Yellow |
| Store B | Forest Green | Cream | Sand |
| Store C | Muted Clay | Beige | Espresso |

Shared commerce components must inherit active storefront's theme.

---

## SYSTEM C — ADMIN CONSOLE

**Identity:** Graphite and Multicolour Enterprise
**Theme Attribute:** `data-theme="admin"`

### Core Brand Colours

| Token | HEX | HSL | Purpose |
|-------|-----|-----|---------|
| `--admin-primary` | `#343A40` | `210 10% 23%` | Primary foundation (Graphite) |
| `--admin-secondary` | `#697586` | `210 12% 47%` | Supporting UI (Slate) |
| `--admin-amber` | `#D99A32` | `45 17% 62%` | Highlights (Amber) |
| `--admin-terracotta` | `#C76B50` | `14 37% 55%` | Operations (Terracotta) |
| `--admin-sage` | `#66866A` | `121 14% 47%` | Business activity (Sage) |
| `--admin-plum` | `#80658F` | `270 17% 48%` | Analytics (Plum) |
| `--admin-rose` | `#B96879` | `343 36% 57%` | Customer indicators (Rose) |
| `--admin-olive` | `#899052` | `66 14% 44%` | Inventory (Olive) |
| `--admin-stone` | `#A49A8C` | `36 14% 59%` | Neutral supporting (Stone) |

### Light Mode Surfaces

| Token | HEX | HSL | Usage |
|-------|-----|-----|-------|
| `--admin-background` | `#F4F5F3` | `0 0% 96%` | Main page background |
| `--admin-surface` | `#FFFFFF` | `0 0% 100%` | Card surfaces |
| `--admin-secondary-surface` | `#ECEFEB` | `100 9% 93%` | Secondary surfaces |
| `--admin-sidebar` | `#343A40` | `210 10% 23%` | Sidebar background |
| `--admin-sidebar-text` | `#E7E9EC` | `210 13% 92%` | Sidebar text |
| `--admin-heading` | `#252B31` | `210 13% 17%` | Main headings |
| `--admin-body` | `#59636D` | `210 8% 39%` | Body text |
| `--admin-muted` | `#84909A` | `210 8% 56%` | Muted text |
| `--admin-border` | `#DCE1DD` | `0 0% 87%` | Borders, dividers |
| `--admin-focus` | `#80658F` | `270 17% 48%` | Focus rings |

### Dark Mode Surfaces

| Token | HEX | HSL | Usage |
|-------|-----|-----|-------|
| `--admin-background` | `#191E23` | `0 0% 11%` | Main page background |
| `--admin-sidebar` | `#151A1F` | `0 0% 10%` | Sidebar background |
| `--admin-surface` | `#242B31` | `0 0% 14%` | Card surfaces |
| `--admin-elevated-surface` | `#2D353C` | `0 0% 17%` | Elevated surfaces |
| `--admin-table-header` | `#303A42` | `0 0% 19%` | Table headers |
| `--admin-heading` | `#F0F2F3` | `200 9% 92%` | Main headings |
| `--admin-body` | `#C1C9CE` | `200 9% 78%` | Body text |
| `--admin-muted` | `#8F9BA3` | `202 9% 63%` | Muted text |
| `--admin-border` | `#3A444C` | `0 0% 27%` | Borders, dividers |
| `--admin-primary-action` | `#9AA8B5` | `210 10% 65%` | Primary actions |
| `--admin-focus` | `#B59BC6` | `270 17% 69%` | Focus rings |

### Module Identity Colours

| Module | Token | HEX | HSL | Application |
|--------|-------|-----|-----|-------------|
| Dashboard | `--module-dashboard` | `#343A40` | `210 10% 23%` | Module icon, nav marker, section identifier |
| Products | `--module-catalogue` | `#899052` | `66 14% 44%` | Module icon, nav marker, section identifier |
| Orders | `--module-orders` | `#C76B50` | `14 37% 55%` | Module icon, nav marker, section identifier |
| Customers | `--module-customers` | `#80658F` | `270 17% 48%` | Module icon, nav marker, section identifier |
| Inventory | `--module-inventory` | `#66866A` | `121 14% 47%` | Module icon, nav marker, section identifier |
| Finance | `--module-finance` | `#D99A32` | `45 17% 62%` | Module icon, nav marker, section identifier |
| Analytics | `--module-analytics` | `#697586` | `210 12% 47%` | Module icon, nav marker, section identifier |
| Marketing | `--module-marketing` | `#B96879` | `343 36% 57%` | Module icon, nav marker, section identifier |
| Settings | `--module-settings` | `#A49A8C` | `36 14% 59%` | Module icon, nav marker, section identifier |

**Module Colour Application:**
- Module icons
- Navigation markers
- Subtle icon backgrounds
- Section identifiers
- Selected navigation indicators
- Relevant chart accents

**DO NOT:**
- Make entire dashboard background colourful
- Give every card a solid coloured background
- Admin interface must remain professional and information-focused

### Status System Colours

| Token | HEX | HSL | Usage |
|-------|-----|-----|-------|
| `--status-success` | `#34845B` | `142 42% 37%` | Success states |
| `--status-warning` | `#C38A28` | `45 58% 46%` | Warning states |
| `--status-error` | `#C34D45` | `4 58% 52%` | Error states |
| `--status-information` | `#607D91` | `210 20% 47%` | Information states |
| `--status-neutral` | `#75808A` | `210 10% 50%` | Neutral states |

### Analytics Chart Colours (Light Mode)

| Data Series | Token | HEX | HSL |
|-------------|-------|-----|-----|
| Revenue | `--chart-revenue` | `#C76B50` | `14 37% 55%` |
| Orders | `--chart-orders` | `#66866A` | `121 14% 47%` |
| Customers | `--chart-customers` | `#80658F` | `270 17% 48%` |
| Inventory | `--chart-inventory` | `#D99A32` | `45 17% 62%` |
| Returns | `--chart-returns` | `#B96879` | `343 36% 57%` |
| Traffic | `--chart-traffic` | `#697586` | `210 12% 47%` |
| Profit | `--chart-profit` | `#899052` | `66 14% 44%` |

### Analytics Chart Colours (Dark Mode)

| Data Series | Token | HEX | HSL |
|-------------|-------|-----|-----|
| Revenue | `--chart-revenue` | `#E08A70` | `14 37% 66%` |
| Orders | `--chart-orders` | `#88AD8C` | `121 14% 60%` |
| Customers | `--chart-customers` | `#B59BC6` | `270 17% 69%` |
| Inventory | `--chart-inventory` | `#F0B84D` | `45 17% 62%` |
| Returns | `--chart-returns` | `#D88C9B` | `343 36% 69%` |
| Traffic | `--chart-traffic` | `#98A7BA` | `210 12% 60%` |
| Profit | `--chart-profit` | `#ADB579` | `66 14% 59%` |

**Chart Colour Rules:**
- Same data series MUST retain same colour across all charts, dashboards, reports
- Create appropriate light/dark variants preserving meaning
- Information blue restricted to semantic indicators only

### Colour Distribution Target (Visual)

- **80%** Neutral foundations, backgrounds, surfaces, typography
- **15%** Module identity accents
- **5%** Semantic status indicators and special highlights

---

## CROSS-SYSTEM RULES

### Strict Colour Isolation

1. **Three independent design-token systems** - separate CSS variables per system
2. **Scoped selectors** - each system uses its own `data-theme` attribute
3. **No leakage** - Corporate theme never leaks into ShopMart; ShopMart never leaks into Admin; Admin never overrides Corporate
4. **Semantic tokens** - use purpose-named variables, not raw hex values in components

### Accessibility (WCAG 2.2 AA)

| Text Size | Minimum Contrast |
|-----------|------------------|
| Normal text | 4.5:1 |
| Large text (≥18pt or ≥14pt bold) | 3:1 |
| UI boundaries & graphical controls | 3:1 |

**If approved combination fails:**
- Do NOT change official HEX token
- Create accessible foreground/supporting variant
- Document variant usage

**Never rely on colour alone for:**
- Order/payment/inventory status
- Form validation
- Error messages
- Analytics interpretation

### Tailwind CSS Integration

**Semantic utility classes to create:**

```css
/* Corporate */
.bg-corp-app { background-color: var(--corp-background); }
.bg-corp-surface { background-color: var(--corp-surface); }
.bg-corp-elevated { background-color: var(--corp-dark-elevated); }
.text-corp-heading { color: var(--corp-heading); }
.text-corp-body { color: var(--corp-body); }
.text-corp-muted { color: var(--corp-secondary); }
.border-corp-default { border-color: var(--corp-border); }
.bg-corp-brand-primary { background-color: var(--corp-primary); }
.text-corp-brand-primary { color: var(--corp-primary); }
.bg-corp-brand-accent { background-color: var(--corp-gold); }
.bg-corp-status-success { background-color: var(--corp-success); }
.bg-corp-status-warning { background-color: var(--corp-warning); }
.bg-corp-status-error { background-color: var(--corp-error); }

/* ShopMart */
.bg-shop-app { background-color: var(--shop-background); }
.bg-shop-surface { background-color: var(--shop-surface); }
.bg-shop-elevated { background-color: var(--shop-secondary-surface); }
.text-shop-heading { color: var(--shop-heading); }
.text-shop-body { color: var(--shop-body); }
.text-shop-muted { color: var(--shop-muted); }
.border-shop-default { border-color: var(--shop-border); }
.bg-shop-brand-primary { background-color: var(--shop-primary); }
.text-shop-brand-primary { color: var(--shop-primary); }
.bg-shop-brand-secondary { background-color: var(--shop-secondary); }
.bg-shop-status-success { background-color: var(--shop-success); }
.bg-shop-status-warning { background-color: var(--shop-warning); }
.bg-shop-status-error { background-color: var(--shop-error); }

/* Admin */
.bg-admin-app { background-color: var(--admin-background); }
.bg-admin-surface { background-color: var(--admin-surface); }
.bg-admin-elevated { background-color: var(--admin-elevated-surface); }
.bg-admin-sidebar { background-color: var(--admin-sidebar); }
.text-admin-heading { color: var(--admin-heading); }
.text-admin-body { color: var(--admin-body); }
.text-admin-muted { color: var(--admin-muted); }
.border-admin-default { border-color: var(--admin-border); }
.bg-admin-brand-primary { background-color: var(--admin-primary); }
.text-admin-brand-primary { color: var(--admin-primary); }
.bg-admin-brand-accent { background-color: var(--admin-amber); }
.bg-admin-status-success { background-color: var(--status-success); }
.bg-admin-status-warning { background-color: var(--status-warning); }
.bg-admin-status-error { background-color: var(--status-error); }
.bg-admin-status-info { background-color: var(--status-information); }

/* Module-specific (Admin) */
.bg-module-dashboard { background-color: var(--module-dashboard); }
.bg-module-products { background-color: var(--module-catalogue); }
.bg-module-orders { background-color: var(--module-orders); }
.bg-module-customers { background-color: var(--module-customers); }
.bg-module-inventory { background-color: var(--module-inventory); }
.bg-module-finance { background-color: var(--module-finance); }
.bg-module-analytics { background-color: var(--module-analytics); }
.bg-module-marketing { background-color: var(--module-marketing); }
.bg-module-settings { background-color: var(--module-settings); }
```

### Light/Dark Mode Requirements

- Separate theme state per application
- Light mode and dark mode support
- Persistent user preference (localStorage)
- System preference detection (prefers-color-scheme)
- No theme flashing during initial load
- Smooth but restrained transitions
- Accessible contrast in both modes
- Consistent interactive states
- Theme switch in one app MUST NOT affect other apps

### No Flag-Inspired Branding

- No national flag stripes or colour arrangements
- No flag-inspired gradients or repeated colour bands
- ShopMart multicolour applied through categories, promotions, actions, UI sections
- Admin multicolour applied through modules, charts, semantic indicators
- No indiscriminate colour combining
- No blue as dominant brand colour (restricted to semantic information only)