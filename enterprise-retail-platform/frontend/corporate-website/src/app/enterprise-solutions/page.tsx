"use client";

import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import Link from "next/link";
import { Button } from "@/components/ui/Button";
import { Card, CardContent } from "@/components/ui/Card";

export default function EnterpriseSolutionsPage() {
  return (
    <div className="flex min-h-screen flex-col">
      <Header />
      <main className="flex-1">
        <section className="relative overflow-hidden bg-gradient-to-b from-primary/5 via-background to-background py-20 md:py-32">
          <div className="container mx-auto px-4 text-center">
            <div className="max-w-3xl mx-auto">
              <span className="inline-block rounded-full bg-primary/10 px-4 py-1.5 text-sm font-medium text-primary mb-6">
                Enterprise Grade
              </span>
              <h1 className="text-4xl md:text-6xl lg:text-7xl font-bold tracking-tight text-foreground">
                Enterprise Solutions
                <br />
                <span className="text-primary">Built for Scale</span>
              </h1>
              <p className="mt-6 text-lg md:text-xl text-muted-foreground max-w-2xl mx-auto">
                An enterprise architecture for tenant isolation, role-based access, integrations,
                governance, and multi-region operational requirements.
              </p>
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28" aria-labelledby="capabilities-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="capabilities-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Enterprise Capabilities
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Architectural capabilities for enterprise retail environments
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-8">
              {capabilities.map((cap) => (
                <CapabilityCard key={cap.title} capability={cap} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28 bg-muted/50" aria-labelledby="security-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="security-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Security & Compliance
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Meeting the highest standards for enterprise data protection
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
              {securityFeatures.map((sf) => (
                <FeatureCard key={sf.title} feature={sf} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28" aria-labelledby="deployment-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="deployment-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Deployment Options
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Flexible deployment to match your infrastructure strategy
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-8">
              {deployments.map((d) => (
                <DeploymentCard key={d.title} deployment={d} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28" aria-labelledby="support-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="support-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Enterprise Support
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Dedicated resources for your success
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-8">
              {supportTiers.map((s) => (
                <SupportCard key={s.title} support={s} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28 bg-primary text-primary-foreground" aria-labelledby="cta-heading">
          <div className="container mx-auto px-4 text-center">
            <h2 id="cta-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
              Ready for Enterprise Deployment?
            </h2>
            <p className="mt-4 text-lg md:text-xl opacity-90 max-w-2xl mx-auto">
              Schedule a consultation with our enterprise architects to discuss your requirements.
            </p>
            <div className="mt-10 flex flex-col sm:flex-row items-center justify-center gap-4">
              <Link href="/contact">
                <Button size="lg" variant="secondary">Contact Enterprise Sales</Button>
              </Link>
              <Link href="/demo">
                <Button size="lg" variant="outline" className="border-primary-foreground text-primary-foreground hover:bg-primary-foreground/10">
                  Request Enterprise Demo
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
    title: "Multi-Tenant Architecture",
    description: "Isolated environments for subsidiaries, franchises, or regions with shared services and centralized governance.",
    icon: "Layers",
  },
  {
    title: "Advanced RBAC",
    description: "Fine-grained permissions by role, region, brand, function, and data sensitivity. Attribute-based access control.",
    icon: "Shield",
  },
  {
    title: "Data Residency",
    description: "Choose data regions per entity: US, EU, APAC, or on-premise. Automated compliance with GDPR, CCPA, PDPA.",
    icon: "Globe",
  },
  {
    title: "Custom Integrations",
    description: "Dedicated integration team, custom connectors, API management, and middleware for complex landscapes.",
    icon: "Puzzle",
  },
  {
    title: "Operational Reliability",
    description: "Architecture and monitoring foundations for controlled availability, incident response, and recovery planning.",
    icon: "Clock",
  },
  {
    title: "Audit & Governance",
    description: "Full audit trails, data lineage, change management, compliance reporting, and automated policy enforcement.",
    icon: "FileCheck",
  },
];

const securityFeatures = [
  { title: "Tenant Isolation", description: "Tenant-aware data access and isolation controls" },
  { title: "Identity & Access", description: "Keycloak OIDC and role-based permissions" },
  { title: "Audit Trails", description: "Traceable business operations and configuration changes" },
  { title: "API Security", description: "Controlled backend contracts and access boundaries" },
];

const deployments = [
  {
    title: "Multi-Region Cloud",
    description: "Fully managed across AWS/Azure/GCP regions. Auto-scaling, geo-redundancy, and managed updates.",
    features: ["Managed operations", "Auto-scaling", "Deployment monitoring", "Regional delivery"],
    bestFor: "Most enterprises",
  },
  {
    title: "Private Cloud / VPC",
    description: "Dedicated VPC in your cloud account. Full network control, private connectivity, custom security.",
    features: ["Your VPC", "Private Link", "Custom WAF", "Data control"],
    bestFor: "Regulated industries",
  },
  {
    title: "On-Premise / Hybrid",
    description: "Deploy on Kubernetes in your data center. Air-gapped option. Hybrid cloud bursting for peaks.",
    features: ["Air-gapped", "Your hardware", "Hybrid burst", "Full control"],
    bestFor: "Highest security needs",
  },
];

const supportTiers = [
  {
    title: "Enterprise Standard",
    description: "Included with enterprise license",
    features: ["Support portal access", "Business hours response", "Dedicated CSM", "Quarterly reviews", "Training credits"],
  },
  {
    title: "Enterprise Premium",
    description: "For mission-critical deployments",
    features: ["Everything in Standard", "Priority response", "Named TAM", "Monthly reviews", "Architecture reviews", "Priority features"],
  },
  {
    title: "Enterprise Elite",
    description: "Strategic partnership tier",
    features: ["Everything in Premium", "Co-innovation", "Executive sponsor", "Custom roadmap", "On-site resources", "Joint GTM"],
  },
];

const icons: Record<string, React.ReactNode> = {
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
  Globe: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M21 12a9 9 0 01-9 9M9 9a9 9 0 00-9 9M3.322 3.322l4.243 4.243M20.656 20.656l-4.243-4.243M9 21h.01M15 3h.01M21 9h-.01M3 9h.01" />
    </svg>
  ),
  Puzzle: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M11 4a2 2 0 114 0v1a1 1 0 001 1h3a1 1 0 011 1v3a1 1 0 01-1 1h-1a2 2 0 000 4h1a1 1 0 011 1v3a1 1 0 01-1 1H10a1 1 0 01-1-1v-3a1 1 0 011-1h1a2 2 0 100-4H9a1 1 0 01-1-1V7a1 1 0 011-1h3a1 1 0 001-1V4z" />
    </svg>
  ),
  Clock: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z" />
    </svg>
  ),
  FileCheck: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z" />
    </svg>
  ),
  CheckCircle: (
    <svg className="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z" />
    </svg>
  ),
  Cloud: (
    <svg className="h-8 w-8" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M18 10h-1.334a6.667 6.667 0 01-12 0H6a6 6 0 00-6 6v8a2 2 0 002 2h12a2 2 0 002-2v-8a2 2 0 00-2-2z" />
    </svg>
  ),
  Server: (
    <svg className="h-8 w-8" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M4 7v10a2 2 0 002 2h12a2 2 0 002-2V7M4 7a2 2 0 012-2h12a2 2 0 012 2m0 0v10a2 2 0 01-2 2H6a2 2 0 01-2-2" />
    </svg>
  ),
  Database: (
    <svg className="h-8 w-8" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M4 7v10c0 2.21 3.582 4 8 4s8-1.79 8-4V7M4 7c0 2.21 3.582 4 8 4s8-1.79 8-4M4 7c0-2.21 3.582-4 8-4s8 1.79 8 4m0 5c0 2.21-3.582 4-8 4s-8-1.79-8-4" />
    </svg>
  ),
  Users: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 4.354a4 4 0 110 5.292M15 21H3v-1a6 6 0 0112 0v1zm0 0h6v-1a6 6 0 00-9-5.197M13 7a4 4 0 11-8 0 4 4 0 018 0z" />
    </svg>
  ),
  Award: (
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
  Building2: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M19 21V5a2 2 0 00-2-2H7a2 2 0 00-2 2v16m14 0h2m-2 0h-5m-9 0H3m2 0h5M9 7h1m-1 4h1m4-4h1m-1 4h1m-5 10v-5a1 1 0 011-1h2a1 1 0 011 1v5m-4 0h4" />
    </svg>
  ),
  ArrowRight: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M17 8l4 4m0 0l-4 4m4-4H3" />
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

function FeatureCard({ feature }: { feature: typeof securityFeatures[0] }) {
  return (
    <Card className="text-center">
      <CardContent className="p-6">
        <h3 className="text-lg font-semibold">{feature.title}</h3>
        <p className="mt-2 text-sm text-muted-foreground">{feature.description}</p>
      </CardContent>
    </Card>
  );
}

function DeploymentCard({ deployment }: { deployment: typeof deployments[0] }) {
  const deploymentIcons: Record<string, React.ReactNode> = {
    "Multi-Region Cloud": icons.Cloud,
    "Private Cloud / VPC": icons.Server,
    "On-Premise / Hybrid": icons.Database,
  };

  return (
    <Card className="h-full">
      <CardContent className="p-6">
        <div className="mb-4 inline-flex h-16 w-16 items-center justify-center rounded-lg bg-primary/10 text-primary">
          {deploymentIcons[deployment.title]}
        </div>
        <h3 className="text-xl font-semibold">{deployment.title}</h3>
        <p className="mt-2 text-muted-foreground mb-4">{deployment.description}</p>
        <ul className="space-y-2 mb-4">
          {deployment.features.map((f) => (
            <li key={f} className="flex items-center gap-2 text-sm text-muted-foreground">
              <svg className="h-4 w-4 text-primary" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M5 13l4 4L19 7" />
              </svg>
              {f}
            </li>
          ))}
        </ul>
        <p className="text-sm font-medium text-primary">Best for: {deployment.bestFor}</p>
      </CardContent>
    </Card>
  );
}

function SupportCard({ support }: { support: typeof supportTiers[0] }) {
  return (
    <Card className="h-full">
      <CardContent className="p-6">
        <h3 className="text-xl font-semibold">{support.title}</h3>
        <p className="mt-1 text-sm text-muted-foreground mb-4">{support.description}</p>
        <ul className="space-y-2">
          {support.features.map((f) => (
            <li key={f} className="flex items-center gap-2 text-sm text-muted-foreground">
              {icons.CheckCircle}
              {f}
            </li>
          ))}
        </ul>
      </CardContent>
    </Card>
  );
}