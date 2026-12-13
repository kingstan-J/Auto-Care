import apiClient from './apiClient';

// --- Public Used-Car Search & Details ---
export async function fetchUsedCars(filters = {}) {
  try {
    const cleanParams = {};
    Object.entries(filters).forEach(([key, val]) => {
      if (val !== undefined && val !== null && String(val).trim() !== '' && val !== 'All') {
        cleanParams[key] = val;
      }
    });
    const response = await apiClient.get('/used-cars', { params: cleanParams });
    const items = Array.isArray(response.data?.data) ? response.data.data : [];
    return { items, source: 'api', error: null };
  } catch (err) {
    return {
      items: [],
      source: 'api',
      error: err?.response?.data?.message || 'Unable to load used car listings.',
    };
  }
}

export async function fetchUsedCarById(id) {
  try {
    const response = await apiClient.get(`/used-cars/${id}`);
    return { item: response.data?.data || null, source: 'api', error: null };
  } catch (err) {
    return {
      item: null,
      source: 'api',
      error: err?.response?.data?.message || 'Used car listing not found.',
    };
  }
}

// --- Customer Seller Listings ---
export async function fetchMyUsedCarListings() {
  const res = await apiClient.get('/used-cars/me');
  return res.data;
}

export async function createUsedCarListing(payload) {
  const res = await apiClient.post('/used-cars', payload);
  return res.data;
}

export async function updateUsedCarListing(listingId, payload) {
  const res = await apiClient.put(`/used-cars/me/${listingId}`, payload);
  return res.data;
}

export async function updateUsedCarListingStatus(listingId, status) {
  const res = await apiClient.patch(`/used-cars/me/${listingId}/status`, { status });
  return res.data;
}

// --- Buyer Favourites ---
export async function fetchFavouriteListings() {
  const res = await apiClient.get('/used-cars/favourites/me');
  return Array.isArray(res.data?.data) ? res.data.data : [];
}

export async function addFavouriteListing(listingId) {
  const res = await apiClient.post(`/used-cars/favourites/me/${listingId}`);
  return Array.isArray(res.data?.data) ? res.data.data : [];
}

export async function removeFavouriteListing(listingId) {
  const res = await apiClient.delete(`/used-cars/favourites/me/${listingId}`);
  return Array.isArray(res.data?.data) ? res.data.data : [];
}

// --- Buyer/Seller Enquiries & Test Drive Requests ---
export async function sendListingEnquiry(listingId, payload) {
  const res = await apiClient.post(`/used-cars/${listingId}/enquiries`, payload);
  return res.data;
}

export async function fetchSentEnquiries() {
  const res = await apiClient.get('/used-cars/me/enquiries/sent');
  return res.data;
}

export async function fetchReceivedEnquiries() {
  const res = await apiClient.get('/used-cars/me/enquiries/received');
  return res.data;
}

export async function replyToListingEnquiry(enquiryId, payload) {
  const res = await apiClient.patch(`/used-cars/me/enquiries/${enquiryId}/reply`, payload);
  return res.data;
}

// --- Vehicle Inspections (Customer, Mechanic, Admin) ---
export async function requestVehicleInspection(payload) {
  const res = await apiClient.post('/inspections/me', payload);
  return res.data;
}

export async function fetchMyInspections() {
  const res = await apiClient.get('/inspections/me');
  return res.data;
}

export async function fetchMechanicInspections() {
  const res = await apiClient.get('/inspections/mechanic');
  return res.data;
}

export async function saveMechanicInspectionFindings(inspectionId, payload) {
  const res = await apiClient.put(`/inspections/mechanic/${inspectionId}/findings`, payload);
  return res.data;
}

export async function completeMechanicInspection(inspectionId, payload) {
  const res = await apiClient.post(`/inspections/mechanic/${inspectionId}/complete`, payload);
  return res.data;
}

export async function fetchAdminInspections() {
  const res = await apiClient.get('/admin/inspections');
  return res.data;
}

export async function assignAdminInspectionMechanic(inspectionId, mechanicId) {
  const res = await apiClient.patch(`/admin/inspections/${inspectionId}/assign`, { mechanicId });
  return res.data;
}

export async function publishAdminInspection(inspectionId, adminReviewNotes) {
  const res = await apiClient.post(`/admin/inspections/${inspectionId}/publish`, {
    adminReviewNotes,
  });
  return res.data;
}
