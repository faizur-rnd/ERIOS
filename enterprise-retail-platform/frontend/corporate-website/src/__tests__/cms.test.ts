import { sanitizeHtml } from "@/components/content/RichTextRenderer";
import { pickLocalized } from "@/lib/cmsApi";
import {
  getDictionary,
  isRtlLocale,
  isValidLocale,
  localePath,
} from "@/lib/i18n";

declare function describe(name: string, fn: () => void): void;
declare function test(name: string, fn: () => void): void;
declare function expect(actual: unknown): {
  toBe(expected: unknown): void;
  toContain(expected: string): void;
  not: { toContain(expected: string): void };
};

describe("CMS helpers", () => {
  test("pickLocalized prefers Arabic when locale is ar and non-empty", () => {
    expect(pickLocalized("ar", "Hello", "مرحبا")).toBe("مرحبا");
    expect(pickLocalized("ar", "Hello", "  ")).toBe("Hello");
    expect(pickLocalized("ar", null, null)).toBe("");
    expect(pickLocalized("en", "Hello", "مرحبا")).toBe("Hello");
  });

  test("sanitizeHtml strips script tags and inline event handlers", () => {
    const dirty = '<p onclick="alert(1)">Safe</p><script>alert(2)</script><a href="javascript:void(0)">Link</a>';
    const clean = sanitizeHtml(dirty);
    expect(clean).not.toContain("<script");
    expect(clean).not.toContain("onclick");
    expect(clean).not.toContain("javascript:");
    expect(clean).toContain("<p>Safe</p>");
  });
});

describe("i18n helpers", () => {
  test("validates supported locales and RTL direction", () => {
    expect(isValidLocale("en")).toBe(true);
    expect(isValidLocale("ar")).toBe(true);
    expect(isValidLocale("fr")).toBe(false);
    expect(isRtlLocale("ar")).toBe(true);
    expect(isRtlLocale("en")).toBe(false);
  });

  test("localePath formats root and nested paths", () => {
    expect(localePath("en", "/")).toBe("/en");
    expect(localePath("ar", "/company")).toBe("/ar/company");
    expect(localePath("en", "news")).toBe("/en/news");
  });

  test("getDictionary returns non-empty brand metadata for en and ar", () => {
    expect(getDictionary("en").brandName).toBe("CORPORATE ECOSYSTEM");
    expect(getDictionary("ar").nav.contact.length > 0).toBe(true);
  });
});
