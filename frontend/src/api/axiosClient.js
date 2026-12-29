import axios from 'axios';

/**
 * Shared Axios HTTP client for PlacementOS APIs.
 * - Attaches Authorization: Bearer <token> from AuthContext without logging tokens.
 * - Automatically clears session via `onUnauthorized` when a protected call returns 401.
 */
const apiBaseUrl = import.meta.env.VITE_API_BASE_URL || '/api/v1';

let accessTokenGetter = () => null;
let unauthorizedHandler = null;

export function configureAuthInterceptors({ getAccessToken, onUnauthorized }) {
  accessTokenGetter = getAccessToken || (() => null);
  unauthorizedHandler = onUnauthorized || null;
}

export function extractApiError(error, fallbackMessage = 'Something went wrong. Please try again.') {
  const data = error?.response?.data;
  const fieldErrors = Array.isArray(data?.fieldErrors) ? data.fieldErrors : [];
  const fieldErrorMap = fieldErrors.reduce((acc, item) => {
    if (item?.field && item?.message) {
      acc[item.field] = item.message;
    }
    return acc;
  }, {});

  return {
    message: data?.message || (error?.code === 'ERR_NETWORK'
      ? 'Cannot reach the server. Please verify the backend is running.'
      : fallbackMessage),
    errorCode: data?.errorCode || null,
    status: error?.response?.status || null,
    fieldErrors,
    fieldErrorMap,
  };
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

axiosClient.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error?.response?.status;
    const url = error?.config?.url || '';
    const isAuthCredentialEndpoint =
      url.includes('/auth/login') || url.includes('/auth/register');

    if (status === 401 && !isAuthCredentialEndpoint && unauthorizedHandler) {
      unauthorizedHandler();
    }

    return Promise.reject(error);
  }
);

export default axiosClient;
