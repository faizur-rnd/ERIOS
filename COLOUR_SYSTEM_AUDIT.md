# Colour System Audit Report

## Executive Summary

This audit examines the existing colour implementation across the enterprise retail platform's three design systems: Corporate Website, ShopMart E-Commerce, and Admin Console. The goal is to identify hardcoded colours, theme conflicts, and areas where the approved design tokens are not being used correctly.

**Audit Date:** 2026-12-03  
**Repository:** D:\AZR\Products\POC\EcomV2\enterprise-retail-platform

---

## 1. Repository Structure Analysis

### Applications Identified

| Application | Path | Port | Theme Attribute | Status |
|-------------|------|------|------------------|--------|
| Corporate Website | `frontend/corporate-website/` | 3001 | `data-theme="corporate"` | ✅ Correct in layout.tsx |
| Admin Console (Web App) | `frontend/web-app/` | 3000 | `data-theme="admin"` | ✅ Correct in layout.tsx |
| ShopMart E-Commerce | **NOT FOUND** | - | `data-theme="shopmart"` | ❌ App not created |

### Design System Files

The shared design system exists at `frontend/shared/design-system/` with three isolated theme folders:

```
frontend/shared/design-system/
├── corporate/
│   ├── tokens.css      ✓ Defines corp-* variables
│   ├── light.css       ✓ HSL variables for light mode
│   ├── dark.css        ✓ HSL variables for dark mode
│   └── index.css       ✓ Imports all
├── shopmart/
│   ├── tokens.css      ✓ Defines shop-* variables
│   ├── light.css       ✓ HSL variables for light mode
│   ├── dark.css        ✓ HSL variables for dark mode
│   ├── categories.css  ✓ Category colour variables
│   ├── promotions.css  ✓ Promotional colour variables
│   ├── store-themes.css ✓ Multi-storefront themes
│   └── index.css       ✓ Imports all
├── admin/
│   ├── tokens.css      ✓ Defines admin-* variables
│   ├── light.css       ✓ HSL variables for light mode
│   ├── dark.css        ✓ HSL variables for dark mode
│   ├── modules.css     ✓ Module colour variables
│   ├── status.css      ✓ Status colour variables
│   ├── charts.css      ✓ Chart colour variables (light + dark)
│   └── index.css       ✓ Imports all
└── shared/
    ├── typography.css  ✓ Font variables
    ├── spacing.css     ✓ Spacing variables
    ├── radius.css      ✓ Border radius variables
    └── accessibility.css ✓ Accessibility variables
```

---

## 2. Design Token Status

### Corporate Tokens (Updated to Match Image Specification)

Updated in `frontend/shared/design-system/corporate/tokens.css`:

| Token | HEX | Usage |
|-------|-----|-------|
| `--corp-primary` | `#1F1F1F` | Primary brand colour, headings |
| `--corp-secondary` | `#686868` | Secondary text, borders |
| `--corp-gold` | `#D4AF37` | Primary accent, CTA buttons |
| `--corp-gold-hover` | `#87951E` | Button hover state |
| `--corp-gold-active` | `#BA6D0F` | Button active/pressed state |
| `--corp-gold-light` | `#E8D48A` | Subtle gold accents |
| `--corp-background` | `#FAFAFA` | Main page background |
| `--corp-surface` | `#FFFFFF` | Card surfaces |
| `--corp-heading` | `#1F1F1F` | Main headings |
| `--corp-body` | `#485563` | Body text |
| `--corp-border` | `#E5E7EB` | Borders, dividers |
| `--corp-success` | `#108981` | Success states |
| `--corp-warning` | `#F59E0B` | Warning states |
| `--corp-error` | `#EF4444` | Error states |
| `--corp-information` | `#3882F6` | Information indicators |

### Dark Mode Corporate Tokens

