"use client";

import { FormEvent, useCallback, useEffect, useState } from "react";
import {
  AlertTriangle,
  CheckCircle2,
  CreditCard,
  PauseCircle,
  Pencil,
  PlayCircle,
  Plus,
  RefreshCw,
  ShieldCheck,
  X,
} from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import { getStoredSession, hasAnyCmsRole } from "@/lib/cmsAuth";
import type {
  BillingInvoiceDto,
  BillingPaymentDto,
  BillingPlanAdminRequest,
  BillingPlanDto,
  BillingUsageSummaryDto,
} from "@/types/api";

function statusTone(status?: string): string {
  switch (status) {
    case "ACTIVE":
    case "PAID":
    case "SUCCEEDED":
      return "bg-corp-success-10 text-corp-status-success border-corp-success-30";
    case "TRIALING":
    case "OPEN":
      return "bg-corp-info-10 text-corp-status-info border-corp-info-30";
    case "PAST_DUE":
    case "PAUSED":
      return "bg-corp-warning-10 text-corp-status-warning border-corp-warning-30";
    case "SUSPENDED":
    case "CANCELLED":
    case "FAILED":
      return "bg-corp-error-10 text-corp-status-error border-corp-error-30";
    default:
      return "bg-corp-border-70 text-corp-secondary border-corp-border";
  }
}

const EMPTY_PLAN_FORM: BillingPlanAdminRequest = {
  code: "",
  name: "",
  description: "",
  planType: "SAAS",
  active: true,
  monthlyPrice: 0,
  annualPrice: 0,
  currencyCode: "USD",
};

