"use client";

import { useCallback, useEffect, useState } from "react";
import { AlertTriangle, CheckCircle2, CreditCard, PauseCircle, PlayCircle, RefreshCw, ShieldCheck } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type {
  BillingInvoiceDto,
  BillingPaymentDto,
  BillingPlanDto,
  BillingUsageSummaryDto,
} from "@/types/api";

function statusTone(status?: string): string {
  switch (status) {
    case "ACTIVE":
    case "PAID":
    case "SUCCEEDED":
      return "bg-emerald-100 text-emerald-800 border-emerald-200";
    case "TRIALING":
    case "OPEN":
      return "bg-sky-100 text-sky-800 border-sky-200";
    case "PAST_DUE":
    case "PAUSED":
      return "bg-amber-100 text-amber-800 border-amber-200";
    case "SUSPENDED":
    case "CANCELLED":
    case "FAILED":
      return "bg-red-100 text-red-800 border-red-200";
    default:
      return "bg-slate-100 text-slate-700 border-slate-200";
  }
}

export default function AdminBillingPage() {
  const [summary, setSummary] = useState<BillingUsageSummaryDto | null>(null);
  const [plans, setPlans] = useState<BillingPlanDto[]>([]);
  const [invoices, setInvoices] = useState<BillingInvoiceDto[]>([]);
  const [payments, setPayments] = useState<BillingPaymentDto[]>([]);
  const [cycle, setCycle] = useState<"MONTHLY" | "ANNUAL">("MONTHLY");
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [feedback, setFeedback] = useState<{ kind: "ok" | "err"; text: string } | null>(null);

  const loadAll = useCallback(async () => {
    setLoading(true);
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

  const sub = summary?.subscription ?? null;

  return (
    <div className="space-y-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-[var(--corp-heading,#263442)]">
            SaaS Billing, Plans &amp; Entitlements
          </h1>
          <p className="mt-1 text-sm text-[var(--corp-secondary,#77838e)]">
            Manage tenant subscription lifecycle, metered quotas, feature entitlements, and invoices.
          </p>
        </div>
        <button
          type="button"
          onClick={loadAll}
          disabled={loading}
          className="inline-flex items-center gap-2 rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] px-3.5 py-2 text-sm font-medium text-[var(--corp-heading,#263442)] hover:border-[var(--corp-accent,#b77d5b)] disabled:opacity-50"
        >
          <RefreshCw className={`h-4 w-4 ${loading ? "animate-spin" : ""}`} aria-hidden="true" />
          Refresh
        </button>
      </div>

      {feedback ? (
        <div
          role="status"
          className={`flex items-center gap-2 rounded-lg border px-4 py-3 text-sm ${
            feedback.kind === "ok"
              ? "border-emerald-200 bg-emerald-50 text-emerald-800"
              : "border-red-200 bg-red-50 text-red-800"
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

      <section className="rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div className="flex items-start gap-3">
            <div className="rounded-lg bg-[var(--corp-accent,#b77d5b)]/15 p-2.5 text-[var(--corp-accent,#b77d5b)]">
              <CreditCard className="h-5 w-5" aria-hidden="true" />
            </div>
            <div>
              <div className="flex flex-wrap items-center gap-2.5">
                <h2 className="text-lg font-semibold text-[var(--corp-heading,#263442)]">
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
                <p className="mt-1 text-sm text-[var(--corp-secondary,#77838e)]">
                  Cycle: {sub.billingCycle} · Quantity: {sub.quantity} · Period ends{" "}
                  {new Date(sub.currentPeriodEnd).toLocaleDateString()}
                  {sub.cancelAtPeriodEnd ? " (Cancels at period end)" : ""}
                </p>
              ) : (
                <p className="mt-1 text-sm text-[var(--corp-secondary,#77838e)]">
                  Select a subscription plan below to provision commercial entitlements and quotas.
                </p>
              )}
              {sub && (sub.status === "PAST_DUE" || sub.status === "SUSPENDED") ? (
                <p className="mt-2 text-xs font-medium text-amber-700">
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
                  className="inline-flex items-center gap-1.5 rounded-lg border border-[var(--corp-border,#e5e3df)] px-3 py-1.5 text-xs font-medium hover:border-amber-400"
                >
                  <PauseCircle className="h-3.5 w-3.5" aria-hidden="true" />
                  Pause
                </button>
              ) : null}
              {(sub.status === "PAUSED" || sub.status === "SUSPENDED") ? (
                <button
                  type="button"
                  disabled={busyId !== null}
                  onClick={() => runAction("resume", () => cmsAdminApi.resumeSubscription(), "Subscription resumed.")}
                  className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-3 py-1.5 text-xs font-medium text-white hover:bg-emerald-700"
                >
                  <PlayCircle className="h-3.5 w-3.5" aria-hidden="true" />
                  Resume
                </button>
              ) : null}
              {sub.status !== "CANCELLED" && sub.status !== "EXPIRED" ? (
                <button
                  type="button"
                  disabled={busyId !== null}
                  onClick={() =>
                    runAction("cancel", () => cmsAdminApi.cancelSubscription(true), "Scheduled cancellation at period end.")
                  }
                  className="rounded-lg border border-red-200 px-3 py-1.5 text-xs font-medium text-red-700 hover:bg-red-50"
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
          <h2 className="text-lg font-semibold text-[var(--corp-heading,#263442)]">
            Available Plans
          </h2>
          <div className="inline-flex rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-1 text-xs font-medium">
            <button
              type="button"
              onClick={() => setCycle("MONTHLY")}
              className={`rounded-md px-3 py-1 ${
                cycle === "MONTHLY"
                  ? "bg-[var(--corp-deep-slate,#263746)] text-white"
                  : "text-[var(--corp-secondary,#77838e)]"
              }`}
            >
              Monthly
            </button>
            <button
              type="button"
              onClick={() => setCycle("ANNUAL")}
              className={`rounded-md px-3 py-1 ${
                cycle === "ANNUAL"
                  ? "bg-[var(--corp-deep-slate,#263746)] text-white"
                  : "text-[var(--corp-secondary,#77838e)]"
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
                className="flex flex-col justify-between rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5"
              >
                <div>
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-bold uppercase tracking-wider text-[var(--corp-accent,#b77d5b)]">
                      {plan.planType}
                    </span>
                    {isCurrent ? (
                      <span className="rounded bg-emerald-100 px-2 py-0.5 text-[11px] font-semibold text-emerald-800">
                        Current
                      </span>
                    ) : null}
                  </div>
                  <h3 className="mt-2 text-base font-bold text-[var(--corp-heading,#263442)]">
                    {plan.name}
                  </h3>
                  <p className="mt-1 text-xs text-[var(--corp-secondary,#77838e)]">
                    {plan.description || plan.code}
                  </p>
                  <div className="mt-4 text-2xl font-bold text-[var(--corp-heading,#263442)]">
                    {plan.currencyCode} {Number(displayPrice ?? 0).toFixed(2)}
                    <span className="text-xs font-normal text-[var(--corp-secondary,#77838e)]">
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
                  className="mt-5 w-full rounded-lg bg-[var(--corp-deep-slate,#263746)] px-3 py-2 text-xs font-semibold text-white hover:opacity-95 disabled:cursor-not-allowed disabled:opacity-50"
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
            <div className="col-span-full rounded-xl border border-dashed border-[var(--corp-border,#e5e3df)] p-6 text-center text-sm text-[var(--corp-secondary,#77838e)]">
              No active billing plans returned by backend.
            </div>
          ) : null}
        </div>
      </section>

      <div className="grid gap-6 lg:grid-cols-2">
        <section className="rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5">
          <div className="mb-4 flex items-center gap-2">
            <ShieldCheck className="h-4 w-4 text-[var(--corp-accent,#b77d5b)]" aria-hidden="true" />
            <h2 className="text-base font-semibold text-[var(--corp-heading,#263442)]">
              Active Feature Entitlements
            </h2>
          </div>
          {summary?.entitlements && summary.entitlements.length > 0 ? (
            <div className="grid gap-2 sm:grid-cols-2">
              {summary.entitlements.map((ent) => (
                <div
                  key={ent.id}
                  className="flex items-center justify-between rounded-lg border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-xs"
                >
                  <div>
                    <div className="font-semibold text-[var(--corp-heading,#263442)]">
                      {ent.featureName || ent.featureCode}
                    </div>
                    <div className="font-mono text-[11px] text-[var(--corp-secondary,#77838e)]">
                      {ent.featureCode}
                    </div>
                  </div>
                  <span
                    className={`rounded px-1.5 py-0.5 font-semibold ${
                      ent.granted ? "bg-emerald-100 text-emerald-800" : "bg-slate-100 text-slate-600"
                    }`}
                  >
                    {ent.granted ? "GRANTED" : "REVOKED"}
                  </span>
                </div>
              ))}
            </div>
          ) : (
            <p className="text-sm text-[var(--corp-secondary,#77838e)]">
              No provisioned entitlements for this tenant yet.
            </p>
          )}
        </section>

        <section className="rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5">
          <h2 className="mb-4 text-base font-semibold text-[var(--corp-heading,#263442)]">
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
                      <span className="font-medium text-[var(--corp-heading,#263442)]">
                        {q.quotaName || q.quotaCode} ({q.enforcementAction})
                      </span>
                      <span className="text-[var(--corp-secondary,#77838e)]">
                        {u?.used ?? 0} / {q.limitValue} ({pct}%)
                      </span>
                    </div>
                    <div className="h-2 overflow-hidden rounded-full bg-slate-100">
                      <div
                        className={`h-full ${pct >= 90 ? "bg-red-500" : "bg-[var(--corp-accent,#b77d5b)]"}`}
                        style={{ width: `${pct}%` }}
                      />
                    </div>
                  </div>
                );
              })}
            </div>
          ) : (
            <p className="text-sm text-[var(--corp-secondary,#77838e)]">
              No metered quotas provisioned.
            </p>
          )}
        </section>
      </div>

      <section className="rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5">
        <h2 className="mb-4 text-base font-semibold text-[var(--corp-heading,#263442)]">
          Invoices &amp; Payments
        </h2>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-[var(--corp-border,#e5e3df)] text-xs uppercase text-[var(--corp-secondary,#77838e)]">
              <tr>
                <th className="py-2 pr-4">Invoice</th>
                <th className="py-2 pr-4">Status</th>
                <th className="py-2 pr-4">Total</th>
                <th className="py-2 pr-4">Due Date</th>
                <th className="py-2 text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[var(--corp-border,#e5e3df)]">
              {invoices.map((inv) => (
                <tr key={inv.id}>
                  <td className="py-2.5 pr-4 font-mono text-xs">{inv.invoiceNumber}</td>
                  <td className="py-2.5 pr-4">
                    <span className={`rounded border px-2 py-0.5 text-xs font-semibold ${statusTone(inv.status)}`}>
                      {inv.status}
                    </span>
                  </td>
                  <td className="py-2.5 pr-4">
                    {inv.currencyCode} {Number(inv.totalAmount).toFixed(2)}
                  </td>
                  <td className="py-2.5 pr-4 text-xs text-[var(--corp-secondary,#77838e)]">
                    {inv.dueDate ? new Date(inv.dueDate).toLocaleDateString() : "—"}
                  </td>
                  <td className="py-2.5 text-right">
                    {inv.status === "OPEN" ? (
                      <button
                        type="button"
                        disabled={busyId !== null}
                        onClick={() =>
                          runAction(
                            `pay-${inv.id}`,
                            () => cmsAdminApi.payInvoice(inv.id),
                            `Paid invoice ${inv.invoiceNumber}.`,
                          )
                        }
                        className="rounded-md bg-[var(--corp-accent,#b77d5b)] px-3 py-1 text-xs font-semibold text-white hover:opacity-90 disabled:opacity-50"
                      >
                        Pay Invoice
                      </button>
                    ) : (
                      <span className="text-xs text-[var(--corp-secondary,#77838e)]">
                        {inv.paidAt ? `Paid ${new Date(inv.paidAt).toLocaleDateString()}` : "Settled"}
                      </span>
                    )}
                  </td>
                </tr>
              ))}
              {invoices.length === 0 ? (
                <tr>
                  <td colSpan={5} className="py-4 text-center text-sm text-[var(--corp-secondary,#77838e)]">
                    No invoices generated yet.
                  </td>
                </tr>
              ) : null}
            </tbody>
          </table>
        </div>

        {payments.length > 0 ? (
          <div className="mt-6 border-t border-[var(--corp-border,#e5e3df)] pt-4">
            <h3 className="mb-2 text-xs font-semibold uppercase tracking-wider text-[var(--corp-secondary,#77838e)]">
              Recent Payment Attempts ({payments.length})
            </h3>
            <div className="grid gap-2 sm:grid-cols-2">
              {payments.slice(0, 6).map((p) => (
                <div
                  key={p.id}
                  className="flex items-center justify-between rounded-lg border border-[var(--corp-border,#e5e3df)] px-3 py-2 text-xs"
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
    </div>
  );
}
