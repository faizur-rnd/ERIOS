"use client";

import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import Link from "next/link";
import { Button } from "@/components/ui/Button";
import { Card, CardContent } from "@/components/ui/Card";

export default function ProcurementIntelligencePage() {
  return (
    <div className="flex min-h-screen flex-col">
      <Header />
      <main className="flex-1">
        <section className="relative overflow-hidden bg-gradient-to-b from-primary/5 via-background to-background py-20 md:py-32">
          <div className="container mx-auto px-4">
            <div className="max-w-4xl">
              <nav className="mb-6 flex items-center gap-2 text-sm text-muted-foreground" aria-label="Breadcrumb">
                <Link href="/" className="hover:text-foreground">Home</Link>
                <span>/</span>
                <Link href="/products" className="hover:text-foreground">Products</Link>
                <span>/</span>
                <span className="text-foreground">Procurement Intelligence</span>
              </nav>
              <span className="inline-block rounded-full bg-primary/10 px-4 py-1.5 text-sm font-medium text-primary mb-6">
                Available Now
              </span>
              <h1 className="text-4xl md:text-6xl font-bold tracking-tight text-foreground">
                Procurement Intelligence
              </h1>
              <p className="mt-6 text-lg md:text-xl text-muted-foreground max-w-2xl">
                Automate purchase orders, vendor management, and cost optimization with intelligent procurement workflows.
                Improve procurement visibility, supplier evaluation, and purchase-order governance.
              </p>
              <div className="mt-10 flex flex-col sm:flex-row items-center justify-center gap-4">
                <Link href="/demo">
                  <Button size="lg">Request Demo</Button>
                </Link>
                <Link href="/contact">
                  <Button size="lg" variant="outline">Talk to Sales</Button>
                </Link>
              </div>
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28" aria-labelledby="capabilities-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="capabilities-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Key Capabilities
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                End-to-end procurement automation and optimization
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-8">
              {capabilities.map((cap) => (
                <CapabilityCard key={cap.title} capability={cap} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28 bg-muted/50" aria-labelledby="workflows-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="workflows-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Intelligent Workflows
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Automated processes that learn and improve over time
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-8">
              {workflows.map((wf) => (
                <WorkflowCard key={wf.title} workflow={wf} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28" aria-labelledby="vendor-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="vendor-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Vendor Management
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Comprehensive vendor lifecycle management
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
              {vendorFeatures.map((vf) => (
                <FeatureCard key={vf.title} feature={vf} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28 bg-primary text-primary-foreground" aria-labelledby="cta-heading">
          <div className="container mx-auto px-4 text-center">
            <h2 id="cta-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
              Transform Your Procurement Operations
            </h2>
            <p className="mt-4 text-lg md:text-xl opacity-90 max-w-2xl mx-auto">
              Automate routine tasks, optimize spend, and build stronger vendor relationships with AI-powered procurement.
            </p>
            <div className="mt-10 flex flex-col sm:flex-row items-center justify-center gap-4">
              <Link href="/demo">
                <Button size="lg" variant="secondary">Start Free Trial</Button>
              </Link>
              <Link href="/contact">
                <Button size="lg" variant="outline" className="border-primary-foreground text-primary-foreground hover:bg-primary-foreground/10">
                  Contact Sales
                </Button>
              </Link>
            </div>
          </div>
        </section>
      </main>
      <Footer />
    </div>
  );
}

const capabilities = [
  {
    title: "Automated PO Generation",
    description: "AI creates purchase orders from demand forecasts, inventory levels, and vendor agreements. Approval workflows with escalation.",
    icon: "FileText",
  },
  {
    title: "Vendor Scorecards",
    description: "Performance tracking across OTIF, quality, cost, sustainability, and collaboration. Automated scorecard generation and alerts.",
    icon: "Award",
  },
  {
    title: "Cost Analytics",
    description: "Spend analysis by category, vendor, region. Identify consolidation opportunities, maverick spend, and price variance.",
    icon: "DollarSign",
  },
  {
    title: "Contract Management",
    description: "Centralized repository with renewal alerts, compliance tracking, term extraction, and obligation management.",
    icon: "FileCheck",
  },
  {
    title: "Spend Optimization",
    description: "ML identifies savings opportunities: volume discounts, alternative vendors, specification standardization, demand shaping.",
    icon: "TrendingDown",
  },
  {
    title: "Three-Way Matching",
    description: "Automated PO, receipt, and invoice matching. Exception handling with AI-suggested resolutions and learning.",
    icon: "CheckCheck",
  },
];

const workflows = [
  {
    title: "Requisition to PO",
    description: "Employee submits requisition → AI validates against catalog/contracts → Auto-routes for approval → Generates PO → Sends to vendor",
    steps: ["Submit", "Validate", "Approve", "Generate", "Transmit"],
  },
  {
    title: "Invoice Processing",
    description: "Invoice received → OCR extraction → Three-way match → Exception routing → Approval → ERP posting → Payment scheduling",
    steps: ["Receive", "Extract", "Match", "Resolve", "Approve", "Post", "Pay"],
  },
  {
    title: "Vendor Onboarding",
    description: "Request initiated → Due diligence questionnaires → Risk scoring → Contract negotiation → System setup → Performance baseline",
    steps: ["Request", "Assess", "Score", "Negotiate", "Setup", "Baseline"],
  },
  {
    title: "Sourcing Events",
    description: "Requirement defined → RFx created → Vendor invited → Bids received → AI analysis → Award recommendation → Contract execution",
    steps: ["Define", "Create", "Invite", "Receive", "Analyze", "Recommend", "Execute"],
  },
];

const vendorFeatures = [
  {
    title: "Qualification & Risk",
    description: "Financial health, compliance, ESG, geographic risk scoring with continuous monitoring",
  },
  {
    title: "Performance Management",
    description: "KPIs, SLAs, scorecards, improvement plans, collaboration portals, joint business planning",
  },
  {
    title: "Relationship Intelligence",
    description: "Interaction history, contract utilization, strategic alignment, innovation tracking",
  },
];

const icons: Record<string, React.ReactNode> = {
  FileText: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 12h6m-6 4h6m2 5H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z" />
    </svg>
  ),
  Award: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z" />
    </svg>
  ),
  DollarSign: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 8c-1.657 0-3 .895-3 2s1.343 2 3 2 3 .895 3 2-1.343 2-3 2m0-8c1.11 0 2.08.402 2.599 1M12 8V7m0 1v8m0 0v1m0-1c-1.11 0-2.08-.402-2.599-1M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
    </svg>
  ),
  FileCheck: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z" />
    </svg>
  ),
  TrendingDown: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M13 17h8m0 0V9m0 8l-8-8-4 4-6-6" />
    </svg>
  ),
  CheckCheck: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z" />
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 12l2 2 4-4" />
    </svg>
  ),
  ArrowRight: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M17 8l4 4m0 0l-4 4m4-4H3" />
    </svg>
  ),
  Shield: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z" />
    </svg>
  ),
  Handshake: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M18.671 3.143a9.024 9.024 0 00-12.668 0 9.024 9.024 0 000 12.715.987.987 0 00.693-.23l1.754-1.814a19.176 19.176 0 004.513 2.43c1.834.613 3.75.612 5.583 0a19.17 19.17 0 004.514-2.43l1.753 1.814a.987.987 0 00.693.23 9.024 9.024 0 000-12.715 9.024 9.024 0 00-12.668 0z" />
    </svg>
  ),
  Lightbulb: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9.663 17h4.673M12 3v1m6.364 1.636l-.707.707M21 12h-1M4 12H3m3.343-5.657l-.707-.707m2.828 9.9a5 5 0 117.072 0l-.548.547A3.374 3.374 0 0014 18.469V19a2 2 0 11-4 0v-.531c0-.895-.356-1.754-.988-2.386l-.548-.547z" />
    </svg>
  ),
};

