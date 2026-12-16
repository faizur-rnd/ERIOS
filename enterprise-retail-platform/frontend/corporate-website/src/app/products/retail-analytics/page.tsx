"use client";

import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import Link from "next/link";
import { Button } from "@/components/ui/Button";
import { Card, CardContent } from "@/components/ui/Card";

export default function RetailAnalyticsPage() {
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
                <span className="text-foreground">Retail Analytics</span>
              </nav>
              <span className="inline-block rounded-full bg-primary/10 px-4 py-1.5 text-sm font-medium text-primary mb-6">
                Available Now
              </span>
              <h1 className="text-4xl md:text-6xl font-bold tracking-tight text-foreground">
                Retail Analytics
              </h1>
              <p className="mt-6 text-lg md:text-xl text-muted-foreground max-w-2xl">
                Real-time dashboards for sales, inventory, and operational metrics across your entire store network.
                Make data-driven decisions with confidence.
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
                Comprehensive analytics built for retail decision-makers
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-8">
              {capabilities.map((cap) => (
                <CapabilityCard key={cap.title} capability={cap} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28 bg-muted/50" aria-labelledby="dashboards-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="dashboards-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Pre-Built Dashboards
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Out-of-the-box views for every role and use case
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-8">
              {dashboards.map((db) => (
                <DashboardCard key={db.title} dashboard={db} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28" aria-labelledby="features-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="features-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Advanced Features
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Enterprise-grade analytics capabilities
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
              {advancedFeatures.map((af) => (
                <FeatureCard key={af.title} feature={af} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28 bg-primary text-primary-foreground" aria-labelledby="cta-heading">
          <div className="container mx-auto px-4 text-center">
            <h2 id="cta-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
              Unlock the Power of Your Retail Data
            </h2>
            <p className="mt-4 text-lg md:text-xl opacity-90 max-w-2xl mx-auto">
              Join retailers using real-time analytics to drive growth, optimize operations, and exceed customer expectations.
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
    title: "Executive Dashboards",
    description: "C-suite views with revenue, margin, traffic, and conversion KPIs. Drill from enterprise to store level instantly.",
    icon: "BarChart3",
  },
  {
    title: "Store Performance",
    description: "Compare stores across regions, formats, and cohorts. Identify top performers and stores needing attention.",
    icon: "TrendingUp",
  },
  {
    title: "Customer Analytics",
    description: "Lifetime value, segmentation, basket analysis, and loyalty insights. Understand what drives repeat purchases.",
    icon: "Users",
  },
  {
    title: "Product & Category Analytics",
    description: "Sell-through, margin analysis, substitution effects, and assortment optimization by category and SKU.",
    icon: "Package",
  },
  {
    title: "Custom KPI Builder",
    description: "Define your own metrics with drag-and-drop formulas. Share across teams with role-based permissions.",
    icon: "Settings",
  },
  {
    title: "Automated Reporting",
    description: "Scheduled email/Slack reports with anomaly alerts. Morning briefings, weekly summaries, monthly board packs.",
    icon: "Mail",
  },
];

const dashboards = [
  {
    title: "Executive Overview",
    description: "Enterprise health at a glance: revenue vs plan, comp sales, margin trends, inventory turns, labor productivity.",
    metrics: ["Revenue", "Comp Sales", "Gross Margin", "Inventory Turns"],
  },
  {
    title: "Store Operations",
    description: "Daily sales, traffic, conversion, ATV, units per transaction, labor hours vs plan, shrink by store.",
    metrics: ["Conversion", "ATV", "UPT", "Labor %"],
  },
  {
    title: "Merchandising",
    description: "Sell-through by week, weeks of supply, markdown %, IMU vs actual, new product launch tracking.",
    metrics: ["Sell-Through", "WOS", "Markdown %", "IMU"],
  },
  {
    title: "Customer Insights",
    description: "New vs returning, frequency, recency, basket size, category affinity, loyalty tier migration.",
    metrics: ["LTV", "Frequency", "Basket Size", "Retention"],
  },
  {
    title: "Omnichannel",
    description: "BOPIS performance, ship-from-store, online vs in-store attribution, channel contribution by region.",
    metrics: ["BOPIS Rate", "SFS %", "Channel Mix", "Attribution"],
  },
  {
    title: "Loss Prevention",
    description: "Shrink trends, exception-based reporting, ORC patterns, audit scores, recovery rates by region.",
    metrics: ["Shrink %", "Exceptions", "Audit Score", "Recovery"],
  },
];

const advancedFeatures = [
  {
    title: "Real-Time Data",
    description: "Sub-second query performance on billions of rows with columnar storage",
  },
  {
    title: "Self-Service BI",
    description: "Drag-and-drop report builder, ad-hoc analysis, no SQL required",
  },
  {
    title: "Embedded Analytics",
    description: "White-label dashboards for franchisees, vendors, and partners",
  },
  {
    title: "Data Governance",
    description: "Lineage tracking, certified metrics, row-level security, audit logs",
  },
];

const icons: Record<string, React.ReactNode> = {
  BarChart3: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 19v-6a2 2 0 00-2-2H5a2 2 0 00-2 2v6a2 2 0 002 2h2a2 2 0 002-2zm0 0V9a2 2 0 012-2h2a2 2 0 012 2v10m-6 0a2 2 0 002 2h2a2 2 0 002-2m0 0V5a2 2 0 012-2h2a2 2 0 012 2v14a2 2 0 01-2 2h-2a2 2 0 01-2-2z" />
    </svg>
  ),
  TrendingUp: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M13 7h8m0 0v8m0-8l-8 8-4-4-6 6" />
    </svg>
  ),
  Users: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 4.354a4 4 0 110 5.292M15 21H3v-1a6 6 0 0112 0v1zm0 0h6v-1a6 6 0 00-9-5.197M13 7a4 4 0 11-8 0 4 4 0 018 0z" />
    </svg>
  ),
  Package: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M20 7l-8-4-8 4m16 0l-8 4m8-4v10l-8 4m0-10L4 7m8 4v10M4 7v10l8 4" />
    </svg>
  ),
  Settings: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M10.325 4.317c.426-1.756 2.924-1.756 3.35 0a1.724 1.724 0 002.573 1.066c1.543-.94 3.31.826 2.37 2.37a1.724 1.724 0 001.065 2.572c1.756.426 1.756 2.924 0 3.35a1.724 1.724 0 00-1.066 2.573c.94 1.543-.826 3.31-2.37 2.37a1.724 1.724 0 00-2.572 1.065c-.426 1.756-2.924 1.756-3.35 0a1.724 1.724 0 00-2.573-1.066c-1.543.94-3.31-.826-2.37-2.37a1.724 1.724 0 00-1.065-2.572c-1.756-.426-1.756-2.924 0-3.35a1.724 1.724 0 001.066-2.573c-.94-1.543.826-3.31 2.37-2.37.996.608 2.296.07 2.572-1.065z" />
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M15 12a3 3 0 11-6 0 3 3 0 016 0z" />
    </svg>
  ),
  Mail: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M3 8l7.89 5.26a2 2 0 002.22 0L21 8M5 19h14a2 2 0 002-2V7a2 2 0 00-2-2H5a2 2 0 00-2 2v10a2 2 0 002 2z" />
    </svg>
  ),
  Sunrise: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 3v1m0 16v1m9-9h-1M4 12H3m15.364 6.364l-.707-.707M6.343 6.343l-.707-.707m12.728 0l-.707.707M6.343 17.657l-.707.707M16 12a4 4 0 11-8 0 4 4 0 018 0z" />
    </svg>
  ),
  Zap: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M13 10V3L4 14h7v7l9-11h-7z" />
    </svg>
  ),
  Share2: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M8.684 13.342C8.886 12.938 9 12.482 9 12c0-.482-.114-.938-.316-1.342m0 2.684a3 3 0 110-2.684m0 2.684l6.632 3.316m-6.632-6l6.632-3.316m0 0a3 3 0 105.367-2.684 3 3 0 00-5.367 2.684zm0 9.316a3 3 0 105.368 2.684 3 3 0 00-5.368-2.684z" />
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

function DashboardCard({ dashboard }: { dashboard: typeof dashboards[0] }) {
  return (
    <Card className="h-full">
      <CardContent className="p-6">
        <h3 className="text-xl font-semibold">{dashboard.title}</h3>
        <p className="mt-2 text-muted-foreground mb-4">{dashboard.description}</p>
        <div className="flex flex-wrap gap-2">
          {dashboard.metrics.map((metric) => (
            <span key={metric} className="rounded-full bg-primary/10 px-3 py-1 text-sm font-medium text-primary">
              {metric}
            </span>
          ))}
        </div>
      </CardContent>
    </Card>
  );
}

function FeatureCard({ feature }: { feature: typeof advancedFeatures[0] }) {
  return (
    <Card>
      <CardContent className="p-6">
        <h3 className="text-lg font-semibold">{feature.title}</h3>
        <p className="mt-2 text-sm text-muted-foreground">{feature.description}</p>
      </CardContent>
    </Card>
  );
}