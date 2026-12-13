import apiClient from './apiClient';

// --- Public Departments & Services ---
export async function fetchPublicDepartments() {
  const res = await apiClient.get('/departments');
  return res.data;
}

export async function fetchPublicServices(departmentId = '') {
  const res = await apiClient.get('/services', {
    params: departmentId ? { departmentId } : undefined,
  });
  return res.data;
}

// --- Image Upload (Admin & Mechanic) ---
export async function uploadWorkshopImage(file, folder = 'workshop') {
  const formData = new FormData();
  formData.append('file', file);
  formData.append('folder', folder);
  const res = await apiClient.post('/uploads/images', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  });
  return res.data;
}

// --- Customer Vehicles, Bookings & Repair Tracking ---
export async function fetchMyVehicles() {
  const res = await apiClient.get('/vehicles/me');
  return res.data;
}

export async function addMyVehicle(payload) {
  const res = await apiClient.post('/vehicles/me', payload);
  return res.data;
}

export async function updateMyVehicle(vehicleId, payload) {
  const res = await apiClient.put(`/vehicles/me/${vehicleId}`, payload);
  return res.data;
}

export async function deleteMyVehicle(vehicleId) {
  const res = await apiClient.delete(`/vehicles/me/${vehicleId}`);
  return res.data;
}

export async function fetchMyVehicleHistory(vehicleId) {
  const res = await apiClient.get(`/vehicles/me/${vehicleId}/history`);
  return res.data;
}

export async function fetchAvailableSlots(date) {
  const res = await apiClient.get('/bookings/available-slots', { params: { date } });
  return res.data;
}

export async function estimateBookingCost(serviceIds, inspectionRequested = false) {
  const res = await apiClient.post('/bookings/estimate', { serviceIds, inspectionRequested });
  return res.data;
}

export async function fetchMyBookings() {
  const res = await apiClient.get('/bookings/me');
  return res.data;
}

export async function createMyBooking(payload) {
  const res = await apiClient.post('/bookings/me', payload);
  return res.data;
}

export async function cancelMyBooking(bookingId) {
  const res = await apiClient.patch(`/bookings/me/${bookingId}/cancel`);
  return res.data;
}

export async function fetchMyJobCards() {
  const res = await apiClient.get('/jobcards/me');
  return res.data;
}

export async function fetchMyJobCard(jobCardId) {
  const res = await apiClient.get(`/jobcards/me/${jobCardId}`);
  return res.data;
}

export async function respondToRecommendation(jobCardId, recommendationId, approved) {
  const res = await apiClient.patch(
    `/jobcards/me/${jobCardId}/recommendations/${recommendationId}`,
    { approved },
  );
  return res.data;
}

// --- Customer Invoices & Notifications ---
export async function fetchMyInvoices() {
  const res = await apiClient.get('/invoices/me');
  return res.data;
}

export async function payMyInvoice(invoiceId, method) {
  const res = await apiClient.post(`/invoices/me/${invoiceId}/pay`, { method });
  return res.data;
}

export async function downloadMyInvoicePdf(invoiceId) {
  const res = await apiClient.get(`/invoices/me/${invoiceId}/pdf`, { responseType: 'blob' });
  return res.data;
}

export async function fetchMyNotifications() {
  const res = await apiClient.get('/notifications/me');
  return res.data;
}

export async function markNotificationRead(notificationId) {
  const res = await apiClient.patch(`/notifications/me/${notificationId}/read`);
  return res.data;
}

export async function markAllNotificationsRead() {
  const res = await apiClient.patch('/notifications/me/read-all');
  return res.data;
}

// --- Admin Departments & Services ---
export async function fetchAdminDepartments() {
  const res = await apiClient.get('/admin/departments');
  return res.data;
}

export async function createAdminDepartment(payload) {
  const res = await apiClient.post('/admin/departments', payload);
  return res.data;
}

export async function updateAdminDepartment(departmentId, payload) {
  const res = await apiClient.put(`/admin/departments/${departmentId}`, payload);
  return res.data;
}

export async function updateAdminDepartmentStatus(departmentId, active) {
  const res = await apiClient.patch(`/admin/departments/${departmentId}/status`, { active });
  return res.data;
}

