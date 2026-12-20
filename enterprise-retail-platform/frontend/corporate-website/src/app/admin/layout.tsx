"use client";

import React, { useEffect, useState } from "react";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useTheme } from "next-themes";
import {
  AlertTriangle,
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
  Folder,
  FolderOpen,
  Globe,
  Inbox,
  Layers,
  LayoutDashboard,
  type LucideIcon,
  Lock,
  LogOut,
  Menu,
  Moon,
  Newspaper,
  Settings,
  Shield,
  SlidersHorizontal,
  Store,
  Sun,
  UserCheck,
  Users,
  Users2,
  X,
} from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import {
  type CmsAuthSession,
  type CmsRole,
  getStoredSession,
  getUserRoles,
  hasAnyCmsRole,
  isSessionExpired,
  logoutCmsSession,
  refreshCmsSession,
} from "@/lib/cmsAuth";

const PLATFORM_ROLES: CmsRole[] = ["PLATFORM_SUPER_ADMIN", "SUPER_ADMIN", "ADMIN"];
const TENANT_ADMIN_ROLES: CmsRole[] = [...PLATFORM_ROLES, "TENANT_ADMIN"];
const CMS_CONTENT_ROLES: CmsRole[] = [
  ...TENANT_ADMIN_ROLES,
  "CMS_ADMIN",
  "CMS_EDITOR",
  "CMS_REVIEWER",
  "CMS_PUBLISHER",
];
const BUSINESS_ROLES: CmsRole[] = [...CMS_CONTENT_ROLES, "BUSINESS_MANAGER", "BRAND_MANAGER"];

interface AdminNavItem {
  label: string;
  href: string;
  icon: LucideIcon;
  allowedRoles?: CmsRole[];
}

const ADMIN_NAV: AdminNavItem[] = [
  { label: "Dashboard", href: "/admin/dashboard", icon: LayoutDashboard },
  { label: "Analytics", href: "/admin/analytics", icon: BarChart3 },
  { label: "Businesses", href: "/admin/businesses", icon: Building2, allowedRoles: BUSINESS_ROLES },
  { label: "Brands", href: "/admin/brands", icon: Award, allowedRoles: BUSINESS_ROLES },
  { label: "Stores", href: "/admin/stores", icon: Store, allowedRoles: BUSINESS_ROLES },
  { label: "Page Builder", href: "/admin/pages", icon: Layers, allowedRoles: CMS_CONTENT_ROLES },
  { label: "Schedule Calendar", href: "/admin/calendar", icon: Calendar, allowedRoles: CMS_CONTENT_ROLES },
  { label: "Modules", href: "/admin/modules", icon: SlidersHorizontal, allowedRoles: [...TENANT_ADMIN_ROLES, "CMS_ADMIN"] },
  { label: "Feature Flags", href: "/admin/feature-flags", icon: Flag, allowedRoles: TENANT_ADMIN_ROLES },
  { label: "News", href: "/admin/news", icon: Newspaper, allowedRoles: CMS_CONTENT_ROLES },
  { label: "Careers", href: "/admin/careers", icon: Briefcase, allowedRoles: CMS_CONTENT_ROLES },
  { label: "Media Library", href: "/admin/media", icon: FolderOpen, allowedRoles: CMS_CONTENT_ROLES },
  { label: "Enquiries", href: "/admin/enquiries", icon: Inbox, allowedRoles: [...TENANT_ADMIN_ROLES, "CMS_ADMIN", "CMS_EDITOR"] },
  { label: "Resources", href: "/admin/resources", icon: FileText, allowedRoles: CMS_CONTENT_ROLES },
  { label: "Translations", href: "/admin/translations", icon: Globe, allowedRoles: CMS_CONTENT_ROLES },
  { label: "Applications", href: "/admin/applications", icon: Folder, allowedRoles: PLATFORM_ROLES },
  { label: "Tenants", href: "/admin/tenants", icon: Users, allowedRoles: PLATFORM_ROLES },
  { label: "Users", href: "/admin/users", icon: Users2, allowedRoles: TENANT_ADMIN_ROLES },
  { label: "Roles", href: "/admin/roles", icon: Shield, allowedRoles: TENANT_ADMIN_ROLES },
  { label: "Permissions", href: "/admin/permissions", icon: Lock, allowedRoles: TENANT_ADMIN_ROLES },
  { label: "Access Reviews", href: "/admin/access-reviews", icon: UserCheck, allowedRoles: TENANT_ADMIN_ROLES },
  { label: "Compliance", href: "/admin/compliance", icon: AlertTriangle, allowedRoles: TENANT_ADMIN_ROLES },
  { label: "Billing & Plans", href: "/admin/billing", icon: CreditCard, allowedRoles: TENANT_ADMIN_ROLES },
  { label: "Settings", href: "/admin/settings", icon: Settings, allowedRoles: [...TENANT_ADMIN_ROLES, "CMS_ADMIN"] },
];

