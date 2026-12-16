import React from "react";
import { cn } from "@/lib/utils";

interface RichTextRendererProps {
  html?: string | null;
  className?: string;
}

/**
 * Sanitizes CMS HTML by stripping dangerous tags (script, iframe, object, embed)
 * and inline event handlers / javascript: URIs before rendering.
 */
export function sanitizeHtml(raw: string): string {
  return raw
    .replace(/<script[\s\S]*?>[\s\S]*?<\/script>/gi, "")
    .replace(/<iframe[\s\S]*?>[\s\S]*?<\/iframe>/gi, "")
    .replace(/<(object|embed|style|link)[^>]*>/gi, "")
    .replace(/\son\w+\s*=\s*(['"]).*?\1/gi, "")
    .replace(/\son\w+\s*=\s*[^\s>]+/gi, "")
    .replace(/javascript:/gi, "");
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
