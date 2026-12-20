import { NextRequest, NextResponse } from "next/server";
import { z } from "zod";

const contactSchema = z.object({
  fullName: z.string().trim().min(2).max(120),
  email: z.string().trim().email().max(255),
  phone: z.string().trim().max(40).optional().default(""),
  enquiryType: z.enum([
    "General",
    "Business",
    "Partnership",
    "Careers",
    "Media",
    "Other",
  ]),
  subject: z.string().trim().min(3).max(200),
  message: z.string().trim().min(20).max(5000),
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
    if (entry.resetAt < now) {
      rateLimit.delete(key);
    }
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

function mapEnquiryType(type: string): string {
  switch (type) {
    case "Business":
      return "SALES";
    case "Partnership":
      return "PARTNERSHIP";
    case "Careers":
      return "CAREERS";
    default:
      return "GENERAL";
  }
}

export async function POST(request: NextRequest) {
  try {
    const key = getClientKey(request);
    if (isRateLimited(key)) {
      return NextResponse.json(
        { error: "Too many messages. Please try again later." },
        { status: 429 },
      );
    }

    const body = await request.json().catch(() => null);
    const parsed = contactSchema.safeParse(body);
    if (!parsed.success) {
      return NextResponse.json(
        { error: "Please check the form and try again." },
        { status: 400 },
      );
    }

    const data = parsed.data;

    if (data.website.trim()) {
      return NextResponse.json({ success: true });
    }

    const [firstName, ...rest] = data.fullName.trim().split(/\s+/);
    const lastName = rest.join(" ") || firstName;

    const backendUrl = (
      process.env.INTERNAL_API_URL ||
      process.env.API_URL ||
      process.env.NEXT_PUBLIC_API_URL ||
      "http://localhost:8080"
    ).replace(/\/api\/?$/, "");

    try {
      const response = await fetch(`${backendUrl}/api/public/inquiries`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        signal: AbortSignal.timeout(8000),
        body: JSON.stringify({
          firstName,
          lastName,
          email: data.email,
          phone: data.phone,
          subject: data.subject,
          message: data.message,
          tenantCode: "",
          storeCode: "",
          inquiryType: mapEnquiryType(data.enquiryType),
        }),
      });

      if (!response.ok) {
        return NextResponse.json(
          {
            error:
              "Your message could not be delivered right now. Please try again later.",
          },
          { status: 503 },
        );
      }

      const result = await response.json().catch(() => ({}));
      return NextResponse.json({ success: true, data: result });
    } catch (backendError) {
      console.error("Backend connection failed:", backendError);
      return NextResponse.json(
        {
          error:
            "Your message could not be delivered right now. Please try again later.",
        },
        { status: 503 },
      );
    }
  } catch (error) {
    console.error("Contact API error:", error);
    return NextResponse.json(
      { error: "Internal server error" },
      { status: 500 },
    );
  }
}
