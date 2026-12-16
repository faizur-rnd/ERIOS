import { NextRequest, NextResponse } from "next/server";

export async function POST(request: NextRequest) {
  try {
    const body = await request.json();

    // Validate required fields
    const requiredFields = ["firstName", "lastName", "email", "company", "role", "employees", "industry", "products", "timeline", "useCase", "consent"];
    for (const field of requiredFields) {
      if (!body[field]) {
        return NextResponse.json(
          { error: `Missing required field: ${field}` },
          { status: 400 }
        );
      }
    }

    // Products validation
    if (!Array.isArray(body.products) || body.products.length === 0) {
      return NextResponse.json(
        { error: "At least one product must be selected" },
        { status: 400 }
      );
    }

    // Email validation
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(body.email)) {
      return NextResponse.json(
        { error: "Invalid email format" },
        { status: 400 }
      );
    }

    // Consent validation
    if (!body.consent) {
      return NextResponse.json(
        { error: "Consent is required" },
        { status: 400 }
      );
    }

    // In production, this would call the backend API
    const backendUrl = process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080";

    try {
      const response = await fetch(`${backendUrl}/api/public/inquiries`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          firstName: body.firstName,
          lastName: body.lastName,
          email: body.email,
          phone: body.phone || "",
          subject: `Demo Request: ${body.products.join(", ")}`,
          message: `Industry: ${body.industry}\nTimeline: ${body.timeline}\nCompany Size: ${body.employees} employees\nRole: ${body.role}\n\nUse Case:\n${body.useCase}`,
          tenantCode: body.tenantCode || "",
          storeCode: "",
          inquiryType: "SALES",
        }),
      });

      if (!response.ok) {
        const errorData = await response.json().catch(() => ({}));
        console.error("Backend error:", errorData);
        throw new Error("Backend request failed");
      }

      const data = await response.json();
      return NextResponse.json(data);
    } catch (backendError) {
      console.error("Backend connection failed:", backendError);

      return NextResponse.json(
        { error: "Unable to process request. Please try again later." },
        { status: 503 }
      );
    }
  } catch (error) {
    console.error("Demo API error:", error);
    return NextResponse.json(
      { error: "Internal server error" },
      { status: 500 }
    );
  }
}