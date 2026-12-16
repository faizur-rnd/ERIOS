import { NextResponse } from "next/server";

export const dynamic = "force-dynamic";

export async function GET() {
  const backendOrigin = (
    process.env.INTERNAL_API_URL ||
    process.env.NEXT_PUBLIC_API_URL ||
    "http://localhost:8080"
  ).replace(/\/api\/?$/, "");

  try {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 2500);
    const res = await fetch(`${backendOrigin}/actuator/health/readiness`, {
      cache: "no-store",
      signal: controller.signal,
    });
    clearTimeout(timer);

    if (!res.ok) {
      return NextResponse.json(
        { status: "degraded", service: "corporate-website", backendStatus: res.status },
        { status: 503 },
      );
    }

    return NextResponse.json({
      status: "ready",
      service: "corporate-website",
    });
  } catch {
    return NextResponse.json(
      { status: "not_ready", service: "corporate-website", reason: "backend_unreachable" },
      { status: 503 },
    );
  }
}
