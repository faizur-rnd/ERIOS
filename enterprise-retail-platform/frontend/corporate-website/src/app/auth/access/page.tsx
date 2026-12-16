import Link from "next/link";

export default function AuthorizedAccessPage() {
  return <main className="grid min-h-screen place-items-center bg-[var(--corp-background,#f3f1ed)] px-5 text-[var(--corp-heading,#263442)]"><div className="max-w-lg rounded-2xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#fff)] p-8 text-center shadow-sm"><h1 className="text-xl font-semibold">Your account is verified</h1><p className="mt-3 text-sm text-[var(--corp-body,#59636d)]">Your account does not have a destination configured for this website. Contact your administrator to confirm your application access.</p><Link href="/auth/logout" className="mt-6 inline-flex rounded-md bg-[var(--corp-deep-slate,#263746)] px-5 py-2.5 text-sm font-semibold text-white">Sign out</Link></div></main>;
}
