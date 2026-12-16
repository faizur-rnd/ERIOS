"use client";

import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import Link from "next/link";
import { Button } from "@/components/ui/Button";
import { Card, CardContent } from "@/components/ui/Card";

export default function InventoryIntelligencePage() {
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
                <span className="text-foreground">Inventory Intelligence</span>
              </nav>
              <span className="inline-block rounded-full bg-primary/10 px-4 py-1.5 text-sm font-medium text-primary mb-6">
                Available Now
              </span>
              <h1 className="text-4xl md:text-6xl font-bold tracking-tight text-foreground">
                Inventory Intelligence
              </h1>
              <p className="mt-6 text-lg md:text-xl text-muted-foreground max-w-2xl">
                Smart inventory management with automated reorder points, transfer recommendations, and stock optimization.
                Improve inventory visibility and replenishment decisions across locations.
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
                End-to-end inventory optimization powered by ML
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
                Modular components that work together or independently
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-8">
              {modules.map((mod) => (
                <ModuleCard key={mod.title} module={mod} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28" aria-labelledby="results-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="results-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Proven Results
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Measurable impact across retail verticals
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-4 gap-6">
              {results.map((r) => (
                <ResultCard key={r.metric} result={r} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28 bg-primary text-primary-foreground" aria-labelledby="cta-heading">
          <div className="container mx-auto px-4 text-center">
            <h2 id="cta-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
              Optimize Your Inventory Today
            </h2>
            <p className="mt-4 text-lg md:text-xl opacity-90 max-w-2xl mx-auto">
              Reduce carrying costs while improving availability. See how leading retailers balance service levels with efficiency.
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
    title: "Stock Visibility",
    description: "Single view of inventory across all locations, channels, and in-transit. Updated frequently via POS integration.",
    icon: "Package",
  },
  {
    title: "Automated Reorder Points",
    description: "ML calculates optimal reorder points and quantities per SKU/location. Adapts to seasonality, trends, and lead time variability.",
    icon: "RotateCcw",
  },
  {
    title: "Inter-Store Transfers",
    description: "AI identifies surplus/deficit pairs and recommends transfers. Routes optimized for cost, speed, and pack sizes.",
    icon: "ArrowRightLeft",
  },
  {
    title: "Expiry & Freshness Management",
    description: "FIFO/FEFO enforcement, markdown optimization for perishables, waste reduction alerts, donation routing.",
    icon: "Calendar",
  },
  {
    title: "Assortment Optimization",
    description: "Space-aware allocation, cluster-based planograms, new store initialization, localization by demographics.",
    icon: "LayoutGrid",
  },
  {
    title: "Vendor Collaboration",
    description: "Shared forecasts, VMI support, PO automation, delivery performance scorecards, collaborative planning.",
    icon: "Handshake",
  },
];

const modules = [
  {
    title: "Replenishment Engine",
    description: "Continuous optimization of order quantities, frequencies, and timing. Handles MOQs, pack sizes, lead times, and service level targets.",
    features: ["Dynamic safety stock", "Lead time modeling", "Service level optimization", "Promotion-aware ordering"],
  },
  {
    title: "Allocation & Distribution",
    description: "Initial allocation for new products, push vs pull logic, warehouse-to-store flow optimization, cross-dock support.",
    features: ["Size curve optimization", "Store clustering", "Fair share allocation", "Pre-pack optimization"],
  },
  {
    title: "Inventory Analytics",
    description: "Aging analysis, turn rates, GMROI, stockout root cause, excess identification, slow-mover strategies.",
    features: ["Aging buckets", "Turn optimization", "Dead stock identification", "Markdown planning"],
  },
];

const results = [
  { metric: "Baseline", label: "Stockout Visibility", description: "Measure service levels before rollout" },
  { metric: "Baseline", label: "Excess Inventory", description: "Measure carrying and aging levels" },
  { metric: "Baseline", label: "Inventory Turns", description: "Track capital efficiency over time" },
  { metric: "Baseline", label: "Waste & Markdowns", description: "Measure perishables and aging risk" },
];

const icons: Record<string, React.ReactNode> = {
  Package: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M20 7l-8-4-8 4m16 0l-8 4m8-4v10l-8 4m0-10L4 7m8 4v10M4 7v10l8 4" />
    </svg>
  ),
  RotateCcw: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15" />
    </svg>
  ),
  ArrowRightLeft: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M13.828 10.172a4 4 0 00-5.656 0l-4 4a4 4 0 105.656 5.656l1.102-1.101m-.758-4.899a4 4 0 005.656 0l4-4a4 4 0 00-5.656-5.656l-1.1 1.1" />
    </svg>
  ),
  Calendar: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M8 7V3m8 4V3m-9 8h10M5 21h14a2 2 0 002-2V7a2 2 0 00-2-2H5a2 2 0 00-2 2v12a2 2 0 002 2z" />
    </svg>
  ),
  LayoutGrid: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M4 6a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2H6a2 2 0 01-2-2V6zM14 6a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2h-2a2 2 0 01-2-2V6zM4 16a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2H6a2 2 0 01-2-2v-2zM14 16a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2h-2a2 2 0 01-2-2v-2z" />
    </svg>
  ),
  Handshake: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M18.671 3.143a9.024 9.024 0 00-12.668 0 9.024 9.024 0 000 12.715.987.987 0 00.693-.23l1.754-1.814a19.176 19.176 0 004.513 2.43c1.834.613 3.75.612 5.583 0a19.17 19.17 0 004.514-2.43l1.753 1.814a.987.987 0 00.693.23 9.024 9.024 0 000-12.715 9.024 9.024 0 00-12.668 0z" />
    </svg>
  ),
  TrendingUp: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M13 7h8m0 0v8m0-8l-8 8-4-4-6 6" />
    </svg>
  ),
  DollarSign: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 8c-1.657 0-3 .895-3 2s1.343 2 3 2 3 .895 3 2-1.343 2-3 2m0-8c1.11 0 2.08.402 2.599 1M12 8V7m0 1v8m0 0v1m0-1c-1.11 0-2.08-.402-2.599-1M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
    </svg>
  ),
  RefreshCw: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15" />
    </svg>
  ),
  Leaf: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 3c0 1.191-.569 2.237-1.414 2.828-.713.497-1.293 1.062-1.707 1.707A6.473 6.473 0 003 12c0 1.527.418 2.956 1.114 4.243.497.713 1.062 1.293 1.707 1.707.845.591 1.891 1.159 2.828 1.414 1.191 0 2.237-.569 2.828-1.414.713-.497 1.293-1.062 1.707-1.707A6.473 6.473 0 0112 21c1.527 0 2.956-.418 4.243-1.114.713-.497 1.293-1.062 1.707-1.707.845-.591 1.891-1.159 2.828-1.414 1.191 0 2.237-.569 2.828-1.414.713-.497 1.293-1.062 1.707-1.707A6.474 6.474 0 0121 12c0-1.527-.418-2.956-1.114-4.243-.497-.713-1.062-1.293-1.707-1.707-.845-.591-1.891-1.159-2.828-1.414" />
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

function ResultCard({ result }: { result: typeof results[0] }) {
  return (
    <Card className="text-center">
      <CardContent className="p-6">
        <div className="text-4xl font-bold text-primary">{result.metric}</div>
        <h3 className="mt-2 text-lg font-semibold">{result.label}</h3>
        <p className="mt-1 text-sm text-muted-foreground">{result.description}</p>
      </CardContent>
    </Card>
  );
}