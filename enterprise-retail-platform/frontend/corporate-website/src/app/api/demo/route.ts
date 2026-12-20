import { NextRequest, NextResponse } from "next/server";
import { z } from "zod";

const demoSchema = z.object({
  firstName: z.string().trim().min(1).max(80),
  lastName: z.string().trim().min(1).max(80),
  email: z.string().trim().email().max(255),
  phone: z.string().trim().max(40).optional().default(""),
  company: z.string().trim().min(1).max(160),
  role: z.string().trim().min(1).max(120),
  employees: z.string().trim().min(1).max(60),
  industry: z.string().trim().min(1).max(120),
  products: z.array(z.string().trim().min(1).max(100)).min(1).max(20),
  timeline: z.string().trim().min(1).max(80),
  useCase: z.string().trim().min(1).max(4000),
  tenantCode: z.string().trim().max(80).optional().default(""),
  consent: z.boolean().refine((value) => value),
  website: z.string().max(200).optional().default(""),
});

const WINDOW_MS = 10 * 60 * 1000;
const MAX_REQUESTS = 5;
const MAX_KEYS = 5000;
const rateLimit = new Map<string, { count: number; resetAt: number }>();

function pruneRateLimit(now: number): void {
  if (rateLimit.size < MAX_KEYS) return;
  for (const [key, entry] of rateLimit) {
    if (entry.resetAt < now) rateLimit.delete(key);
  }
  if (rateLimit.size >= MAX_KEYS) {
    const oldestKey = rateLimit.keys().next().value;
    if (oldestKey) rateLimit.delete(oldestKey);
  }
}

function isRateLimited(key: string): boolean {
  const now = Date.now();
  pruneRateLimit(now);
  const entry = rateLimit.get(key);
  if (!entry || entry.resetAt < now) {
    rateLimit.set(key, { count: 1, resetAt: now + WINDOW_MS });
    return false;
  }
  entry.count += 1;
  return entry.count > MAX_REQUESTS;
}

function getClientKey(request: NextRequest): string {
  return (
    request.headers.get("x-forwarded-for")?.split(",")[0]?.trim() ||
    request.headers.get("x-real-ip") ||
    "unknown"
  );
}

export async function POST(request: NextRequest) {
  try {
    if (isRateLimited(getClientKey(request))) {
      return NextResponse.json(
        { error: "Too many demo requests. Please try again later." },
        { status: 429 },
      );
    }

    const body = await request.json().catch(() => null);
    const parsed = demoSchema.safeParse(body);
    if (!parsed.success) {
      return NextResponse.json(
        { error: "Please complete all required fields and try again." },
        { status: 400 },
      );
    }

    const data = parsed.data;
    if (data.website.trim()) {
      return NextResponse.json({ success: true });
    }

    const backendUrl = (
      process.env.INTERNAL_API_URL ||
      process.env.API_URL ||
      process.env.NEXT_PUBLIC_API_URL ||
      "http://localhost:8080"
    ).replace(/\/api\/?$/, "");

    try {
      const response = await fetch(`${backendUrl}/api/public/inquiries`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        signal: AbortSignal.timeout(8000),
        body: JSON.stringify({
          firstName: data.firstName,
          lastName: data.lastName,
          email: data.email,
          phone: data.phone,
          subject: `Demo Request: ${data.products.join(", ")}`.slice(0, 200),
          message: `Company: ${data.company}\nIndustry: ${data.industry}\nTimeline: ${data.timeline}\nCompany Size: ${data.employees} employees\nRole: ${data.role}\n\nUse Case:\n${data.useCase}`,
          tenantCode: data.tenantCode,
          storeCode: "",
          inquiryType: "SALES",
        }),
      });

      if (!response.ok) {
        return NextResponse.json(
          { error: "Unable to process request. Please try again later." },
          { status: 503 },
        );
      }

      const result = await response.json().catch(() => ({}));
      return NextResponse.json(result);
    } catch (backendError) {
      console.error("Backend connection failed:", backendError);
      return NextResponse.json(
        { error: "Unable to process request. Please try again later." },
        { status: 503 },
      );
    }
  } catch (error) {
    console.error("Demo API error:", error);
    return NextResponse.json(
      { error: "Internal server error" },
      { status: 500 },
    );
  }
}