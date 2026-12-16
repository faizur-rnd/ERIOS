import Link from "next/link";
import { SITE } from "@/lib/siteContent";

const groups = [
  {
    title: "Platform",
    links: [
      { label: "Solutions", href: "/solutions" },
      { label: "Insights", href: "/insights" },
    ],
  },
  {
    title: "Company",
    links: [
      { label: "About Us", href: "/about" },
      { label: "Careers", href: "/careers" },
      { label: "Contact Us", href: "/contact" },
    ],
  },
  {
    title: "Legal",
    links: [
      { label: "Privacy Policy", href: "/privacy" },
      { label: "Terms and Conditions", href: "/terms" },
      { label: "Cookie Policy", href: "/cookies" },
      { label: "Accessibility Statement", href: "/accessibility" },
    ],
  },
];

export function Footer() {
  return (
    <footer
      className="border-t border-[var(--corp-footer-border,rgba(255,255,255,0.12))] bg-[var(--corp-footer-bg,#263746)] text-white/75"
      role="contentinfo"
    >
      <div className="container py-14 md:py-16">
        <div className="grid gap-12 md:grid-cols-[1.5fr_2fr]">
          <div className="max-w-sm">
            <Link
              href="/"
              className="flex items-center gap-3 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)]"
              aria-label="Retail Corp home"
            >
              <svg
                viewBox="0 0 40 40"
                className="h-9 w-9"
                fill="none"
                aria-hidden="true"
              >
                <path
                  d="M20 4 L36 32 L4 32 Z"
                  className="fill-[var(--corp-accent,#b77d5b)] stroke-[var(--corp-accent,#b77d5b)]"
                  strokeWidth="1"
                />
              </svg>
              <span className="text-sm font-semibold tracking-[.08em] text-white">
                RETAIL CORP
              </span>
            </Link>
            <p className="mt-5 text-sm leading-6">{SITE.description}</p>
          </div>

          <div className="grid grid-cols-2 gap-8 sm:grid-cols-3">
            {groups.map((group) => (
              <nav key={group.title} aria-label={`${group.title} links`}>
                <h2 className="text-xs font-semibold uppercase tracking-[.16em] text-white">
                  {group.title}
                </h2>
                <ul className="mt-5 space-y-3">
                  {group.links.map((link) => (
                    <li key={link.href}>
                      <Link
                        href={link.href}
                        className="text-sm transition-colors hover:text-[var(--corp-accent-light,#e9dad0)] focus-visible:outline-none focus-visible:underline"
                      >
                        {link.label}
                      </Link>
                    </li>
                  ))}
                </ul>
              </nav>
            ))}
          </div>
        </div>

        <div className="mt-12 flex flex-col gap-3 border-t border-[var(--corp-footer-border,rgba(255,255,255,0.12))] pt-6 text-xs sm:flex-row sm:items-center sm:justify-between">
          <span>&copy; {new Date().getFullYear()} Retail Corp</span>
          <span>All rights reserved.</span>
        </div>
      </div>
    </footer>
  );
}
