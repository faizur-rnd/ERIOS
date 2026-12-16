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

const rateLimit = new Map<string, { count: number; resetAt: number }>();

function isRateLimited(key: string): boolean {
  const now = Date.now();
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

    const name = String(formData.get("name") ?? "").trim();
    const email = String(formData.get("email") ?? "").trim();
    const phone = String(formData.get("phone") ?? "").trim();
    const position = String(formData.get("position") ?? "").trim();
    const coverLetter = String(formData.get("coverLetter") ?? "").trim();
    const jobId = String(formData.get("jobId") ?? "").trim();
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
    if (
      !ALLOWED_TYPES.has(cv.type) &&
      !ALLOWED_EXTENSIONS.test(cv.name)
    ) {
      return NextResponse.json(
        { error: "Please upload a PDF, DOC, or DOCX file." },
        { status: 400 },
      );
    }
    if (cv.size > MAX_FILE_SIZE) {
      return NextResponse.json(
        { error: "The CV must be 5 MB or smaller." },
        { status: 400 },
      );
    }

    const endpoint = process.env.CAREERS_APPLICATION_ENDPOINT;
    if (endpoint) {
      const forward = new FormData();
      forward.append("name", name);
      forward.append("email", email);
      forward.append("phone", phone);
      forward.append("position", position);
      forward.append("coverLetter", coverLetter);
      forward.append("jobId", jobId);
      forward.append("consent", String(consent));
      forward.append("cv", cv, cv.name);

      const response = await fetch(endpoint, {
        method: "POST",
        body: forward,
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

    const backendUrl =
      process.env.API_URL ||
      process.env.NEXT_PUBLIC_API_URL ||
      "http://localhost:8080";

    if (jobId) {
      const cmsResponse = await fetch(
        `${backendUrl}/api/cms/public/careers/${encodeURIComponent(jobId)}/applications`,
        {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            applicantName: name,
            applicantEmail: email,
            phone: phone || undefined,
            coverLetter: coverLetter || undefined,
            cvFileName: cv.name,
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
      body: JSON.stringify({
        firstName,
        lastName,
        email,
        phone,
        subject: `Career Application: ${position}`,
        message: [
          `Position: ${position}`,
          jobId ? `Job Reference: ${jobId}` : null,
          `CV Attached: ${cv.name} (${cv.size} bytes)`,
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
