import { createContext, useContext, useMemo, useState } from "react";
import { api, tokenStore } from "../api/client";

const AuthContext = createContext(null);
const SESSION_KEY = "bank.session";

function storedSession() {
  try {
    const value = JSON.parse(localStorage.getItem(SESSION_KEY));
    return tokenStore.get() ? value : null;
  } catch {
    return null;
  }
}

export function AuthProvider({ children }) {
  const [session, setSession] = useState(storedSession);

  function saveSession(value) {
    tokenStore.set(value.token);
    const profile = { username: value.username, fullName: value.fullName, role: value.role };
    try { localStorage.setItem(SESSION_KEY, JSON.stringify(profile)); } catch { /* ignore */ }
    setSession(profile);
  }

  async function login(username, password) {
    const result = await api.post("/api/auth/login", { username, password });
    saveSession(result.data);
  }

  async function register(username, email, fullName, password) {
    const result = await api.post("/api/auth/register", { username, email, fullName, password });
    saveSession(result.data);
  }

  async function demoLogin(role) {
    const result = await api.post("/api/auth/demo-login", null, { params: { role } });
    saveSession(result.data);
  }

  function logout() {
    tokenStore.clear();
    try { localStorage.removeItem(SESSION_KEY); } catch { /* ignore */ }
    setSession(null);
  }

  const value = useMemo(() => ({ session, login, register, demoLogin, logout }), [session]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  return useContext(AuthContext);
}