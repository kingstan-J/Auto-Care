import apiClient from './apiClient';

// Shared User Profile
export async function updateOwnUserProfile(payload) {
  const res = await apiClient.put('/users/me', payload);
  return res.data;
}

export async function changeOwnPassword(payload) {
  const res = await apiClient.put('/users/me/password', payload);
  return res.data;
}

// Admin APIs
export async function fetchAdminDashboard() {
  const res = await apiClient.get('/admin/dashboard');
  return res.data;
}

export async function fetchAdminMechanics() {
  const res = await apiClient.get('/admin/mechanics');
  return res.data;
}

export async function createAdminMechanic(payload) {
  const res = await apiClient.post('/admin/mechanics', payload);
  return res.data;
}

export async function updateAdminMechanic(userId, payload) {
  const res = await apiClient.put(`/admin/mechanics/${userId}`, payload);
  return res.data;
}

export async function updateAdminMechanicStatus(userId, active) {
  const res = await apiClient.patch(`/admin/mechanics/${userId}/status`, { active });
  return res.data;
}

export async function fetchAdminCustomers() {
  const res = await apiClient.get('/admin/customers');
  return res.data;
}

export async function updateAdminCustomerStatus(userId, active) {
  const res = await apiClient.patch(`/admin/customers/${userId}/status`, { active });
  return res.data;
}

// Mechanic APIs
export async function fetchMechanicDashboard() {
  const res = await apiClient.get('/mechanics/me/dashboard');
  return res.data;
}

export async function fetchMechanicProfile() {
  const res = await apiClient.get('/mechanics/me');
  return res.data;
}

export async function updateMechanicSelfProfile(payload) {
  const res = await apiClient.put('/mechanics/me', payload);
  return res.data;
}

// Customer APIs
export async function fetchCustomerDashboard() {
  const res = await apiClient.get('/customers/me/dashboard');
  return res.data;
}

export async function fetchCustomerProfile() {
  const res = await apiClient.get('/customers/me');
  return res.data;
}

export async function updateCustomerProfile(payload) {
  const res = await apiClient.put('/customers/me', payload);
  return res.data;
}