function CapabilityCard({ capability }: { capability: typeof capabilities[0] }) {
  return (
    <Card className="h-full transition-shadow hover:shadow-md">
      <CardContent className="p-6">
        <div className="mb-4 inline-flex h-12 w-12 items-center justify-center rounded-lg bg-primary/10 text-primary">
          {icons[capability.icon]}
        </div>
        <h3 className="text-xl font-semibold">{capability.title}</h3>
        <p className="mt-2 text-muted-foreground">{capability.description}</p>
      </CardContent>
    </Card>
  );
}

function WorkflowCard({ workflow }: { workflow: typeof workflows[0] }) {
  return (
    <Card className="h-full">
      <CardContent className="p-6">
        <h3 className="text-xl font-semibold">{workflow.title}</h3>
        <p className="mt-2 text-muted-foreground mb-4">{workflow.description}</p>
        <div className="flex items-center justify-center gap-2 flex-wrap">
          {workflow.steps.map((step, i) => (
            <span key={step} className="flex items-center gap-1">
              <span className="rounded-full bg-primary/10 px-3 py-1 text-sm font-medium text-primary">
                {step}
              </span>
              {i < workflow.steps.length - 1 && <span className="text-muted-foreground">{icons.ArrowRight}</span>}
            </span>
          ))}
        </div>
      </CardContent>
    </Card>
  );
}

function FeatureCard({ feature }: { feature: typeof vendorFeatures[0] }) {
  return (
    <Card>
      <CardContent className="p-6">
        <h3 className="text-lg font-semibold">{feature.title}</h3>
        <p className="mt-2 text-sm text-muted-foreground">{feature.description}</p>
      </CardContent>
    </Card>
  );
}