"use client";

import { useState } from "react";
import Link from "next/link";
import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import { Button } from "@/components/ui/Button";
import { Input } from "@/components/ui/Input";
import { Textarea } from "@/components/ui/Textarea";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/Select";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/Card";
import { Checkbox } from "@/components/ui/Checkbox";
import { Label } from "@/components/ui/Label";
import { toast } from "sonner";

type DemoFormData = {
  firstName: string;
  lastName: string;
  email: string;
  phone: string;
  company: string;
  role: string;
  employees: string;
  industry: string;
  products: string[];
  timeline: string;
  useCase: string;
  consent: boolean;
};

const initialFormData: DemoFormData = {
  firstName: "",
  lastName: "",
  email: "",
  phone: "",
  company: "",
  role: "",
  employees: "",
  industry: "",
  products: [],
  timeline: "",
  useCase: "",
  consent: false,
};

const roles = [
  "C-Level / VP",
  "Director / Head of Department",
  "Manager / Team Lead",
  "Individual Contributor",
  "Consultant / Partner",
  "Other",
];

const employeeOptions = [
  "1-50",
  "51-200",
  "201-500",
  "501-1,000",
  "1,001-5,000",
  "5,001-10,000",
  "10,000+",
];

const industries = [
  "Grocery & Supermarkets",
  "Fashion & Apparel",
  "Electronics & Appliances",
  "Home Improvement",
  "Specialty Retail",
  "Convenience & Forecourt",
  "Department Stores",
  "Pharmacy & Health",
  "Automotive Aftermarket",
  "Other",
];

const productOptions = [
  "Enterprise AI Assistant",
  "Retail Analytics",
  "Inventory Intelligence",
  "Procurement Intelligence",
  "Demand Forecasting",
  "Knowledge Hub",
  "Executive Intelligence",
  "Store Operations",
  "AI Agents",
];

const timelineOptions = [
  "Immediate (0-3 months)",
  "Short-term (3-6 months)",
  "Planning (6-12 months)",
  "Exploring (12+ months)",
];

