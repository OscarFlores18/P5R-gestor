"use client";

// Guarda Biblioteca, Hábitos, Proyectos, Notas, Ajustes y el nombre en memoria y en localStorage,
// para que funcione también en la app móvil (sin API/server).

import { useSyncExternalStore } from "react";
import { DEFAULTS, readSettings, type Settings } from "@/data/ajustes";
import { NOBODY, NO_HABITS, type HabitData, type MediaItem, type Note, type Profile, type Project } from "@/data/registro";

export type Status = "cargando" | "listo" | "sin leer" | "sin guardar";
interface State<T> { data: T; status: Status }

const WAIT = 350;      // ms sin cambios antes de escribir

function key(name: string) {
  return `tareas3r:${name}`;
}

function createStore<T extends object>(name: string, empty: T, read: (raw: unknown) => T = raw => raw as T) {
  const first: State<T> = { data: empty, status: "cargando" };
  let state = first;
  let dirty = false;
  let timer: ReturnType<typeof setTimeout> | undefined;
  const listeners = new Set<() => void>();
  const put = (next: Partial<State<T>>) => { state = { ...state, ...next }; listeners.forEach(l => l()); };

  const load = () => {
    if (typeof window === "undefined") return;
    try {
      const text = localStorage.getItem(key(name));
      if (!dirty) put({ data: text ? read(JSON.parse(text)) : empty, status: "listo" });
    } catch {
      if (state.status !== "listo") put({ status: "sin leer" });
    }
  };

  const save = () => {
    clearTimeout(timer);
    if (!dirty || typeof window === "undefined") return;
    dirty = false;
    try {
      localStorage.setItem(key(name), JSON.stringify(state.data));
      if (state.status !== "listo") put({ status: "listo" });
    } catch {
      dirty = true;
      put({ status: "sin guardar" });
    }
  };

  if (typeof window !== "undefined") {
    addEventListener("pagehide", save);
  }

  const subscribe = (l: () => void) => {
    listeners.add(l);
    if (listeners.size === 1 && state.status === "cargando") load();
    return () => { listeners.delete(l); };
  };

  return {
    load,
    get: () => state.data,
    status: () => state.status,
    subscribe,
    use: () => useSyncExternalStore(subscribe, () => state, () => first),
    /** Changes the data and saves it a moment later. Does nothing until it has been read. */
    update(change: (data: T) => T) {
      if (state.status === "cargando" || state.status === "sin leer") return;
      const data = change(state.data);
      if (data === state.data) return;
      dirty = true;
      put({ data });
      clearTimeout(timer);
      timer = setTimeout(save, WAIT);
    },
  };
}

export const library = createStore<MediaItem[]>("biblioteca", []);
export const habits  = createStore<HabitData>("habitos", NO_HABITS);
export const notes   = createStore<Note[]>("notas", []);
export const projects = createStore<Project[]>("proyectos", []);
export const settings = createStore<Settings>("ajustes", DEFAULTS, readSettings);
export const profile = createStore<Profile>("perfil", NOBODY, raw => {
  const { name, surname } = raw as Partial<Profile>;
  return { name: typeof name === "string" ? name : "", surname: typeof surname === "string" ? surname : "" };
});
