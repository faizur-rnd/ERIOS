"use client";

import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import Link from "next/link";
import { Button } from "@/components/ui/Button";
import { Card, CardContent } from "@/components/ui/Card";

export default function DemandForecastingPage() {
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
                <span className="text-foreground">Demand Forecasting</span>
              </nav>
              <span className="inline-block rounded-full bg-primary/10 px-4 py-1.5 text-sm font-medium text-primary mb-6">
                Available Now
              </span>
              <h1 className="text-4xl md:text-6xl font-bold tracking-tight text-foreground">
                Demand Forecasting
              </h1>
              <p className="mt-6 text-lg md:text-xl text-muted-foreground max-w-2xl">
                ML-powered demand forecasting with confidence intervals to reduce stockouts and overstock.
                Plan demand with scenario-aware forecasts, confidence ranges, and retail-specific inputs.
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
                Advanced forecasting science made accessible
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-8">
              {capabilities.map((cap) => (
                <CapabilityCard key={cap.title} capability={cap} />
              ))}
            </div>
          </div>
        </section>

        <section className="py-20 md:py-28 bg-muted/50" aria-labelledby="models-heading">
          <div className="container mx-auto px-4">
            <div className="text-center max-w-2xl mx-auto mb-16">
              <h2 id="models-heading" className="text-3xl md:text-4xl font-bold tracking-tight">
                Forecasting Models
              </h2>
              <p className="mt-4 text-lg text-muted-foreground">
                Ensemble approach combining multiple algorithms for maximum accuracy
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-8">
              {models.map((m) => (
                <ModelCard key={m.title} model={m} />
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
                Enterprise forecasting capabilities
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
              Forecast with Confidence
            </h2>
            <p className="mt-4 text-lg md:text-xl opacity-90 max-w-2xl mx-auto">
              Stop guessing demand. Start predicting it with ML models trained on your data and proven in production.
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
    title: "Model Confidence",
    description: "Ensemble ML models deliver high accuracy. Continuous learning from actuals improves forecasts over time.",
    icon: "Target",
  },
  {
    title: "Confidence Intervals",
    description: "Every forecast includes prediction intervals. Plan for best/worst cases with quantified uncertainty.",
    icon: "BarChart2",
  },
  {
    title: "Seasonal Modeling",
    description: "Automatic detection of seasonality patterns: weekly, monthly, yearly, holiday, promotional, and custom cycles.",
    icon: "Calendar",
  },
  {
    title: "Promotion Impact",
    description: "Quantify lift, cannibalization, and halo effects. Forecast promotional vs baseline demand separately.",
    icon: "Zap",
  },
  {
    title: "Scenario Planning",
    description: "What-if analysis for price changes, new stores, competitor actions, macroeconomic shifts, supply constraints.",
    icon: "GitBranch",
  },
  {
    title: "New Product Forecasting",
    description: "Attribute-based analog modeling, curve fitting, and early-sales Bayesian updating for launches with no history.",
    icon: "Sparkles",
  },
];

const models = [
  {
    title: "Gradient Boosting (XGBoost/LightGBM)",
    description: "Handles non-linear relationships, feature interactions, and sparse data. Excellent for promotional and event-driven demand.",
    strengths: ["Non-linear patterns", "Feature importance", "Fast training"],
  },
  {
    title: "Deep Learning (Temporal Fusion Transformers)",
    description: "State-of-the-art for time series with attention mechanisms. Captures long-range dependencies and multi-horizon forecasts.",
    strengths: ["Long sequences", "Multi-horizon", "Interpretability"],
  },
  {
    title: "Statistical (ETS, ARIMA, Prophet)",
    description: "Robust baselines for stable, seasonal patterns. Automatic model selection per SKU/location. Interpretable components.",
    strengths: ["Interpretable", "Seasonal decomposition", "Uncertainty quantification"],
  },
  {
    title: "Ensemble Blending",
    description: "Stacked generalization with meta-learner. Weights models by recent performance per segment. Continuous A/B testing.",
    strengths: ["Best of all worlds", "Adaptive weighting", "Continuous improvement"],
  },
];

const advancedFeatures = [
  {
    title: "Hierarchical Forecasting",
    description: "Coherent forecasts from SKU to category to enterprise. Reconciliation ensures consistency.",
  },
  {
    title: "External Drivers",
    description: "Weather, events, economic indicators, competitor pricing, social trends integrated automatically.",
  },
  {
    title: "Real-Time Reforecasting",
    description: "Continuous updating as new data arrives. Intraday forecasts for fresh/prepared foods.",
  },
  {
    title: "Explainable AI",
    description: "SHAP values, feature attribution, driver analysis. Understand why forecasts change.",
  },
];

const icons: Record<string, React.ReactNode> = {
  Target: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z" />
    </svg>
  ),
  BarChart2: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M3 13.125C3 12.504 3.504 12 4.125 12h2.25c.621 0 1.125.504 1.125 1.125v6.75C7.5 20.496 6.996 21 6.375 21h-2.25A1.125 1.125 0 013 19.875v-6.75zM9.75 8.625c0-.621.504-1.125 1.125-1.125h2.25c.621 0 1.125.504 1.125 1.125v11.25c0 .621-.504 1.125-1.125 1.125h-2.25a1.125 1.125 0 01-1.125-1.125V8.625zM16.5 4.125c0-.621.504-1.125 1.125-1.125h2.25C20.496 3 21 3.504 21 4.125v15.75c0 .621-.504 1.125-1.125 1.125h-2.25a1.125 1.125 0 01-1.125-1.125V4.125z" />
    </svg>
  ),
  Calendar: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M8 7V3m8 4V3m-9 8h10M5 21h14a2 2 0 002-2V7a2 2 0 00-2-2H5a2 2 0 00-2 2v12a2 2 0 002 2z" />
    </svg>
  ),
  Zap: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M13 10V3L4 14h7v7l9-11h-7z" />
    </svg>
  ),
  GitBranch: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M6 18L18 6M6 6l12 12" />
    </svg>
  ),
  Sparkles: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M5 3v4M3 5h4M5 21v-4M3 19h4M21 3v4h-4M19 5h4M21 21v-4h-4M19 19h4" />
    </svg>
  ),
  Layers: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M3 16.5v2.25A2.25 2.25 0 005.25 21h13.5A2.25 2.25 0 0021 18.75V16.5m-13.5-9L12 3m0 0l8.25 4.5M12 3v13.5" />
    </svg>
  ),
  ExternalLink: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M18 13v6a2 2 0 01-2 2H5a2 2 0 01-2-2V8a2 2 0 012-2h6" />
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M15 3h6v6" />
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M10 14L21 3" />
    </svg>
  ),
  Brain: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 3c-3.866 0-7 3.134-7 7a6.964 6.964 0 00-.316 2.107c-.637 1.677-.41 3.547.703 5.025A9.956 9.956 0 0012 21c2.05 0 4-.797 5.39-2.075 1.112-1.479 1.34-3.35.703-5.026a6.964 6.964 0 00-.315-2.107c0-3.866-3.134-7-7-7z" />
    </svg>
  ),
  Clock: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z" />
    </svg>
  ),
  Search: (
    <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5} d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" />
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

function ModelCard({ model }: { model: typeof models[0] }) {
  return (
    <Card className="h-full">
      <CardContent className="p-6">
        <h3 className="text-xl font-semibold">{model.title}</h3>
        <p className="mt-2 text-muted-foreground mb-4">{model.description}</p>
        <ul className="space-y-2">
          {model.strengths.map((s) => (
            <li key={s} className="flex items-center gap-2 text-sm text-muted-foreground">
              <svg className="h-4 w-4 text-primary" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M5 13l4 4L19 7" />
              </svg>
              {s}
            </li>
          ))}
        </ul>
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