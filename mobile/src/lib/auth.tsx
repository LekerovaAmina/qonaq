import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { registerPush } from './push';
import { api, setToken } from '@/api/client';
import type { Lang, User } from '@/api/types';

/** Простое хранилище: localStorage в вебе, память на телефоне (для демо хватает) */
const mem: Record<string, string> = {};
export const storage = {
  get(key: string): string | null {
    try {
      return globalThis.localStorage?.getItem(key) ?? mem[key] ?? null;
    } catch {
      return mem[key] ?? null;
    }
  },
  set(key: string, value: string) {
    mem[key] = value;
    try {
      globalThis.localStorage?.setItem(key, value);
    } catch {}
  },
  remove(key: string) {
    delete mem[key];
    try {
      globalThis.localStorage?.removeItem(key);
    } catch {}
  },
  getJson<T>(key: string): T | null {
    const raw = storage.get(key);
    if (!raw) return null;
    try {
      return JSON.parse(raw) as T;
    } catch {
      return null;
    }
  },
  setJson(key: string, value: unknown) {
    storage.set(key, JSON.stringify(value));
  },
};

type AuthCtx = {
  user: User | null;
  ready: boolean;
  lang: Lang;
  setLang: (l: Lang) => void;
  signIn: (token: string, user: User) => void;
  signOut: () => void;
  refresh: () => Promise<void>;
};

const Ctx = createContext<AuthCtx>(null as unknown as AuthCtx);
const KEY = 'qonaq.auth';
const LANG_KEY = 'qonaq.lang';

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [ready, setReady] = useState(false);
  const [lang, setLangState] = useState<Lang>((storage.get(LANG_KEY) as Lang) || 'ru');

  useEffect(() => {
    const saved = storage.getJson<{ token: string; user: User }>(KEY);
    if (saved) {
      setToken(saved.token);
      setUser(saved.user);
      // обновим профиль в фоне; без сети остаёмся с сохранённым
      api.me().then(setUser).catch(() => {});
      registerPush();
    }
    setReady(true);
  }, []);

  const signIn = useCallback((token: string, u: User) => {
    setToken(token);
    setUser(u);
    storage.setJson(KEY, { token, user: u });
    registerPush();
  }, []);

  const signOut = useCallback(() => {
    setToken(null);
    setUser(null);
    storage.remove(KEY);
  }, []);

  const refresh = useCallback(async () => {
    try {
      const u = await api.me();
      setUser(u);
      const saved = storage.getJson<{ token: string; user: User }>(KEY);
      if (saved) storage.setJson(KEY, { ...saved, user: u });
    } catch {}
  }, []);

  const setLang = useCallback((l: Lang) => {
    setLangState(l);
    storage.set(LANG_KEY, l);
  }, []);

  return <Ctx.Provider value={{ user, ready, lang, setLang, signIn, signOut, refresh }}>{children}</Ctx.Provider>;
}

export const useAuth = () => useContext(Ctx);
