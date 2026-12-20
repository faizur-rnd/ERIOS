"use client";

import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import Link from "next/link";
import { Button } from "@/components/ui/Button";
import { Card, CardContent } from "@/components/ui/Card";

export default function KnowledgeHubPage() {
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
                <span className="text-foreground">Knowledge Hub</span>
              </nav>
              <span className="inline-block rounded-full bg-corp-warning-10 text-corp-status-warning px-4 py-1.5 text-sm font-medium mb-6">
                Beta
              </span>
              <h1 className="text-4xl md:text-6xl font-bold tracking-tight text-foreground">
                Knowledge Hub
              </h1>
              <p className="mt-6 text-lg md:text-xl text-muted-foreground max-w-2xl">
                Centralized knowledge management with AI-powered search, document processing, and expert routing.
                Transform tribal knowledge into organizational intelligence.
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
                Knowledge management reimagined for retail operations
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-8">
              {capabilities.map((cap) => (
                <CapabilityCard key={cap.title} capability={cap} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28 bg-muted/50" aria-labelledby="how-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="how-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                How It Works
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                From document to answer in three steps
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-8">
              {steps.map((step, index) => (
                <StepCard key={step.title} step={step} index={index + 1} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28" aria-labelledby="use-cases-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="use-cases-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Retail Use Cases
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Knowledge Hub in action across retail functions
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-8">
              {useCases.map((uc) => (
                <UseCaseCard key={uc.title} useCase={uc} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28 bg-primary text-primary-foreground" aria-labelledby="cta-heading">
          <div className="container mx-auto px-4 text-center">
            <h2 id="cta-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
              Unlock Your Organization's Knowledge
            </h2>
            <p className="mt-4 text-lg md:text-xl opacity-90 max-w-2xl mx-auto">
              Join the beta program and transform how your teams access and share institutional knowledge.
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
    title: "Document Ingestion",
    description: "Upload PDFs, Word, Excel, PowerPoint, images, videos. Automatic text extraction, OCR, table parsing, and structure recognition.",
    icon: "Upload",
  },
  {
    title: "Semantic Search",
    description: "Vector-based search understands intent, not just keywords. Find answers across millions of documents in milliseconds.",
    icon: "Search",
  },
  {
    title: "Expert Routing",
    description: "AI identifies subject matter experts based on content, history, and org chart. Route questions to the right person automatically.",
    icon: "Users",
  },
  {
    title: "Version Control",
    description: "Track changes, compare versions, rollback, and audit trails. Compliance-ready document lifecycle management.",
    icon: "GitBranch",
  },
  {
    title: "Auto-Summarization",
    description: "AI generates executive summaries, key points, action items, and FAQs from long documents. Configurable length and focus.",
    icon: "FileText",
  },
  {
    title: "Multilingual Support",
    description: "Multiple languages with translation. Search in one language, find content in another. Preserves meaning across languages.",
    icon: "Globe",
  },
];

const steps = [
  {
    title: "Ingest & Process",
    description: "Drag-drop or API upload. Automatic chunking, embedding, entity extraction, and metadata enrichment.",
  },
  {
    title: "Organize & Govern",
    description: "Auto-tagging, taxonomy mapping, access controls, retention policies, and compliance classification.",
  },
  {
    title: "Query & Act",
    description: "Natural language search, cited answers, expert escalation, feedback loops, and analytics on knowledge gaps.",
  },
];

const useCases = [
  {
    title: "SOP & Policy Access",
    description: "Store associates ask: 'What's the return policy for electronics?' Get instant answer with policy section cited and video link.",
    icon: "BookOpen",
  },
  {
    title: "Vendor Contract Queries",
    description: "Buyers ask: 'What are the payment terms for Vendor X?' AI retrieves exact clause, highlights key dates, links to full contract.",
    icon: "FileCheck",
  },
  {
    title: "Training & Onboarding",
    description: "New hires ask: 'How do I process a damaged goods claim?' Get step-by-step with screenshots, video, and expert contact.",
    icon: "GraduationCap",
  },
  {
    title: "Compliance & Audit",
    description: "Auditors ask: 'Show me all food safety procedures updated in 2024.' Filtered results with version history and approval chains.",
    icon: "Shield",
  },
  {
    title: "Product Knowledge",
    description: "Associates ask: 'What's the difference between Model A and B?' AI compares specs, features, pricing, and recommends upsell.",
    icon: "Package",
  },
  {
    title: "Incident Resolution",
    description: "Managers ask: 'How did we handle the POS outage last month?' Get incident report, root cause, resolution, and prevention steps.",
    icon: "AlertTriangle",
  },
];

const icons: Record<string, React.ReactNode> = {
  Upload: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M4 16v1a3 3 0 003 3h10a3 3 0 003-3v-1m-4-8l-4-4m0 0L8 8m4-4v12" />
    </svg>
  ),
  Search: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" />
    </svg>
  ),
  Users: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 4.354a4 4 0 110 5.292M15 21H3v-1a6 6 0 0112 0v1zm0 0h6v-1a6 6 0 00-9-5.197M13 7a4 4 0 11-8 0 4 4 0 018 0z" />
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
  Globe: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M21 12a9 9 0 01-9 9M9 9a9 9 0 00-9 9M3.322 3.322l4.243 4.243M20.656 20.656l-4.243-4.243M9 21h.01M15 3h.01M21 9h-.01M3 9h.01" />
    </svg>
  ),
  BookOpen: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 6.253v13m0-13C10.832 5.477 9.246 5 7.5 5S4.168 5.477 3 6.253v13C4.168 18.477 5.754 18 7.5 18s3.332.477 4.5 1.253m0-13C13.168 5.477 14.754 5 16.5 5c1.747 0 3.332.477 4.5 1.253v13C19.832 18.477 18.247 18 16.5 18c-1.746 0-3.332.477-4.5 1.253" />
    </svg>
  ),
  FileCheck: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z" />
    </svg>
  ),
  GraduationCap: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 14l9-5-9-5-9 5 9 5z" />
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 14l6.16-3.422a12.083 12.083 0 01.665 6.479A11.952 11.952 0 0012 20.055a11.952 11.952 0 00-6.824-2.998 12.078 12.078 0 01.665-6.479L12 14z" />
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 14l9-5-9-5-9 5 9 5z" />
    </svg>
  ),
  Shield: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z" />
    </svg>
  ),
  Package: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M20 7l-8-4-8 4m16 0l-8 4m8-4v10l-8 4m0-10L4 7m8 4v10M4 7v10l8 4" />
    </svg>
  ),
  AlertTriangle: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-1.333-2.694-1.333-3.464 0L3.34 16c-.77 1.333.192 3 1.732 3z" />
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