"use client";

import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import Link from "next/link";
import { Button } from "@/components/ui/Button";
import { Card, CardContent } from "@/components/ui/Card";

export default function AIAssistantPage() {
  return (
    <div className="flex min-h-screen flex-col">
      <Header />
      <main className="flex-1">
        {/* Hero Section */}
        <section className="relative overflow-hidden bg-gradient-to-b from-primary/5 via-background to-background py-20 md:py-32">
          <div className="container mx-auto px-4">
            <div className="max-w-4xl">
              <nav className="mb-6 flex items-center gap-2 text-sm text-muted-foreground" aria-label="Breadcrumb">
                <Link href="/" className="hover:text-foreground">Home</Link>
                <span>/</span>
                <Link href="/products" className="hover:text-foreground">Products</Link>
                <span>/</span>
                <span className="text-foreground">Enterprise AI Assistant</span>
              </nav>
              <span className="inline-block rounded-full bg-primary/10 px-4 py-1.5 text-sm font-medium text-primary mb-6">
                Available Now
              </span>
              <h1 className="text-4xl md:text-6xl font-bold tracking-tight text-foreground">
                Enterprise AI Assistant
              </h1>
              <p className="mt-6 text-lg md:text-xl text-muted-foreground max-w-2xl">
                Conversational AI with RAG-powered knowledge retrieval. Get instant, accurate answers to operational questions
                across your entire retail organization.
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

        {/* Key Capabilities */}
        <section className="py-20 md:py-28" aria-labelledby="capabilities-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="capabilities-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Key Capabilities
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Powerful features built for retail operations at scale
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-8">
              {capabilities.map((cap) => (
                <CapabilityCard key={cap.title} capability={cap} />
              ))}
            </div>
          </div>
        </section>

        {/* How It Works */}
        <section className="py-20 md:py-28 bg-muted/50" aria-labelledby="how-it-works-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="how-it-works-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                How It Works
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                From question to answer in seconds — powered by retrieval-augmented generation
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-8">
              {steps.map((step, index) => (
                <StepCard key={step.title} step={step} index={index + 1} />
              ))}
            </div>
          </div>
        </section>

        {/* Use Cases */}
        <section className="py-20 md:py-28" aria-labelledby="use-cases-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="use-cases-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Retail Use Cases
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Real scenarios where the AI Assistant delivers immediate value
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-8">
              {useCases.map((uc) => (
                <UseCaseCard key={uc.title} useCase={uc} />
              ))}
            </div>
          </div>
        </section>

        {/* Technical Details */}
        <section className="py-20 md:py-28 bg-muted/50" aria-labelledby="technical-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="technical-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Technical Foundation
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Enterprise-grade architecture built for security, scale, and compliance
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
              {technicalFeatures.map((tf) => (
                <TechFeatureCard key={tf.title} feature={tf} />
              ))}
            </div>
          </div>
        </section>

        {/* CTA Section */}
        <section className="py-20 md:py-28 bg-primary text-primary-foreground" aria-labelledby="cta-heading">
          <div className="container mx-auto px-4 text-center">
            <h2 id="cta-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
              Ready to Deploy AI Across Your Stores?
            </h2>
            <p className="mt-4 text-lg md:text-xl opacity-90 max-w-2xl mx-auto">
              Join retailers already using conversational AI to accelerate decision-making and reduce operational overhead.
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
    title: "Natural Language Queries",
    description: "Ask questions in plain English and get accurate, contextual answers instantly.",
    icon: "MessageSquare",
  },
  {
    title: "RAG-Powered Retrieval",
    description: "Retrieval-augmented generation grounds responses in your actual documents, policies, and data — no hallucinations.",
    icon: "Database",
  },
  {
    title: "Document Intelligence",
    description: "Upload PDFs, Word docs, spreadsheets, and images. AI extracts, indexes, and makes content queryable automatically.",
    icon: "FileText",
  },
  {
    title: "Role-Based Responses",
    description: "Answers tailored to user role: store managers get operational guidance, executives get strategic summaries.",
    icon: "Users",
  },
  {
    title: "Multi-Source Knowledge",
    description: "Unified search across SOPs, training materials, vendor contracts, compliance docs, and real-time system data.",
    icon: "Layers",
  },
  {
    title: "Audit Trail & Compliance",
    description: "Every query and response logged with citations. Meets SOC2, GDPR, and retail compliance requirements.",
    icon: "Shield",
  },
];

const steps = [
  {
    title: "Ingest Knowledge",
    description: "Upload documents, connect systems, and define knowledge sources. Automatic chunking, embedding, and indexing.",
  },
  {
    title: "Ask Naturally",
    description: "Users ask questions via chat, voice, or API. Query understanding handles retail terminology and context.",
  },
  {
    title: "Get Cited Answers",
    description: "AI retrieves relevant chunks, synthesizes answer, and cites exact sources. Confidence scores included.",
  },
];