export default function AdminBillingPage() {
  const [summary, setSummary] = useState<BillingUsageSummaryDto | null>(null);
  const [plans, setPlans] = useState<BillingPlanDto[]>([]);
  const [adminPlans, setAdminPlans] = useState<BillingPlanDto[]>([]);
  const [invoices, setInvoices] = useState<BillingInvoiceDto[]>([]);
  const [payments, setPayments] = useState<BillingPaymentDto[]>([]);
  const [cycle, setCycle] = useState<"MONTHLY" | "ANNUAL">("MONTHLY");
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [feedback, setFeedback] = useState<{ kind: "ok" | "err"; text: string } | null>(null);
  const [confirmCancelOpen, setConfirmCancelOpen] = useState(false);

  const [isPlatformAdmin, setIsPlatformAdmin] = useState(false);
  const [planModalOpen, setPlanModalOpen] = useState(false);
  const [editingPlan, setEditingPlan] = useState<BillingPlanDto | null>(null);
  const [planForm, setPlanForm] = useState<BillingPlanAdminRequest>(EMPTY_PLAN_FORM);

  useEffect(() => {
    const session = getStoredSession();
    setIsPlatformAdmin(hasAnyCmsRole(session, ["PLATFORM_SUPER_ADMIN"]));
  }, []);

  const loadAll = useCallback(async () => {
    setLoading(true);
    setLoadError(null);
    try {
      const [usageData, planList, invoiceList, paymentList] = await Promise.all([
        cmsAdminApi.getBillingUsage(),
        cmsAdminApi.listBillingPlans(),
        cmsAdminApi.listInvoices(),
        cmsAdminApi.listPayments(),
      ]);
      setSummary(usageData);
      setPlans(planList);
      setInvoices(invoiceList);
      setPayments(paymentList);

      const session = getStoredSession();
      if (hasAnyCmsRole(session, ["PLATFORM_SUPER_ADMIN"])) {
        try {
          const allPlans = await cmsAdminApi.listAllBillingPlansAdmin();
          setAdminPlans(allPlans);
        } catch {
          setAdminPlans([]);
        }
      }
    } catch {
      setLoadError("Unable to load billing data from the platform API. Verify connectivity and permissions.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const runAction = async (key: string, fn: () => Promise<unknown>, successText: string) => {
    setBusyId(key);
    setFeedback(null);
    try {
      await fn();
      setFeedback({ kind: "ok", text: successText });
      await loadAll();
    } catch (err: unknown) {
      const msg =
        (err as { response?: { data?: { message?: string } } })?.response?.data?.message ||
        "Billing operation failed. Verify permissions or subscription state.";
      setFeedback({ kind: "err", text: msg });
    } finally {
      setBusyId(null);
    }
  };

  const openCreatePlan = () => {
    setEditingPlan(null);
    setPlanForm(EMPTY_PLAN_FORM);
    setPlanModalOpen(true);
  };

  const openEditPlan = (plan: BillingPlanDto) => {
    setEditingPlan(plan);
    setPlanForm({
      code: plan.code,
      name: plan.name,
      description: plan.description ?? "",
      planType: (["TRIAL", "STARTER", "PROFESSIONAL", "ENTERPRISE", "CUSTOM", "SAAS"].includes(plan.planType)
        ? (plan.planType as BillingPlanAdminRequest["planType"])
        : "SAAS"),
      active: plan.active,
      monthlyPrice: Number(plan.monthlyPrice ?? 0),
      annualPrice: Number(plan.annualPrice ?? 0),
      currencyCode: plan.currencyCode || "USD",
    });
    setPlanModalOpen(true);
  };

  const handleSavePlan = async (e: FormEvent) => {
    e.preventDefault();
    const trimmedCode = planForm.code.trim().toUpperCase();
    const trimmedName = planForm.name.trim();
    const currency = planForm.currencyCode.trim().toUpperCase();
    if (!trimmedCode || !trimmedName || currency.length !== 3) {
      setFeedback({ kind: "err", text: "Plan code, name, and 3-letter currency code are required." });
      return;
    }
    const payload: BillingPlanAdminRequest = {
      ...planForm,
      code: trimmedCode,
      name: trimmedName,
      description: planForm.description?.trim() || undefined,
      currencyCode: currency,
      monthlyPrice: Math.max(0, Number(planForm.monthlyPrice) || 0),
      annualPrice: Math.max(0, Number(planForm.annualPrice) || 0),
    };
    await runAction(
      editingPlan ? `edit-plan-${editingPlan.id}` : "create-plan",
      () =>
        editingPlan
          ? cmsAdminApi.updateBillingPlanAdmin(editingPlan.id, payload)
          : cmsAdminApi.createBillingPlanAdmin(payload),
      editingPlan ? `Updated plan ${payload.name}.` : `Created plan ${payload.name}.`,
    );
    setPlanModalOpen(false);
  };

  const sub = summary?.subscription ?? null;

  return (
    <div className="space-y-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-corp-heading">
            SaaS Billing, Plans &amp; Entitlements
          </h1>
          <p className="mt-1 text-sm text-corp-secondary">
            Manage tenant subscription lifecycle, metered quotas, feature entitlements, and invoices.
          </p>
        </div>
        <div className="flex items-center gap-2">
          {isPlatformAdmin ? (
            <button
              type="button"
              onClick={openCreatePlan}
              className="inline-flex items-center gap-2 rounded-lg bg-corp-accent px-3.5 py-2 text-sm font-medium text-white hover:opacity-95"
            >
              <Plus className="h-4 w-4" aria-hidden="true" />
              New Plan
            </button>
          ) : null}
          <button
            type="button"
            onClick={loadAll}
            disabled={loading}
            className="inline-flex items-center gap-2 rounded-lg border border-corp-border bg-corp-surface px-3.5 py-2 text-sm font-medium text-corp-heading hover:border-corp-accent disabled:opacity-50"
          >
            <RefreshCw className={`h-4 w-4 ${loading ? "animate-spin" : ""}`} aria-hidden="true" />
            Refresh
          </button>
        </div>
      </div>

      {loadError ? (
        <div
          role="alert"
          className="flex items-center gap-2 rounded-lg border border-corp-error-30 bg-corp-error-10 px-4 py-3 text-sm text-corp-status-error"
        >
          <AlertTriangle className="h-4 w-4 shrink-0" aria-hidden="true" />
          <span>{loadError}</span>
        </div>
      ) : null}

      {feedback ? (
        <div
          role="status"
          className={`flex items-center gap-2 rounded-lg border px-4 py-3 text-sm ${
            feedback.kind === "ok"
              ? "border-corp-success-30 bg-corp-success-10 text-corp-status-success"
              : "border-corp-error-30 bg-corp-error-10 text-corp-status-error"
          }`}
        >
          {feedback.kind === "ok" ? (
            <CheckCircle2 className="h-4 w-4 shrink-0" aria-hidden="true" />
          ) : (
            <AlertTriangle className="h-4 w-4 shrink-0" aria-hidden="true" />
          )}
          <span>{feedback.text}</span>
        </div>
      ) : null}

      <section className="rounded-xl border border-corp-border bg-corp-surface p-6">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div className="flex items-start gap-3">
            <div className="rounded-lg bg-corp-accent-15 p-2.5 text-corp-accent">
              <CreditCard className="h-5 w-5" aria-hidden="true" />
            </div>
            <div>
              <div className="flex flex-wrap items-center gap-2.5">
                <h2 className="text-lg font-semibold text-corp-heading">
                  {sub?.plan?.name ? `${sub.plan.name} (${sub.plan.code})` : "No Active Subscription"}
                </h2>
                {sub ? (
                  <span
                    className={`rounded-md border px-2 py-0.5 text-xs font-semibold ${statusTone(sub.status)}`}
                  >
                    {sub.status}
                  </span>
                ) : null}
              </div>
              {sub ? (
                <p className="mt-1 text-sm text-corp-secondary">
                  Cycle: {sub.billingCycle} · Quantity: {sub.quantity} · Period ends{" "}
                  {new Date(sub.currentPeriodEnd).toLocaleDateString()}
                  {sub.cancelAtPeriodEnd ? " (Cancels at period end)" : ""}
                </p>
              ) : (
                <p className="mt-1 text-sm text-corp-secondary">
                  Select a subscription plan below to provision commercial entitlements and quotas.
                </p>
              )}
              {sub && (sub.status === "PAST_DUE" || sub.status === "SUSPENDED") ? (
                <p className="mt-2 text-xs font-medium text-corp-status-warning">
                  Dunning retries: {sub.dunningRetryCount ?? 0}
                  {sub.gracePeriodEndsAt
                    ? ` · Grace expires ${new Date(sub.gracePeriodEndsAt).toLocaleString()}`
                    : ""}
                </p>
              ) : null}
            </div>
          </div>

          {sub ? (
            <div className="flex flex-wrap items-center gap-2">
              {sub.status === "ACTIVE" ? (
                <button
                  type="button"
                  disabled={busyId !== null}
                  onClick={() => runAction("pause", () => cmsAdminApi.pauseSubscription(), "Subscription paused.")}
                  className="inline-flex items-center gap-1.5 rounded-lg border border-corp-border px-3 py-1.5 text-xs font-medium text-corp-heading hover:border-corp-warning-40"
                >
                  <PauseCircle className="h-3.5 w-3.5" aria-hidden="true" />
                  Pause
                </button>
              ) : null}
              {sub.status === "PAUSED" || sub.status === "SUSPENDED" ? (
                <button
                  type="button"
                  disabled={busyId !== null}
                  onClick={() => runAction("resume", () => cmsAdminApi.resumeSubscription(), "Subscription resumed.")}
                  className="inline-flex items-center gap-1.5 rounded-lg bg-corp-status-success px-3 py-1.5 text-xs font-medium text-white hover:opacity-90"
                >
                  <PlayCircle className="h-3.5 w-3.5" aria-hidden="true" />
                  Resume
                </button>
              ) : null}
              {sub.status !== "CANCELLED" && sub.status !== "EXPIRED" ? (
                <button
                  type="button"
                  disabled={busyId !== null}
                  onClick={() => setConfirmCancelOpen(true)}
                  className="rounded-lg border border-corp-error-30 px-3 py-1.5 text-xs font-medium text-corp-status-error hover:bg-corp-error-10"
                >
                  Cancel at Period End
                </button>
              ) : null}
            </div>
          ) : null}
        </div>
      </section>

      <section className="space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h2 className="text-lg font-semibold text-corp-heading">
            Available Plans
          </h2>
          <div className="inline-flex rounded-lg border border-corp-border bg-corp-surface p-1 text-xs font-medium">
            <button
              type="button"
              onClick={() => setCycle("MONTHLY")}
              className={`rounded-md px-3 py-1 ${
                cycle === "MONTHLY"
                  ? "bg-corp-deep-slate text-white"
                  : "text-corp-secondary"
              }`}
            >
              Monthly
            </button>
            <button
              type="button"
              onClick={() => setCycle("ANNUAL")}
              className={`rounded-md px-3 py-1 ${
                cycle === "ANNUAL"
                  ? "bg-corp-deep-slate text-white"
                  : "text-corp-secondary"
              }`}
            >
              Annual
            </button>
          </div>
        </div>

        <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-4">
          {plans.map((plan) => {
            const isCurrent = sub?.plan?.id === plan.id || sub?.plan?.code === plan.code;
            const displayPrice = cycle === "ANNUAL" ? plan.annualPrice : plan.monthlyPrice;
            return (
              <div
                key={plan.id}
                className="flex flex-col justify-between rounded-xl border border-corp-border bg-corp-surface p-5"
              >
                <div>
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-bold uppercase tracking-wider text-corp-accent">
                      {plan.planType}
                    </span>
                    {isCurrent ? (
                      <span className="rounded bg-corp-success-10 px-2 py-0.5 text-[11px] font-semibold text-corp-status-success">
                        Current
                      </span>
                    ) : null}
                  </div>
                  <h3 className="mt-2 text-base font-bold text-corp-heading">
                    {plan.name}
                  </h3>
                  <p className="mt-1 text-xs text-corp-secondary">
                    {plan.description || plan.code}
                  </p>
                  <div className="mt-4 text-2xl font-bold text-corp-heading">
                    {plan.currencyCode} {Number(displayPrice ?? 0).toFixed(2)}
                    <span className="text-xs font-normal text-corp-secondary">
                      /{cycle === "ANNUAL" ? "yr" : "mo"}
                    </span>
                  </div>
                </div>

                <button
                  type="button"
                  disabled={busyId !== null || isCurrent}
                  onClick={() =>
                    runAction(
                      `plan-${plan.id}`,
                      () =>
                        sub && (sub.status === "ACTIVE" || sub.status === "TRIALING")
                          ? cmsAdminApi.upgradeSubscription(plan.id, cycle)
                          : cmsAdminApi.createSubscription(plan.id, cycle, 1),
                      `Switched subscription to ${plan.name}.`,
                    )
                  }
                  className="mt-5 w-full rounded-lg bg-corp-deep-slate px-3 py-2 text-xs font-semibold text-white hover:opacity-95 disabled:cursor-not-allowed disabled:opacity-50"
                >
                  {isCurrent
                    ? "Active Plan"
                    : sub && (sub.status === "ACTIVE" || sub.status === "TRIALING")
                      ? "Switch to Plan"
                      : "Start Subscription"}
                </button>
              </div>
            );
          })}
          {!loading && plans.length === 0 ? (
            <div className="col-span-full rounded-xl border border-dashed border-corp-border p-6 text-center text-sm text-corp-secondary">
              No active billing plans returned by backend.
            </div>
          ) : null}
        </div>
      </section>

      {isPlatformAdmin ? (
        <section className="rounded-xl border border-corp-border bg-corp-surface p-5">
          <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
            <div>
              <h2 className="text-base font-semibold text-corp-heading">
                Platform Plan Catalog Administration
              </h2>
              <p className="text-xs text-corp-secondary">
                Create, price, and enable or retire commercial plans without code changes.
              </p>
            </div>
            <button
              type="button"
              onClick={openCreatePlan}
              className="inline-flex items-center gap-1.5 rounded-lg border border-corp-border px-3 py-1.5 text-xs font-semibold text-corp-heading hover:border-corp-accent"
            >
              <Plus className="h-3.5 w-3.5" aria-hidden="true" />
              Add Plan
            </button>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-corp-border text-xs uppercase text-corp-secondary">
                <tr>
                  <th className="py-2 pr-4">Code</th>
                  <th className="py-2 pr-4">Name</th>
                  <th className="py-2 pr-4">Type</th>
                  <th className="py-2 pr-4">Monthly</th>
                  <th className="py-2 pr-4">Annual</th>
                  <th className="py-2 pr-4">Status</th>
                  <th className="py-2 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-corp-border">
                {adminPlans.map((plan) => (
                  <tr key={plan.id}>
                    <td className="py-2.5 pr-4 font-mono text-xs text-corp-heading">{plan.code}</td>
                    <td className="py-2.5 pr-4 text-corp-heading">{plan.name}</td>
                    <td className="py-2.5 pr-4 text-xs text-corp-secondary">{plan.planType}</td>
                    <td className="py-2.5 pr-4 text-xs text-corp-heading">
                      {plan.currencyCode} {Number(plan.monthlyPrice ?? 0).toFixed(2)}
                    </td>
                    <td className="py-2.5 pr-4 text-xs text-corp-heading">
                      {plan.currencyCode} {Number(plan.annualPrice ?? 0).toFixed(2)}
                    </td>
                    <td className="py-2.5 pr-4">
                      <span
                        className={`rounded border px-2 py-0.5 text-xs font-semibold ${
                          plan.active
                            ? "bg-corp-success-10 text-corp-status-success border-corp-success-30"
                            : "bg-corp-border-70 text-corp-secondary border-corp-border"
                        }`}
                      >
                        {plan.active ? "ACTIVE" : "INACTIVE"}
                      </span>
                    </td>
                    <td className="py-2.5 text-right">
                      <div className="inline-flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() => openEditPlan(plan)}
                          className="inline-flex items-center gap-1 rounded border border-corp-border px-2 py-1 text-xs font-medium text-corp-heading hover:border-corp-accent"
                        >
                          <Pencil className="h-3 w-3" aria-hidden="true" />
                          Edit
                        </button>
                        <button
                          type="button"
                          disabled={busyId !== null}
                          onClick={() =>
                            runAction(
                              `toggle-plan-${plan.id}`,
                              () => cmsAdminApi.setBillingPlanActiveAdmin(plan.id, !plan.active),
                              `${plan.name} marked ${!plan.active ? "active" : "inactive"}.`,
                            )
                          }
                          className="rounded border border-corp-border px-2 py-1 text-xs font-medium text-corp-heading hover:border-corp-accent disabled:opacity-50"
                        >
                          {plan.active ? "Deactivate" : "Activate"}
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
                {adminPlans.length === 0 ? (
                  <tr>
                    <td colSpan={7} className="py-4 text-center text-sm text-corp-secondary">
                      No plans found in catalog.
                    </td>
                  </tr>
                ) : null}
              </tbody>
            </table>
          </div>
        </section>
      ) : null}

      <div className="grid gap-6 lg:grid-cols-2">
        <section className="rounded-xl border border-corp-border bg-corp-surface p-5">
          <div className="mb-4 flex items-center gap-2">
            <ShieldCheck className="h-4 w-4 text-corp-accent" aria-hidden="true" />
            <h2 className="text-base font-semibold text-corp-heading">
              Active Feature Entitlements
            </h2>
          </div>
          {summary?.entitlements && summary.entitlements.length > 0 ? (
            <div className="grid gap-2 sm:grid-cols-2">
              {summary.entitlements.map((ent) => (
                <div
                  key={ent.id}
                  className="flex items-center justify-between rounded-lg border border-corp-border px-3 py-2 text-xs"
                >
                  <div>
                    <div className="font-semibold text-corp-heading">
                      {ent.featureName || ent.featureCode}
                    </div>
                    <div className="font-mono text-[11px] text-corp-secondary">
                      {ent.featureCode}
                    </div>
                  </div>
                  <span
                    className={`rounded px-1.5 py-0.5 font-semibold ${
                      ent.granted
                        ? "bg-corp-success-10 text-corp-status-success"
                        : "bg-corp-border-70 text-corp-secondary"
                    }`}
                  >
                    {ent.granted ? "GRANTED" : "REVOKED"}
                  </span>
                </div>
              ))}
            </div>
          ) : (
            <p className="text-sm text-corp-secondary">
              No provisioned entitlements for this tenant yet.
            </p>
          )}
        </section>

        <section className="rounded-xl border border-corp-border bg-corp-surface p-5">
          <h2 className="mb-4 text-base font-semibold text-corp-heading">
            Metered Quotas &amp; Usage
          </h2>
          {summary?.quotas && summary.quotas.length > 0 ? (
            <div className="space-y-3">
              {summary.quotas.map((q) => {
                const u = summary.usage?.[q.quotaCode];
                const pct = Math.min(100, Math.round(u?.utilizationPercent ?? 0));
                return (
                  <div key={q.id} className="space-y-1 text-xs">
                    <div className="flex items-center justify-between">
                      <span className="font-medium text-corp-heading">
                        {q.quotaName || q.quotaCode} ({q.enforcementAction})
                      </span>
                      <span className="text-corp-secondary">
                        {u?.used ?? 0} / {q.limitValue} ({pct}%)
                      </span>
                    </div>
                    <div className="h-2 overflow-hidden rounded-full bg-corp-border-70">
                      <div
                        className={`h-full ${pct >= 90 ? "bg-corp-status-error" : "bg-corp-accent"}`}
                        style={{ width: `${pct}%` }}
                      />
                    </div>
                  </div>
                );
              })}
            </div>
          ) : (
            <p className="text-sm text-corp-secondary">
              No metered quotas provisioned.
            </p>
          )}
        </section>
      </div>

      <section className="rounded-xl border border-corp-border bg-corp-surface p-5">
        <h2 className="mb-4 text-base font-semibold text-corp-heading">
          Invoices &amp; Payments
        </h2>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-corp-border text-xs uppercase text-corp-secondary">
              <tr>
                <th className="py-2 pr-4">Invoice</th>
                <th className="py-2 pr-4">Status</th>
                <th className="py-2 pr-4">Total</th>
                <th className="py-2 pr-4">Due Date</th>
                <th className="py-2 text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-corp-border">
              {invoices.map((inv) => (
                <tr key={inv.id}>
                  <td className="py-2.5 pr-4 font-mono text-xs text-corp-heading">{inv.invoiceNumber}</td>
                  <td className="py-2.5 pr-4">
                    <span className={`rounded border px-2 py-0.5 text-xs font-semibold ${statusTone(inv.status)}`}>
                      {inv.status}
                    </span>
                  </td>
                  <td className="py-2.5 pr-4 text-corp-heading">
                    {inv.currencyCode} {Number(inv.totalAmount).toFixed(2)}
                  </td>
                  <td className="py-2.5 pr-4 text-xs text-corp-secondary">
                    {inv.dueDate ? new Date(inv.dueDate).toLocaleDateString() : "—"}
                  </td>
                  <td className="py-2.5 text-right">
                    {inv.status === "OPEN" ? (
                      <button
                        type="button"
                        disabled={busyId !== null}
                        onClick={async () => {
                          setBusyId(`pay-${inv.id}`);
                          setFeedback(null);
                          try {
                            const payment = await cmsAdminApi.payInvoice(inv.id);
                            if (payment?.status === "PROCESSING" || payment?.status === "PENDING") {
                              setFeedback({
                                kind: "ok",
                                text: `Payment submitted for invoice ${inv.invoiceNumber}; awaiting confirmation.`,
                              });
                            } else {
                              setFeedback({
                                kind: "ok",
                                text: `Paid invoice ${inv.invoiceNumber}.`,
                              });
                            }
                            await loadAll();
                          } catch (err: unknown) {
                            const msg =
                              (err as { response?: { data?: { message?: string } } })?.response?.data?.message ||
                              "Billing operation failed. Verify permissions or subscription state.";
                            setFeedback({ kind: "err", text: msg });
                          } finally {
                            setBusyId(null);
                          }
                        }}
                        className="rounded-md bg-corp-accent px-3 py-1 text-xs font-semibold text-white hover:opacity-90 disabled:opacity-50"
                      >
                        Pay Invoice
                      </button>
                    ) : (
                      <span className="text-xs text-corp-secondary">
                        {inv.paidAt ? `Paid ${new Date(inv.paidAt).toLocaleDateString()}` : "Settled"}
                      </span>
                    )}
                  </td>
                </tr>
              ))}
              {invoices.length === 0 ? (
                <tr>
                  <td colSpan={5} className="py-4 text-center text-sm text-corp-secondary">
                    No invoices generated yet.
                  </td>
                </tr>
              ) : null}
            </tbody>
          </table>
        </div>

        {payments.length > 0 ? (
          <div className="mt-6 border-t border-corp-border pt-4">
            <h3 className="mb-2 text-xs font-semibold uppercase tracking-wider text-corp-secondary">
              Recent Payment Attempts ({payments.length})
            </h3>
            <div className="grid gap-2 sm:grid-cols-2">
              {payments.slice(0, 6).map((p) => (
                <div
                  key={p.id}
                  className="flex items-center justify-between rounded-lg border border-corp-border px-3 py-2 text-xs text-corp-heading"
                >
                  <span>
                    {p.currencyCode} {Number(p.amount).toFixed(2)} · {p.paymentProvider || "card"}
                  </span>
                  <span className={`rounded border px-1.5 py-0.5 font-semibold ${statusTone(p.status)}`}>
                    {p.status}
                  </span>
                </div>
              ))}
            </div>
          </div>
        ) : null}
      </section>

      {confirmCancelOpen ? (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4"
          role="dialog"
          aria-modal="true"
          aria-labelledby="cancel-sub-title"
        >
          <div className="w-full max-w-md rounded-xl border border-corp-border bg-corp-surface p-6 shadow-xl">
            <h3 id="cancel-sub-title" className="text-lg font-semibold text-corp-heading">
              Cancel subscription at period end?
            </h3>
            <p className="mt-2 text-sm text-corp-secondary">
              Your tenant retains access until{" "}
              {sub?.currentPeriodEnd ? new Date(sub.currentPeriodEnd).toLocaleDateString() : "the end of the current period"}.
              After that date, paid entitlements will be suspended.
            </p>
            <div className="mt-6 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setConfirmCancelOpen(false)}
                className="rounded-lg border border-corp-border px-4 py-2 text-sm font-medium text-corp-heading hover:border-corp-accent"
              >
                Keep Subscription
              </button>
              <button
                type="button"
                disabled={busyId !== null}
                onClick={async () => {
                  await runAction(
                    "cancel",
                    () => cmsAdminApi.cancelSubscription(true),
                    "Scheduled cancellation at period end.",
                  );
                  setConfirmCancelOpen(false);
                }}
                className="rounded-lg bg-corp-status-error px-4 py-2 text-sm font-semibold text-white hover:opacity-90 disabled:opacity-50"
              >
                Confirm Cancellation
              </button>
            </div>
          </div>
        </div>
      ) : null}

      {planModalOpen ? (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4"
          role="dialog"
          aria-modal="true"
          aria-labelledby="plan-modal-title"
        >
          <div className="w-full max-w-lg rounded-xl border border-corp-border bg-corp-surface p-6 shadow-xl">
            <div className="flex items-center justify-between">
              <h3 id="plan-modal-title" className="text-lg font-semibold text-corp-heading">
                {editingPlan ? `Edit Plan: ${editingPlan.code}` : "Create Commercial Plan"}
              </h3>
              <button
                type="button"
                aria-label="Close modal"
                onClick={() => setPlanModalOpen(false)}
                className="rounded p-1 text-corp-secondary hover:text-corp-heading"
              >
                <X className="h-5 w-5" aria-hidden="true" />
              </button>
            </div>

            <form onSubmit={handleSavePlan} className="mt-4 space-y-4">
              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <label className="block text-xs font-medium text-corp-secondary" htmlFor="plan-code">
                    Plan Code
                  </label>
                  <input
                    id="plan-code"
                    type="text"
                    required
                    maxLength={50}
                    disabled={Boolean(editingPlan)}
                    value={planForm.code}
                    onChange={(e) => setPlanForm((prev) => ({ ...prev, code: e.target.value }))}
                    placeholder="ENTERPRISE_PRO"
                    className="mt-1 w-full rounded-lg border border-corp-border bg-corp-surface px-3 py-2 text-sm text-corp-heading disabled:opacity-60"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-corp-secondary" htmlFor="plan-type">
                    Type
                  </label>
                  <select
                    id="plan-type"
                    value={planForm.planType}
                    onChange={(e) =>
                      setPlanForm((prev) => ({
                        ...prev,
                        planType: e.target.value as BillingPlanAdminRequest["planType"],
                      }))
                    }
                    className="mt-1 w-full rounded-lg border border-corp-border bg-corp-surface px-3 py-2 text-sm text-corp-heading"
                  >
                    <option value="SAAS">SAAS</option>
                    <option value="TRIAL">TRIAL</option>
                    <option value="STARTER">STARTER</option>
                    <option value="PROFESSIONAL">PROFESSIONAL</option>
                    <option value="ENTERPRISE">ENTERPRISE</option>
                    <option value="CUSTOM">CUSTOM</option>
                  </select>
                </div>
              </div>

              <div>
                <label className="block text-xs font-medium text-corp-secondary" htmlFor="plan-name">
                  Display Name
                </label>
                <input
                  id="plan-name"
                  type="text"
                  required
                  maxLength={255}
                  value={planForm.name}
                  onChange={(e) => setPlanForm((prev) => ({ ...prev, name: e.target.value }))}
                  placeholder="Enterprise Pro"
                  className="mt-1 w-full rounded-lg border border-corp-border bg-corp-surface px-3 py-2 text-sm text-corp-heading"
                />
              </div>

              <div>
                <label className="block text-xs font-medium text-corp-secondary" htmlFor="plan-desc">
                  Description
                </label>
                <textarea
                  id="plan-desc"
                  rows={2}
                  maxLength={1000}
                  value={planForm.description ?? ""}
                  onChange={(e) => setPlanForm((prev) => ({ ...prev, description: e.target.value }))}
                  className="mt-1 w-full rounded-lg border border-corp-border bg-corp-surface px-3 py-2 text-sm text-corp-heading"
                />
              </div>

              <div className="grid gap-4 sm:grid-cols-3">
                <div>
                  <label className="block text-xs font-medium text-corp-secondary" htmlFor="plan-monthly">
                    Monthly Price
                  </label>
                  <input
                    id="plan-monthly"
                    type="number"
                    min={0}
                    step="0.01"
                    required
                    value={planForm.monthlyPrice}
                    onChange={(e) => setPlanForm((prev) => ({ ...prev, monthlyPrice: Number(e.target.value) }))}
                    className="mt-1 w-full rounded-lg border border-corp-border bg-corp-surface px-3 py-2 text-sm text-corp-heading"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-corp-secondary" htmlFor="plan-annual">
                    Annual Price
                  </label>
                  <input
                    id="plan-annual"
                    type="number"
                    min={0}
                    step="0.01"
                    required
                    value={planForm.annualPrice}
                    onChange={(e) => setPlanForm((prev) => ({ ...prev, annualPrice: Number(e.target.value) }))}
                    className="mt-1 w-full rounded-lg border border-corp-border bg-corp-surface px-3 py-2 text-sm text-corp-heading"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-corp-secondary" htmlFor="plan-currency">
                    Currency
                  </label>
                  <input
                    id="plan-currency"
                    type="text"
                    required
                    minLength={3}
                    maxLength={3}
                    value={planForm.currencyCode}
                    onChange={(e) => setPlanForm((prev) => ({ ...prev, currencyCode: e.target.value.toUpperCase() }))}
                    className="mt-1 w-full rounded-lg border border-corp-border bg-corp-surface px-3 py-2 text-sm text-corp-heading"
                  />
                </div>
              </div>

              <label className="inline-flex items-center gap-2 text-sm text-corp-heading">
                <input
                  type="checkbox"
                  checked={planForm.active}
                  onChange={(e) => setPlanForm((prev) => ({ ...prev, active: e.target.checked }))}
                  className="rounded border-corp-border"
                />
                Plan is active and selectable by tenants
              </label>

              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setPlanModalOpen(false)}
                  className="rounded-lg border border-corp-border px-4 py-2 text-sm font-medium text-corp-heading"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={busyId !== null}
                  className="rounded-lg bg-corp-accent px-4 py-2 text-sm font-semibold text-white hover:opacity-95 disabled:opacity-50"
                >
                  {editingPlan ? "Save Changes" : "Create Plan"}
                </button>
              </div>
            </form>
          </div>
        </div>
      ) : null}
    </div>
  );
}
