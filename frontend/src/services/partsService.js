import apiClient from './apiClient';

// --- Public Product Catalog & Categories ---
export async function fetchSpareParts(filters = {}) {
  try {
    const cleanParams = {};
    Object.entries(filters).forEach(([key, val]) => {
      if (val !== undefined && val !== null && String(val).trim() !== '' && val !== 'All') {
        cleanParams[key] = val;
      }
    });
    const response = await apiClient.get('/products', { params: cleanParams });
    const items = Array.isArray(response.data?.data) ? response.data.data : [];
    return { items, source: 'api', error: null };
  } catch (err) {
    return {
      items: [],
      source: 'api',
      error: err?.response?.data?.message || 'Unable to load spare parts catalog.',
    };
  }
}

export async function fetchSparePartCategories() {
  const response = await apiClient.get('/products/categories');
  return Array.isArray(response.data?.data) ? response.data.data : [];
}

export async function fetchSparePartById(id) {
  try {
    const response = await apiClient.get(`/products/${id}`);
    return { item: response.data?.data || null, source: 'api', error: null };
  } catch (err) {
    return {
      item: null,
      source: 'api',
      error: err?.response?.data?.message || 'Spare part not found.',
    };
  }
}

// --- Customer Wishlist ---
export async function fetchMyWishlist() {
  const res = await apiClient.get('/wishlist/me');
  return Array.isArray(res.data?.data) ? res.data.data : [];
}

export async function addWishlistItem(productId) {
  const res = await apiClient.post(`/wishlist/me/${productId}`);
  return Array.isArray(res.data?.data) ? res.data.data : [];
}

export async function removeWishlistItem(productId) {
  const res = await apiClient.delete(`/wishlist/me/${productId}`);
  return Array.isArray(res.data?.data) ? res.data.data : [];
}

// --- Customer Checkout, Orders & Razorpay Verification ---
export async function placePartsOrder(payload) {
  const res = await apiClient.post('/orders', payload);
  return res.data;
}

export async function verifyRazorpayPayment(payload) {
  const res = await apiClient.post('/payments/razorpay/verify', payload);
  return res.data;
}

export async function requestLocalTestRazorpaySignature(orderId) {
  const res = await apiClient.post('/payments/razorpay/test-checkout-sign', { orderId });
  return res.data;
}

export async function fetchMyOrders() {
  const res = await apiClient.get('/orders/me');
  return res.data;
}

export async function fetchMyOrder(orderId) {
  const res = await apiClient.get(`/orders/me/${orderId}`);
  return res.data;
}

export async function cancelMyOrder(orderId) {
  const res = await apiClient.patch(`/orders/me/${orderId}/cancel`);
  return res.data;
}

export async function requestOrderReturn(orderId, reason) {
  const res = await apiClient.post(`/orders/me/${orderId}/return`, { reason });
  return res.data;
}

// --- Admin Product, Stock & Order Management ---
export async function fetchAdminProducts() {
  const res = await apiClient.get('/admin/products');
  return res.data;
}

export async function createAdminProduct(payload) {
  const res = await apiClient.post('/admin/products', payload);
  return res.data;
}

export async function updateAdminProduct(productId, payload) {
  const res = await apiClient.put(`/admin/products/${productId}`, payload);
  return res.data;
}

export async function adjustAdminProductStock(productId, payload) {
  const res = await apiClient.patch(`/admin/products/${productId}/stock`, payload);
  return res.data;
}

export async function updateAdminProductStatus(productId, active) {
  const res = await apiClient.patch(`/admin/products/${productId}/status`, { active });
  return res.data;
}

export async function deleteAdminProduct(productId) {
  const res = await apiClient.delete(`/admin/products/${productId}`);
  return res.data;
}

export async function fetchAdminStockMovements() {
  const res = await apiClient.get('/admin/stock-movements');
  return res.data;
}

export async function fetchAdminProductMovements(productId) {
  const res = await apiClient.get(`/admin/products/${productId}/stock-movements`);
  return res.data;
}

export async function fetchAdminOrders() {
  const res = await apiClient.get('/admin/orders');
  return res.data;
}

export async function updateAdminOrderStatus(orderId, status, markCashPaid = false) {
  const res = await apiClient.patch(`/admin/orders/${orderId}/status`, {
    status,
    markCashPaid,
  });
  return res.data;
}

export async function refundAdminOrder(orderId, payload) {
  const res = await apiClient.post(`/admin/orders/${orderId}/refund`, payload);
  return res.data;
}
