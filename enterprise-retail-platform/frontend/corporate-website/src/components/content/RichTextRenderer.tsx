import React from "react";
import { cn } from "@/lib/utils";

interface RichTextRendererProps {
  html?: string | null;
  className?: string;
}

const ALLOWED_TAGS = new Set([
  "p",
  "br",
  "hr",
  "strong",
  "b",
  "em",
  "i",
  "u",
  "s",
  "small",
  "sub",
  "sup",
  "ul",
  "ol",
  "li",
  "h1",
  "h2",
  "h3",
  "h4",
  "h5",
  "h6",
  "blockquote",
  "pre",
  "code",
  "a",
  "img",
  "figure",
  "figcaption",
  "table",
  "thead",
  "tbody",
  "tfoot",
  "tr",
  "th",
  "td",
  "span",
  "div",
]);

const DROP_CONTENT_TAGS = new Set([
  "script",
  "style",
  "iframe",
  "object",
  "embed",
  "svg",
  "math",
  "noscript",
  "template",
]);

const ALLOWED_ATTRS: Record<string, Set<string>> = {
  "*": new Set(["class", "dir", "lang"]),
  a: new Set(["href", "title", "target", "rel"]),
  img: new Set(["src", "alt", "title", "width", "height", "loading"]),
  th: new Set(["colspan", "rowspan", "scope"]),
  td: new Set(["colspan", "rowspan"]),
};

const SAFE_URL_PROTOCOLS = new Set(["http:", "https:", "mailto:", "tel:"]);

function decodeHtmlEntities(value: string): string {
  return value
    .replace(/&#x([0-9a-f]+);?/gi, (_, hex) => {
      const code = parseInt(hex, 16);
      return Number.isFinite(code) && code >= 0 && code <= 0x10ffff ? String.fromCodePoint(code) : "";
    })
    .replace(/&#(\d+);?/g, (_, dec) => {
      const code = parseInt(dec, 10);
      return Number.isFinite(code) && code >= 0 && code <= 0x10ffff ? String.fromCodePoint(code) : "";
    })
    .replace(/&colon;/gi, ":")
    .replace(/&newline;/gi, "\n")
    .replace(/&tab;/gi, "\t");
}

function sanitizeUrl(raw: string, allowRelative = true): string | null {
  const decoded = decodeHtmlEntities(raw)
    .replace(/[\u0000-\u001F\u007F\s]+/g, "")
    .trim();
  if (!decoded) return null;
  if (allowRelative && (decoded.startsWith("/") || decoded.startsWith("#"))) {
    if (decoded.startsWith("//")) return null;
    return raw.trim();
  }
  try {
    const parsed = new URL(decoded);
    if (SAFE_URL_PROTOCOLS.has(parsed.protocol.toLowerCase())) {
      return raw.trim();
    }
    return null;
  } catch {
    return null;
  }
}

