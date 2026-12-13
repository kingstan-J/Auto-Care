import axios from 'axios';

export const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1';

export const BACKEND_ORIGIN = API_BASE_URL.replace(/\/api\/v1\/?$/, '');

export function resolveMediaUrl(url) {
  if (!url) return '';
  if (url.startsWith('http://') || url.startsWith('https://') || url.startsWith('data:')) {
    return url;
  }
  return `${BACKEND_ORIGIN}${url.startsWith('/') ? '' : '/'}${url}`;
}

// In-memory session fallbacks support cross-origin HTTPS deployments (Vercel -> Render)
// without persisting sensitive tokens in localStorage or sessionStorage.
let inMemoryAuthToken = null;
let inMemoryCsrfToken = null;

export function setInMemoryAuthToken(token) {
  inMemoryAuthToken = token || null;
}

export function setInMemoryCsrfToken(token) {
  inMemoryCsrfToken = token || null;
}

const apiClient = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: true,
  withXSRFToken: true,
  xsrfCookieName: 'XSRF-TOKEN',
  xsrfHeaderName: 'X-XSRF-TOKEN',
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 15000,
});

apiClient.interceptors.request.use((config) => {
  if (inMemoryAuthToken && !config.headers.Authorization) {
    config.headers.Authorization = `Bearer ${inMemoryAuthToken}`;
  }
  if (inMemoryCsrfToken && !config.headers['X-XSRF-TOKEN']) {
    const method = (config.method || 'get').toLowerCase();
    if (!['get', 'head', 'options'].includes(method)) {
      config.headers['X-XSRF-TOKEN'] = inMemoryCsrfToken;
    }
  }
  return config;
});

export default apiClient;
