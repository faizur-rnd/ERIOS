"use client";

import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import Link from "next/link";
import { Button } from "@/components/ui/Button";
import { Card, CardContent } from "@/components/ui/Card";

export default function EnterpriseIntegrationsPage() {
  return (
    <div className="flex min-h-screen flex-col">
      <Header />
      <main className="flex-1">
        <section className="relative overflow-hidden bg-gradient-to-b from-primary/5 via-background to-background py-20 md:py-32">
          <div className="container mx-auto px-4 text-center">
            <div className="max-w-3xl mx-auto">
              <span className="inline-block rounded-full bg-primary/10 px-4 py-1.5 text-sm font-medium text-primary mb-6">
                Seamless Connectivity
              </span>
              <h1 className="text-4xl md:text-6xl lg:text-7xl font-bold tracking-tight text-foreground">
                Enterprise Integrations
                <br />
                <span className="text-primary">Connect Everything</span>
              </h1>
              <p className="mt-6 text-lg md:text-xl text-muted-foreground max-w-2xl mx-auto">
                Pre-built connectors for your retail technology stack. ERP, POS, WMS, e-commerce,
                and more — integrated with enterprise-grade reliability.
              </p>
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28" aria-labelledby="categories-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="categories-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Integration Categories
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Comprehensive coverage across the retail technology landscape
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-8">
              {categories.map((cat) => (
                <CategoryCard key={cat.title} category={cat} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28 bg-muted/50" aria-labelledby="featured-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="featured-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Featured Integrations
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Deep, bi-directional integrations with market-leading platforms
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-8">
              {featuredIntegrations.map((fi) => (
                <FeaturedIntegrationCard key={fi.name} integration={fi} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28" aria-labelledby="approach-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="approach-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Our Integration Approach
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Built for reliability, scalability, and maintainability
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-8">
              {approach.map((a, i) => (
                <ApproachCard key={a.title} approach={a} index={i + 1} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28 bg-primary text-primary-foreground" aria-labelledby="cta-heading">
          <div className="container mx-auto px-4 text-center">
            <h2 id="cta-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
              Need a Custom Integration?
            </h2>
            <p className="mt-4 text-lg md:text-xl opacity-90 max-w-2xl mx-auto">
              Our integration team builds custom connectors for proprietary or niche systems.
              Let's discuss your requirements.
            </p>
            <div className="mt-10 flex flex-col sm:flex-row items-center justify-center gap-4">
              <Link href="/contact">
                <Button size="lg" variant="secondary">Discuss Custom Integration</Button>
              </Link>
              <Link href="/contact">
                <Button size="lg" variant="outline" className="border-primary-foreground text-primary-foreground hover:bg-primary-foreground/10">
                  View API Docs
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

const categories = [
  {
    title: "ERP Systems",
    description: "Core financials, supply chain, and operations",
    systems: ["SAP S/4HANA", "Oracle Fusion", "Microsoft Dynamics 365", "NetSuite", "Infor", "Epicor"],
    icon: "Database",
  },
  {
    title: "POS Systems",
    description: "Point of sale, payments, and customer engagement",
    systems: ["Lightspeed", "Square", "Toast", "Shopify POS", "NCR", "Verifone", "Ingenico"],
    icon: "CreditCard",
  },
  {
    title: "WMS & Supply Chain",
    description: "Warehouse, transportation, and logistics",
    systems: ["Manhattan", "Blue Yonder", "HighJump", "Körber", "Softeon", "Deposco"],
    icon: "Truck",
  },
  {
    title: "E-Commerce",
    description: "Digital commerce platforms and marketplaces",
    systems: ["Shopify Plus", "BigCommerce", "Adobe Commerce", "Salesforce Commerce", "VTEX", "commercetools"],
    icon: "Globe",
  },
  {
    title: "CRM & Loyalty",
    description: "Customer data, marketing, and loyalty programs",
    systems: ["Salesforce", "Microsoft Dynamics", "Braze", "Klaviyo", "Antavo", "Annex Cloud"],
    icon: "Users",
  },
  {
    title: "HR & Workforce",
    description: "Human capital, scheduling, and labor management",
    systems: ["Workday", "UKG", "ADP", "Ceridian", "Legion", "Deputy", "HotSchedules"],
    icon: "Briefcase",
  },
  {
    title: "Analytics & BI",
    description: "Business intelligence and data visualization",
    systems: ["Tableau", "Power BI", "Looker", "Snowflake", "Databricks", "Redshift"],
    icon: "BarChart3",
  },
  {
    title: "IoT & Edge",
    description: "Sensors, cameras, and edge computing",
    systems: ["Azure IoT", "AWS IoT", "Google Cloud IoT", "Cisco Meraki", "Samsara"],
    icon: "Cpu",
  },
  {
    title: "Custom & Legacy",
    description: "Proprietary systems, mainframes, and custom apps",
    systems: ["Mainframe (MQ/JMS)", "Custom REST/SOAP", "Flat files (SFTP)", "Database direct"],
    icon: "Code",
  },
];

const featuredIntegrations = [
  {
    name: "SAP S/4HANA",
    category: "ERP",
    description: "SAP integration with pre-built content for retail: material master, purchase orders, goods receipt, invoice verification, stock transfer, and financial posting. Supports IDoc, OData, and BAPI interfaces.",
    features: ["Stock sync", "PO automation", "Financial reconciliation", "Batch management"],
    logo: "SAP",
  },
  {
    name: "Oracle Fusion Cloud",
    category: "ERP",
    description: "Oracle Cloud native integration using REST APIs and Oracle Integration Cloud. Covers inventory, procurement, financials, and order management with pre-built mappings for retail processes.",
    features: ["Inventory visibility", "Procure-to-pay", "Intercompany", "Multi-org support"],
    logo: "Oracle",
  },
  {
    name: "Microsoft Dynamics 365",
    category: "ERP",
    description: "Dataverse-based integration with dual-write support. Commerce, Finance, and Supply Chain modules. Power Platform extensibility for custom workflows.",
    features: ["Dual-write sync", "Power Automate", "Retail SDK", "Commerce Scale Unit"],
    logo: "MS",
  },
  {
    name: "Manhattan Active WM",
    category: "WMS",
    description: "Cloud-native WMS integration with inventory visibility, wave management, labor management, and slotting optimization. Event streaming for frequent updates.",
    features: ["Inventory sync", "Wave optimization", "Labor tracking", "Event streaming"],
    logo: "MH",
  },
  {
    name: "Shopify Plus",
    category: "E-Commerce",
    description: "Headless commerce integration with Storefront API, Admin API, and webhooks. Inventory sync, order routing, customer sync, and B2B support.",
    features: ["Inventory sync", "Order management", "Customer 360", "B2B wholesale"],
    logo: "Shopify",
  },
  {
    name: "Salesforce Commerce Cloud",
    category: "E-Commerce",
    description: "SFRA and PWA Kit compatible. B2C and B2B commerce. AI integration for recommendations. Order management with distributed order routing.",
    features: ["AI recommendations", "Order routing", "B2B commerce", "PWA support"],
    logo: "SFCC",
  },
];

const approach = [
  {
    title: "Pre-Built Connectors",
    description: "Pre-built connectors maintained by our team. Regular updates for API versions. Configurable mappings, no code required.",
  },
  {
    title: "Integration Platform",
    description: "iPaaS with visual designer, data transformation, error handling, monitoring, and alerting. Self-service for simple integrations.",
  },
  {
    title: "Managed Services",
    description: "Our experts design, build, and operate your integrations. 24/7 monitoring, proactive maintenance, and SLA-backed reliability.",
  },
];

const icons: Record<string, React.ReactNode> = {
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
  Globe: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M21 12a9 9 0 01-9 9M9 9a9 9 0 00-9 9M3.322 3.322l4.243 4.243M20.656 20.656l-4.243-4.243M9 21h.01M15 3h.01M21 9h-.01M3 9h.01" />
    </svg>
  ),
  Users: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 4.354a4 4 0 110 5.292M15 21H3v-1a6 6 0 0112 0v1zm0 0h6v-1a6 6 0 00-9-5.197M13 7a4 4 0 11-8 0 4 4 0 018 0z" />
    </svg>
  ),
  Briefcase: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M21 13.255A23.931 23.931 0 0112 15c-3.183 0-6.22-.62-9-1.745M16 6V4a2 2 0 00-2-2h-4a2 2 0 00-2 2v2m4 6h.01M5 17h14v1.75A2.862 2.862 0 0118 22H6a2.862 2.862 0 01-2.86-2.86V17z" />
    </svg>
  ),
  BarChart3: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 19v-6a2 2 0 00-2-2H5a2 2 0 00-2 2v6a2 2 0 002 2h2a2 2 0 002-2zm0 0V9a2 2 0 012-2h2a2 2 0 012 2v10m-6 0a2 2 0 002 2h2a2 2 0 002-2m0 0V5a2 2 0 012-2h2a2 2 0 012 2v14a2 2 0 01-2 2h-2a2 2 0 01-2-2z" />
    </svg>
  ),
  Cpu: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 3v2m6-2v2M9 19v2m6-2v2M5 9H3m2 6H3m18-6h-2m2 6h-2M7 19h10a2 2 0 002-2V7a2 2 0 00-2-2H7a2 2 0 00-2 2v10a2 2 0 002 2zM7 7h10v10H7V7z" />
    </svg>
  ),
  Code: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M10 20l4-16m4 4l4 4-4 4M6 16l-4-4 4-4" />
    </svg>
  ),
  Check: (
    <svg className="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M5 13l4 4L19 7" />
    </svg>
  ),
  ArrowRight: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M17 8l4 4m0 0l-4 4m4-4H3" />
    </svg>
  ),
  Zap: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M13 10V3L4 14h7v7l9-11h-7z" />
    </svg>
  ),
  Shield: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z" />
    </svg>
  ),
  Wrench: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M14.75 9.5L8 16.25l-1.5 1.5 6.75-6.75 1.5-1.5 4 4-4 4" />
    </svg>
  ),
  Cloud: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M18 10h-1.334a6.667 6.667 0 01-12 0H6a6 6 0 00-6 6v8a2 2 0 002 2h12a2 2 0 002-2v-8a2 2 0 00-2-2z" />
    </svg>
  ),
};

