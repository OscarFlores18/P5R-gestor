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

export const loadMoney = (_now = false) => (loading ??= (async () => {
  clearTimeout(timer);
  put({ state: "sin clave", busy: false });
  loading = undefined;
})());

const subscribe = (l: () => void) => { listeners.add(l); return () => { listeners.delete(l); }; };
export const useMoney = () => useSyncExternalStore(subscribe, () => state, () => FIRST);

/** What the wallet says. Cents are left out, as the game has none. */
export const walletText = ({ state: how, amount, busy }: typeof state) => {
  if (how === "sin clave" && !busy) return { amount: grouped(WALLET.amount), label: WALLET.label };
  if (amount === undefined) return { amount: "—", label: busy ? "consultando…" : how === "preparando" ? "llega en unos minutos" : "sin conexión" };
  return { amount: grouped(Math.trunc(amount)), label: WALLET.label };
};
// 73797 → "73,797"; anything that is not a number is written as it is
const grouped = (v: number | string) => (typeof v === "number" ? String(v).replace(/\B(?=(\d{3})+$)/g, ",") : v);