| Token | HEX | Usage |
|-------|-----|-------|
| `--corp-dark-background` | `#171717` | Main page background |
| `--corp-dark-surface` | `#222222` | Card surfaces |
| `--corp-dark-elevated` | `#2D2D2D` | Elevated surfaces |
| `--corp-dark-border` | `#3D3D3D` | Borders |
| `--corp-on-dark` | `#FFFFFF` | Text on dark backgrounds |

### ShopMart Tokens

All approved ShopMart tokens are defined in `frontend/shared/design-system/shopmart/` and match the approved specification.

### Admin Tokens

All approved Admin tokens are defined in `frontend/shared/design-system/admin/` and match the approved specification.

---

## 3. Hardcoded Colour Issues

### Corporate Website - Hardcoded Colours Found: 49 instances

**Locations:**
- `src/app/globals.css` - 3 matches (hero backdrop gradients using #343434, #171717, #292929, #111111)
- `src/app/layout.tsx` - 2 matches (viewport theme colors #FFFFFF, #171B19)
- `src/app/stores/page.tsx` - 1 match (bg-green-50, border-green-200, text-green-800)
- `src/app/solutions/page.tsx` - 1 match (bg-green-100, text-green-800)
- `src/app/demo/page.tsx` - 13 matches (bg-green-100, text-green-600, text-red-600, bg-red-50, text-red-700)
- `src/app/contact/page.tsx` - 11 matches (bg-green-100, text-green-600, text-red-600, bg-red-50, text-red-700)
- `src/app/careers/page.tsx` - 4 matches (bg-blue-100, bg-green-100, bg-yellow-100, bg-purple-100)
- `src/app/error.tsx` - 1 match (bg-red-100, text-red-600)
- `src/app/industries/page.tsx` - 9 matches (text-green-600, text-pink-600, text-blue-600, text-orange-600, text-purple-600, text-red-600, text-indigo-600, text-teal-600, text-slate-600)
- `src/app/products/ai-agents/page.tsx` - 1 match (bg-gray-100, text-gray-800)
- `src/app/products/store-operations/page.tsx` - 1 match (bg-yellow-100, text-yellow-800)
- `src/app/products/executive-intelligence/page.tsx` - 1 match (bg-gray-100, text-gray-800)
- `src/app/products/knowledge-hub/page.tsx` - 1 match (bg-yellow-100, text-yellow-800)

**Issue Summary:**
- Form validation errors use `text-red-600` and `bg-red-50` instead of `--corp-error`
- Success indicators use `bg-green-100` and `text-green-600` instead of `--corp-success`
- Status badges use rainbow colors (blue, yellow, purple, pink, teal, indigo, slate) instead of corporate palette
- Industry icons use random color assignments

### Admin Console (Web App) - Hardcoded Colours Found: 169 instances

**Locations:**
- `src/app/(dashboard)/analytics/page.tsx` - 2 matches (hardcoded chart colors #8884d8, #82ca9d)
- `src/app/(dashboard)/stores/page.tsx` - 75 matches (extensive use of text-blue-600, text-green-600, text-orange-600, text-purple-600, text-pink-600, text-gray-600, text-cyan-600, text-red-600, text-yellow-600, bg-blue-100, bg-green-100, bg-yellow-100, bg-purple-100, bg-pink-100, bg-gray-100, bg-red-100)
- `src/app/(dashboard)/settings/page.tsx` - 14 matches (text-red-600, bg-red-50, bg-white, bg-gray-900, bg-green-100, bg-yellow-100, bg-gray-100, text-green-600)
- `src/app/(dashboard)/suppliers/page.tsx` - 24 matches (text-blue-600, text-green-600, text-yellow-600, text-purple-600, text-orange-600, text-gray-600, text-red-600, bg-blue-100, bg-green-100, bg-yellow-100, bg-purple-100, bg-orange-100, bg-gray-100, bg-red-100)
- `src/app/(dashboard)/ai-assistant/page.tsx` - 2 matches (text-red-500, text-green-500)
- `src/app/(dashboard)/knowledge-hub/page.tsx` - 11 matches (text-red-500, text-blue-500, text-green-500, text-purple-500, text-orange-500, bg-green-100, bg-yellow-100, bg-purple-100)
- `src/app/(dashboard)/procurement/page.tsx` - 15 matches (text-blue-600, text-green-600, text-yellow-600, text-purple-600, text-orange-600, text-gray-600, text-red-600, bg-blue-100, bg-green-100, bg-yellow-100, bg-purple-100, bg-gray-100, bg-red-100)
- `src/app/(dashboard)/inventory/page.tsx` - 10 matches (text-blue-600, text-green-600, text-orange-600, text-red-600, bg-blue-100, bg-green-100, bg-orange-100, bg-red-100, bg-gray-100)
- `src/app/(dashboard)/dashboard/page.tsx` - 16 matches (text-green-600, text-blue-600, text-orange-600, text-purple-600, text-red-600, text-gray-600, bg-green-100, bg-blue-100, bg-orange-100, bg-purple-100, bg-yellow-100, bg-gray-100)

**Issue Summary:**
- Dashboard stat cards use rainbow Tailwind colors instead of admin module colours
- Store type badges use flag-like color bands (yellow=flagship, blue=mall, green=outlet, gray=warehouse, pink=popup, purple=campus)
- Status indicators use rainbow colors instead of admin status colours
- Chart lines use hardcoded hex colors instead of admin chart variables
- Quick action buttons use random color assignments

---

## 4. Theme Isolation Analysis

### Current Implementation

**Corporate Website:**
- Layout has `data-theme="corporate"` on html element ✅
- Imports corporate design system in globals.css ✅
- Uses `next-themes` with `attribute="class"` ✅
- Has semantic utility classes in globals.css ✅

**Admin Console:**
- Layout has `data-theme="admin"` on html element ✅
- Imports admin design system in globals.css ✅
- Uses `next-themes` with `attribute="class"` ✅
- Missing semantic utility classes in globals.css ❌

**ShopMart:**
- No application exists ❌
- Design tokens exist but no implementation ❌

### Theme Leakage Risk

**Low Risk:**
- Corporate and Admin have separate `data-theme` attributes
- Design system files are isolated by folder
- Tailwind configs are per-application

**Potential Issues:**
- Hardcoded Tailwind colors in components bypass theme isolation
- Shared components in `frontend/shared/design-system/components/` could leak themes if not properly scoped
- Theme provider uses global class toggling - could affect if both apps share localStorage key

---

## 5. Light/Dark Mode Implementation

### Corporate Website

**Current State:**
- `next-themes` configured with `attribute="class"` ✅
- Dark mode defined in tokens.css under `[data-theme="corporate"].dark` ✅
- Theme toggle in Header component ✅
- Semantic utility classes for dark mode in globals.css ✅

**Issues:**
- No viewport suppression warning in layout.tsx ⚠️

### Admin Console

**Current State:**
- `next-themes` configured with `attribute="class"` ✅
- Dark mode defined in tokens.css under `[data-theme="admin"].dark` ✅
- No theme toggle in header ❌
- No semantic utility classes for dark mode ❌

---

## 6. Colour Distribution Analysis

### Corporate Website

**Target Distribution:**
- 65% white and light neutral backgrounds (#FAFAFA, #FFFFFF)
- 20% charcoal and dark neutral surfaces (#1F1F1F, #222222)
- 10% supporting grey typography and borders (#6B6B6B, #4B5563, #E5E7EB)
- 5% champagne gold accents (#D4AF37)

**Current Issues:**
- Homepage hero section uses dark background by default (high dark surface percentage)
- Gold accents may be overused in decorative elements
- Need visual verification to measure actual distribution

### Admin Console

**Target Distribution:**
- 80% neutral foundations, backgrounds, surfaces, typography
- 15% module identity accents
- 5% semantic status indicators and special highlights

**Current Issues:**
- Extensive use of rainbow colors in stat cards and badges likely exceeds 5% accent budget
- Store type badges create a "flag-like" appearance
- Need to replace with admin module colours and status colours

---

## 7. Accessibility Contrast

### To Be Verified

Once hardcoded colours are replaced with semantic tokens, contrast ratios must be validated:
- Normal text: 4.5:1 minimum
- Large text: 3:1 minimum
- UI boundaries: 3:1 where applicable

**Pre-existing Concerns:**
- Gold (#D4AF37) on white (#FFFFFF) may have low contrast for small text
- Light gold variants (#E8D48A) on white likely fail contrast
- Dark mode combinations need verification

---

## 8. Required Fixes Summary

### Priority 1 - Critical (Admin Console)

1. **Replace hardcoded Tailwind colors in dashboard/stat cards** with admin module colours
2. **Replace store type rainbow badges** with admin status colours or neutral design
3. **Replace chart hardcoded hex colors** with admin chart variables
4. **Add semantic utility classes** to admin globals.css

### Priority 2 - High (Corporate Website)

1. **Replace form validation colors** with `--corp-error` and `--corp-success`
2. **Replace status badge rainbow colors** with corporate status colours
3. **Remove rainbow color assignments** from industry icons
4. **Verify viewport theme color** matches approved palette

### Priority 3 - Medium (Cross-cutting)

1. **Create ShopMart application** (if required)
2. **Add admin theme toggle** to header
3. **Verify no theme leakage** between applications
4. **Run accessibility contrast checks** on all combinations

---

## 9. Files Requiring Updates

### Corporate Website

- `src/app/globals.css` - hero backdrop gradients
- `src/app/layout.tsx` - viewport theme colors
- `src/app/stores/page.tsx` - success badge
- `src/app/solutions/page.tsx` - status badge
- `src/app/demo/page.tsx` - form validation colors
- `src/app/contact/page.tsx` - form validation colors
- `src/app/careers/page.tsx` - employment type badges
- `src/app/error.tsx` - error icon background
- `src/app/industries/page.tsx` - industry icon colors
- `src/app/products/ai-agents/page.tsx` - badge
- `src/app/products/store-operations/page.tsx` - badge
- `src/app/products/executive-intelligence/page.tsx` - badge
- `src/app/products/knowledge-hub/page.tsx` - badge

### Admin Console

- `src/app/globals.css` - add semantic utility classes
- `src/app/(dashboard)/analytics/page.tsx` - chart colors
- `src/app/(dashboard)/stores/page.tsx` - all stat cards, badges, metrics
- `src/app/(dashboard)/settings/page.tsx` - status indicators, theme cards
- `src/app/(dashboard)/suppliers/page.tsx` - all stat cards, badges, metrics
- `src/app/(dashboard)/ai-assistant/page.tsx` - icon colors
- `src/app/(dashboard)/knowledge-hub/page.tsx` - stat cards, badges
- `src/app/(dashboard)/procurement/page.tsx` - all stat cards, badges, metrics
- `src/app/(dashboard)/inventory/page.tsx` - all stat cards, badges
- `src/app/(dashboard)/dashboard/page.tsx` - all stat cards, activity items, quick actions
- `src/components/layout/Header.tsx` - add theme toggle

---

## 10. Next Steps

1. ✅ Update corporate design tokens to match image specification
2. ✅ Implement header and hero section to match design image
3. ⏳ Fix hardcoded Tailwind colors in Admin Console (Priority 1)
4. ⏳ Fix hardcoded Tailwind colors in Corporate Website (Priority 2)
5. ⏳ Add semantic utility classes to admin globals.css
6. ⏳ Verify colour distribution visually
7. ⏳ Run accessibility contrast checks
8. ⏳ Produce implementation, distribution, isolation, and visual verification reports

---

**Audit Status:** In Progress  
**Completion Criteria:** All hardcoded colours replaced with semantic tokens, theme isolation verified, visual distribution validated.