function CategoryCard({ category }: { category: typeof categories[0] }) {
  return (
    <Card className="h-full transition-shadow hover:shadow-md">
      <CardContent className="p-6">
        <div className="mb-4 inline-flex h-12 w-12 items-center justify-center rounded-lg bg-primary/10 text-primary">
          {icons[category.icon]}
        </div>
        <h3 className="text-xl font-semibold">{category.title}</h3>
        <p className="mt-1 text-sm text-muted-foreground mb-4">{category.description}</p>
        <div className="flex flex-wrap gap-2 mb-4">
          {category.systems.map((s) => (
            <span key={s} className="rounded-full bg-muted px-2.5 py-0.5 text-xs font-medium text-muted-foreground">
              {s}
            </span>
          ))}
        </div>
        <Link href="/contact" className="inline-flex items-center gap-2 text-primary font-medium hover:underline text-sm">
          View all connectors
          {icons.ArrowRight}
        </Link>
      </CardContent>
    </Card>
  );
}

function FeaturedIntegrationCard({ integration }: { integration: typeof featuredIntegrations[0] }) {
  return (
    <Card className="h-full">
      <CardContent className="p-6">
        <div className="flex items-center gap-3 mb-4">
          <div className="h-12 w-12 rounded-lg bg-primary/10 flex items-center justify-center text-primary font-bold text-lg">
            {integration.logo}
          </div>
          <div>
            <h3 className="text-xl font-semibold">{integration.name}</h3>
            <span className="rounded-full bg-primary/10 px-2 py-0.5 text-xs font-medium text-primary">
              {integration.category}
            </span>
          </div>
        </div>
        <p className="text-muted-foreground mb-4">{integration.description}</p>
        <ul className="space-y-2">
          {integration.features.map((f) => (
            <li key={f} className="flex items-center gap-2 text-sm text-muted-foreground">
              {icons.Check}
              {f}
            </li>
          ))}
        </ul>
      </CardContent>
    </Card>
  );
}

function ApproachCard({ approach, index }: { approach: { title: string; description: string }; index: number }) {
  return (
    <Card className="relative">
      <CardContent className="p-6 text-center">
        <div className="mb-4 inline-flex h-16 w-16 items-center justify-center rounded-full bg-primary/10 text-primary text-2xl font-bold">
          {index}
        </div>
        <h3 className="text-xl font-semibold">{approach.title}</h3>
        <p className="mt-2 text-muted-foreground">{approach.description}</p>
      </CardContent>
    </Card>
  );
}