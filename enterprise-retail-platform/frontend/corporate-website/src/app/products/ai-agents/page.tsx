"use client";

import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import Link from "next/link";
import { Button } from "@/components/ui/Button";
import { Card, CardContent } from "@/components/ui/Card";

export default function AIAgentsPage() {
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
                <span className="text-foreground">AI Agents</span>
              </nav>
              <span className="inline-block rounded-full bg-corp-border-70 text-corp-heading px-4 py-1.5 text-sm font-medium mb-6">
                Coming Soon
              </span>
              <h1 className="text-4xl md:text-6xl font-bold tracking-tight text-foreground">
                AI Agents
              </h1>
              <p className="mt-6 text-lg md:text-xl text-muted-foreground max-w-2xl">
                Autonomous AI agents for specialized retail tasks: replenishment, pricing, merchandising, and more.
                Deploy digital workers that execute, learn, and optimize 24/7.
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
                Autonomous agents that act, not just advise
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-8">
              {capabilities.map((cap) => (
                <CapabilityCard key={cap.title} capability={cap} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28 bg-muted/50" aria-labelledby="agents-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="agents-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Pre-Built Agents
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Specialized agents for critical retail workflows
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-8">
              {agents.map((agent) => (
                <AgentCard key={agent.title} agent={agent} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28" aria-labelledby="platform-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="platform-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Agent Platform
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Build, deploy, and govern your own agents
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
              {platformFeatures.map((pf) => (
                <FeatureCard key={pf.title} feature={pf} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28 bg-primary text-primary-foreground" aria-labelledby="cta-heading">
          <div className="container mx-auto px-4 text-center">
            <h2 id="cta-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
              Deploy Your Digital Workforce
            </h2>
            <p className="mt-4 text-lg md:text-xl opacity-90 max-w-2xl mx-auto">
              Join the waitlist for early access to autonomous retail agents. Be first to deploy AI that executes.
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
    title: "Autonomous Execution",
    description: "Agents don't just recommend — they act. Place orders, adjust prices, allocate inventory, create tasks automatically.",
    icon: "Bot",
  },
  {
    title: "Continuous Learning",
    description: "Reinforcement learning from outcomes. Agents improve decisions based on actual results, not just training data.",
    icon: "Brain",
  },
  {
    title: "Guardrails & Approvals",
    description: "Configurable autonomy levels: fully autonomous, human-in-the-loop, or approval-required. Full audit trail.",
    icon: "Shield",
  },
  {
    title: "Multi-Agent Coordination",
    description: "Agents collaborate: replenishment agent coordinates with pricing agent. Shared memory and negotiation protocols.",
    icon: "Users",
  },
  {
    title: "Fast Reaction",
    description: "Rapid response to events: stockouts, competitor price changes, demand spikes, supply disruptions.",
    icon: "Zap",
  },
  {
    title: "Custom Agent Builder",
    description: "No-code agent creation for your unique workflows. Define triggers, actions, constraints, and success metrics.",
    icon: "Wrench",
  },
];

const agents = [
  {
    title: "Replenishment Agent",
    description: "Autonomously manages reordering across all SKUs and locations. Balances service level, cost, and capacity constraints.",
    actions: ["Calculate optimal orders", "Place POs with vendors", "Adjust for promotions", "Handle exceptions"],
    metrics: ["Service level", "Inventory turns", "PO accuracy", "Cost savings"],
  },
  {
    title: "Pricing Agent",
    description: "Dynamic price optimization across channels. Competitor monitoring, elasticity modeling, margin protection, clearance optimization.",
    actions: ["Monitor competitors", "Recommend price changes", "Execute approved changes", "Track elasticity"],
    metrics: ["Margin %", "Revenue lift", "Competitive index", "Sell-through"],
  },
  {
    title: "Merchandising Agent",
    description: "Planogram compliance, fixture optimization, seasonal transitions, and promotional execution across store clusters.",
    actions: ["Audit planograms", "Generate reset tasks", "Optimize facings", "Track compliance"],
    metrics: ["Compliance %", "Sales lift", "Reset speed", "OOS reduction"],
  },
  {
    title: "Allocation Agent",
    description: "Initial and replenishment allocation for new products, promotions, and seasonal items. Size curves, store clusters, fairness.",
    actions: ["Calculate allocations", "Generate transfer orders", "Optimize pack sizes", "Balance inventory"],
    metrics: ["Sell-through", "Weeks of supply", "Markdown %", "Transfer cost"],
  },
];

const platformFeatures = [
  {
    title: "Agent Studio",
    description: "Visual builder for custom agents. Define triggers, actions, logic, and guardrails without code.",
  },
  {
    title: "Simulation Sandbox",
    description: "Test agents against historical data before deployment. A/B test configurations safely.",
  },
  {
    title: "Observability",
    description: "Real-time agent monitoring: decisions, outcomes, confidence, drift detection, performance dashboards.",
  },
  {
    title: "Governance",
    description: "Policy enforcement, approval workflows, compliance reporting, role-based agent access controls.",
  },
];

const icons: Record<string, React.ReactNode> = {
  Bot: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9.75 17L9 20l-1 1h8l-1-1-.75-3M3 13h18M5 17h14a2 2 0 002-2V5a2 2 0 00-2-2H5a2 2 0 00-2 2v10a2 2 0 002 2z" />
    </svg>
  ),
  Brain: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 3c-3.866 0-7 3.134-7 7a6.964 6.964 0 00-.316 2.107c-.637 1.677-.41 3.547.703 5.025A9.956 9.956 0 0012 21c2.05 0 4-.797 5.39-2.075 1.112-1.479 1.34-3.35.703-5.026a6.964 6.964 0 00-.315-2.107c0-3.866-3.134-7-7-7z" />
    </svg>
  ),
  Shield: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z" />
    </svg>
  ),
  Users: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 4.354a4 4 0 110 5.292M15 21H3v-1a6 6 0 0112 0v1zm0 0h6v-1a6 6 0 00-9-5.197M13 7a4 4 0 11-8 0 4 4 0 018 0z" />
    </svg>
  ),
  Zap: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M13 10V3L4 14h7v7l9-11h-7z" />
    </svg>
  ),
  Wrench: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M14.75 9.5L8 16.25l-1.5 1.5 6.75-6.75 1.5-1.5 4 4-4 4" />
    </svg>
  ),
  Package: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M20 7l-8-4-8 4m16 0l-8 4m8-4v10l-8 4m0-10L4 7m8 4v10M4 7v10l8 4" />
    </svg>
  ),
  Tag: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M7 7h10l4 4H7a2 2 0 01-2-2V7zm0 0l4-4m0 0l4 4m-4-4v10" />
    </svg>
  ),
  LayoutGrid: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M4 6a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2H6a2 2 0 01-2-2V6zM14 6a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2h-2a2 2 0 01-2-2V6zM4 16a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2H6a2 2 0 01-2-2v-2zM14 16a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2h-2a2 2 0 01-2-2v-2z" />
    </svg>
  ),
  ArrowRightLeft: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M13.828 10.172a4 4 0 00-5.656 0l-4 4a4 4 0 105.656 5.656l1.102-1.101m-.758-4.899a4 4 0 005.656 0l4-4a4 4 0 00-5.656-5.656l-1.1 1.1" />
    </svg>
  ),
  Code: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M10 20l4-16m4 4l4 4-4 4M6 16l-4-4 4-4" />
    </svg>
  ),
  FlaskConical: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M10 14.5a2.5 2.5 0 10-5 0M8 8.5V7a4 4 0 118 0v1.5" />
    </svg>
  ),
  BarChart3: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 19v-6a2 2 0 00-2-2H5a2 2 0 00-2 2v6a2 2 0 002 2h2a2 2 0 002-2zm0 0V9a2 2 0 012-2h2a2 2 0 012 2v10m-6 0a2 2 0 002 2h2a2 2 0 002-2m0 0V5a2 2 0 012-2h2a2 2 0 012 2v14a2 2 0 01-2 2h-2a2 2 0 01-2-2z" />
    </svg>
  ),
  FileCheck: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z" />
    </svg>
  ),
  Key: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M15.75 5.25a3 3 0 013 3m3 0a6 6 0 01-7.029 5.912c-.563-.097-1.159.026-1.563.43L10.5 17.25H8.25v2.25H6v2.25H2.25v-2.818c0-.597.237-1.17.659-1.591l6.499-6.499c.404-.404.527-1 .43-1.563A6 6 0 1121.75 8.25z" />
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

