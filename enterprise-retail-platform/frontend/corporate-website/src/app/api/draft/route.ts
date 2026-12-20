import crypto from "crypto";
import { draftMode } from "next/headers";
import { redirect } from "next/navigation";
import type { NextRequest } from "next/server";

const SAFE_SLUG_PATTERN = /^[a-z0-9][a-z0-9/_-]{0,120}$/i;

function timingSafeMatch(provided: string, expected: string): boolean {
  const a = Buffer.from(provided, "utf8");
  const b = Buffer.from(expected, "utf8");
  if (a.length !== b.length) {
    return false;
  }
  return crypto.timingSafeEqual(a, b);
}

function sanitizePreviewSlug(rawSlug: string | null): string {
  const normalized = (rawSlug ?? "home").trim().replace(/^\/+/, "");
  if (!normalized || normalized === "home") {
    return "home";
  }
  if (
    !SAFE_SLUG_PATTERN.test(normalized) ||
    normalized.includes("..") ||
    normalized.includes("//") ||
    normalized.includes("\\")
  ) {
    return "home";
  }
  return normalized;
}

export async function GET(request: NextRequest) {
  const { searchParams } = request.nextUrl;
  const secret = searchParams.get("secret");
  const slug = sanitizePreviewSlug(searchParams.get("slug"));
  const locale = searchParams.get("locale") === "ar" ? "ar" : "en";

  const expectedSecret =
    process.env.CMS_PREVIEW_SECRET ||
    (process.env.NODE_ENV !== "production" ? "dev-preview-secret" : "");
  if (!expectedSecret) {
    return new Response("Preview mode is not configured", { status: 503 });
  }
  if (!secret || !timingSafeMatch(secret, expectedSecret)) {
    return new Response("Invalid preview secret", { status: 401 });
  }

  (await draftMode()).enable();
  const targetPath = slug === "home" ? `/${locale}` : `/${locale}/${slug}`;
  redirect(targetPath);
}
