"use client";

// The money of the menu: the one in Mercado Pago when it is connected, or WALLET in data/portfolio.ts.

import { useSyncExternalStore } from "react";
import { WALLET } from "@/data/portfolio";
import type { Money } from "@/lib/mercadopago";

const EVERY = 5 * 60_000, SOON = 60_000;   // it looks again sooner while a report is on its way

const FIRST: Money & { busy: boolean } = { state: "sin clave", busy: true };
let state = FIRST;
let timer: ReturnType<typeof setTimeout> | undefined, loading: Promise<void> | undefined;
const listeners = new Set<() => void>();
const put = (next: typeof state) => { state = next; listeners.forEach(l => l()); };

const readManual = () => {
  try {
    const raw = localStorage.getItem("tareas3r:ajustes");
    if (!raw) return null;
    const s = JSON.parse(raw);
    const amount = typeof s.mpAmount === "string" ? s.mpAmount.trim() : "";
    const alias = typeof s.mpAlias === "string" ? s.mpAlias.trim() : "";
    if (!amount && !alias) return null;
    const num = Number(amount.replace(/[^0-9.-]/g, ""));
    return {
      state: "listo" as const,
      amount: Number.isFinite(num) && amount ? num : 0,
      label: alias || "saldo manual",
      updated: new Date().toISOString(),
      error: undefined,
      busy: false,
    };
  } catch { return null; }
};

export const loadMoney = (_now = false) => (loading ??= (async () => {
  clearTimeout(timer);
  const manual = typeof window !== "undefined" ? readManual() : null;
  put(manual ?? { state: "sin clave", busy: false });
  loading = undefined;
})());

const subscribe = (l: () => void) => { listeners.add(l); return () => { listeners.delete(l); }; };
export const useMoney = () => useSyncExternalStore(subscribe, () => state, () => FIRST);

/** What the wallet says. Cents are left out, as the game has none. */
export const walletText = ({ state: how, amount, busy, label }: typeof state & { label?: string }) => {
  if (how === "sin clave" && !busy) return { amount: grouped(WALLET.amount), label: WALLET.label };
  if (amount === undefined) return { amount: "--", label: busy ? "consultando..." : how === "preparando" ? "llega en unos minutos" : "sin conexi?n" };
  return { amount: grouped(Math.trunc(amount)), label: label || WALLET.label };
};
// 73797 → "73,797"; anything that is not a number is written as it is
const grouped = (v: number | string) => (typeof v === "number" ? String(v).replace(/\B(?=(\d{3})+$)/g, ",") : v);
