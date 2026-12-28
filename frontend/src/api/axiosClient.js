import axios from 'axios';

/**
 * Shared Axios HTTP client configured for PlacementOS API.
 * - Access tokens live strictly in memory (wired by AuthContext in Phase 2).
 * - Refresh tokens travel exclusively in Secure, HttpOnly cookies via `withCredentials`.
 */
const apiBaseUrl = import.meta.env.VITE_API_BASE_URL || '/api/v1';

let accessTokenGetter = () => null;
let refreshHandler = null;

export function configureAuthInterceptors({ getAccessToken, onRefresh }) {
  accessTokenGetter = getAccessToken || (() => null);
  refreshHandler = onRefresh || null;
}

export const axiosClient = axios.create({
  baseURL: apiBaseUrl,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 30000,
});

axiosClient.interceptors.request.use((config) => {
  const token = accessTokenGetter();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

let isRefreshing = false;
let pendingQueue = [];

function flushQueue(error, newToken = null) {
  pendingQueue.forEach(({ resolve, reject }) => {
    if (error) reject(error);
    else resolve(newToken);
  });
  pendingQueue = [];
}

axiosClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;
    const isUnauthorized = error.response?.status === 401;
    const isAuthRoute =
      originalRequest?.url?.includes('/auth/login') ||
      originalRequest?.url?.includes('/auth/register') ||
      originalRequest?.url?.includes('/auth/refresh');

    if (!isUnauthorized || !originalRequest || originalRequest._retry || isAuthRoute || !refreshHandler) {
      return Promise.reject(error);
    }

    if (isRefreshing) {
      return new Promise((resolve, reject) => {
        pendingQueue.push({ resolve, reject });
      }).then((newToken) => {
        originalRequest.headers.Authorization = `Bearer ${newToken}`;
        return axiosClient(originalRequest);
      });
    }

    originalRequest._retry = true;
    isRefreshing = true;

    try {
      const newToken = await refreshHandler();
      flushQueue(null, newToken);
      if (newToken) {
        originalRequest.headers.Authorization = `Bearer ${newToken}`;
      }
      return axiosClient(originalRequest);
    } catch (refreshError) {
      flushQueue(refreshError, null);
      return Promise.reject(refreshError);
    } finally {
      isRefreshing = false;
    }
  }
);

export default axiosClient;
