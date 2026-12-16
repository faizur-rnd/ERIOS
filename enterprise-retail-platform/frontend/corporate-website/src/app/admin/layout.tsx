"use client";

import React, { useEffect, useState } from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { useTheme } from "next-themes";
import {
  Award,
  BarChart3,
  Briefcase,
  Building2,
  Calendar,
  ChevronLeft,
  ChevronRight,
  CreditCard,
  FileText,
  Flag,
  FolderOpen,
  Globe,
  Inbox,
  LayoutDashboard,
  Layers,
  LogOut,
  Moon,
  Newspaper,
  Settings,
  Shield,
  SlidersHorizontal,
  Store,
  Sun,
  Users,
  Users2,
  Folder,
  Palette,
  Lock,
  AlertTriangle,
  UserCheck,
} from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import {
  type CmsAuthSession,
  getStoredSession,
  getUserRoles,
  hasAnyCmsRole,
  isSessionExpired,
  logoutCmsSession,
  refreshCmsSession,
} from "@/lib/cmsAuth";

const ADMIN_NAV = [
  { label: "Dashboard", href: "/admin/dashboard", icon: LayoutDashboard },
  { label: "Analytics", href: "/admin/analytics", icon: BarChart3 },
  { label: "Businesses", href: "/admin/businesses", icon: Building2 },
  { label: "Brands", href: "/admin/brands", icon: Award },
  { label: "Stores", href: "/admin/stores", icon: Store },
  { label: "Page Builder", href: "/admin/pages", icon: Layers },
  { label: "Schedule Calendar", href: "/admin/calendar", icon: Calendar },
  { label: "Modules", href: "/admin/modules", icon: SlidersHorizontal },
  { label: "Feature Flags", href: "/admin/feature-flags", icon: Flag },
  { label: "News", href: "/admin/news", icon: Newspaper },
  { label: "Careers", href: "/admin/careers", icon: Briefcase },
  { label: "Media Library", href: "/admin/media", icon: FolderOpen },
  { label: "Enquiries", href: "/admin/enquiries", icon: Inbox },
  { label: "Resources", href: "/admin/resources", icon: FileText },
  { label: "Translations", href: "/admin/translations", icon: Globe },
  { label: "Applications", href: "/admin/applications", icon: Folder },
  { label: "Tenants", href: "/admin/tenants", icon: Users },
  { label: "Users", href: "/admin/users", icon: Users2 },
  { label: "Roles", href: "/admin/roles", icon: Shield },
  { label: "Permissions", href: "/admin/permissions", icon: Lock },
  { label: "Access Reviews", href: "/admin/access-reviews", icon: UserCheck },
  { label: "Compliance", href: "/admin/compliance", icon: AlertTriangle },
  { label: "Billing & Plans", href: "/admin/billing", icon: CreditCard },
  { label: "Settings", href: "/admin/settings", icon: Settings },
] as const;

