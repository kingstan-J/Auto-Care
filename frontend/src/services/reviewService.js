import apiClient from './apiClient';

export async function fetchVerifiedReviews() {
  const response = await apiClient.get('/reviews');
  return response.data;
}

export async function fetchEligibleReviewJobCards() {
  const response = await apiClient.get('/reviews/me/eligible');
  return response.data;
}

export async function submitServiceReview(payload) {
  const response = await apiClient.post('/reviews', payload);
  return response.data;
}