export default function DemoPage() {
  const [formData, setFormData] = useState<DemoFormData>(initialFormData);
  const [errors, setErrors] = useState<
    Partial<Record<keyof DemoFormData, string>>
  >({});
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [submitStatus, setSubmitStatus] = useState<
    "idle" | "success" | "error"
  >("idle");
  const [activeStep, setActiveStep] = useState(1);

  const validateField = (
    name: keyof DemoFormData,
    value: any,
  ): string | undefined => {
    switch (name) {
      case "firstName":
      case "lastName":
        if (!value?.trim()) return "This field is required";
        if (value.trim().length < 2) return "Must be at least 2 characters";
        return undefined;
      case "email":
        if (!value?.trim()) return "Email is required";
        if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value))
          return "Enter a valid email address";
        return undefined;
      case "company":
        if (!value?.trim()) return "Company name is required";
        return undefined;
      case "role":
        if (!value) return "Please select your role";
        return undefined;
      case "employees":
        if (!value) return "Please select company size";
        return undefined;
      case "industry":
        if (!value) return "Please select your industry";
        return undefined;
      case "products":
        if (!value || value.length === 0)
          return "Please select at least one product";
        return undefined;
      case "timeline":
        if (!value) return "Please select your timeline";
        return undefined;
      case "useCase":
        if (!value?.trim()) return "Please describe your use case";
        if (value.trim().length < 30)
          return "Please provide more detail (minimum 30 characters)";
        return undefined;
      case "consent":
        if (!value) return "You must accept the privacy policy";
        return undefined;
      default:
        return undefined;
    }
  };

  const handleChange =
    (name: string) =>
    (
      e: React.ChangeEvent<
        HTMLInputElement | HTMLTextAreaElement | HTMLSelectElement
      >,
    ) => {
      const value = e.target.value;
      setFormData((prev) => ({ ...prev, [name]: value }));
      const error = validateField(name as keyof DemoFormData, value);
      setErrors((prev) => ({ ...prev, [name]: error }));
    };

  const handleProductChange = (product: string, checked: boolean) => {
    const newProducts = checked
      ? [...formData.products, product]
      : formData.products.filter((p) => p !== product);
    setFormData((prev) => ({ ...prev, products: newProducts }));
    const error =
      newProducts.length === 0
        ? "Please select at least one product"
        : undefined;
    setErrors((prev) => ({ ...prev, products: error || undefined }));
  };

  const handleBlur =
    (name: string) =>
    (
      e: React.FocusEvent<
        HTMLInputElement | HTMLTextAreaElement | HTMLSelectElement
      >,
    ) => {
      const value = e.target.value;
      const error = validateField(name as keyof DemoFormData, value);
      setErrors((prev) => ({ ...prev, [name]: error }));
    };

  const validateStep = (step: number): boolean => {
    const stepFields: Record<number, Array<keyof DemoFormData>> = {
      1: ["firstName", "lastName", "email", "phone"],
      2: ["company", "role", "employees", "industry"],
      3: ["products", "timeline", "useCase", "consent"],
    };

    const fields = stepFields[step] || [];
    const newErrors: Partial<Record<keyof DemoFormData, string>> = {};
    let isValid = true;

    fields.forEach((key) => {
      const value = formData[key];
      const error = validateField(key, value);
      if (error) {
        newErrors[key] = error;
        isValid = false;
      }
    });

    setErrors((prev) => ({ ...prev, ...newErrors }));
    return isValid;
  };

  const handleNext = () => {
    if (validateStep(activeStep)) {
      setActiveStep((prev) => prev + 1);
    }
  };

  const handleBack = () => {
    setActiveStep((prev) => prev - 1);
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();

    if (!validateStep(3)) return;

    setIsSubmitting(true);
    setSubmitStatus("idle");

    try {
      const response = await fetch("/api/demo", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(formData),
      });

      if (!response.ok) throw new Error("Submission failed");

      setSubmitStatus("success");
      setFormData(initialFormData);
      setActiveStep(1);
      toast.success(
        "Demo request submitted to the configured inquiry backend.",
      );
    } catch {
      setSubmitStatus("error");
      toast.error(
        "Failed to submit request. Please try again or email us directly.",
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  if (submitStatus === "success") {
    return (
      <div className="flex min-h-screen flex-col">
        <Header />
        <main className="flex-1 flex items-center justify-center py-20">
          <div className="container mx-auto px-4 text-center">
            <div className="max-w-md mx-auto">
              <div className="mb-6 inline-flex h-16 w-16 items-center justify-center rounded-full bg-corp-status-success/10 text-corp-status-success">
                <svg
                  className="h-8 w-8"
                  fill="none"
                  viewBox="0 0 24 24"
                  stroke="currentColor"
                >
                  <path
                    strokeLinecap="round"
                    strokeLinejoin="round"
                    strokeWidth={2}
                    d="M5 13l4 4L19 7"
                  />
                </svg>
              </div>
              <h1 className="text-3xl font-bold tracking-tight">
                Demo Request Submitted!
              </h1>
              <p className="mt-4 text-lg text-muted-foreground">
                Thank you for your interest. Our solutions team will reach out
                The configured backend is responsible for scheduling follow-up.
              </p>
              <Button className="mt-8" onClick={() => setSubmitStatus("idle")}>
                Request Another Demo
              </Button>
            </div>
          </div>
        </main>
        <Footer />
      </div>
    );
  }

  const steps = [
    {
      number: 1,
      title: "Your Details",
      description: "Basic contact information",
    },
    { number: 2, title: "Company Info", description: "Organization details" },
    {
      number: 3,
      title: "Demo Requirements",
      description: "What you'd like to see",
    },
  ];

  return (
    <div className="flex min-h-screen flex-col">
      <Header />
      <main className="flex-1">
        <section className="relative overflow-hidden bg-gradient-to-b from-primary/5 via-background to-background py-20 md:py-32">
          <div className="container mx-auto px-4 text-center">
            <div className="max-w-3xl mx-auto">
              <span className="inline-block rounded-full bg-primary/10 px-4 py-1.5 text-sm font-medium text-primary mb-6">
                Personalized Demo
              </span>
              <h1 className="text-4xl md:text-6xl lg:text-7xl font-bold tracking-tight text-foreground">
                Request a Demo
              </h1>
              <p className="mt-6 text-lg md:text-xl text-muted-foreground max-w-2xl mx-auto">
                See the platform in action with a personalized walkthrough
                tailored to your retail vertical and specific challenges. No
                generic demos — just relevant insights for your business.
              </p>
            </div>
          </div>
        </section>

        <section className="py-10 md:py-16">
          <div className="container mx-auto px-4">
            <div className="max-w-2xl mx-auto">
              <div className="flex items-center justify-between mb-8">
                {steps.map((step, i) => (
                  <div
                    key={step.number}
                    className="flex flex-col items-center relative"
                  >
                    <div
                      className={`flex h-10 w-10 items-center justify-center rounded-full text-sm font-bold transition-all ${
                        i + 1 < activeStep
                          ? "bg-primary text-primary-foreground"
                          : i + 1 === activeStep
                            ? "bg-primary text-primary-foreground"
                            : "bg-muted text-muted-foreground"
                      }`}
                    >
                      {i + 1 < activeStep ? (
                        <svg
                          className="h-5 w-5"
                          fill="none"
                          viewBox="0 0 24 24"
                          stroke="currentColor"
                        >
                          <path
                            strokeLinecap="round"
                            strokeLinejoin="round"
                            strokeWidth={3}
                            d="M5 13l4 4L19 7"
                          />
                        </svg>
                      ) : (
                        step.number
                      )}
                    </div>
                    <div className="mt-2 text-center w-32">
                      <p
                        className={`font-medium text-sm ${i + 1 <= activeStep ? "text-foreground" : "text-muted-foreground"}`}
                      >
                        {step.title}
                      </p>
                      <p className="text-xs text-muted-foreground">
                        {step.description}
                      </p>
                    </div>
                    {i < steps.length - 1 && (
                      <div
                        className={`absolute top-5 left-1/2 w-full h-0.5 -translate-x-1/2 ${
                          i + 1 < activeStep ? "bg-primary" : "bg-muted"
                        }`}
                      />
                    )}
                  </div>
                ))}
              </div>

              <form onSubmit={handleSubmit} className="space-y-6" noValidate>
                {/* Step 1: Your Details */}
                {activeStep === 1 && (
                  <div className="animate-in slide-in-from-right-2">
                    <Card>
                      <CardHeader>
                        <CardTitle>Your Details</CardTitle>
                        <p className="text-muted-foreground">
                          Let us know who you are
                        </p>
                      </CardHeader>
                      <CardContent className="space-y-6">
                        <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                          <div>
                            <Label htmlFor="firstName">First Name *</Label>
                            <Input
                              id="firstName"
                              name="firstName"
                              value={formData.firstName}
                              onChange={handleChange("firstName")}
                              onBlur={handleBlur("firstName")}
                              placeholder="John"
                              aria-invalid={!!errors.firstName}
                              aria-describedby={
                                errors.firstName ? "firstName-error" : undefined
                              }
                            />
                            {errors.firstName && (
                              <p
                                id="firstName-error"
                                className="mt-1 text-sm text-corp-status-error"
                                role="alert"
                              >
                                {errors.firstName}
                              </p>
                            )}
                          </div>
                          <div>
                            <Label htmlFor="lastName">Last Name *</Label>
                            <Input
                              id="lastName"
                              name="lastName"
                              value={formData.lastName}
                              onChange={handleChange("firstName")}
                              onBlur={handleBlur("firstName")}
                              placeholder="Doe"
                              aria-invalid={!!errors.lastName}
                              aria-describedby={
                                errors.lastName ? "lastName-error" : undefined
                              }
                            />
                            {errors.lastName && (
                              <p
                                id="lastName-error"
                                className="mt-1 text-sm text-corp-status-error"
                                role="alert"
                              >
                                {errors.lastName}
                              </p>
                            )}
                          </div>
                          <div>
                            <Label htmlFor="email">Business Email *</Label>
                            <Input
                              id="email"
                              name="email"
                              type="email"
                              value={formData.email}
                              onChange={handleChange("firstName")}
                              onBlur={handleBlur("firstName")}
                              placeholder="john@company.com"
                              aria-invalid={!!errors.email}
                              aria-describedby={
                                errors.email ? "email-error" : undefined
                              }
                            />
                            {errors.email && (
                              <p
                                id="email-error"
                                className="mt-1 text-sm text-corp-status-error"
                                role="alert"
                              >
                                {errors.email}
                              </p>
                            )}
                          </div>
                          <div>
                            <Label htmlFor="phone">Phone Number</Label>
                            <Input
                              id="phone"
                              name="phone"
                              type="tel"
                              value={formData.phone}
                              onChange={handleChange("phone")}
                              placeholder="+1 (555) 123-4567"
                            />
                          </div>
                        </div>
                      </CardContent>
                    </Card>
                  </div>
                )}

                {/* Step 2: Company Info */}
                {activeStep === 2 && (
                  <div className="animate-in slide-in-from-right-2">
                    <Card>
                      <CardHeader>
                        <CardTitle>Company Information</CardTitle>
                        <p className="text-muted-foreground">
                          Tell us about your organization
                        </p>
                      </CardHeader>
                      <CardContent className="space-y-6">
                        <div>
                          <Label htmlFor="company">Company Name *</Label>
                          <Input
                            id="company"
                            name="company"
                            value={formData.company}
                            onChange={handleChange("company")}
                            onBlur={handleBlur("company")}
                            placeholder="Acme Retail Inc."
                            aria-invalid={!!errors.company}
                            aria-describedby={
                              errors.company ? "company-error" : undefined
                            }
                          />
                          {errors.company && (
                            <p
                              id="company-error"
                              className="mt-1 text-sm text-corp-status-error"
                              role="alert"
                            >
                              {errors.company}
                            </p>
                          )}
                        </div>
                        <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                          <div>
                            <Label htmlFor="role">Your Role *</Label>
                            <Select
                              value={formData.role}
                              onValueChange={(value) => {
                                setFormData((prev) => ({
                                  ...prev,
                                  role: value,
                                }));
                                const error = validateField("role", value);
                                setErrors((prev) => ({ ...prev, role: error }));
                              }}
                            >
                              <SelectTrigger>
                                <SelectValue placeholder="Select your role" />
                              </SelectTrigger>
                              <SelectContent>
                                {roles.map((r) => (
                                  <SelectItem key={r} value={r}>
                                    {r}
                                  </SelectItem>
                                ))}
                              </SelectContent>
                            </Select>
                            {errors.role && (
                              <p
                                className="mt-1 text-sm text-corp-status-error"
                                role="alert"
                              >
                                {errors.role}
                              </p>
                            )}
                          </div>
                          <div>
                            <Label htmlFor="employees">Company Size *</Label>
                            <Select
                              value={formData.employees}
                              onValueChange={(value) => {
                                setFormData((prev) => ({
                                  ...prev,
                                  employees: value,
                                }));
                                const error = validateField("employees", value);
                                setErrors((prev) => ({
                                  ...prev,
                                  employees: error,
                                }));
                              }}
                            >
                              <SelectTrigger>
                                <SelectValue placeholder="Select company size" />
                              </SelectTrigger>
                              <SelectContent>
                                {employeeOptions.map((opt) => (
                                  <SelectItem key={opt} value={opt}>
                                    {opt} employees
                                  </SelectItem>
                                ))}
                              </SelectContent>
                            </Select>
                            {errors.employees && (
                              <p
                                className="mt-1 text-sm text-corp-status-error"
                                role="alert"
                              >
                                {errors.employees}
                              </p>
                            )}
                          </div>
                          <div>
                            <Label htmlFor="industry">Industry *</Label>
                            <Select
                              value={formData.industry}
                              onValueChange={(value) => {
                                setFormData((prev) => ({
                                  ...prev,
                                  industry: value,
                                }));
                                const error = validateField("industry", value);
                                setErrors((prev) => ({
                                  ...prev,
                                  industry: error,
                                }));
                              }}
                            >
                              <SelectTrigger>
                                <SelectValue placeholder="Select your industry" />
                              </SelectTrigger>
                              <SelectContent>
                                {industries.map((opt) => (
                                  <SelectItem key={opt} value={opt}>
                                    {opt}
                                  </SelectItem>
                                ))}
                              </SelectContent>
                            </Select>
                            {errors.industry && (
                              <p
                                className="mt-1 text-sm text-corp-status-error"
                                role="alert"
                              >
                                {errors.industry}
                              </p>
                            )}
                          </div>
                        </div>
                      </CardContent>
                    </Card>
                  </div>
                )}

                {/* Step 3: Demo Requirements */}
                {activeStep === 3 && (
                  <div className="animate-in slide-in-from-right-2">
                    <Card>
                      <CardHeader>
                        <CardTitle>Demo Requirements</CardTitle>
                        <p className="text-muted-foreground">
                          What would you like to see?
                        </p>
                      </CardHeader>
                      <CardContent className="space-y-6">
                        <div>
                          <Label className="block">
                            Products of Interest *
                          </Label>
                          <p className="text-sm text-muted-foreground mb-3">
                            Select all that apply
                          </p>
                          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-3">
                            {productOptions.map((product) => (
                              <Label
                                key={product}
                                className="flex items-center gap-2 rounded-lg border p-3 cursor-pointer hover:bg-muted/50 transition-colors"
                              >
                                <Checkbox
                                  checked={formData.products.includes(product)}
                                  onChange={(e) =>
                                    handleProductChange(
                                      product,
                                      e.target.checked,
                                    )
                                  }
                                />
                                <span className="text-sm">{product}</span>
                              </Label>
                            ))}
                          </div>
                          {errors.products && (
                            <p
                              className="mt-1 text-sm text-corp-status-error"
                              role="alert"
                            >
                              {errors.products}
                            </p>
                          )}
                        </div>

                        <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                          <div>
                            <Label htmlFor="timeline">
                              Evaluation Timeline *
                            </Label>
                            <Select
                              value={formData.timeline}
                              onValueChange={(value) => {
                                setFormData((prev) => ({
                                  ...prev,
                                  timeline: value,
                                }));
                                const error = validateField("timeline", value);
                                setErrors((prev) => ({
                                  ...prev,
                                  timeline: error,
                                }));
                              }}
                            >
                              <SelectTrigger>
                                <SelectValue placeholder="When are you looking to evaluate?" />
                              </SelectTrigger>
                              <SelectContent>
                                {timelineOptions.map((opt) => (
                                  <SelectItem key={opt} value={opt}>
                                    {opt}
                                  </SelectItem>
                                ))}
                              </SelectContent>
                            </Select>
                            {errors.timeline && (
                              <p
                                className="mt-1 text-sm text-corp-status-error"
                                role="alert"
                              >
                                {errors.timeline}
                              </p>
                            )}
                          </div>
                        </div>

                        <div>
                          <Label htmlFor="useCase">
                            Primary Use Case / Challenges *
                          </Label>
                          <Textarea
                            id="useCase"
                            name="useCase"
                            value={formData.useCase}
                            onChange={handleChange("useCase")}
                            onBlur={handleBlur("useCase")}
                            rows={4}
                            placeholder="Describe your key challenges, what you're trying to achieve, and any specific scenarios you'd like us to demonstrate..."
                            aria-invalid={!!errors.useCase}
                            aria-describedby={
                              errors.useCase ? "useCase-error" : "useCase-hint"
                            }
                          />
                          {errors.useCase ? (
                            <p
                              id="useCase-error"
                              className="mt-1 text-sm text-corp-status-error"
                              role="alert"
                            >
                              {errors.useCase}
                            </p>
                          ) : (
                            <p
                              id="useCase-hint"
                              className="mt-1 text-sm text-muted-foreground"
                            >
                              Minimum 30 characters — the more detail, the
                              better we can tailor your demo
                            </p>
                          )}
                        </div>

                        <div className="flex items-start gap-3">
                          <Checkbox
                            id="consent"
                            name="consent"
                            checked={formData.consent}
                            onChange={(e) => {
                              const value = e.target.checked;
                              setFormData((prev) => ({
                                ...prev,
                                consent: value,
                              }));
                              const error = validateField("consent", value);
                              setErrors((prev) => ({
                                ...prev,
                                consent: error,
                              }));
                            }}
                            aria-invalid={!!errors.consent}
                            aria-describedby={
                              errors.consent ? "consent-error" : undefined
                            }
                          />
                          <Label
                            htmlFor="consent"
                            className="text-sm text-muted-foreground mt-1"
                          >
                            I agree to the{" "}
                            <Link
                              href="/privacy"
                              className="text-primary hover:underline"
                            >
                              Privacy Policy
                            </Link>{" "}
                            and consent to Retail Corp storing my information to
                            schedule and conduct the demo. *
                          </Label>
                        </div>
                        {errors.consent && (
                          <p
                            id="consent-error"
                            className="text-sm text-corp-status-error"
                            role="alert"
                          >
                            {errors.consent}
                          </p>
                        )}
                      </CardContent>
                    </Card>
                  </div>
                )}

                {/* Navigation Buttons */}
                <div className="flex items-center justify-between pt-4">
                  <Button
                    type="button"
                    variant="outline"
                    onClick={handleBack}
                    disabled={activeStep === 1}
                    className="w-full sm:w-auto"
                  >
                    Back
                  </Button>
                  {activeStep < 3 ? (
                    <Button
                      type="button"
                      onClick={handleNext}
                      className="w-full sm:w-auto ms-auto"
                    >
                      Next
                    </Button>
                  ) : (
                    <Button
                      type="submit"
                      size="lg"
                      disabled={isSubmitting}
                      className="w-full sm:w-auto ms-auto"
                    >
                      {isSubmitting ? "Submitting..." : "Request Demo"}
                    </Button>
                  )}
                </div>

                {submitStatus === "error" && (
                  <div
                    className="rounded-lg bg-corp-error-10 border border-corp-error-30 p-4 text-corp-status-error text-sm"
                    role="alert"
                  >
                    Failed to submit request. Please try again or email us
                    directly at sales@gulfretail.ai
                  </div>
                )}
              </form>
            </div>
          </div>
        </section>

        <section
          className="py-20 md:py-28 bg-muted/50"
          aria-labelledby="demo-types-heading"
        >
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2
                id="demo-types-heading"
                className="text-3xl md:text-4xl font-bold tracking-tight"
              >
                Demo Formats Available
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Choose the format that works best for your team
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-8">
              {demoFormats.map((df) => (
                <Card key={df.title} className="h-full">
                  <CardContent className="p-6 text-center">
                    <div className="mb-4 inline-flex h-16 w-16 items-center justify-center rounded-full bg-primary/10 text-primary mx-auto">
                      {df.icon}
                    </div>
                    <h3 className="text-xl font-semibold">{df.title}</h3>
                    <p className="mt-2 text-muted-foreground">
                      {df.description}
                    </p>
                    <ul className="mt-4 space-y-2 text-sm text-start text-muted-foreground">
                      {df.includes.map((item) => (
                        <li key={item} className="flex items-center gap-2">
                          <svg
                            className="h-4 w-4 text-primary"
                            fill="none"
                            viewBox="0 0 24 24"
                            stroke="currentColor"
                          >
                            <path
                              strokeLinecap="round"
                              strokeLinejoin="round"
                              strokeWidth={2}
                              d="M5 13l4 4L19 7"
                            />
                          </svg>
                          {item}
                        </li>
                      ))}
                    </ul>
                  </CardContent>
                </Card>
              ))}
            </div>
          </div>
        </section>
      </main>
      <Footer />
    </div>
  );
}

const demoFormats = [
  {
    title: "Executive Overview",
    description: "30-minute strategic walkthrough for leadership",
    icon: (
      <svg
        className="h-8 w-8"
        fill="none"
        viewBox="0 0 24 24"
        stroke="currentColor"
      >
        <path
          strokeLinecap="round"
          strokeLinejoin="round"
          strokeWidth={1.5}
          d="M9 19v-6a2 2 0 00-2-2H5a2 2 0 00-2 2v6a2 2 0 002 2h2a2 2 0 002-2zm0 0V9a2 2 0 012-2h2a2 2 0 012 2v10m-6 0a2 2 0 002 2h2a2 2 0 002-2m0 0V5a2 2 0 012-2h2a2 2 0 012 2v14a2 2 0 01-2 2h-2a2 2 0 01-2-2z"
        />
      </svg>
    ),
    includes: [
      "Business outcomes focus",
      "ROI modeling",
      "Competitive positioning",
      "Implementation roadmap",
    ],
  },
  {
    title: "Technical Deep Dive",
    description: "60-90 minute session for technical stakeholders",
    icon: (
      <svg
        className="h-8 w-8"
        fill="none"
        viewBox="0 0 24 24"
        stroke="currentColor"
      >
        <path
          strokeLinecap="round"
          strokeLinejoin="round"
          strokeWidth={1.5}
          d="M10 20l4-16m4 4l4 4-4 4M6 16l-4-4 4-4"
        />
      </svg>
    ),
    includes: [
      "Architecture & integrations",
      "API documentation",
      "Security & compliance",
      "Data model review",
    ],
  },
  {
    title: "Hands-On Workshop",
    description: "Half-day interactive session with your data",
    icon: (
      <svg
        className="h-8 w-8"
        fill="none"
        viewBox="0 0 24 24"
        stroke="currentColor"
      >
        <path
          strokeLinecap="round"
          strokeLinejoin="round"
          strokeWidth={1.5}
          d="M15.172 7l-6.586 6.586a2 2 0 102.828 2.828l6.414-6.586a4 4 0 00-5.656-5.656l-6.415 6.585a6 6 0 108.486 8.486l6.414-6.414a4 4 0 00-5.656-5.656z"
        />
      </svg>
    ),
    includes: [
      "Your data sandbox",
      "Use case configuration",
      "Team training",
      "Actionable next steps",
    ],
  },
];
