import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { api, getToken, setToken } from './api.js';

const Ctx = createContext(null);
export const useApp = () => useContext(Ctx);

export function AppProvider({ children }) {
  const [user, setUser] = useState(null);
  const [cart, setCart] = useState(null);
  const [wishIds, setWishIds] = useState(new Set());
  const [toast, setToast] = useState(null);
  const [ready, setReady] = useState(false);

  const notify = useCallback((message, kind = 'info') => {
    setToast({ message, kind, id: Date.now() });
  }, []);
  useEffect(() => {
    if (!toast) return undefined;
    const t = setTimeout(() => setToast(null), 3500);
    return () => clearTimeout(t);
  }, [toast]);

  const refreshCart = useCallback(async () => setCart(await api.cart()), []);
  const refreshWishlist = useCallback(async () => {
    const list = await api.wishlist();
    setWishIds(new Set(list.map((b) => b.id)));
  }, []);

  const loadSession = useCallback(async () => {
    if (!getToken()) {
      setUser(null);
      setCart(null);
      setWishIds(new Set());
      return;
    }
    try {
      setUser(await api.me());
      await Promise.all([refreshCart(), refreshWishlist()]);
    } catch {
      setToken(null);
      setUser(null);
    }
  }, [refreshCart, refreshWishlist]);

  useEffect(() => {
    loadSession().finally(() => setReady(true));
    const onLogout = () => loadSession();
    window.addEventListener('bw-logout', onLogout);
    return () => window.removeEventListener('bw-logout', onLogout);
  }, [loadSession]);

  const login = useCallback(
    async (email, password) => {
      const res = await api.login(email, password);
      setToken(res.accessToken);
      await loadSession();
    },
    [loadSession],
  );

  const register = useCallback(
    async (form) => {
      const res = await api.register(form);
      setToken(res.accessToken);
      await loadSession();
    },
    [loadSession],
  );

  const logout = useCallback(() => {
    setToken(null);
    setUser(null);
    setCart(null);
    setWishIds(new Set());
  }, []);

  const addToCart = useCallback(
    async (bookId, qty = 1) => {
      if (!user) throw new Error('Please sign in to add books to your basket.');
      setCart(await api.addToCart(bookId, qty));
    },
    [user],
  );

  const toggleWish = useCallback(
    async (bookId) => {
      if (!user) throw new Error('Please sign in to use your wishlist.');
      if (wishIds.has(bookId)) await api.removeWish(bookId);
      else await api.addWish(bookId);
      await refreshWishlist();
    },
    [user, wishIds, refreshWishlist],
  );

  const value = useMemo(
    () => ({
      user, cart, setCart, wishIds, ready, toast, notify,
      login, register, logout, addToCart, toggleWish, refreshCart, refreshWishlist,
    }),
    [user, cart, wishIds, ready, toast, notify, login, register, logout, addToCart, toggleWish, refreshCart, refreshWishlist],
  );
  return <Ctx.Provider value={value}>{children}</Ctx.Provider>;
}