export default function AdminLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  const pathname = usePathname();
  const router = useRouter();
  const [collapsed, setCollapsed] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);
  const [mounted, setMounted] = useState(false);
  const { resolvedTheme, setTheme } = useTheme();
  const [session, setSession] = useState<CmsAuthSession | null>(null);
  const [authChecked, setAuthChecked] = useState(false);

  useEffect(() => {
    setMounted(true);
  }, []);

  useEffect(() => {
    setMobileOpen(false);
  }, [pathname]);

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
        router.replace(`/admin/login${nextUrl}`);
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
  }, [isLoginRoute, pathname, router]);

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
  const visibleNav = ADMIN_NAV.filter(
    (item) => !item.allowedRoles || item.allowedRoles.some((r) => roles.includes(r)),
  );

  const handleLogout = async () => {
    await logoutCmsSession();
    router.replace("/admin/login");
  };

  const renderSidebarContent = (isMobileDrawer = false) => (
    <>
      <div className="flex h-16 shrink-0 items-center justify-between border-b border-white/10 px-4">
        {!collapsed || isMobileDrawer ? (
          <Link href="/admin/dashboard" className="flex items-center gap-2.5">
            <span className="h-2.5 w-2.5 rounded-full bg-[var(--corp-accent,#b77d5b)]" />
            <span className="text-sm font-bold uppercase tracking-[.12em]">
              Command Centre
            </span>
          </Link>
        ) : null}
        {isMobileDrawer ? (
          <button
            type="button"
            onClick={() => setMobileOpen(false)}
            aria-label="Close navigation menu"
            className="rounded-md p-1.5 text-white/70 hover:bg-white/10 hover:text-white"
          >
            <X className="h-4 w-4" aria-hidden={true} />
          </button>
        ) : (
          <button
            type="button"
            onClick={() => setCollapsed((c) => !c)}
            aria-label={collapsed ? "Expand sidebar" : "Collapse sidebar"}
            className="rounded-md p-1.5 text-white/70 hover:bg-white/10 hover:text-white"
          >
            {collapsed ? (
              <ChevronRight className="h-4 w-4 rtl:rotate-180" aria-hidden={true} />
            ) : (
              <ChevronLeft className="h-4 w-4 rtl:rotate-180" aria-hidden={true} />
            )}
          </button>
        )}
      </div>

      <nav className="flex-1 space-y-1 overflow-y-auto p-2.5" aria-label="CMS navigation">
        {visibleNav.map((item) => {
          const Icon = item.icon;
          const active = pathname?.startsWith(item.href);
          return (
            <Link
              key={item.href}
              href={item.href}
              title={collapsed && !isMobileDrawer ? item.label : undefined}
              className={`flex items-center gap-3 rounded-lg px-3 py-2.5 text-[15px] font-medium transition-colors ${
                active
                  ? "bg-[var(--corp-accent,#b77d5b)] text-[var(--corp-deep-slate,#263746)]"
                  : "text-white/75 hover:bg-white/10 hover:text-white"
              }`}
            >
              <Icon className="h-4 w-4 shrink-0" aria-hidden={true} />
              {!collapsed || isMobileDrawer ? <span>{item.label}</span> : null}
            </Link>
          );
        })}
      </nav>

      <div className="shrink-0 border-t border-white/10 p-3">
        <Link
          href="/en"
          className="block rounded-lg border border-white/15 px-3 py-2 text-center text-sm font-medium text-white/80 hover:border-[var(--corp-accent,#b77d5b)] hover:text-white"
        >
          {collapsed && !isMobileDrawer ? "EN" : "View Public Site"}
        </Link>
      </div>
    </>
  );

  return (
    <div className="flex min-h-screen bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
      {/* Desktop sidebar */}
      <aside
        className={`hidden shrink-0 flex-col border-e border-[var(--corp-dark-border,#3c4a55)] bg-[var(--corp-deep-slate,#263746)] text-white transition-all duration-200 lg:sticky lg:top-0 lg:flex lg:h-screen ${
          collapsed ? "w-16" : "w-64"
        }`}
      >
        {renderSidebarContent(false)}
      </aside>

      {/* Mobile slide-over drawer */}
      {mobileOpen ? (
        <div className="fixed inset-0 z-50 flex lg:hidden">
          <button
            type="button"
            aria-label="Dismiss navigation overlay"
            onClick={() => setMobileOpen(false)}
            className="fixed inset-0 bg-black/50"
          />
          <aside className="relative z-10 flex h-full w-64 max-w-[80vw] flex-col bg-[var(--corp-deep-slate,#263746)] text-white shadow-xl">
            {renderSidebarContent(true)}
          </aside>
        </div>
      ) : null}

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="sticky top-0 z-30 flex h-16 items-center justify-between border-b border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] px-4 sm:px-6">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => setMobileOpen(true)}
              aria-label="Open navigation menu"
              className="rounded-md border border-[var(--corp-border,#e5e3df)] p-2 text-[var(--corp-secondary,#77838e)] hover:border-[var(--corp-accent,#b77d5b)] lg:hidden"
            >
              <Menu className="h-4 w-4" aria-hidden={true} />
            </button>
            <div className="text-sm font-medium text-[var(--corp-secondary,#77838e)]">
              Corporate Ecosystem CMS
            </div>
          </div>
          <div className="flex items-center gap-3">
            <div className="hidden items-center gap-2 rounded-md border border-[var(--corp-border,#e5e3df)] px-3 py-1 text-xs sm:flex">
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
                <Sun className="h-4 w-4" aria-hidden={true} />
              ) : (
                <Moon className="h-4 w-4" aria-hidden={true} />
              )}
            </button>
            <button
              type="button"
              onClick={handleLogout}
              aria-label="Sign out"
              className="inline-flex items-center gap-1.5 rounded-md border border-[var(--corp-border,#e5e3df)] px-2.5 py-1.5 text-xs font-medium text-[var(--corp-secondary,#77838e)] hover:border-corp-error-40 hover:text-corp-status-error"
            >
              <LogOut className="h-3.5 w-3.5" aria-hidden={true} />
              <span className="hidden sm:inline">Sign Out</span>
            </button>
          </div>
        </header>

        <main className="flex-1 p-4 sm:p-6 md:p-8">{children}</main>
      </div>
    </div>
  );
}
