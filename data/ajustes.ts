// AJUSTES: qué se puede cambiar y con qué valores empieza.

export type PlayMode = "azar" | "orden" | "uno";

export interface Settings {
  music: number;                     // volumen, de 0 a 10
  sfx: number;
  hush: boolean;                     // callar la m?sica al pasar a otra pesta?a
  mode: PlayMode;
  pinned: string | null;             // con la que arranca siempre
  off: string[];                     // canciones sacadas de la lista
  names: Record<string, string>;     // nombres puestos a mano
  water: boolean;
  shards: boolean;
  fast: boolean;                     // transiciones m?s cortas
  wallet: boolean;
  gmailEmail: string;
  mpAlias: string;
  mpAmount: string;
}

export const DEFAULTS: Settings = {
  music: 3, sfx: 8, hush: false, mode: "azar", pinned: null, off: [], names: {},
  water: true, shards: true, fast: false, wallet: true,
  gmailEmail: "", mpAlias: "", mpAmount: "",
};

const volume = (v: unknown, or: number) => (typeof v === "number" && v >= 0 && v <= 10 ? Math.round(v) : or);

/** Completa lo que falte y descarta lo que no sirva (el archivo se puede editar a mano). */
export const readSettings = (raw: unknown): Settings => {
  const r = (raw && typeof raw === "object" && !Array.isArray(raw) ? raw : {}) as Record<string, unknown>;
  const s = { ...DEFAULTS };
  for (const k of ["hush", "water", "shards", "fast", "wallet"] as const) if (typeof r[k] === "boolean") s[k] = r[k];
  s.music = volume(r.music, s.music);
  s.sfx = volume(r.sfx, s.sfx);
  if (r.mode === "azar" || r.mode === "orden" || r.mode === "uno") s.mode = r.mode;
  if (typeof r.pinned === "string") s.pinned = r.pinned;
  if (Array.isArray(r.off)) s.off = r.off.filter(x => typeof x === "string");
  if (r.names && typeof r.names === "object") s.names = Object.fromEntries(Object.entries(r.names).filter(([, v]) => typeof v === "string"));
  for (const k of ["gmailEmail", "mpAlias", "mpAmount"] as const) if (typeof r[k] === "string") s[k] = r[k];
  return s;
};

export const trackName = (id: string, names: Settings["names"]) =>
  names[id] || id.replace(/\.[^.]+$/, "").replace(/^reloadost-/i, "Reload OST ").replace(/[_]+/g, " ").trim();
