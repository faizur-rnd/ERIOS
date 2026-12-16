"use client";

import { useCallback, useEffect, useState } from "react";
import Link from "next/link";

const STORAGE_KEY = "retailcorp.cookie-consent";

interface CookiePreferences {
  essential: true;
  preferences: boolean;
  analytics: boolean;
  marketing: boolean;
  updatedAt: string;
}

const defaultPreferences: CookiePreferences = {
  essential: true,
  preferences: false,
  analytics: false,
  marketing: false,
  updatedAt: "",
};

export function CookieConsent() {
  const [visible, setVisible] = useState(false);
  const [showPreferences, setShowPreferences] = useState(false);
  const [preferences, setPreferences] =
    useState<CookiePreferences>(defaultPreferences);

  useEffect(() => {
    try {
      const stored = window.localStorage.getItem(STORAGE_KEY);
      if (stored) {
        setPreferences({ ...defaultPreferences, ...JSON.parse(stored) });
      } else {
        setVisible(true);
      }
    } catch {
      setVisible(true);
    }

    const open = () => {
      setShowPreferences(true);
      setVisible(true);
    };
    window.addEventListener("cookie:open", open);
    return () => window.removeEventListener("cookie:open", open);
  }, []);

  const persist = useCallback((next: CookiePreferences) => {
    const value = { ...next, updatedAt: new Date().toISOString() };
    try {
      window.localStorage.setItem(STORAGE_KEY, JSON.stringify(value));
    } catch {
      // Storage may be unavailable; the choice still applies for this session.
    }
    setPreferences(value);
    setVisible(false);
    setShowPreferences(false);
  }, []);

  const acceptAll = () =>
    persist({
      essential: true,
      preferences: true,
      analytics: true,
      marketing: true,
      updatedAt: "",
    });

  const rejectNonEssential = () =>
    persist({
      essential: true,
      preferences: false,
      analytics: false,
      marketing: false,
      updatedAt: "",
    });

  if (!visible) {
    return null;
  }

  return (
    <div
      role="region"
      aria-label="Cookie consent"
      className="fixed inset-x-0 bottom-0 z-[60] border-t border-white/10 bg-[var(--corp-primary,#34495e)] text-[var(--corp-on-dark,#ffffff)] shadow-2xl"
    >
      <div className="container py-5">
        <div className="flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
          <div className="max-w-2xl">
            <h2 className="text-base font-semibold">Your cookie choices</h2>
            <p className="mt-2 text-sm text-white/75">
              We use essential cookies to make this site work. With your
              permission, we may also use preference, analytics, and marketing
              cookies to improve the experience. You can change your choice at
              any time. Read our{" "}
              <Link
                href="/cookies"
                className="underline decoration-[var(--corp-accent,#b77d5b)] underline-offset-4 hover:text-[var(--corp-accent-light,#e9dad0)]"
              >
                Cookie Policy
              </Link>
              .
            </p>
          </div>
          <div className="flex flex-col gap-3 sm:flex-row lg:flex-col xl:flex-row">
            <button
              type="button"
              onClick={acceptAll}
              className="rounded-md bg-[var(--corp-accent,#b77d5b)] px-5 py-2.5 text-sm font-semibold text-[var(--corp-dark-background,#17232d)] transition-colors hover:bg-[var(--corp-accent-hover,#986347)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)] focus-visible:ring-offset-2"
            >
              Accept all
            </button>
            <button
              type="button"
              onClick={rejectNonEssential}
              className="rounded-md border border-white/30 px-5 py-2.5 text-sm font-medium text-white transition-colors hover:bg-white/10 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)] focus-visible:ring-offset-2"
            >
              Reject non-essential
            </button>
            <button
              type="button"
              onClick={() => setShowPreferences((open) => !open)}
              aria-expanded={showPreferences}
              className="rounded-md px-5 py-2.5 text-sm font-medium text-white underline underline-offset-4 transition-colors hover:text-[var(--corp-accent-light,#e9dad0)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)] focus-visible:ring-offset-2"
            >
              Preferences
            </button>
          </div>
        </div>

        {showPreferences ? (
          <fieldset className="mt-5 border-t border-white/10 pt-5">
            <legend className="sr-only">Cookie categories</legend>
            <div className="grid gap-4 md:grid-cols-2">
              <PreferenceRow
                title="Essential"
                description="Required for the site to function and cannot be disabled."
                checked
                disabled
              />
              <PreferenceRow
                title="Preferences"
                description="Remember settings such as theme and region."
                checked={preferences.preferences}
                onChange={(value) =>
                  setPreferences((current) => ({
                    ...current,
                    preferences: value,
                  }))
                }
              />
              <PreferenceRow
                title="Analytics"
                description="Help us understand how the site is used."
                checked={preferences.analytics}
                onChange={(value) =>
                  setPreferences((current) => ({
                    ...current,
                    analytics: value,
                  }))
                }
              />
              <PreferenceRow
                title="Marketing"
                description="Support campaign measurement and relevant communications."
                checked={preferences.marketing}
                onChange={(value) =>
                  setPreferences((current) => ({
                    ...current,
                    marketing: value,
                  }))
                }
              />
            </div>
            <div className="mt-5">
              <button
                type="button"
                onClick={() => persist(preferences)}
                className="rounded-md bg-[var(--corp-accent,#b77d5b)] px-5 py-2.5 text-sm font-semibold text-[var(--corp-dark-background,#17232d)] transition-colors hover:bg-[var(--corp-accent-hover,#986347)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)] focus-visible:ring-offset-2"
              >
                Save preferences
              </button>
            </div>
          </fieldset>
        ) : null}
      </div>
    </div>
  );
}

function PreferenceRow({
  title,
  description,
  checked,
  disabled,
  onChange,
}: {
  title: string;
  description: string;
  checked: boolean;
  disabled?: boolean;
  onChange?: (value: boolean) => void;
}) {
  return (
    <label className="flex items-start gap-3 text-sm">
      <input
        type="checkbox"
        className="mt-1 h-4 w-4 rounded border-white/40 bg-transparent accent-[var(--corp-accent,#b77d5b)]"
        checked={checked}
        disabled={disabled}
        onChange={(event) => onChange?.(event.target.checked)}
      />
      <span>
        <span className="block font-medium text-white">{title}</span>
        <span className="block text-white/70">{description}</span>
      </span>
    </label>
  );
}
