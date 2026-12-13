import apiClient, { setInMemoryAuthToken, setInMemoryCsrfToken } from './apiClient';

export async function ensureCsrfCookie() {
  const response = await apiClient.get('/auth/csrf');
  const csrfToken = response?.data?.data?.token;
  if (csrfToken) {
    setInMemoryCsrfToken(csrfToken);
  }
}

export async function loginUser(credentials) {
  const response = await apiClient.post('/auth/login', credentials);
  setInMemoryAuthToken(response?.data?.data?.token || null);
  return response.data;
}

export async function loginAdmin(credentials) {
  const response = await apiClient.post('/auth/admin/login', credentials);
  setInMemoryAuthToken(response?.data?.data?.token || null);
  return response.data;
}

export async function loginMechanic(credentials) {
  const response = await apiClient.post('/auth/mechanic/login', credentials);
  setInMemoryAuthToken(response?.data?.data?.token || null);
  return response.data;
}

export async function registerUser(payload) {
  const response = await apiClient.post('/auth/register', payload);
  setInMemoryAuthToken(response?.data?.data?.token || null);
  return response.data;
}

export async function logoutUser() {
  try {
    await ensureCsrfCookie();
    const response = await apiClient.post('/auth/logout');
    return response.data;
  } finally {
    setInMemoryAuthToken(null);
  }
}

export async function fetchCurrentUser() {
  const response = await apiClient.get('/auth/me');
  return response.data;
}

export async function forgotPassword(email) {
  const response = await apiClient.post('/auth/forgot-password', { email });
  return response.data;
}

export async function resetPassword(token, newPassword) {
  const response = await apiClient.post('/auth/reset-password', { token, newPassword });
  return response.data;
}
