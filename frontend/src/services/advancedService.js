import apiClient from './apiClient';

// --- 1. AI Vehicle Damage Detection ---
export async function fetchMyDamageAssessments() {
  const res = await apiClient.get('/damage-assessments/me');
  return res.data;
}

export async function analyzeVehicleDamagePhoto(file, vehicleId = '', notes = '') {
  const formData = new FormData();
  formData.append('file', file);
  if (vehicleId) formData.append('vehicleId', vehicleId);
  if (notes) formData.append('notes', notes);
  const res = await apiClient.post('/damage-assessments/me', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  });
  return res.data;
}

// --- 2. Used Car Price Estimator ---
export async function fetchPriceEstimatorArchitecture() {
  const res = await apiClient.get('/used-cars/estimate-price');
  return res.data;
}

export async function estimateUsedCarPrice(payload) {
  const res = await apiClient.post('/used-cars/estimate-price', payload);
  return res.data;
}

// --- 3. Fuel Mileage Calculator ---
export async function fetchMyFuelLogs(vehicleId = '') {
  const res = await apiClient.get('/fuel-logs/me', {
    params: vehicleId ? { vehicleId } : undefined,
  });
  return res.data;
}

export async function createFuelLog(payload) {
  const res = await apiClient.post('/fuel-logs/me', payload);
  return res.data;
}

export async function deleteFuelLog(logId) {
  const res = await apiClient.delete(`/fuel-logs/me/${logId}`);
  return res.data;
}

// --- 4. Smart Maintenance Reminders ---
export async function fetchMyMaintenanceReminders(vehicleId = '') {
  const res = await apiClient.get('/maintenance-reminders/me', {
    params: vehicleId ? { vehicleId } : undefined,
  });
  return res.data;
}

export async function createMaintenanceReminder(payload) {
  const res = await apiClient.post('/maintenance-reminders/me', payload);
  return res.data;
}

export async function updateMaintenanceReminder(reminderId, payload) {
  const res = await apiClient.put(`/maintenance-reminders/me/${reminderId}`, payload);
  return res.data;
}

export async function generateDefaultReminders(vehicleId) {
  const res = await apiClient.post(`/maintenance-reminders/me/defaults/${vehicleId}`);
  return res.data;
}

export async function markReminderServiced(reminderId, completedOdometerKm = null) {
  const res = await apiClient.patch(
    `/maintenance-reminders/me/${reminderId}/complete`,
    completedOdometerKm != null ? { completedOdometerKm: Number(completedOdometerKm) } : {},
  );
  return res.data;
}

export async function deleteMaintenanceReminder(reminderId) {
  const res = await apiClient.delete(`/maintenance-reminders/me/${reminderId}`);
  return res.data;
}

// --- 5. Vehicle Document Vault ---
export async function fetchMyVehicleDocuments() {
  const res = await apiClient.get('/vehicle-documents/me');
  return res.data;
}

export async function uploadVehicleDocument(formData) {
  const res = await apiClient.post('/vehicle-documents/me', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  });
  return res.data;
}

export async function downloadVehicleDocumentBlob(documentId) {
  const res = await apiClient.get(`/vehicle-documents/me/${documentId}/file`, {
    responseType: 'blob',
  });
  return res.data;
}

export async function deleteVehicleDocument(documentId) {
  const res = await apiClient.delete(`/vehicle-documents/me/${documentId}`);
  return res.data;
}

// --- 6. Loyalty & Rewards ---
export async function fetchMyLoyalty() {
  const res = await apiClient.get('/loyalty/me');
  return res.data;
}

export async function redeemLoyaltyReward(rewardCode) {
  const res = await apiClient.post('/loyalty/me/redeem', { rewardCode });
  return res.data;
}

// --- 8. Automotive Community & Knowledge Hub ---
export async function fetchKnowledgeArticles(category = '', search = '') {
  const params = {};
  if (category) params.category = category;
  if (search) params.search = search;
  const res = await apiClient.get('/knowledge', { params });
  return res.data;
}

export async function submitKnowledgeArticle(payload) {
  const res = await apiClient.post('/knowledge/submit', payload);
  return res.data;
}

export async function markArticleHelpful(articleId) {
  const res = await apiClient.post(`/knowledge/${articleId}/helpful`);
  return res.data;
}

export async function fetchAdminKnowledge() {
  const res = await apiClient.get('/admin/knowledge');
  return res.data;
}

export async function createAdminKnowledge(payload) {
  const res = await apiClient.post('/admin/knowledge', payload);
  return res.data;
}

export async function moderateAdminKnowledge(articleId, payload) {
  const res = await apiClient.patch(`/admin/knowledge/${articleId}/moderate`, payload);
  return res.data;
}

export async function deleteAdminKnowledge(articleId) {
  const res = await apiClient.delete(`/admin/knowledge/${articleId}`);
  return res.data;
}

// --- 9. Ask a Mechanic ---
export async function fetchMyMechanicQuestions() {
  const res = await apiClient.get('/ask-mechanic/me');
  return res.data;
}

export async function submitMechanicQuestion(payload) {
  const res = await apiClient.post('/ask-mechanic/me', payload);
  return res.data;
}

export async function fetchQaQuestions() {
  const res = await apiClient.get('/mechanic-qa/questions');
  return res.data;
}

export async function replyToQaQuestion(questionId, payload) {
  const res = await apiClient.post(`/mechanic-qa/questions/${questionId}/reply`, payload);
  return res.data;
}

// --- 10. Garage Analytics ---
export async function fetchAdminAnalytics() {
  const res = await apiClient.get('/admin/analytics');
  return res.data;
}
