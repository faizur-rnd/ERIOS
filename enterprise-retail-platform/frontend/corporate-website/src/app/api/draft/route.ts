import { draftMode } from "next/headers";
import { redirect } from "next/navigation";
import type { NextRequest } from "next/server";

export async function GET(request: NextRequest) {
  const { searchParams } = request.nextUrl;
  const secret = searchParams.get("secret");
  const slug = searchParams.get("slug") || "home";
  const locale = searchParams.get("locale") === "ar" ? "ar" : "en";

  const expectedSecret =
    process.env.CMS_PREVIEW_SECRET ||
    (process.env.NODE_ENV !== "production" ? "dev-preview-secret" : "");
  if (!expectedSecret) {
    return new Response("Preview mode is not configured", { status: 503 });
  }
  if (!secret || secret !== expectedSecret) {
    return new Response("Invalid preview secret", { status: 401 });
  }

  (await draftMode()).enable();
  const targetPath = slug === "home" ? `/${locale}` : `/${locale}/${slug.replace(/^\/+/, "")}`;
  redirect(targetPath);
}
