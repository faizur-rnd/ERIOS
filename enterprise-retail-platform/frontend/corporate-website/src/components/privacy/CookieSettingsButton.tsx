"use client";

export function CookieSettingsButton() {
  return (
    <button
      type="button"
      onClick={() => window.dispatchEvent(new CustomEvent("cookie:open"))}
      className="rounded-md bg-[var(--corp-accent,#b77d5b)] px-6 py-3 text-sm font-semibold text-[var(--corp-dark-background,#17232d)] transition-colors hover:bg-[var(--corp-accent-hover,#986347)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)] focus-visible:ring-offset-2"
    >
      Open cookie settings
    </button>
  );
}
