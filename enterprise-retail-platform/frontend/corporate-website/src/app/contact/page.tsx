import type { Metadata } from "next";
import { Clock, Mail, MapPin, Phone } from "lucide-react";
import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import { Breadcrumbs } from "@/components/nav/Breadcrumbs";
import { SectionWrapper } from "@/components/content/SectionWrapper";
import { ContactForm } from "@/components/contact/ContactForm";

export const metadata: Metadata = {
  title: "Contact Us",
  description:
    "Contact Retail Corp to learn more about our organisation, capabilities, and opportunities to work together.",
  alternates: { canonical: "/contact" },
  openGraph: {
    title: "Contact Us | Retail Corp",
    description:
      "Connect with our team for enquiries, information, or opportunities to work together.",
    url: "/contact",
  },
};

const contactDetails = [
  {
    title: "Corporate address",
    value: "Contact details are published by the organisation.",
    icon: MapPin,
  },
  {
    title: "Telephone",
    value: "Contact details are published by the organisation.",
    icon: Phone,
  },
  {
    title: "Email",
    value: "Contact details are published by the organisation.",
    icon: Mail,
  },
  {
    title: "Office hours",
    value: "Contact details are published by the organisation.",
    icon: Clock,
  },
];

export default function ContactPage() {
  return (
    <div className="flex min-h-screen flex-col bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
      <Header />
      <main id="main-content" className="flex-1">
        <section className="relative isolate overflow-hidden bg-[var(--corp-deep-slate,#263746)]">
          <div
            className="absolute inset-0 bg-cover bg-center bg-no-repeat"
            style={{
              backgroundImage:
                "url('https://images.unsplash.com/photo-1497366811353-6870744d04b2?auto=format&fit=crop&w=1920&q=80')",
            }}
            aria-hidden="true"
          />
          <div
            className="absolute inset-0 bg-gradient-to-r from-[rgba(38,55,70,0.95)] via-[rgba(38,55,70,0.8)] to-[rgba(38,55,70,0.4)]"
            aria-hidden="true"
          />
          <div className="container relative py-20 md:py-28">
            <Breadcrumbs
              items={[{ label: "Home", href: "/" }, { label: "Contact" }]}
              className="text-white/80"
            />
            <div className="mt-8 max-w-3xl">
              <h1 className="text-4xl font-medium leading-tight text-white md:text-6xl">
                Let&apos;s Start a Conversation
              </h1>
              <p className="mt-6 text-xl text-white/85 md:text-2xl">
                We would be pleased to hear from you. Connect with our team for
                enquiries, information, or opportunities to work together.
              </p>
            </div>
          </div>
        </section>

        <SectionWrapper>
          <div className="grid gap-10 lg:grid-cols-[0.9fr_1.1fr] lg:items-start">
            <h2 className="text-3xl font-bold tracking-tight md:text-4xl">
              Get in Touch
            </h2>
            <div>
              <p className="text-lg leading-relaxed text-[var(--corp-body,#59636d)]">
                Whether you have a question, need further information, or would
                like to explore an opportunity to work together, our team is
                ready to assist.
              </p>
              <p className="mt-4 text-lg leading-relaxed text-[var(--corp-body,#59636d)]">
                Please use the form below and we will route your enquiry to the
                right person.
              </p>
            </div>
          </div>
        </SectionWrapper>

        <SectionWrapper bg="muted">
          <h2 className="text-3xl font-bold tracking-tight md:text-4xl">
            Contact Information
          </h2>
          <div className="mt-8 grid gap-6 md:grid-cols-2 lg:grid-cols-4">
            {contactDetails.map((detail) => {
              const Icon = detail.icon;
              return (
                <div
                  key={detail.title}
                  className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6"
                >
                  <Icon
                    className="h-6 w-6 text-[var(--corp-primary,#34495e)]"
                    aria-hidden="true"
                  />
                  <h3 className="mt-4 text-base font-semibold">
                    {detail.title}
                  </h3>
                  <p className="mt-2 text-sm text-[var(--corp-body,#59636d)]">
                    {detail.value}
                  </p>
                </div>
              );
            })}
          </div>
          <p className="mt-6 text-sm text-[var(--corp-secondary,#77838e)]">
            Verified contact details will be published here once approved by the
            organisation.
          </p>
        </SectionWrapper>

        <SectionWrapper>
          <div className="mx-auto max-w-3xl">
            <h2 className="text-3xl font-bold tracking-tight md:text-4xl">
              Send Us a Message
            </h2>
            <p className="mt-4 text-lg text-[var(--corp-body,#59636d)]">
              Complete the form below and our team will respond as soon as
              possible.
            </p>
            <div className="mt-8">
              <ContactForm />
            </div>
          </div>
        </SectionWrapper>

        <SectionWrapper bg="muted">
          <h2 className="text-3xl font-bold tracking-tight md:text-4xl">
            Our Location
          </h2>
          <div className="mt-8 flex min-h-[18rem] items-center justify-center rounded-lg border border-dashed border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-8 text-center">
            <div>
              <MapPin
                className="mx-auto h-10 w-10 text-[var(--corp-primary,#34495e)]"
                aria-hidden="true"
              />
              <p className="mt-4 font-medium">
                A map will be displayed once the verified corporate office
                location is published.
              </p>
              <p className="mt-2 text-sm text-[var(--corp-body,#59636d)]">
                Please use the contact form above for all enquiries.
              </p>
            </div>
          </div>
        </SectionWrapper>
      </main>
      <Footer />
    </div>
  );
}
