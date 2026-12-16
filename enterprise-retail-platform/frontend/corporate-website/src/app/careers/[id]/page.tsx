import type { Metadata } from "next";
import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import { CareerDetail } from "@/components/careers/CareerDetail";

interface Props {
  params: Promise<{ id: string }>;
}

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { id } = await params;
  return {
    title: "Career Opportunity",
    description:
      "Explore a career opportunity with Retail Corp and apply online.",
    alternates: { canonical: `/careers/${id}` },
    openGraph: {
      title: "Career Opportunity | Retail Corp",
      description:
        "Explore a career opportunity with Retail Corp and apply online.",
      url: `/careers/${id}`,
    },
  };
}

export default async function CareerDetailPage({ params }: Props) {
  const { id } = await params;
  return (
    <div className="flex min-h-screen flex-col bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
      <Header />
      <main id="main-content" className="flex-1">
        <CareerDetail jobId={id} />
      </main>
      <Footer />
    </div>
  );
}