function escapeAttr(value: string): string {
  return value
    .replace(/&/g, "&amp;")
    .replace(/"/g, "&quot;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;");
}

/**
 * Strict allowlist HTML sanitizer for CMS rich text.
 * Strips dangerous tag blocks (script, style, iframe, svg, math, object, embed),
 * removes comments and event handlers, enforces per-tag attribute allowlists,
 * and validates URL schemes against safe protocols.
 */
export function sanitizeHtml(raw: string): string {
  if (!raw) return "";

  // 1. Remove HTML comments and CDATA sections
  let cleaned = raw
    .replace(/<!--[\s\S]*?-->/g, "")
    .replace(/<!\[CDATA\[[\s\S]*?\]\]>/gi, "");

  // 2. Drop dangerous container tags and their inner contents
  for (const tag of DROP_CONTENT_TAGS) {
    const blockPattern = new RegExp(`<${tag}\\b[^>]*>[\\s\\S]*?<\\/${tag}\\s*>`, "gi");
    const singlePattern = new RegExp(`<${tag}\\b[^>]*\\/?>`, "gi");
    cleaned = cleaned.replace(blockPattern, "").replace(singlePattern, "");
  }

  // 3. Rewrite remaining tags through a strict allowlist
  return cleaned.replace(/<\/?([a-zA-Z][a-zA-Z0-9-]*)\b([^>]*)>/g, (match, rawName: string, rawAttrs: string) => {
    const tag = rawName.toLowerCase();
    if (!ALLOWED_TAGS.has(tag)) {
      return "";
    }
    if (match.startsWith("</")) {
      return `</${tag}>`;
    }

    const globalAllowed = ALLOWED_ATTRS["*"];
    const tagAllowed = ALLOWED_ATTRS[tag];
    const safeAttrs: string[] = [];
    let hasBlankTarget = false;

    const attrRegex = /([a-zA-Z_:][a-zA-Z0-9_.:-]*)\s*(?:=\s*(?:"([^"]*)"|'([^']*)'|([^\s"'=<>`]+)))?/g;
    let attrMatch: RegExpExecArray | null;
    while ((attrMatch = attrRegex.exec(rawAttrs)) !== null) {
      const attrName = attrMatch[1].toLowerCase();
      if (attrName.startsWith("on") || attrName === "style") {
        continue;
      }
      if (!globalAllowed.has(attrName) && !(tagAllowed && tagAllowed.has(attrName))) {
        continue;
      }

      const attrVal = attrMatch[2] ?? attrMatch[3] ?? attrMatch[4] ?? "";
      if (attrName === "href" || attrName === "src") {
        const safeUrl = sanitizeUrl(attrVal);
        if (!safeUrl) continue;
        safeAttrs.push(`${attrName}="${escapeAttr(safeUrl)}"`);
      } else if (attrName === "target") {
        if (attrVal === "_blank" || attrVal === "_self") {
          safeAttrs.push(`target="${attrVal}"`);
          if (attrVal === "_blank") hasBlankTarget = true;
        }
      } else if (attrName === "width" || attrName === "height" || attrName === "colspan" || attrName === "rowspan") {
        if (/^\d{1,5}$/.test(attrVal)) {
          safeAttrs.push(`${attrName}="${attrVal}"`);
        }
      } else if (attrName === "loading") {
        if (attrVal === "lazy" || attrVal === "eager") {
          safeAttrs.push(`loading="${attrVal}"`);
        }
      } else {
        safeAttrs.push(`${attrName}="${escapeAttr(attrVal)}"`);
      }
    }

    if (tag === "a" && hasBlankTarget) {
      const filtered = safeAttrs.filter((a) => !a.startsWith("rel="));
      filtered.push(`rel="noopener noreferrer"`);
      return `<a ${filtered.join(" ")}>`;
    }

    const isSelfClosing = tag === "br" || tag === "hr" || tag === "img";
    const attrString = safeAttrs.length > 0 ? ` ${safeAttrs.join(" ")}` : "";
    return isSelfClosing ? `<${tag}${attrString} />` : `<${tag}${attrString}>`;
  });
}

export function RichTextRenderer({ html, className }: RichTextRendererProps) {
  if (!html || html.trim().length === 0) return null;

  const isPlainText = !/<[a-z][\s\S]*>/i.test(html);
  if (isPlainText) {
    return (
      <div className={cn("space-y-4 leading-relaxed text-[var(--corp-body,#59636d)]", className)}>
        {html.split(/\n{2,}/).map((para, idx) => (
          <p key={idx}>{para}</p>
        ))}
      </div>
    );
  }

  return (
    <div
      className={cn(
        "prose max-w-none leading-relaxed text-[var(--corp-body,#59636d)] prose-headings:text-[var(--corp-heading,#263442)] prose-a:text-[var(--corp-accent,#b77d5b)]",
        className,
      )}
      dangerouslySetInnerHTML={{ __html: sanitizeHtml(html) }}
    />
  );
}
