"use client";

import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import Link from "next/link";
import { Button } from "@/components/ui/Button";
import { Card, CardContent } from "@/components/ui/Card";

const products = [
  {
    title: "Enterprise AI Assistant",
    description: "Conversational AI with RAG-powered knowledge retrieval for instant answers to operational questions.",
    icon: "MessageSquare",
    href: "/products/ai-assistant",
    features: ["Natural language queries", "Document intelligence", "Multi-language support", "Role-based responses"],
    status: "Available",
  },
  {
    title: "Retail Analytics",
    description: "Real-time dashboards for sales, inventory, and operational metrics across your entire store network.",
    icon: "BarChart3",
    href: "/products/retail-analytics",
    features: ["Executive dashboards", "Store performance", "Customer analytics", "Custom KPIs"],
    status: "Available",
  },
  {
    title: "Inventory Intelligence",
    description: "Smart inventory management with automated reorder points, transfer recommendations, and stock optimization.",
    icon: "Package",
    href: "/products/inventory-intelligence",
    features: ["Real-time stock levels", "Automated reordering", "Inter-store transfers", "Expiry management"],
    status: "Available",
  },
  {
    title: "Procurement Intelligence",
    description: "Automate purchase orders, vendor management, and cost optimization with intelligent procurement workflows.",
    icon: "ShoppingCart",
    href: "/products/procurement-intelligence",
    features: ["Vendor scorecards", "Cost analytics", "Contract management", "Spend optimization"],
    status: "Available",
  },
  {
    title: "Demand Forecasting",
    description: "ML-powered demand forecasting with confidence intervals to reduce stockouts and overstock.",
    icon: "TrendingUp",
    href: "/products/demand-forecasting",
    features: ["Scenario modeling", "Seasonal patterns", "Promotion impact", "Confidence ranges"],
    status: "Available",
  },
  {
    title: "Knowledge Hub",
    description: "Centralized knowledge management with AI-powered search, document processing, and expert routing.",
    icon: "BookOpen",
    href: "/products/knowledge-hub",
    features: ["Document ingestion", "Semantic search", "Expert routing", "Version control"],
    status: "Beta",
  },
  {
    title: "Executive Intelligence",
    description: "Strategic insights and predictive analytics for C-suite decision making across the retail enterprise.",
    icon: "Target",
    href: "/products/executive-intelligence",
    features: ["Strategic KPIs", "Market trends", "Competitive analysis", "Board reporting"],
    status: "Coming Soon",
  },
  {
    title: "Store Operations",
    description: "Daily operational tools for store managers including task management, checklists, and compliance tracking.",
    icon: "ClipboardCheck",
    href: "/products/store-operations",
    features: ["Task management", "Opening checklists", "Compliance tracking", "Shift handover"],
    status: "Beta",
  },
  {
    title: "AI Agents",
    description: "Autonomous AI agents for specialized retail tasks: replenishment, pricing, merchandising, and more.",
    icon: "Bot",
    href: "/products/ai-agents",
    features: ["Replenishment agent", "Pricing agent", "Merchandising agent", "Custom agents"],
    status: "Coming Soon",
  },
];

const statusColors: Record<string, string> = {
  Available: "bg-corp-status-success text-corp-on-dark",
  Beta: "bg-corp-status-warning text-corp-on-dark",
  "Coming Soon": "bg-corp-status-info text-corp-on-dark",
};

const icons: Record<string, React.ReactNode> = {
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
  Package: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M20 7l-8-4-8 4m16 0l-8 4m8-4v10l-8 4m0-10L4 7m8 4v10M4 7v10l8 4" />
    </svg>
  ),
  ShoppingCart: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M16 11V7a4 4 0 00-8 0v4M5 9h14l1 12H4L5 9z" />
    </svg>
  ),
  TrendingUp: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M13 7h8m0 0v8m0-8l-8 8-4-4-6 6" />
    </svg>
  ),
  BookOpen: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 6.253v13m0-13C10.832 5.477 9.246 5 7.5 5S4.168 5.477 3 6.253v13C4.168 18.477 5.754 18 7.5 18s3.332.477 4.5 1.253m0-13C13.168 5.477 14.754 5 16.5 5c1.747 0 3.332.477 4.5 1.253v13C19.832 18.477 18.247 18 16.5 18c-1.746 0-3.332.477-4.5 1.253" />
    </svg>
  ),
  Target: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z" />
    </svg>
  ),
  ClipboardCheck: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 5H7a2 2 0 00-2 2v12a2 2 0 002 2h10a2 2 0 002-2V7a2 2 0 00-2-2h-2M9 5a2 2 0 002 2h2a2 2 0 002-2M9 5a2 2 0 012-2h2a2 2 0 012 2m-6 9l2 2 4-4" />
    </svg>
  ),
  Bot: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9.75 17L9 20l-1 1h8l-1-1-.75-3M3 13h18M5 17h14a2 2 0 002-2V5a2 2 0 00-2-2H5a2 2 0 00-2 2v10a2 2 0 002 2z" />
    </svg>
  ),
};