export async function fetchAdminServices(departmentId = '') {
  const res = await apiClient.get('/admin/services', {
    params: departmentId ? { departmentId } : undefined,
  });
  return res.data;
}

export async function createAdminService(payload) {
  const res = await apiClient.post('/admin/services', payload);
  return res.data;
}

export async function updateAdminService(serviceId, payload) {
  const res = await apiClient.put(`/admin/services/${serviceId}`, payload);
  return res.data;
}

export async function updateAdminServiceStatus(serviceId, active) {
  const res = await apiClient.patch(`/admin/services/${serviceId}/status`, { active });
  return res.data;
}

// --- Admin Mechanic Performance ---
export async function fetchAdminMechanicPerformance(userId) {
  const res = await apiClient.get(`/admin/mechanics/${userId}/performance`);
  return res.data;
}

// --- Admin Customers & Vehicles ---
export async function searchAdminCustomers(query = '') {
  const res = await apiClient.get('/admin/customers', {
    params: query.trim() ? { q: query.trim() } : undefined,
  });
  return res.data;
}

export async function fetchAdminCustomerVehicles(customerId) {
  const res = await apiClient.get(`/admin/customers/${customerId}/vehicles`);
  return res.data;
}

export async function addAdminCustomerVehicle(customerId, payload) {
  const res = await apiClient.post(`/admin/customers/${customerId}/vehicles`, payload);
  return res.data;
}

export async function updateAdminVehicle(vehicleId, payload) {
  const res = await apiClient.put(`/admin/vehicles/${vehicleId}`, payload);
  return res.data;
}

export async function fetchAdminVehicleHistory(vehicleId) {
  const res = await apiClient.get(`/admin/vehicles/${vehicleId}/history`);
  return res.data;
}

// --- Admin Bookings ---
export async function fetchAdminBookings(status = '') {
  const res = await apiClient.get('/admin/bookings', {
    params: status ? { status } : undefined,
  });
  return res.data;
}

export async function confirmAdminBooking(bookingId) {
  const res = await apiClient.patch(`/admin/bookings/${bookingId}/confirm`);
  return res.data;
}

export async function rejectAdminBooking(bookingId, reason) {
  const res = await apiClient.patch(`/admin/bookings/${bookingId}/reject`, { reason });
  return res.data;
}

export async function rescheduleAdminBooking(bookingId, payload) {
  const res = await apiClient.patch(`/admin/bookings/${bookingId}/reschedule`, payload);
  return res.data;
}

export async function receiveAdminVehicle(bookingId) {
  const res = await apiClient.patch(`/admin/bookings/${bookingId}/receive-vehicle`);
  return res.data;
}

export async function createJobCardFromBooking(bookingId, payload = {}) {
  const res = await apiClient.post(`/admin/bookings/${bookingId}/jobcard`, payload);
  return res.data;
}

// --- Admin Job Cards & Assignments ---
export async function fetchAdminJobCards() {
  const res = await apiClient.get('/admin/jobcards');
  return res.data;
}

export async function fetchAdminJobCard(jobCardId) {
  const res = await apiClient.get(`/admin/jobcards/${jobCardId}`);
  return res.data;
}

export async function updateAdminJobCard(jobCardId, payload) {
  const res = await apiClient.put(`/admin/jobcards/${jobCardId}`, payload);
  return res.data;
}

export async function addJobCardRecommendation(jobCardId, payload) {
  const res = await apiClient.post(`/admin/jobcards/${jobCardId}/recommendations`, payload);
  return res.data;
}

export async function addJobCardAssignment(jobCardId, payload) {
  const res = await apiClient.post(`/admin/jobcards/${jobCardId}/assignments`, payload);
  return res.data;
}

export async function confirmAdminVehicleDelivery(jobCardId) {
  const res = await apiClient.post(`/admin/jobcards/${jobCardId}/deliver`);
  return res.data;
}

export async function fetchAdminAssignments() {
  const res = await apiClient.get('/admin/assignments');
  return res.data;
}

export async function assignTaskToMechanic(assignmentId, mechanicId) {
  const res = await apiClient.patch(`/admin/assignments/${assignmentId}/assign`, { mechanicId });
  return res.data;
}

