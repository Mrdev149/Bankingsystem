import axios from "axios";

export const API_URL = import.meta.env.VITE_API_URL ?? "http://localhost:8080";
const TOKEN_KEY = "bank.token";

export const tokenStore = {
  get: () => {
    try { return localStorage.getItem(TOKEN_KEY); } catch { return null; }
  },
  set: (token) => {
    try { localStorage.setItem(TOKEN_KEY, token); } catch { /* ignore */ }
  },
  clear: () => {
    try { localStorage.removeItem(TOKEN_KEY); } catch { /* ignore */ }
  },
};

const listeners = new Set();
let waking = false;
function setWaking(value) {
  waking = value;
  listeners.forEach((listener) => listener(value));
}

export function onWaking(listener) {
  listeners.add(listener);
  listener(waking);
  return () => listeners.delete(listener);
}

export function warmUp() {
  fetch(`${API_URL}/actuator/health`).catch(() => { /* ignore */ });
}

export const api = axios.create({ baseURL: API_URL, timeout: 30000 });
api.interceptors.request.use((config) => {
  const token = tokenStore.get();
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

api.interceptors.response.use(undefined, async (error) => {
  const config = error.config;
  const retryable = !error.response || [502, 503, 504].includes(error.response.status);
  const maxRetries = config?._retries ?? 12;
  if (!config || !retryable || maxRetries <= 0 || (config.__retryCount ?? 0) >= maxRetries) {
    setWaking(false);
    return Promise.reject(error);
  }
  config.__retryCount = (config.__retryCount ?? 0) + 1;
  setWaking(true);
  await new Promise((resolve) => setTimeout(resolve, 5000));
  try {
    return await api(config);
  } finally {
    if (config.__retryCount >= 12) setWaking(false);
  }
});

export function errorMessage(error) {
  return error.response?.data?.detail ?? error.response?.data?.message ?? error.message ?? "Something went wrong";
}