export default function ProductsPage() {
  return (
    <div className="flex min-h-screen flex-col">
      <Header />
      <main className="flex-1">
        {/* Hero Section */}
        <section className="relative overflow-hidden bg-gradient-to-b from-primary/5 via-background to-background py-20 md:py-32">
          <div className="container mx-auto px-4 text-center">
            <div className="max-w-3xl mx-auto">
              <span className="inline-block rounded-full bg-primary/10 px-4 py-1.5 text-sm font-medium text-primary mb-6">
                Our Product Ecosystem
              </span>
              <h1 className="text-4xl md:text-6xl lg:text-7xl font-bold tracking-tight text-foreground">
                Products Built for
                <br />
                <span className="text-primary">Modern Retail</span>
              </h1>
              <p className="mt-6 text-lg md:text-xl text-muted-foreground max-w-2xl mx-auto">
                A unified platform of AI-powered modules that work together to transform every aspect of your retail operations.
                Each product is powerful on its own — transformative when combined.
              </p>
            </div>
          </div>
        </section>

        {/* Product Grid */}
        <section className="py-20 md:py-28" aria-labelledby="products-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="products-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                All Products
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Explore our complete suite of retail intelligence modules
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-8">
              {products.map((product) => (
                <ProductCard key={product.title} product={product} />
              ))}
            </div>

            {/* Platform Integration Note */}
            <div className="mt-16 p-8 bg-primary/5 rounded-2xl text-center">
              <h3 className="text-2xl font-bold text-foreground mb-4">One Unified Platform</h3>
              <p className="text-lg text-muted-foreground max-w-2xl mx-auto mb-6">
                All products share a common data foundation, AI models, and security framework. Deploy individually or as an integrated suite —
                the choice is yours.
              </p>
              <div className="flex flex-col sm:flex-row items-center justify-center gap-4">
                <Link href="/demo">
                  <Button size="lg">Request Platform Demo</Button>
                </Link>
                <Link href="/contact">
                  <Button size="lg" variant="outline">Talk to Sales</Button>
                </Link>
              </div>
            </div>
          </div>
        </section>

        {/* Integration Section */}
        <section className="py-20 md:py-28 bg-muted/50" aria-labelledby="integration-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="integration-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Seamless Integration
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Our products connect with your existing systems — ERP, POS, WMS, and more
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-8">
              <IntegrationCard
                title="ERP Systems"
                description="SAP, Oracle, Microsoft Dynamics, NetSuite, and custom ERP integrations"
                icon="Database"
              />
              <IntegrationCard
                title="POS Systems"
                description="Lightspeed, Square, Toast, Shopify POS, and major retail POS platforms"
                icon="CreditCard"
              />
              <IntegrationCard
                title="Warehouse & Logistics"
                description="Manhattan, Blue Yonder, HighJump, and WMS/3PL integrations"
                icon="Truck"
              />
            </div>
          </div>
        </section>
      </main>
      <Footer />
    </div>
  );
}

function ProductCard({ product }: { product: typeof products[0] }) {
  return (
    <Card className="h-full flex flex-col transition-shadow hover:shadow-xl">
      <CardContent className="p-6 flex-1 flex flex-col">
        <div className="mb-4 inline-flex h-12 w-12 items-center justify-center rounded-lg bg-primary/10 text-primary">
          {icons[product.icon]}
        </div>
        <div className="flex items-center justify-between mb-3">
          <h3 className="text-xl font-semibold">{product.title}</h3>
          <span className={`rounded-full px-2.5 py-0.5 text-xs font-medium ${statusColors[product.status]}`}>
            {product.status}
          </span>
        </div>
        <p className="text-muted-foreground mb-4 flex-1">{product.description}</p>
        <ul className="space-y-2 mb-6 flex-1">
          {product.features.map((feature) => (
            <li key={feature} className="flex items-center gap-2 text-sm text-muted-foreground">
              <svg className="h-4 w-4 text-primary" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M5 13l4 4L19 7" />
              </svg>
              {feature}
            </li>
          ))}
        </ul>
        <Link href={product.href} className="inline-flex items-center gap-2 text-primary font-medium hover:underline">
          Learn more
          <svg className="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M13 7l5 5m0 0l-5 5m5-5H6" />
          </svg>
        </Link>
      </CardContent>
    </Card>
  );
}

function IntegrationCard({ title, description, icon }: { title: string; description: string; icon: string }) {
  const integrationIcons: Record<string, React.ReactNode> = {
    Database: (
      <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M4 7v10c0 2.21 3.582 4 8 4s8-1.79 8-4V7M4 7c0 2.21 3.582 4 8 4s8-1.79 8-4M4 7c0-2.21 3.582-4 8-4s8 1.79 8 4m0 5c0 2.21-3.582 4-8 4s-8-1.79-8-4" />
      </svg>
    ),
    CreditCard: (
      <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M3 10h18M7 15h1m4 0h1m-7 4h12a3 3 0 003-3V8a3 3 0 00-3-3H6a3 3 0 00-3 3v8a3 3 0 003 3z" />
      </svg>
    ),
    Truck: (
      <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M13 16V6a1 1 0 00-1-1H4a1 1 0 00-1 1v10a1 1 0 001 1h2m6 0h1a1 1 0 011 1v3m-3-3l3-3m3 3l-3-3" />
      </svg>
    ),
  };

  return (
    <Card>
      <CardContent className="p-6 text-center">
        <div className="mx-auto mb-4 inline-flex h-12 w-12 items-center justify-center rounded-lg bg-primary/10 text-primary">
          {integrationIcons[icon]}
        </div>
        <h3 className="text-xl font-semibold">{title}</h3>
        <p className="mt-2 text-muted-foreground">{description}</p>
      </CardContent>
    </Card>
  );
}