export async function reassignTaskToMechanic(assignmentId, mechanicId, reason) {
  const res = await apiClient.patch(`/admin/assignments/${assignmentId}/reassign`, {
    mechanicId,
    reason,
  });
  return res.data;
}

// --- Mechanic Task Execution ---
export async function fetchMechanicAssignments() {
  const res = await apiClient.get('/mechanics/me/assignments');
  return res.data;
}

export async function acceptMechanicTask(assignmentId) {
  const res = await apiClient.patch(`/mechanics/me/assignments/${assignmentId}/accept`);
  return res.data;
}

export async function rejectMechanicTask(assignmentId, reason) {
  const res = await apiClient.patch(`/mechanics/me/assignments/${assignmentId}/reject`, { reason });
  return res.data;
}

export async function startMechanicTask(assignmentId) {
  const res = await apiClient.patch(`/mechanics/me/assignments/${assignmentId}/start`);
  return res.data;
}

export async function holdMechanicTask(assignmentId, note = '') {
  const res = await apiClient.patch(`/mechanics/me/assignments/${assignmentId}/hold`, { note });
  return res.data;
}

export async function addMechanicTaskNote(assignmentId, note) {
  const res = await apiClient.post(`/mechanics/me/assignments/${assignmentId}/notes`, { note });
  return res.data;
}

export async function reportMechanicPartUsed(assignmentId, payload) {
  const res = await apiClient.post(`/mechanics/me/assignments/${assignmentId}/parts-used`, payload);
  return res.data;
}

export async function addMechanicTaskPhoto(assignmentId, photoType, url) {
  const res = await apiClient.post(`/mechanics/me/assignments/${assignmentId}/photos`, {
    photoType,
    url,
  });
  return res.data;
}

export async function completeMechanicTask(assignmentId) {
  const res = await apiClient.patch(`/mechanics/me/assignments/${assignmentId}/complete`);
  return res.data;
}

// --- Admin Invoices ---
export async function fetchAdminInvoices() {
  const res = await apiClient.get('/admin/invoices');
  return res.data;
}

export async function generateAdminInvoice(jobCardId, payload = {}) {
  const res = await apiClient.post(`/admin/jobcards/${jobCardId}/invoice`, payload);
  return res.data;
}

export async function payAdminInvoice(invoiceId, method) {
  const res = await apiClient.post(`/admin/invoices/${invoiceId}/pay`, { method });
  return res.data;
}

export async function downloadAdminInvoicePdf(invoiceId) {
  const res = await apiClient.get(`/admin/invoices/${invoiceId}/pdf`, { responseType: 'blob' });
  return res.data;
}

// --- Phase 8: Google Maps Config, Roadside Assistance & Razorpay Invoice Payments ---
export async function fetchPublicLocationConfig() {
  const res = await apiClient.get('/public/location-config');
  return res.data;
}

export async function initiateInvoiceRazorpayOrder(invoiceId) {
  const res = await apiClient.post(`/invoices/me/${invoiceId}/razorpay/order`);
  return res.data;
}

export async function verifyRazorpayInvoicePayment(payload) {
  const res = await apiClient.post('/payments/razorpay/verify-invoice', payload);
  return res.data;
}

export async function requestLocalTestInvoiceSignature(invoiceId) {
  const res = await apiClient.post('/payments/razorpay/test-invoice-sign', { invoiceId });
  return res.data;
}

export async function fetchMyRoadsideRequests() {
  const res = await apiClient.get('/roadside/me');
  return res.data;
}

export async function createRoadsideRequest(payload) {
  const res = await apiClient.post('/roadside/me', payload);
  return res.data;
}

export async function cancelRoadsideRequest(requestId) {
  const res = await apiClient.patch(`/roadside/me/${requestId}/cancel`);
  return res.data;
}

export async function fetchAdminRoadsideRequests() {
  const res = await apiClient.get('/admin/roadside');
  return res.data;
}

export async function updateAdminRoadsideStatus(requestId, payload) {
  const res = await apiClient.patch(`/admin/roadside/${requestId}/status`, payload);
  return res.data;
}