const useCases = [
  {
    title: "Store Opening Procedures",
    description: "Store managers ask: 'What's the complete opening checklist for Saturday?' Get step-by-step procedures with compliance checks.",
    icon: "Sunrise",
  },
  {
    title: "Inventory Troubleshooting",
    description: "Staff ask: 'Why is SKU-1234 showing negative stock?' AI traces recent transactions, transfers, and adjustments instantly.",
    icon: "Search",
  },
  {
    title: "Vendor Contract Lookup",
    description: "Procurement asks: 'What are payment terms for Vendor ABC?' AI retrieves exact clauses from uploaded contracts.",
    icon: "FileText",
  },
  {
    title: "Compliance Verification",
    description: "Regional managers ask: 'What are the new labeling requirements for EU stores?' Get current regulations with citations.",
    icon: "Scale",
  },
  {
    title: "Training & Onboarding",
    description: "New hires ask: 'How do I process a return without receipt?' Get policy-compliant guidance with video links.",
    icon: "GraduationCap",
  },
  {
    title: "Executive Briefings",
    description: "Leadership asks: 'Summarize Q3 stockout trends across regions.' AI analyzes data and generates narrative insights.",
    icon: "TrendingUp",
  },
];

const technicalFeatures = [
  {
    title: "Enterprise Security",
    description: "SOC2 Type II, encryption at rest/in transit, role-based access, audit logging",
  },
  {
    title: "Data Residency",
    description: "Choose data regions (US, EU, APAC). On-premise deployment option available.",
  },
  {
    title: "Scalable Architecture",
    description: "Kubernetes-native, handles 100K+ concurrent users, auto-scaling vector search",
  },
  {
    title: "Integration Ready",
    description: "REST/GraphQL APIs, webhooks, SSO (SAML/OIDC), Slack/Teams bots",
  },
];

const icons: Record<string, React.ReactNode> = {
  MessageSquare: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M8 12h4M8 12l2-2m0 4l2 2m-6 4a2 2 0 100-4 2 2 0 000 4zm8 0a2 2 0 100-4 2 2 0 000 4z" />
    </svg>
  ),
  Database: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M4 7v10c0 2.21 3.582 4 8 4s8-1.79 8-4V7M4 7c0 2.21 3.582 4 8 4s8-1.79 8-4M4 7c0-2.21 3.582-4 8-4s8 1.79 8 4m0 5c0 2.21-3.582 4-8 4s-8-1.79-8-4" />
    </svg>
  ),
  FileText: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 12h6m-6 4h6m2 5H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z" />
    </svg>
  ),
  Users: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 4.354a4 4 0 110 5.292M15 21H3v-1a6 6 0 0112 0v1zm0 0h6v-1a6 6 0 00-9-5.197M13 7a4 4 0 11-8 0 4 4 0 018 0z" />
    </svg>
  ),
  Layers: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M3 16.5v2.25A2.25 2.25 0 005.25 21h13.5A2.25 2.25 0 0021 18.75V16.5m-13.5-9L12 3m0 0l8.25 4.5M12 3v13.5" />
    </svg>
  ),
  Shield: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z" />
    </svg>
  ),
  Sunrise: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 3v1m0 16v1m9-9h-1M4 12H3m15.364 6.364l-.707-.707M6.343 6.343l-.707-.707m12.728 0l-.707.707M6.343 17.657l-.707.707M16 12a4 4 0 11-8 0 4 4 0 018 0z" />
    </svg>
  ),
  Search: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" />
    </svg>
  ),
  Scale: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z" />
    </svg>
  ),
  GraduationCap: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 14l9-5-9-5-9 5 9 5z" />
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 14l6.16-3.422a12.083 12.083 0 01.665 6.479A11.952 11.952 0 0012 20.055a11.952 11.952 0 00-6.824-2.998 12.078 12.078 0 01.665-6.479L12 14z" />
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 14l9-5-9-5-9 5 9 5z" />
    </svg>
  ),
  TrendingUp: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M13 7h8m0 0v8m0-8l-8 8-4-4-6 6" />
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

function StepCard({ step, index }: { step: typeof steps[0]; index: number }) {
  return (
    <Card className="relative">
      <CardContent className="p-6 text-center">
        <div className="mb-4 inline-flex h-16 w-16 items-center justify-center rounded-full bg-primary/10 text-primary text-2xl font-bold">
          {index}
        </div>
        <h3 className="text-xl font-semibold">{step.title}</h3>
        <p className="mt-2 text-muted-foreground">{step.description}</p>
      </CardContent>
    </Card>
  );
}

function UseCaseCard({ useCase }: { useCase: typeof useCases[0] }) {
  return (
    <Card className="h-full">
      <CardContent className="p-6">
        <div className="mb-4 inline-flex h-12 w-12 items-center justify-center rounded-lg bg-primary/10 text-primary">
          {icons[useCase.icon]}
        </div>
        <h3 className="text-xl font-semibold">{useCase.title}</h3>
        <p className="mt-2 text-muted-foreground">{useCase.description}</p>
      </CardContent>
    </Card>
  );
}

function TechFeatureCard({ feature }: { feature: typeof technicalFeatures[0] }) {
  return (
    <Card>
      <CardContent className="p-6">
        <h3 className="text-lg font-semibold">{feature.title}</h3>
        <p className="mt-2 text-sm text-muted-foreground">{feature.description}</p>
      </CardContent>
    </Card>
  );
}