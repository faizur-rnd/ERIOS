import { NextRequest, NextResponse } from "next/server";

const ALLOWED_TYPES = new Set([
  "application/pdf",
  "application/msword",
  "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
]);

const ALLOWED_EXTENSIONS = /\.(pdf|doc|docx)$/i;
const MAX_FILE_SIZE = 5 * 1024 * 1024;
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

function hasValidMagicBytes(bytes: Uint8Array, ext: string): boolean {
  if (bytes.length < 4) return false;
  // PDF: %PDF
  if (ext === ".pdf") {
    return (
      bytes[0] === 0x25 &&
      bytes[1] === 0x50 &&
      bytes[2] === 0x44 &&
      bytes[3] === 0x46
    );
  }
  // DOCX: ZIP header PK\x03\x04
  if (ext === ".docx") {
    return (
      bytes[0] === 0x50 &&
      bytes[1] === 0x4b &&
      bytes[2] === 0x03 &&
      bytes[3] === 0x04
    );
  }
  // DOC: OLE2 compound file header D0 CF 11 E0
  if (ext === ".doc") {
    return (
      bytes[0] === 0xd0 &&
      bytes[1] === 0xcf &&
      bytes[2] === 0x11 &&
      bytes[3] === 0xe0
    );
  }
  return false;
}

function sanitizeFileName(raw: string): string {
  return raw.replace(/[^a-zA-Z0-9._-]/g, "_").slice(0, 120) || "cv.pdf";
}

function isSafeForwardEndpoint(raw: string): boolean {
  try {
    const parsed = new URL(raw);
    if (parsed.protocol !== "https:" && parsed.protocol !== "http:") return false;
    const host = parsed.hostname.toLowerCase();
    if (
      host === "169.254.169.254" ||
      host === "localhost" ||
      host === "127.0.0.1" ||
      host === "::1" ||
      host.startsWith("10.") ||
      host.startsWith("192.168.") ||
      /^172\.(1[6-9]|2\d|3[01])\./.test(host)
    ) {
      return process.env.NODE_ENV !== "production";
    }
    return true;
  } catch {
    return false;
  }
}