export default function AdminLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  const pathname = usePathname();
  const [collapsed, setCollapsed] = useState(false);
  const [mounted, setMounted] = useState(false);
  const { resolvedTheme, setTheme } = useTheme();
  const [session, setSession] = useState<CmsAuthSession | null>(null);
  const [authChecked, setAuthChecked] = useState(false);

  useEffect(() => {
    setMounted(true);
  }, []);

  const isLoginRoute = Boolean(pathname?.startsWith("/admin/login"));

  useEffect(() => {
    if (isLoginRoute) {
      setAuthChecked(true);
      return;
    }

    let cancelled = false;
    async function verifySession() {
      let current = getStoredSession();
      if (!current || isSessionExpired(current)) {
        current = await refreshCmsSession();
      }
      if (cancelled) return;

      if (!current || !hasAnyCmsRole(current)) {
        cmsAdminApi.setToken(null);
        setSession(null);
        const nextUrl =
          pathname && pathname !== "/admin" && !pathname.startsWith("/admin/login")
            ? `?next=${encodeURIComponent(pathname)}`
            : "";
        window.location.replace(`/admin/login${nextUrl}`);
        return;
      }

      cmsAdminApi.setToken(current.accessToken);
      setSession(current);
      setAuthChecked(true);
    }

    verifySession();
    return () => {
      cancelled = true;
    };
  }, [isLoginRoute, pathname]);

  if (isLoginRoute) {
    return <>{children}</>;
  }

  if (!authChecked || !session) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
        <div className="text-sm font-medium text-[var(--corp-secondary,#77838e)]">
          Verifying CMS session...
        </div>
      </div>
    );
  }

  const roles = getUserRoles(session);
  const primaryRole = roles[0] ?? "CMS_USER";

  const handleLogout = async () => {
    await logoutCmsSession();
    window.location.href = "/admin/login";
  };

  return (
    <div className="flex min-h-screen bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
      <aside
        className={`flex shrink-0 flex-col border-e border-[var(--corp-dark-border,#3c4a55)] bg-[var(--corp-deep-slate,#263746)] text-white transition-all duration-200 ${collapsed ? "w-16" : "w-64"
          }`}
      >
        <div className="flex h-16 items-center justify-between border-b border-white/10 px-4">
          {!collapsed ? (
            <Link href="/admin/dashboard" className="flex items-center gap-2.5">
              <span className="h-2.5 w-2.5 rounded-full bg-[var(--corp-accent,#b77d5b)]" />
              <span className="text-sm font-bold uppercase tracking-[.12em]">
                Command Centre
              </span>
            </Link>
          ) : null}
          <button
            type="button"
            onClick={() => setCollapsed((c) => !c)}
            aria-label={collapsed ? "Expand sidebar" : "Collapse sidebar"}
            className="rounded-md p-1.5 text-white/70 hover:bg-white/10 hover:text-white"
          >
            {collapsed ? (
              <ChevronRight className="h-4 w-4 rtl:rotate-180" aria-hidden="true" />
            ) : (
              <ChevronLeft className="h-4 w-4 rtl:rotate-180" aria-hidden="true" />
            )}
          </button>
        </div>

        <nav className="flex-1 space-y-1 p-2.5" aria-label="CMS navigation">
          {ADMIN_NAV.map((item) => {
            const Icon = item.icon;
            const active = pathname?.startsWith(item.href);
            return (
              <Link
                key={item.href}
                href={item.href}
                title={collapsed ? item.label : undefined}
                className={`flex items-center gap-3 rounded-lg px-3 py-2.5 text-[15px] font-medium transition-colors ${active
                  ? "bg-[var(--corp-accent,#b77d5b)] text-[var(--corp-deep-slate,#263746)]"
                  : "text-white/75 hover:bg-white/10 hover:text-white"
                  }`}
              >
                <Icon className="h-4 w-4 shrink-0" aria-hidden="true" />
                {!collapsed ? <span>{item.label}</span> : null}
              </Link>
            );
          })}
        </nav>

        <div className="border-t border-white/10 p-3">
          <Link
            href="/en"
            className="block rounded-lg border border-white/15 px-3 py-2 text-center text-sm font-medium text-white/80 hover:border-[var(--corp-accent,#b77d5b)] hover:text-white"
          >
            {collapsed ? "EN" : "View Public Site"}
          </Link>
        </div>
      </aside>

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="flex h-16 items-center justify-between border-b border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] px-6">
          <div className="text-sm font-medium text-[var(--corp-secondary,#77838e)]">
            Corporate Ecosystem CMS
          </div>
          <div className="flex items-center gap-3">
            <div className="hidden items-center gap-2 rounded-full border border-[var(--corp-border,#e5e3df)] px-3 py-1 text-xs sm:flex">
              <span className="font-semibold text-[var(--corp-heading,#263442)]">
                {session.user.username}
              </span>
              <span className="rounded bg-[var(--corp-accent,#b77d5b)]/15 px-1.5 py-0.5 text-[11px] font-medium text-[var(--corp-accent,#b77d5b)]">
                {primaryRole}
              </span>
            </div>
            <button
              type="button"
              onClick={() =>
                setTheme(resolvedTheme === "dark" ? "light" : "dark")
              }
              aria-label="Toggle theme"
              className="rounded-md border border-[var(--corp-border,#e5e3df)] p-2 text-[var(--corp-secondary,#77838e)] hover:border-[var(--corp-accent,#b77d5b)]"
            >
              {mounted && resolvedTheme === "dark" ? (
                <Sun className="h-4 w-4" aria-hidden="true" />
              ) : (
                <Moon className="h-4 w-4" aria-hidden="true" />
              )}
            </button>
            <button
              type="button"
              onClick={handleLogout}
              aria-label="Sign out"
              className="inline-flex items-center gap-1.5 rounded-md border border-[var(--corp-border,#e5e3df)] px-2.5 py-1.5 text-xs font-medium text-[var(--corp-secondary,#77838e)] hover:border-red-300 hover:text-red-600"
            >
              <LogOut className="h-3.5 w-3.5" aria-hidden="true" />
              <span className="hidden sm:inline">Sign Out</span>
            </button>
          </div>
        </header>

        <main className="flex-1 p-6 md:p-8">{children}</main>
      </div>
    </div>
  );
}
