import apiClient from './apiClient';

export async function createServiceBooking(payload) {
  const response = await apiClient.post('/bookings', payload);
  return response.data;
}

export async function sendContactInquiry(payload) {
  const response = await apiClient.post('/contact', payload);
  return response.data;
}

export async function placePartsOrder(payload) {
  const response = await apiClient.post('/orders', payload);
  return response.data;
}