function AgentCard({ agent }: { agent: typeof agents[0] }) {
  return (
    <Card className="h-full">
      <CardContent className="p-6">
        <div className="flex items-center gap-3 mb-4">
          <div className="h-12 w-12 rounded-lg bg-primary/10 flex items-center justify-center text-primary">
            {icons.Bot}
          </div>
          <h3 className="text-xl font-semibold">{agent.title}</h3>
        </div>
        <p className="text-muted-foreground mb-4">{agent.description}</p>
        <div className="grid grid-cols-2 gap-2 mb-4">
          {agent.actions.map((action) => (
            <span key={action} className="text-sm bg-muted px-2 py-1 rounded">
              {action}
            </span>
          ))}
        </div>
        <div className="flex flex-wrap gap-2">
          {agent.metrics.map((metric) => (
            <span key={metric} className="rounded-full bg-primary/10 px-3 py-1 text-sm font-medium text-primary">
              {metric}
            </span>
          ))}
        </div>
      </CardContent>
    </Card>
  );
}

function FeatureCard({ feature }: { feature: typeof platformFeatures[0] }) {
  return (
    <Card>
      <CardContent className="p-6">
        <h3 className="text-lg font-semibold">{feature.title}</h3>
        <p className="mt-2 text-sm text-muted-foreground">{feature.description}</p>
      </CardContent>
    </Card>
  );
}