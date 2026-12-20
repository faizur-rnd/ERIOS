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

  test("sanitizeHtml blocks svg, iframe, object, embed, style tags and inline style attributes", () => {
    const dirty = [
      '<svg onload="alert(1)"><circle /></svg>',
      '<iframe src="https://evil.example"></iframe>',
      '<object data="x"></object>',
      '<embed src="x">',
      '<style>body{display:none}</style>',
      '<div style="background:url(javascript:alert(1))" class="ok">Text</div>',
    ].join("");
    const clean = sanitizeHtml(dirty);
    expect(clean).not.toContain("<svg");
    expect(clean).not.toContain("<iframe");
    expect(clean).not.toContain("<object");
    expect(clean).not.toContain("<embed");
    expect(clean).not.toContain("<style");
    expect(clean).not.toContain("style=");
    expect(clean).not.toContain("onload");
    expect(clean).toContain('<div class="ok">Text</div>');
  });

  test("sanitizeHtml blocks obfuscated javascript, vbscript, data, and protocol-relative URLs", () => {
    const dirty = [
      '<a href="&#106;avascript:alert(1)">E1</a>',
      '<a href="vbscript:msgbox(1)">E2</a>',
      '<img src="data:text/html,<script>alert(1)</script>" alt="bad" />',
      '<a href="//evil.example/phish">Proto</a>',
      '<a href="&#9999999999;https://safe.example">OOB</a>',
      '<a href="https://example.com" target="_blank">Safe</a>',
    ].join("");
    const clean = sanitizeHtml(dirty);
    expect(clean).not.toContain("href=\"&#106;");
    expect(clean).not.toContain("vbscript:");
    expect(clean).not.toContain("data:text/html");
    expect(clean).not.toContain("//evil.example");
    expect(clean).toContain('href="https://example.com"');
    expect(clean).toContain('rel="noopener noreferrer"');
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
