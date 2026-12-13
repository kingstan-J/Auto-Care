import apiClient from './apiClient';

export async function fetchBackendHealth() {
  const response = await apiClient.get('/health');
  return response.data;
}
