"use client";

import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import Link from "next/link";
import { Button } from "@/components/ui/Button";
import { Card, CardContent } from "@/components/ui/Card";

export default function IndustriesPage() {
  return (
    <div className="flex min-h-screen flex-col">
      <Header />
      <main className="flex-1">
        <section className="relative overflow-hidden bg-gradient-to-b from-primary/5 via-background to-background py-20 md:py-32">
          <div className="container mx-auto px-4 text-center">
            <div className="max-w-3xl mx-auto">
              <span className="inline-block rounded-full bg-primary/10 px-4 py-1.5 text-sm font-medium text-primary mb-6">
                Industries We Serve
              </span>
              <h1 className="text-4xl md:text-6xl lg:text-7xl font-bold tracking-tight text-foreground">
                Built for
                <br />
                <span className="text-primary">Modern Retail</span>
              </h1>
              <p className="mt-6 text-lg md:text-xl text-muted-foreground max-w-2xl mx-auto">
                Deep domain expertise across retail verticals. Our platform adapts to the unique challenges
                of each industry while sharing a common data and AI foundation.
              </p>
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28" aria-labelledby="industries-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="industries-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Retail Verticals
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Specialized solutions for every retail format
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-8">
              {industries.map((ind) => (
                <IndustryCard key={ind.title} industry={ind} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28 bg-muted/50" aria-labelledby="capabilities-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="capabilities-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Cross-Industry Capabilities
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Shared platform features that benefit every vertical
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
              {crossCapabilities.map((cc) => (
                <FeatureCard key={cc.title} feature={cc} />
              ))}
            </div>
          </div>
        </section>


        <section className="py-20 md:py-28 bg-primary text-primary-foreground" aria-labelledby="cta-heading">
          <div className="container mx-auto px-4 text-center">
            <h2 id="cta-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
              See How We Transform Your Industry
            </h2>
            <p className="mt-4 text-lg md:text-xl opacity-90 max-w-2xl mx-auto">
              Schedule a personalized demo tailored to your retail vertical and specific challenges.
            </p>
            <div className="mt-10 flex flex-col sm:flex-row items-center justify-center gap-4">
              <Link href="/demo">
                <Button size="lg" variant="secondary">Request Industry Demo</Button>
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

const industries = [
  {
    title: "Grocery & Supermarkets",
    description: "Fresh management, perishables optimization, promotions, loyalty, and omnichannel fulfillment for high-frequency shopping.",
    challenges: ["Fresh waste reduction", "Promo effectiveness", "BOPIS efficiency", "Labor optimization"],
    icon: "ShoppingCart",
    color: "text-corp-status-success",
  },
  {
    title: "Fashion & Apparel",
    description: "Size curve optimization, seasonal transitions, replenishment, allocation, and trend-responsive merchandising.",
    challenges: ["Size availability", "Seasonal markdowns", "Fast fashion speed", "Omnichannel returns"],
    icon: "Shirt",
    color: "text-corp-accent",
  },
  {
    title: "Electronics & Appliances",
    description: "High-value SKU management, warranty tracking, serial numbers, installation services, and trade-in programs.",
    challenges: ["Shrink prevention", "Warranty management", "Install coordination", "Trade-in valuation"],
    icon: "Smartphone",
    color: "text-corp-status-info",
  },
  {
    title: "Home Improvement",
    description: "Large format stores, contractor sales, rental equipment, project planning, and pro loyalty programs.",
    challenges: ["Bulk/heavy items", "Contractor pricing", "Rental tracking", "Project fulfillment"],
    icon: "Hammer",
    color: "text-corp-status-warning",
  },
  {
    title: "Specialty Retail",
    description: "Niche categories, expert-assisted sales, subscription models, community events, and personalized recommendations.",
    challenges: ["Expert knowledge", "Subscription mgmt", "Community building", "Personalization"],
    icon: "Gem",
    color: "text-corp-accent",
  },
  {
    title: "Convenience & Forecourt",
    description: "High-velocity SKUs, fuel integration, food service, age verification, and 24/7 operations with minimal staff.",
    challenges: ["Fuel integration", "Food safety", "Age compliance", "Labor efficiency"],
    icon: "Fuel",
    color: "text-corp-status-error",
  },
  {
    title: "Department Stores",
    description: "Multi-category, concession management, omnichannel returns, personal shopping, and brand partnership analytics.",
    challenges: ["Concession mgmt", "Cross-category", "Personal shopping", "Brand analytics"],
    icon: "Building2",
    color: "text-corp-status-info",
  },
  {
    title: "Pharmacy & Health",
    description: "Prescription workflows, regulated compliance, OTC adjacencies, immunizations, and medication adherence.",
    challenges: ["Rx compliance", "Controlled substances", "Adherence programs", "Clinical services"],
    icon: "Pill",
    color: "text-corp-status-success",
  },
  {
    title: "Automotive Aftermarket",
    description: "Fitment data, core returns, warranty, installer network, DIY vs pro segmentation, and catalog management.",
    challenges: ["Fitment accuracy", "Core management", "Warranty claims", "Catalog richness"],
    icon: "Car",
    color: "text-corp-secondary",
  },
];

const crossCapabilities = [
  {
    title: "Unified Commerce",
    description: "Single view of inventory, customer, and orders across all channels and touchpoints.",
  },
  {
    title: "AI-Powered Forecasting",
    description: "ML models trained on retail data that adapt to each vertical's demand patterns.",
  },
  {
    title: "Vendor Collaboration",
    description: "Shared forecasts, VMI, and performance scorecards across all supplier relationships.",
  },
  {
    title: "Compliance & Audit",
    description: "Configurable workflows for industry-specific regulations: food safety, pharma, age-restricted, etc.",
  },
];

const icons: Record<string, React.ReactNode> = {
  ShoppingCart: (
    <svg className="h-8 w-8" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M16 11V7a4 4 0 00-8 0v4M5 9h14l1 12H4L5 9z" />
    </svg>
  ),
  Shirt: (
    <svg className="h-8 w-8" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M20.38 3.43l-2.83 2.83A1 1 0 0117 5.41V19a2 2 0 01-2 2H9a2 2 0 01-2-2V5.41a1 1 0 01.55-.98l2.83-2.83A1 1 0 0111 1.41h2a1 1 0 01.55.16z" />
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M15 13V9m0 0l-4 4m4-4l4 4" />
    </svg>
  ),
  Smartphone: (
    <svg className="h-8 w-8" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 18h.01M8 21h8a2 2 0 002-2V5a2 2 0 00-2-2H8a2 2 0 00-2 2v14a2 2 0 002 2z" />
    </svg>
  ),
  Hammer: (
    <svg className="h-8 w-8" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M15.172 7l-6.586 6.586a2 2 0 102.828 2.828l6.414-6.586a4 4 0 00-5.656-5.656l-6.415 6.585a6 6 0 108.486 8.486l6.414-6.414a4 4 0 00-5.656-5.656z" />
    </svg>
  ),
  Gem: (
    <svg className="h-8 w-8" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M5 3l14 9-7 15-7-15 14-9z" />
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 3v18M5 12l7 7.5" />
    </svg>
  ),
  Fuel: (
    <svg className="h-8 w-8" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M3.055 11H5a2 2 0 012 2v1a2 2 0 002 2 2 2 0 012 2v2.945M8 3.935V5.5A2.5 2.5 0 0010.5 8H15a4.5 4.5 0 004.5-4.5V5.5a2.5 2.5 0 10-5 0v1.5" />
    </svg>
  ),
  Building2: (
    <svg className="h-8 w-8" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M19 21V5a2 2 0 00-2-2H7a2 2 0 00-2 2v16m14 0h2m-2 0h-5m-9 0H3m2 0h5M9 7h1m-1 4h1m4-4h1m-1 4h1m-5 10v-5a1 1 0 011-1h2a1 1 0 011 1v5m-4 0h4" />
    </svg>
  ),
  Pill: (
    <svg className="h-8 w-8" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M11 4a2 2 0 114 0v1a1 1 0 001 1h3a1 1 0 011 1v3a1 1 0 01-1 1h-1a2 2 0 000 4h1a1 1 0 011 1v3a1 1 0 01-1 1H10a1 1 0 01-1-1v-3a1 1 0 011-1h1a2 2 0 100-4H9a1 1 0 01-1-1V7a1 1 0 011-1h3a1 1 0 001-1V4z" />
    </svg>
  ),
  Car: (
    <svg className="h-8 w-8" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M5 17h14M6 17l1-5h10l1 5M8 12l1-3h6l1 3M7 17v2m10-2v2" />
      <circle cx="7.5" cy="16.5" r="1" />
      <circle cx="16.5" cy="16.5" r="1" />
    </svg>
  ),
  ArrowRight: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M17 8l4 4m0 0l-4 4m4-4H3" />
    </svg>
  ),
  Check: (
    <svg className="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M5 13l4 4L19 7" />
    </svg>
  ),
};

function IndustryCard({ industry }: { industry: typeof industries[0] }) {
  const Icon = icons[industry.icon];
  return (
    <Card className="h-full transition-shadow hover:shadow-xl">
      <CardContent className="p-6">
        <div className="mb-4 inline-flex h-16 w-16 items-center justify-center rounded-lg bg-primary/10 text-primary">
          {Icon}
        </div>
        <h3 className="text-xl font-semibold">{industry.title}</h3>
        <p className="mt-2 text-muted-foreground mb-4">{industry.description}</p>
        <div className="flex flex-wrap gap-2 mb-4">
          {industry.challenges.map((c) => (
            <span key={c} className="rounded-full bg-muted px-2.5 py-0.5 text-xs font-medium text-muted-foreground">
              {c}
            </span>
          ))}
        </div>
        <Link href="/contact" className="inline-flex items-center gap-2 text-primary font-medium hover:underline">
          Explore solutions
          {icons.ArrowRight}
        </Link>
      </CardContent>
    </Card>
  );
}

function FeatureCard({ feature }: { feature: typeof crossCapabilities[0] }) {
  return (
    <Card>
      <CardContent className="p-6">
        <h3 className="text-lg font-semibold">{feature.title}</h3>
        <p className="mt-2 text-sm text-muted-foreground">{feature.description}</p>
      </CardContent>
    </Card>
  );
}
