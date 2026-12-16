import Link from "next/link";
import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import { AccentCTA } from "@/components/content/AccentCTA";

export default function NotFound() {
  return (
    <div className="flex min-h-screen flex-col bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
      <Header />
      <main
        id="main-content"
        className="flex flex-1 items-center justify-center py-20"
      >
        <div className="container">
          <div className="mx-auto max-w-2xl rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-primary,#34495e)] p-10 text-center text-white md:p-14">
            <p className="text-7xl font-bold text-[var(--corp-accent,#b77d5b)]">404</p>
            <h1 className="mt-4 text-3xl font-bold tracking-tight md:text-4xl">
              Page Not Found
            </h1>
            <p className="mt-4 text-lg text-white/75">
              The page you are looking for may have moved, changed, or is no
              longer available.
            </p>
            <div className="mt-8 flex flex-col items-center justify-center gap-4 sm:flex-row">
              <AccentCTA href="/" label="Back to Home" />
              <Link
                href="/contact"
                className="inline-flex items-center justify-center rounded-md border border-white/30 px-8 py-3.5 text-base font-medium text-white transition-colors hover:bg-white/10 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)] focus-visible:ring-offset-2 focus-visible:ring-offset-[var(--corp-primary,#34495e)]"
              >
                Contact Us
              </Link>
            </div>
            <div className="mt-10 flex flex-wrap items-center justify-center gap-x-6 gap-y-2 text-sm text-white/60">
              <Link href="/about" className="hover:text-white">
                About
              </Link>
              <Link href="/solutions" className="hover:text-white">
                Solutions
              </Link>
              <Link href="/insights" className="hover:text-white">
                Insights
              </Link>
              <Link href="/careers" className="hover:text-white">
                Careers
              </Link>
            </div>
          </div>
        </div>
      </main>
      <Footer />
    </div>
  );
}
