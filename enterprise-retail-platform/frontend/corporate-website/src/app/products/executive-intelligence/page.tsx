"use client";

import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import Link from "next/link";
import { Button } from "@/components/ui/Button";
import { Card, CardContent } from "@/components/ui/Card";

export default function ExecutiveIntelligencePage() {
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
                <span className="text-foreground">Executive Intelligence</span>
              </nav>
              <span className="inline-block rounded-full bg-corp-border-70 text-corp-heading px-4 py-1.5 text-sm font-medium mb-6">
                Coming Soon
              </span>
              <h1 className="text-4xl md:text-6xl font-bold tracking-tight text-foreground">
                Executive Intelligence
              </h1>
              <p className="mt-6 text-lg md:text-xl text-muted-foreground max-w-2xl">
                Strategic insights and predictive analytics for C-suite decision making across the retail enterprise.
                Transform data into competitive advantage.
              </p>
              <div className="mt-10 flex flex-col sm:flex-row items-center justify-center gap-4">
                <Link href="/demo">
                  <Button size="lg">Join Waitlist</Button>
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
                Strategic intelligence for executive decision-making
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-8">
              {capabilities.map((cap) => (
                <CapabilityCard key={cap.title} capability={cap} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28 bg-muted/50" aria-labelledby="focus-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="focus-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Strategic Focus Areas
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Pre-built intelligence modules for key executive concerns
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-8">
              {focusAreas.map((fa) => (
                <FocusCard key={fa.title} area={fa} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28" aria-labelledby="features-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="features-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Platform Features
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Built for the way executives work
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
              {features.map((f) => (
                <FeatureCard key={f.title} feature={f} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28 bg-primary text-primary-foreground" aria-labelledby="cta-heading">
          <div className="container mx-auto px-4 text-center">
            <h2 id="cta-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
              Lead with Intelligence
            </h2>
            <p className="mt-4 text-lg md:text-xl opacity-90 max-w-2xl mx-auto">
              Be the first to access executive-grade predictive analytics. Join the waitlist for early access.
            </p>
            <div className="mt-10 flex flex-col sm:flex-row items-center justify-center gap-4">
              <Link href="/demo">
                <Button size="lg" variant="secondary">Join Waitlist</Button>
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
    title: "Strategic KPIs",
    description: "Unified view of enterprise health: revenue, margin, comp sales, customer LTV, employee productivity, ESG metrics.",
    icon: "Target",
  },
  {
    title: "Market Trends",
    description: "Macro indicators, consumer sentiment, competitive intelligence, category trends, and demographic shifts.",
    icon: "TrendingUp",
  },
  {
    title: "Competitive Analysis",
    description: "Share of wallet, pricing intelligence, assortment gaps, promotional cadence, and new entrant tracking.",
    icon: "BarChart3",
  },
  {
    title: "Predictive Scenarios",
    description: "Monte Carlo simulations for capital allocation, store expansion, M&A impact, and risk-adjusted returns.",
    icon: "GitBranch",
  },
  {
    title: "Board Reporting",
    description: "Automated board packs with narrative commentary, variance analysis, forward guidance, and KPI deep-dives.",
    icon: "FileText",
  },
  {
    title: "Capital Allocation",
    description: "ROI modeling for capex, remodeling, technology, and omnichannel investments. Portfolio optimization.",
    icon: "DollarSign",
  },
];

const focusAreas = [
  {
    title: "Growth Strategy",
    description: "White space analysis, new market entry, format optimization, channel strategy, M&A targeting.",
    metrics: ["TAM/SAM/SOM", "Site scoring", "Cannibalization", "Payback period"],
  },
  {
    title: "Margin Expansion",
    description: "Pricing power analysis, private label penetration, supply chain optimization, shrink reduction.",
    metrics: ["Price elasticity", "Cost-to-serve", "Mix shift", "Vendor leverage"],
  },
  {
    title: "Customer Centricity",
    description: "Lifetime value optimization, churn prediction, personalization ROI, loyalty economics, omnichannel journey.",
    metrics: ["LTV/CAC", "Retention curves", "Cross-sell", "Channel preference"],
  },
  {
    title: "Operational Excellence",
    description: "Labor productivity, inventory efficiency, store standards, technology ROI, process automation.",
    metrics: ["Sales/sq ft", "Labor %", "Inventory turns", "Automation rate"],
  },
];

const features = [
  {
    title: "Mobile-First",
    description: "Native iOS/Android apps for executives on the go. Offline sync, push alerts.",
  },
  {
    title: "Natural Language",
    description: "Query data with natural language questions",
  },
  {
    title: "Collaborative",
    description: "Annotations, scenario sharing, decision logs, and approval workflows built in.",
  },
  {
    title: "Secure by Design",
    description: "SOC2, encryption, RBAC, audit logs, data residency. Executive-grade security.",
  },
];

const icons: Record<string, React.ReactNode> = {
  Target: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z" />
    </svg>
  ),
  TrendingUp: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M13 7h8m0 0v8m0-8l-8 8-4-4-6 6" />
    </svg>
  ),
  BarChart3: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 19v-6a2 2 0 00-2-2H5a2 2 0 00-2 2v6a2 2 0 002 2h2a2 2 0 002-2zm0 0V9a2 2 0 012-2h2a2 2 0 012 2v10m-6 0a2 2 0 002 2h2a2 2 0 002-2m0 0V5a2 2 0 012-2h2a2 2 0 012 2v14a2 2 0 01-2 2h-2a2 2 0 01-2-2z" />
    </svg>
  ),
  GitBranch: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M6 18L18 6M6 6l12 12" />
    </svg>
  ),
  FileText: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 12h6m-6 4h6m2 5H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z" />
    </svg>
  ),
  DollarSign: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 8c-1.657 0-3 .895-3 2s1.343 2 3 2 3 .895 3 2-1.343 2-3 2m0-8c1.11 0 2.08.402 2.599 1M12 8V7m0 1v8m0 0v1m0-1c-1.11 0-2.08-.402-2.599-1M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
    </svg>
  ),
  ArrowRight: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M17 8l4 4m0 0l-4 4m4-4H3" />
    </svg>
  ),
  Smartphone: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 18h.01M8 21h8a2 2 0 002-2V5a2 2 0 00-2-2H8a2 2 0 00-2 2v14a2 2 0 002 2z" />
    </svg>
  ),
  MessageSquare: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M8 12h4M8 12l2-2m0 4l2 2m-6 4a2 2 0 100-4 2 2 0 000 4zm8 0a2 2 0 100-4 2 2 0 000 4z" />
    </svg>
  ),
  Users2: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M17 20h5v-2a3 3 0 00-5.356-1.857M17 20H7m10 0v-2c0-.656-.126-1.283-.356-1.857M7 20H2v-2a3 3 0 015.356-1.857M7 20v-2c0-.656.126-1.283.356-1.857m0 0a5.002 5.002 0 019.288 0M15 7a3 3 0 11-6 0 3 3 0 016 0zm6 3a2 2 0 11-4 0 2 2 0 014 0zM7 10a2 2 0 11-4 0 2 2 0 014 0z" />
    </svg>
  ),
  Shield: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z" />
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

function FocusCard({ area }: { area: typeof focusAreas[0] }) {
  return (
    <Card className="h-full">
      <CardContent className="p-6">
        <h3 className="text-xl font-semibold">{area.title}</h3>
        <p className="mt-2 text-muted-foreground mb-4">{area.description}</p>
        <div className="flex flex-wrap gap-2">
          {area.metrics.map((metric) => (
            <span key={metric} className="rounded-full bg-primary/10 px-3 py-1 text-sm font-medium text-primary">
              {metric}
            </span>
          ))}
        </div>
      </CardContent>
    </Card>
  );
}

function FeatureCard({ feature }: { feature: typeof features[0] }) {
  return (
    <Card>
      <CardContent className="p-6">
        <h3 className="text-lg font-semibold">{feature.title}</h3>
        <p className="mt-2 text-sm text-muted-foreground">{feature.description}</p>
      </CardContent>
    </Card>
  );
}