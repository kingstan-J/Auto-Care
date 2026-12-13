import { useState } from 'react';
import { Car, History, Plus, Power, Search, X } from 'lucide-react';
import { EmptyState } from '../components/StateFeedback';
import {
  addAdminCustomerVehicle,
  fetchAdminCustomerVehicles,
  fetchAdminVehicleHistory,
  searchAdminCustomers,
  updateAdminVehicle,
} from '../services/workshopService';

const emptyVehicle = {
  brand: '',
  model: '',
  manufacturingYear: 2022,
  registrationNumber: '',
  fuelType: 'Petrol',
  transmissionType: 'Automatic',
  kilometresDriven: 0,
  color: '',
  notes: '',
};

export default function AdminCustomersTab({
  customers,
  onCustomersUpdated,
  onToggleCustomerStatus,
  onMessage,
}) {
  const [searchTerm, setSearchTerm] = useState('');
  const [searching, setSearching] = useState(false);

  const [selectedCustomer, setSelectedCustomer] = useState(null);
  const [vehicles, setVehicles] = useState([]);
  const [loadingVehicles, setLoadingVehicles] = useState(false);

  const [vehicleModal, setVehicleModal] = useState(false);
  const [editingVehicleId, setEditingVehicleId] = useState(null);
  const [vehicleForm, setVehicleForm] = useState(emptyVehicle);
  const [savingVehicle, setSavingVehicle] = useState(false);

  const [historyVehicle, setHistoryVehicle] = useState(null);
  const [historyCards, setHistoryCards] = useState([]);

  const handleSearch = async (e) => {
    e.preventDefault();
    setSearching(true);
    try {
      const res = await searchAdminCustomers(searchTerm);
      onCustomersUpdated?.(Array.isArray(res.data) ? res.data : []);
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Customer search failed.',
      });
    } finally {
      setSearching(false);
    }
  };

  const openCustomerVehicles = async (customer) => {
    setSelectedCustomer(customer);
    setLoadingVehicles(true);
    setHistoryVehicle(null);
    try {
      const res = await fetchAdminCustomerVehicles(customer.userId);
      setVehicles(Array.isArray(res.data) ? res.data : []);
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to load customer vehicles.',
      });
    } finally {
      setLoadingVehicles(false);
    }
  };

  const handleSaveVehicle = async (e) => {
    e.preventDefault();
    if (!selectedCustomer) return;
    setSavingVehicle(true);
    try {
      const payload = {
        ...vehicleForm,
        manufacturingYear: Number(vehicleForm.manufacturingYear),
        kilometresDriven: Number(vehicleForm.kilometresDriven),
      };
      if (editingVehicleId) {
        await updateAdminVehicle(editingVehicleId, payload);
        onMessage?.({ type: 'success', text: 'Vehicle updated.' });
      } else {
        await addAdminCustomerVehicle(selectedCustomer.userId, payload);
        onMessage?.({ type: 'success', text: 'Vehicle added for customer.' });
      }
      setVehicleModal(false);
      await openCustomerVehicles(selectedCustomer);
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Failed to save vehicle.',
      });
    } finally {
      setSavingVehicle(false);
    }
  };

  const viewHistory = async (vehicle) => {
    setHistoryVehicle(vehicle);
    try {
      const res = await fetchAdminVehicleHistory(vehicle.id);
      setHistoryCards(Array.isArray(res.data) ? res.data : []);
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to load service history.',
      });
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-center">
        <div>
          <h2 className="text-lg font-bold text-slate-900">Customers &amp; Vehicles</h2>
          <p className="text-xs text-slate-500">
            Search customers, manage vehicles, and inspect previous workshop service history.
          </p>
        </div>

        <form onSubmit={handleSearch} className="flex gap-2">
          <div className="relative">
            <Search className="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              type="search"
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
              placeholder="Search name, email, phone, city..."
              className="rounded-xl border border-slate-300 bg-white py-2 pr-3 pl-9 text-xs focus:border-orange-500 focus:outline-none"
            />
          </div>
          <button
            type="submit"
            disabled={searching}
            className="rounded-xl bg-[#0A1128] px-4 py-2 text-xs font-bold text-white hover:bg-orange-500"
          >
            Search
          </button>
        </form>
      </div>

      {customers.length === 0 ? (
        <EmptyState
          title="No Matching Customers"
          description="Try clearing your search query or register new customers."
        />
      ) : (
        <div className="overflow-x-auto rounded-2xl border border-slate-200 bg-white shadow-sm">
          <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
            <thead className="bg-slate-50 text-xs font-bold text-slate-500 uppercase">
              <tr>
                <th className="px-5 py-3.5">Customer</th>
                <th className="px-5 py-3.5">Phone</th>
                <th className="px-5 py-3.5">City</th>
                <th className="px-5 py-3.5">Status</th>
                <th className="px-5 py-3.5 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {customers.map((cust) => (
                <tr key={cust.userId} className="hover:bg-slate-50/70">
                  <td className="px-5 py-4">
                    <p className="font-bold text-slate-900">{cust.fullName}</p>
                    <p className="text-xs text-slate-500">{cust.email}</p>
                  </td>
                  <td className="px-5 py-4 text-slate-700">{cust.phone}</td>
                  <td className="px-5 py-4 text-slate-600">{cust.city || '—'}</td>
                  <td className="px-5 py-4">
                    <span
                      className={`inline-flex rounded-full px-2.5 py-1 text-xs font-bold ${
                        cust.active
                          ? 'bg-emerald-100 text-emerald-800'
                          : 'bg-red-100 text-red-800'
                      }`}
                    >
                      {cust.active ? 'Active' : 'Deactivated'}
                    </span>
                  </td>
                  <td className="px-5 py-4 text-right">
                    <div className="inline-flex gap-2">
                      <button
                        type="button"
                        onClick={() => openCustomerVehicles(cust)}
                        className="inline-flex items-center gap-1 rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:border-orange-400"
                      >
                        <Car className="h-3.5 w-3.5 text-orange-500" />
                        Vehicles
                      </button>
                      <button
                        type="button"
                        onClick={() => onToggleCustomerStatus(cust)}
                        className={`inline-flex items-center gap-1 rounded-lg px-3 py-1.5 text-xs font-semibold text-white ${
                          cust.active
                            ? 'bg-red-600 hover:bg-red-700'
                            : 'bg-emerald-600 hover:bg-emerald-700'
                        }`}
                      >
                        <Power className="h-3.5 w-3.5" />
                        {cust.active ? 'Deactivate' : 'Activate'}
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* Selected Customer Vehicles Panel */}
      {selectedCustomer && (
        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 pb-4">
            <div>
              <p className="text-xs font-bold text-orange-600 uppercase">Customer Profile</p>
              <h3 className="text-base font-bold text-slate-900">
                {selectedCustomer.fullName} &bull; {selectedCustomer.email}
              </h3>
              <p className="text-xs text-slate-500">
                {selectedCustomer.address || 'No address'} {selectedCustomer.city ? `• ${selectedCustomer.city}` : ''}
              </p>
            </div>
            <div className="flex gap-2">
              <button
                type="button"
                onClick={() => {
                  setEditingVehicleId(null);
                  setVehicleForm(emptyVehicle);
                  setVehicleModal(true);
                }}
                className="inline-flex items-center gap-1 rounded-xl bg-orange-500 px-3.5 py-2 text-xs font-bold text-white"
              >
                <Plus className="h-3.5 w-3.5" />
                Add Vehicle
              </button>
              <button
                type="button"
                onClick={() => setSelectedCustomer(null)}
                className="rounded-xl border border-slate-300 px-3 py-2 text-xs font-semibold text-slate-600"
              >
                Close
              </button>
            </div>
          </div>

          {loadingVehicles ? (
            <p className="py-6 text-xs text-slate-500">Loading vehicles...</p>
          ) : vehicles.length === 0 ? (
            <p className="py-6 text-xs text-slate-500">
              No vehicles registered for this customer yet.
            </p>
          ) : (
            <div className="mt-4 grid gap-4 md:grid-cols-2">
              {vehicles.map((v) => (
                <div key={v.id} className="rounded-xl border border-slate-200 bg-slate-50 p-4">
                  <div className="flex items-start justify-between">
                    <div>
                      <p className="font-bold text-slate-900">
                        {v.manufacturingYear} {v.brand} {v.model}
                      </p>
                      <p className="text-xs font-semibold text-orange-600">
                        {v.registrationNumber}
                      </p>
                    </div>
                    <span className="text-xs text-slate-600">
                      {Number(v.kilometresDriven).toLocaleString()} km
                    </span>
                  </div>
                  <p className="mt-2 text-xs text-slate-600">
                    {v.fuelType} &bull; {v.transmissionType}
                  </p>
                  <div className="mt-3 flex gap-2">
                    <button
                      type="button"
                      onClick={() => {
                        setEditingVehicleId(v.id);
                        setVehicleForm({
                          brand: v.brand,
                          model: v.model,
                          manufacturingYear: v.manufacturingYear,
                          registrationNumber: v.registrationNumber,
                          fuelType: v.fuelType,
                          transmissionType: v.transmissionType,
                          kilometresDriven: v.kilometresDriven,
                          color: v.color || '',
                          notes: v.notes || '',
                        });
                        setVehicleModal(true);
                      }}
                      className="rounded-lg border border-slate-300 bg-white px-2.5 py-1 text-xs font-semibold text-slate-700"
                    >
                      Edit
                    </button>
                    <button
                      type="button"
                      onClick={() => viewHistory(v)}
                      className="inline-flex items-center gap-1 rounded-lg bg-[#0A1128] px-2.5 py-1 text-xs font-semibold text-white"
                    >
                      <History className="h-3 w-3" />
                      Service History
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}

          {historyVehicle && (
            <div className="mt-6 border-t border-slate-200 pt-4">
              <h4 className="text-sm font-bold text-slate-900">
                Service History: {historyVehicle.manufacturingYear} {historyVehicle.brand}{' '}
                {historyVehicle.model} ({historyVehicle.registrationNumber})
              </h4>
              {historyCards.length === 0 ? (
                <p className="mt-2 text-xs text-slate-500">No workshop visits recorded yet.</p>
              ) : (
                <div className="mt-3 space-y-2">
                  {historyCards.map((card) => (
                    <div
                      key={card.id}
                      className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-slate-200 px-4 py-2.5 text-xs"
                    >
                      <div>
                        <span className="font-bold text-slate-900">{card.jobCardNumber}</span>
                        <span className="ml-2 text-slate-600">
                          {(card.selectedServices || []).map((s) => s.serviceName).join(', ')}
                        </span>
                      </div>
                      <span className="rounded-full bg-slate-100 px-2.5 py-0.5 font-bold">
                        {card.status} &bull; ₹{card.totalEstimatedCost}
                      </span>
                    </div>
                  ))}
                </div>
              )}
            </div>
          )}
        </div>
      )}

      {/* Vehicle Modal */}
      {vehicleModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4">
          <div className="w-full max-w-lg rounded-2xl bg-white p-6 shadow-2xl">
            <div className="flex items-center justify-between border-b border-slate-100 pb-3">
              <h3 className="text-lg font-bold text-slate-900">
                {editingVehicleId ? 'Update Vehicle Details' : 'Add Customer Vehicle'}
              </h3>
              <button
                type="button"
                onClick={() => setVehicleModal(false)}
                className="rounded-lg p-1 text-slate-500 hover:bg-slate-100"
              >
                <X className="h-5 w-5" />
              </button>
            </div>
            <form onSubmit={handleSaveVehicle} className="mt-4 space-y-3">
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="text-xs font-semibold text-slate-700">Brand *</label>
                  <input
                    required
                    type="text"
                    value={vehicleForm.brand}
                    onChange={(e) => setVehicleForm((p) => ({ ...p, brand: e.target.value }))}
                    placeholder="Hyundai"
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
                <div>
                  <label className="text-xs font-semibold text-slate-700">Model *</label>
                  <input
                    required
                    type="text"
                    value={vehicleForm.model}
                    onChange={(e) => setVehicleForm((p) => ({ ...p, model: e.target.value }))}
                    placeholder="i20"
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="text-xs font-semibold text-slate-700">
                    Manufacturing Year *
                  </label>
                  <input
                    required
                    type="number"
                    min="1950"
                    max="2030"
                    value={vehicleForm.manufacturingYear}
                    onChange={(e) =>
                      setVehicleForm((p) => ({ ...p, manufacturingYear: e.target.value }))
                    }
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
                <div>
                  <label className="text-xs font-semibold text-slate-700">
                    Registration Number *
                  </label>
                  <input
                    required
                    type="text"
                    value={vehicleForm.registrationNumber}
                    onChange={(e) =>
                      setVehicleForm((p) => ({ ...p, registrationNumber: e.target.value }))
                    }
                    placeholder="KA-01-AB-1234"
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
              </div>
              <div className="grid grid-cols-3 gap-3">
                <div>
                  <label className="text-xs font-semibold text-slate-700">Fuel Type</label>
                  <select
                    value={vehicleForm.fuelType}
                    onChange={(e) => setVehicleForm((p) => ({ ...p, fuelType: e.target.value }))}
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  >
                    <option value="Petrol">Petrol</option>
                    <option value="Diesel">Diesel</option>
                    <option value="Hybrid">Hybrid</option>
                    <option value="Electric">Electric</option>
                  </select>
                </div>
                <div>
                  <label className="text-xs font-semibold text-slate-700">Transmission</label>
                  <select
                    value={vehicleForm.transmissionType}
                    onChange={(e) =>
                      setVehicleForm((p) => ({ ...p, transmissionType: e.target.value }))
                    }
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  >
                    <option value="Manual">Manual</option>
                    <option value="Automatic">Automatic</option>
                    <option value="CVT">CVT</option>
                    <option value="DCT">DCT</option>
                  </select>
                </div>
                <div>
                  <label className="text-xs font-semibold text-slate-700">Kilometres *</label>
                  <input
                    required
                    type="number"
                    min="0"
                    value={vehicleForm.kilometresDriven}
                    onChange={(e) =>
                      setVehicleForm((p) => ({ ...p, kilometresDriven: e.target.value }))
                    }
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
              </div>
              <div className="flex justify-end gap-2 pt-3">
                <button
                  type="button"
                  onClick={() => setVehicleModal(false)}
                  className="rounded-xl border border-slate-300 px-4 py-2 text-xs font-semibold"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={savingVehicle}
                  className="rounded-xl bg-orange-500 px-4 py-2 text-xs font-bold text-white"
                >
                  Save Vehicle
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
