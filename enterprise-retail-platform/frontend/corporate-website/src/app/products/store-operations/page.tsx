"use client";

import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import Link from "next/link";
import { Button } from "@/components/ui/Button";
import { Card, CardContent } from "@/components/ui/Card";

export default function StoreOperationsPage() {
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
                <span className="text-foreground">Store Operations</span>
              </nav>
              <span className="inline-block rounded-full bg-corp-warning-10 text-corp-status-warning px-4 py-1.5 text-sm font-medium mb-6">
                Beta
              </span>
              <h1 className="text-4xl md:text-6xl font-bold tracking-tight text-foreground">
                Store Operations
              </h1>
              <p className="mt-6 text-lg md:text-xl text-muted-foreground max-w-2xl">
                Daily operational tools for store managers including task management, checklists, compliance tracking, and shift handover.
                Run stores flawlessly, every day.
              </p>
              <div className="mt-10 flex flex-col sm:flex-row items-center justify-center gap-4">
                <Link href="/demo">
                  <Button size="lg">Request Beta Access</Button>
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
                Operational excellence at store level
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-8">
              {capabilities.map((cap) => (
                <CapabilityCard key={cap.title} capability={cap} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28 bg-muted/50" aria-labelledby="modules-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="modules-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Core Modules
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Purpose-built tools for store execution
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-8">
              {modules.map((mod) => (
                <ModuleCard key={mod.title} module={mod} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28" aria-labelledby="mobile-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="mobile-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Mobile-First Design
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Built for associates on the floor, not managers in the office
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
              {mobileFeatures.map((mf) => (
                <FeatureCard key={mf.title} feature={mf} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28 bg-primary text-primary-foreground" aria-labelledby="cta-heading">
          <div className="container mx-auto px-4 text-center">
            <h2 id="cta-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
              Empower Your Store Teams
            </h2>
            <p className="mt-4 text-lg md:text-xl opacity-90 max-w-2xl mx-auto">
              Give associates the tools they need to execute flawlessly. Join the beta and transform store operations.
            </p>
            <div className="mt-10 flex flex-col sm:flex-row items-center justify-center gap-4">
              <Link href="/demo">
                <Button size="lg" variant="secondary">Request Beta Access</Button>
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
    title: "Task Management",
    description: "Centralized task assignment, tracking, and completion. Recurring tasks, priorities, due dates, and photo verification.",
    icon: "CheckSquare",
  },
  {
    title: "Opening Checklists",
    description: "Digital checklists with conditional logic, photo evidence, timestamps, and auto-escalation for missed items.",
    icon: "ClipboardCheck",
  },
  {
    title: "Compliance Tracking",
    description: "Food safety, labor law, fire code, accessibility, and brand standards. Automated audits and corrective actions.",
    icon: "Shield",
  },
  {
    title: "Shift Handover",
    description: "Structured handover notes, incident logs, priority tasks, and KPI snapshots. Seamless transitions 24/7.",
    icon: "SunMoon",
  },
  {
    title: "Communication Hub",
    description: "Announcements, polls, recognition, and direct messaging. Targeted by role, location, or tenure.",
    icon: "MessageSquare",
  },
  {
    title: "Performance Dashboards",
    description: "Frequent KPIs for sales, conversion, labor, shrink, and customer satisfaction. Gamified leaderboards.",
    icon: "BarChart3",
  },
];

const modules = [
  {
    title: "Daily Execution",
    description: "Opening/closing routines, hourly checks, break scheduling, cleanup rotations, and end-of-day reconciliation.",
    features: ["Smart checklists", "Photo verification", "Auto-escalation", "Digital signatures"],
  },
  {
    title: "Workforce Management",
    description: "Schedule adherence, break compliance, overtime alerts, labor budget tracking, and coverage optimization.",
    features: ["Schedule sync", "Break tracking", "OT alerts", "Budget vs actual"],
  },
  {
    title: "Loss Prevention",
    description: "Exception reporting, ORC awareness, audit workflows, investigation case management, and recovery tracking.",
    features: ["POS exceptions", "Case management", "Evidence vault", "Trend analysis"],
  },
  {
    title: "Visual Merchandising",
    description: "Planogram compliance, fixture audits, seasonal transitions, promotional execution, and photo validation.",
    features: ["Planogram check", "Photo compare", "Seasonal calendar", "Compliance scoring"],
  },
];

const mobileFeatures = [
  {
    title: "Offline-First",
    description: "Full functionality without connectivity. Syncs automatically when online.",
  },
  {
    title: "Voice Commands",
    description: "Hands-free task completion, note-taking, and search via voice.",
  },
  {
    title: "Wearable Support",
    description: "Apple Watch / Wear OS companion for glances, haptics, and quick actions.",
  },
];

const icons: Record<string, React.ReactNode> = {
  CheckSquare: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 5H7a2 2 0 00-2 2v12a2 2 0 002 2h10a2 2 0 002-2V7a2 2 0 00-2-2h-2M9 5a2 2 0 002 2h2a2 2 0 002-2M9 5a2 2 0 012-2h2a2 2 0 012 2m-6 9l2 2 4-4" />
    </svg>
  ),
  ClipboardCheck: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 5H7a2 2 0 00-2 2v12a2 2 0 002 2h10a2 2 0 002-2V7a2 2 0 00-2-2h-2M9 5a2 2 0 002 2h2a2 2 0 002-2M9 5a2 2 0 012-2h2a2 2 0 012 2m-6 9l2 2 4-4" />
    </svg>
  ),
  Shield: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z" />
    </svg>
  ),
  SunMoon: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 3v1m0 16v1m9-9h-1M4 12H3m15.364 6.364l-.707-.707M6.343 6.343l-.707-.707m12.728 0l-.707.707M6.343 17.657l-.707.707M16 12a4 4 0 11-8 0 4 4 0 018 0z" />
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M21 12.79A9 9 0 1111.21 3 7 7 0 0021 12.79z" />
    </svg>
  ),
  MessageSquare: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M8 12h4M8 12l2-2m0 4l2 2m-6 4a2 2 0 100-4 2 2 0 000 4zm8 0a2 2 0 100-4 2 2 0 000 4z" />
    </svg>
  ),
  BarChart3: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 19v-6a2 2 0 00-2-2H5a2 2 0 00-2 2v6a2 2 0 002 2h2a2 2 0 002-2zm0 0V9a2 2 0 012-2h2a2 2 0 012 2v10m-6 0a2 2 0 002 2h2a2 2 0 002-2m0 0V5a2 2 0 012-2h2a2 2 0 012 2v14a2 2 0 01-2 2h-2a2 2 0 01-2-2z" />
    </svg>
  ),
  Smartphone: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 18h.01M8 21h8a2 2 0 002-2V5a2 2 0 00-2-2H8a2 2 0 00-2 2v14a2 2 0 002 2z" />
    </svg>
  ),
  Mic: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M19 11a7 7 0 01-7 7m0 0a7 7 0 01-7-7m7 7v4m0 0H8m4 0h12m-4 0a3 3 0 01-3-3V5a3 3 0 116 0v6a3 3 0 01-3 3z" />
    </svg>
  ),
  Watch: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z" />
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M16.5 3.75a2.25 2.25 0 113.061 3.06 2.25 2.25 0 01-3.061-3.06zM9.75 20.25a2.25 2.25 0 113.061-3.06 2.25 2.25 0 01-3.061 3.06z" />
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

function ModuleCard({ module }: { module: typeof modules[0] }) {
  return (
    <Card className="h-full">
      <CardContent className="p-6">
        <h3 className="text-xl font-semibold">{module.title}</h3>
        <p className="mt-2 text-muted-foreground mb-4">{module.description}</p>
        <ul className="space-y-2">
          {module.features.map((feature) => (
            <li key={feature} className="flex items-center gap-2 text-sm text-muted-foreground">
              <svg className="h-4 w-4 text-primary" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M5 13l4 4L19 7" />
              </svg>
              {feature}
            </li>
          ))}
        </ul>
      </CardContent>
    </Card>
  );
}

function FeatureCard({ feature }: { feature: typeof mobileFeatures[0] }) {
  return (
    <Card className="text-center">
      <CardContent className="p-6">
        <h3 className="text-lg font-semibold">{feature.title}</h3>
        <p className="mt-2 text-sm text-muted-foreground">{feature.description}</p>
      </CardContent>
    </Card>
  );
}