export async function POST(request: NextRequest) {
  try {
    const key = getClientKey(request);
    if (isRateLimited(key)) {
      return NextResponse.json(
        { error: "Too many submissions. Please try again later." },
        { status: 429 },
      );
    }

    const formData = await request.formData();

    const honeypot = String(formData.get("website") ?? "").trim();
    if (honeypot) {
      return NextResponse.json({ message: "Application received." });
    }

    const name = String(formData.get("name") ?? "").trim().slice(0, 120);
    const email = String(formData.get("email") ?? "").trim().slice(0, 255);
    const phone = String(formData.get("phone") ?? "").trim().slice(0, 40);
    const position = String(formData.get("position") ?? "").trim().slice(0, 160);
    const coverLetter = String(formData.get("coverLetter") ?? "").trim().slice(0, 5000);
    const jobId = String(formData.get("jobId") ?? "").trim().slice(0, 80);
    const consent = String(formData.get("consent") ?? "") === "true";
    const cv = formData.get("cv");

    if (name.length < 2) {
      return NextResponse.json(
        { error: "Please provide your full name." },
        { status: 400 },
      );
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      return NextResponse.json(
        { error: "Please provide a valid email address." },
        { status: 400 },
      );
    }
    if (!position) {
      return NextResponse.json(
        { error: "Please select a position." },
        { status: 400 },
      );
    }
    if (!consent) {
      return NextResponse.json(
        { error: "Consent is required to process your application." },
        { status: 400 },
      );
    }
    if (!(cv instanceof File)) {
      return NextResponse.json(
        { error: "Please attach your CV." },
        { status: 400 },
      );
    }
    const extMatch = cv.name.match(ALLOWED_EXTENSIONS);
    if (!extMatch || !ALLOWED_TYPES.has(cv.type)) {
      return NextResponse.json(
        { error: "Please upload a valid PDF, DOC, or DOCX file." },
        { status: 400 },
      );
    }
    if (cv.size === 0 || cv.size > MAX_FILE_SIZE) {
      return NextResponse.json(
        { error: "The CV must be non-empty and 5 MB or smaller." },
        { status: 400 },
      );
    }

    const headerBytes = new Uint8Array(await cv.slice(0, 8).arrayBuffer());
    const ext = extMatch[0].toLowerCase();
    if (!hasValidMagicBytes(headerBytes, ext)) {
      return NextResponse.json(
        { error: "The uploaded file content does not match a valid PDF, DOC, or DOCX document." },
        { status: 400 },
      );
    }

    const safeFileName = sanitizeFileName(cv.name);
    const endpoint = process.env.CAREERS_APPLICATION_ENDPOINT;
    if (endpoint) {
      if (!isSafeForwardEndpoint(endpoint)) {
        return NextResponse.json(
          { error: "Careers application forwarding endpoint is misconfigured." },
          { status: 503 },
        );
      }
      const forward = new FormData();
      forward.append("name", name);
      forward.append("email", email);
      forward.append("phone", phone);
      forward.append("position", position);
      forward.append("coverLetter", coverLetter);
      forward.append("jobId", jobId);
      forward.append("consent", String(consent));
      forward.append("cv", cv, safeFileName);

      const response = await fetch(endpoint, {
        method: "POST",
        body: forward,
        signal: AbortSignal.timeout(10000),
      });

      if (!response.ok) {
        return NextResponse.json(
          {
            error:
              "We could not submit your application right now. Please try again later.",
          },
          { status: 502 },
        );
      }

      return NextResponse.json({
        message: "Application received. Thank you for your interest.",
      });
    }

    const backendUrl = (
      process.env.INTERNAL_API_URL ||
      process.env.API_URL ||
      process.env.NEXT_PUBLIC_API_URL ||
      "http://localhost:8080"
    ).replace(/\/api\/?$/, "");

    if (jobId) {
      const cmsResponse = await fetch(
        `${backendUrl}/api/cms/public/careers/${encodeURIComponent(jobId)}/applications`,
        {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          signal: AbortSignal.timeout(8000),
          body: JSON.stringify({
            applicantName: name,
            applicantEmail: email,
            phone: phone || undefined,
            coverLetter: coverLetter || undefined,
            cvFileName: safeFileName,
            consentGiven: consent,
          }),
        },
      );

      if (cmsResponse.ok) {
        return NextResponse.json({
          message: "Application received. Thank you for your interest.",
        });
      }
    }

    const [firstName, ...rest] = name.split(/\s+/);
    const lastName = rest.join(" ") || firstName;
    const inquiryResponse = await fetch(`${backendUrl}/api/public/inquiries`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      signal: AbortSignal.timeout(8000),
      body: JSON.stringify({
        firstName,
        lastName,
        email,
        phone,
        subject: `Career Application: ${position}`.slice(0, 200),
        message: [
          `Position: ${position}`,
          jobId ? `Job Reference: ${jobId}` : null,
          `CV Attached: ${safeFileName} (${cv.size} bytes)`,
          coverLetter ? `\nCover Letter:\n${coverLetter}` : null,
        ]
          .filter(Boolean)
          .join("\n"),
        tenantCode: "",
        storeCode: "",
        inquiryType: "CAREERS",
      }),
    });

    if (!inquiryResponse.ok) {
      return NextResponse.json(
        {
          error:
            "We could not submit your application right now. Please try again later.",
        },
        { status: 503 },
      );
    }

    return NextResponse.json({
      message: "Application received. Thank you for your interest.",
    });
  } catch (error) {
    console.error("Careers application error:", error);
    return NextResponse.json(
      { error: "Unable to process your application. Please try again." },
      { status: 500 },
    );
  }
}
