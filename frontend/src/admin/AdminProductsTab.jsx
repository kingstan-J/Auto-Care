import { useCallback, useEffect, useState } from 'react';
import {
  Edit,
  History,
  Package,
  Plus,
  Trash2,
  Upload,
  X,
} from 'lucide-react';
import { EmptyState } from '../components/StateFeedback';
import { resolveMediaUrl } from '../services/apiClient';
import {
  adjustAdminProductStock,
  createAdminProduct,
  deleteAdminProduct,
  fetchAdminProducts,
  fetchAdminStockMovements,
  fetchSparePartCategories,
  updateAdminProduct,
  updateAdminProductStatus,
} from '../services/partsService';
import { uploadWorkshopImage } from '../services/workshopService';

const DEFAULT_CATEGORIES = [
  'Engine Parts',
  'Electrical Parts',
  'Brake Parts',
  'Suspension Parts',
  'Body Parts',
  'Interior Accessories',
  'Exterior Accessories',
  'Car Care Products',
  'Batteries',
  'Tyres',
];

const emptyProductForm = {
  sku: '',
  name: '',
  category: 'Brake Parts',
  brand: 'AutoCare Workshop OEM',
  summary: '',
  description: '',
  price: '',
  stockQuantity: 10,
  active: true,
  imageUrl: '',
  universalFit: false,
  compatibleVehicles: [],
};

export default function AdminProductsTab({ onMessage }) {
  const [products, setProducts] = useState([]);
  const [categories, setCategories] = useState(DEFAULT_CATEGORIES);
  const [movements, setMovements] = useState([]);
  const [loading, setLoading] = useState(true);

  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(emptyProductForm);
  const [saving, setSaving] = useState(false);
  const [uploadingImg, setUploadingImg] = useState(false);

  const [stockDeltaInputs, setStockDeltaInputs] = useState({});

  const loadAll = useCallback(async () => {
    try {
      const [prodRes, moveRes, catList] = await Promise.all([
        fetchAdminProducts(),
        fetchAdminStockMovements(),
        fetchSparePartCategories().catch(() => DEFAULT_CATEGORIES),
      ]);
      setProducts(Array.isArray(prodRes.data) ? prodRes.data : []);
      setMovements(Array.isArray(moveRes.data) ? moveRes.data : []);
      if (catList.length > 0) setCategories(catList);
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to load workshop products.',
      });
    } finally {
      setLoading(false);
    }
  }, [onMessage]);

  useEffect(() => {
    let active = true;
    Promise.all([
      fetchAdminProducts(),
      fetchAdminStockMovements(),
      fetchSparePartCategories().catch(() => DEFAULT_CATEGORIES),
    ])
      .then(([prodRes, moveRes, catList]) => {
        if (!active) return;
        setProducts(Array.isArray(prodRes.data) ? prodRes.data : []);
        setMovements(Array.isArray(moveRes.data) ? moveRes.data : []);
        if (catList.length > 0) setCategories(catList);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const openCreateModal = () => {
    setEditingId(null);
    setForm({ ...emptyProductForm, category: categories[0] || 'Brake Parts' });
    setModalOpen(true);
  };

  const openEditModal = (prod) => {
    setEditingId(prod.id);
    setForm({
      sku: prod.sku || '',
      name: prod.name || '',
      category: prod.category || categories[0],
      brand: prod.brand || 'AutoCare Workshop OEM',
      summary: prod.summary || '',
      description: prod.description || '',
      price: prod.price ?? '',
      stockQuantity: prod.stockQuantity ?? 0,
      active: Boolean(prod.active),
      imageUrl: prod.imageUrl || '',
      universalFit: Boolean(prod.universalFit),
      compatibleVehicles: Array.isArray(prod.compatibleVehicles)
        ? prod.compatibleVehicles.map((v) => ({
            brand: v.brand || '',
            model: v.model || '',
            yearFrom: v.yearFrom || 2018,
            yearTo: v.yearTo || 2025,
            fuelType: v.fuelType || 'Petrol',
          }))
        : [],
    });
    setModalOpen(true);
  };

  const handleImageUpload = async (event) => {
    const file = event.target.files?.[0];
    if (!file) return;
    setUploadingImg(true);
    try {
      const res = await uploadWorkshopImage(file, 'products');
      setForm((p) => ({ ...p, imageUrl: res?.data?.url || '' }));
      onMessage?.({ type: 'success', text: 'Product image uploaded.' });
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Image upload failed.',
      });
    } finally {
      setUploadingImg(false);
    }
  };

  const addFitmentRow = () => {
    setForm((p) => ({
      ...p,
      compatibleVehicles: [
        ...p.compatibleVehicles,
        { brand: '', model: '', yearFrom: 2018, yearTo: 2025, fuelType: 'Petrol' },
      ],
    }));
  };

  const updateFitmentRow = (index, field, value) => {
    setForm((p) => ({
      ...p,
      compatibleVehicles: p.compatibleVehicles.map((row, i) =>
        i === index ? { ...row, [field]: value } : row,
      ),
    }));
  };

  const removeFitmentRow = (index) => {
    setForm((p) => ({
      ...p,
      compatibleVehicles: p.compatibleVehicles.filter((_, i) => i !== index),
    }));
  };

  const handleSaveProduct = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      const payload = {
        sku: form.sku,
        name: form.name,
        category: form.category,
        brand: form.brand,
        summary: form.summary,
        description: form.description,
        price: Number(form.price),
        stockQuantity: Number(form.stockQuantity),
        active: Boolean(form.active),
        imageUrl: form.imageUrl || null,
        universalFit: Boolean(form.universalFit),
        compatibleVehicles: form.compatibleVehicles
          .filter((v) => v.brand.trim() && v.model.trim())
          .map((v) => ({
            brand: v.brand.trim(),
            model: v.model.trim(),
            yearFrom: v.yearFrom ? Number(v.yearFrom) : null,
            yearTo: v.yearTo ? Number(v.yearTo) : null,
            fuelType: v.fuelType || 'Any',
          })),
      };

      if (editingId) {
        await updateAdminProduct(editingId, payload);
        onMessage?.({ type: 'success', text: 'Workshop spare part updated.' });
      } else {
        await createAdminProduct(payload);
        onMessage?.({ type: 'success', text: 'Workshop spare part created.' });
      }
      setModalOpen(false);
      await loadAll();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to save product.',
      });
    } finally {
      setSaving(false);
    }
  };

  const handleAdjustStock = async (prod) => {
    const rawDelta = stockDeltaInputs[prod.id];
    const delta = Number(rawDelta);
    if (!rawDelta || Number.isNaN(delta) || delta === 0) return;
    try {
      await adjustAdminProductStock(prod.id, {
        adjustment: delta,
        notes: 'Admin counter stock update',
      });
      setStockDeltaInputs((p) => ({ ...p, [prod.id]: '' }));
      onMessage?.({ type: 'success', text: `Updated stock for ${prod.name}.` });
      await loadAll();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to adjust stock.',
      });
    }
  };

  const handleToggleActive = async (prod) => {
    try {
      await updateAdminProductStatus(prod.id, !prod.active);
      onMessage?.({
        type: 'success',
        text: `${prod.name} ${!prod.active ? 'activated' : 'deactivated'}.`,
      });
      await loadAll();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Failed to update product status.',
      });
    }
  };

  const handleDeleteProduct = async (prod) => {
    try {
      await deleteAdminProduct(prod.id);
      onMessage?.({ type: 'success', text: `Deleted ${prod.name}.` });
      await loadAll();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text:
          err?.response?.data?.message ||
          'Cannot delete product; deactivate it instead.',
      });
    }
  };

  if (loading) {
    return <p className="py-8 text-center text-sm text-slate-500">Loading spare parts inventory...</p>;
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-lg font-bold text-slate-900">
            Workshop Spare Parts &amp; Inventory ({products.length})
          </h2>
          <p className="text-xs text-slate-500">
            Exclusively AutoCare-sold spare parts, verified vehicle fitments, pricing, and stock audit log.
          </p>
        </div>
        <button
          type="button"
          onClick={openCreateModal}
          className="inline-flex items-center gap-1.5 rounded-xl bg-orange-500 px-4 py-2.5 text-xs font-bold text-white hover:bg-orange-600"
        >
          <Plus className="h-4 w-4" /> Add Spare Part
        </button>
      </div>

      {products.length === 0 ? (
        <EmptyState
          title="No Spare Parts Stocked Yet"
          description="Add spare parts to publish them to the AutoCare Parts Store."
        />
      ) : (
        <div className="grid gap-4 md:grid-cols-2">
          {products.map((prod) => (
            <div
              key={prod.id}
              className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
            >
              <div className="flex items-start justify-between gap-3">
                <div className="flex items-start gap-3">
                  {prod.imageUrl ? (
                    <img
                      src={resolveMediaUrl(prod.imageUrl)}
                      alt={prod.name}
                      className="h-14 w-14 rounded-xl object-cover"
                    />
                  ) : (
                    <div className="flex h-14 w-14 items-center justify-center rounded-xl bg-slate-100 text-slate-400">
                      <Package className="h-6 w-6" />
                    </div>
                  )}
                  <div>
                    <p className="text-[11px] font-bold text-orange-600">
                      {prod.sku} &bull; {prod.category}
                    </p>
                    <h3 className="text-sm font-extrabold text-slate-900">{prod.name}</h3>
                    <p className="mt-0.5 text-xs text-slate-500">
                      ₹{Number(prod.price).toFixed(2)} &bull;{' '}
                      <strong className={prod.stockQuantity > 0 ? 'text-emerald-700' : 'text-red-600'}>
                        {prod.stockQuantity} in stock
                      </strong>{' '}
                      &bull; Fitments: {prod.compatibleVehicles?.length || 0}
                    </p>
                  </div>
                </div>
                <span
                  className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                    prod.active
                      ? 'bg-emerald-100 text-emerald-800'
                      : 'bg-slate-200 text-slate-700'
                  }`}
                >
                  {prod.active ? 'Active' : 'Inactive'}
                </span>
              </div>

              <div className="mt-4 flex flex-wrap items-center gap-2 border-t border-slate-100 pt-3 text-xs">
                <input
                  type="number"
                  placeholder="+/- qty"
                  value={stockDeltaInputs[prod.id] || ''}
                  onChange={(e) =>
                    setStockDeltaInputs((p) => ({ ...p, [prod.id]: e.target.value }))
                  }
                  className="w-20 rounded-lg border border-slate-300 px-2 py-1 text-xs"
                />
                <button
                  type="button"
                  onClick={() => handleAdjustStock(prod)}
                  className="rounded-lg bg-[#0A1128] px-2.5 py-1 font-semibold text-white hover:bg-orange-500"
                >
                  Update Stock
                </button>
                <button
                  type="button"
                  onClick={() => openEditModal(prod)}
                  className="inline-flex items-center gap-1 rounded-lg border border-slate-300 px-2.5 py-1 font-semibold text-slate-700"
                >
                  <Edit className="h-3 w-3" /> Edit
                </button>
                <button
                  type="button"
                  onClick={() => handleToggleActive(prod)}
                  className="rounded-lg border border-slate-300 px-2.5 py-1 font-semibold text-slate-700"
                >
                  {prod.active ? 'Deactivate' : 'Activate'}
                </button>
                <button
                  type="button"
                  onClick={() => handleDeleteProduct(prod)}
                  className="ml-auto inline-flex items-center gap-1 rounded-lg border border-red-200 px-2 py-1 font-semibold text-red-600 hover:bg-red-50"
                >
                  <Trash2 className="h-3 w-3" />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Stock Movement History */}
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
        <h3 className="flex items-center gap-2 text-base font-bold text-slate-900">
          <History className="h-4 w-4 text-orange-500" />
          Inventory Stock Movement Log (Latest {movements.length})
        </h3>
        {movements.length === 0 ? (
          <p className="mt-2 text-xs text-slate-500">No stock movements recorded yet.</p>
        ) : (
          <div className="mt-3 overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="border-b border-slate-200 text-slate-500 uppercase">
                <tr>
                  <th className="py-2">SKU</th>
                  <th className="py-2">Product</th>
                  <th className="py-2">Reason</th>
                  <th className="py-2 text-right">Change</th>
                  <th className="py-2 text-right">Stock</th>
                  <th className="py-2">Notes</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {movements.slice(0, 25).map((m) => (
                  <tr key={m.id}>
                    <td className="py-2 font-mono font-bold text-orange-600">{m.sku}</td>
                    <td className="py-2 font-semibold text-slate-900">{m.productName}</td>
                    <td className="py-2 text-slate-600">{m.reason}</td>
                    <td
                      className={`py-2 text-right font-bold ${
                        m.changeQuantity >= 0 ? 'text-emerald-700' : 'text-red-600'
                      }`}
                    >
                      {m.changeQuantity >= 0 ? `+${m.changeQuantity}` : m.changeQuantity}
                    </td>
                    <td className="py-2 text-right font-bold">
                      {m.previousStock} &rarr; {m.newStock}
                    </td>
                    <td className="py-2 text-slate-500">{m.notes}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Add / Edit Product Modal */}
      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center overflow-y-auto bg-black/60 p-4">
          <div className="my-8 w-full max-w-2xl rounded-2xl bg-white p-6 shadow-2xl">
            <div className="flex items-center justify-between border-b border-slate-100 pb-3">
              <h3 className="text-lg font-bold text-slate-900">
                {editingId ? 'Edit Workshop Spare Part' : 'Add New Workshop Spare Part'}
              </h3>
              <button
                type="button"
                onClick={() => setModalOpen(false)}
                className="rounded-lg p-1 text-slate-500 hover:bg-slate-100"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <form onSubmit={handleSaveProduct} className="mt-4 space-y-3 text-xs">
              <div className="grid gap-3 sm:grid-cols-3">
                <div>
                  <label className="font-semibold text-slate-700">SKU *</label>
                  <input
                    required
                    value={form.sku}
                    onChange={(e) => setForm((p) => ({ ...p, sku: e.target.value }))}
                    placeholder="AC-BRK-101"
                    className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2"
                  />
                </div>
                <div className="sm:col-span-2">
                  <label className="font-semibold text-slate-700">Product Name *</label>
                  <input
                    required
                    value={form.name}
                    onChange={(e) => setForm((p) => ({ ...p, name: e.target.value }))}
                    placeholder="Ceramic Front Brake Pad Set"
                    className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2"
                  />
                </div>
              </div>

              <div className="grid gap-3 sm:grid-cols-3">
                <div>
                  <label className="font-semibold text-slate-700">Category *</label>
                  <select
                    value={form.category}
                    onChange={(e) => setForm((p) => ({ ...p, category: e.target.value }))}
                    className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2"
                  >
                    {categories.map((c) => (
                      <option key={c} value={c}>
                        {c}
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="font-semibold text-slate-700">Price (₹) *</label>
                  <input
                    required
                    type="number"
                    step="0.01"
                    min="0.01"
                    value={form.price}
                    onChange={(e) => setForm((p) => ({ ...p, price: e.target.value }))}
                    className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2"
                  />
                </div>
                <div>
                  <label className="font-semibold text-slate-700">Stock Qty *</label>
                  <input
                    required
                    type="number"
                    min="0"
                    value={form.stockQuantity}
                    onChange={(e) => setForm((p) => ({ ...p, stockQuantity: e.target.value }))}
                    className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2"
                  />
                </div>
              </div>

              <div className="grid gap-3 sm:grid-cols-2">
                <div>
                  <label className="font-semibold text-slate-700">Brand</label>
                  <input
                    value={form.brand}
                    onChange={(e) => setForm((p) => ({ ...p, brand: e.target.value }))}
                    className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2"
                  />
                </div>
                <div>
                  <label className="font-semibold text-slate-700">Image Upload / URL</label>
                  <div className="mt-1 flex gap-2">
                    <input
                      value={form.imageUrl}
                      onChange={(e) => setForm((p) => ({ ...p, imageUrl: e.target.value }))}
                      placeholder="/uploads/products/..."
                      className="flex-1 rounded-lg border border-slate-300 px-2.5 py-2"
                    />
                    <label className="inline-flex cursor-pointer items-center gap-1 rounded-lg bg-slate-100 px-3 py-2 font-bold text-slate-700 hover:bg-slate-200">
                      <Upload className="h-3.5 w-3.5" />
                      {uploadingImg ? '...' : 'Upload'}
                      <input type="file" accept="image/*" className="hidden" onChange={handleImageUpload} />
                    </label>
                  </div>
                </div>
              </div>

              <div>
                <label className="font-semibold text-slate-700">Summary</label>
                <input
                  value={form.summary}
                  onChange={(e) => setForm((p) => ({ ...p, summary: e.target.value }))}
                  placeholder="Short storefront summary..."
                  className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2"
                />
              </div>

              <div>
                <label className="font-semibold text-slate-700">Full Description</label>
                <textarea
                  rows={2}
                  value={form.description}
                  onChange={(e) => setForm((p) => ({ ...p, description: e.target.value }))}
                  placeholder="Detailed fitment and material specifications..."
                  className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2"
                />
              </div>

              {/* Compatible Vehicles Fitment Builder */}
              <div className="rounded-xl border border-slate-200 bg-slate-50 p-3">
                <div className="flex items-center justify-between">
                  <span className="font-bold text-slate-800">
                    Verified Vehicle Fitments ({form.compatibleVehicles.length})
                  </span>
                  <button
                    type="button"
                    onClick={addFitmentRow}
                    className="inline-flex items-center gap-1 rounded-lg bg-white px-2.5 py-1 font-bold text-orange-600 ring-1 ring-slate-200"
                  >
                    <Plus className="h-3 w-3" /> Add Vehicle Fitment
                  </button>
                </div>
                <div className="mt-2 space-y-2">
                  {form.compatibleVehicles.map((row, idx) => (
                    <div key={`fit-edit-${idx}`} className="grid grid-cols-6 gap-1.5">
                      <input
                        placeholder="Brand"
                        value={row.brand}
                        onChange={(e) => updateFitmentRow(idx, 'brand', e.target.value)}
                        className="rounded border border-slate-300 bg-white px-2 py-1"
                      />
                      <input
                        placeholder="Model"
                        value={row.model}
                        onChange={(e) => updateFitmentRow(idx, 'model', e.target.value)}
                        className="rounded border border-slate-300 bg-white px-2 py-1"
                      />
                      <input
                        type="number"
                        placeholder="From"
                        value={row.yearFrom}
                        onChange={(e) => updateFitmentRow(idx, 'yearFrom', e.target.value)}
                        className="rounded border border-slate-300 bg-white px-2 py-1"
                      />
                      <input
                        type="number"
                        placeholder="To"
                        value={row.yearTo}
                        onChange={(e) => updateFitmentRow(idx, 'yearTo', e.target.value)}
                        className="rounded border border-slate-300 bg-white px-2 py-1"
                      />
                      <input
                        placeholder="Fuel"
                        value={row.fuelType}
                        onChange={(e) => updateFitmentRow(idx, 'fuelType', e.target.value)}
                        className="rounded border border-slate-300 bg-white px-2 py-1"
                      />
                      <button
                        type="button"
                        onClick={() => removeFitmentRow(idx)}
                        className="rounded border border-red-200 bg-white text-red-600"
                      >
                        Remove
                      </button>
                    </div>
                  ))}
                </div>
              </div>

              <div className="flex flex-wrap items-center justify-between gap-2 pt-2">
                <div className="flex items-center gap-4">
                  <label className="inline-flex items-center gap-1.5 font-semibold text-slate-700">
                    <input
                      type="checkbox"
                      checked={form.universalFit}
                      onChange={(e) => setForm((p) => ({ ...p, universalFit: e.target.checked }))}
                    />
                    Universal / General Care
                  </label>
                  <label className="inline-flex items-center gap-1.5 font-semibold text-slate-700">
                    <input
                      type="checkbox"
                      checked={form.active}
                      onChange={(e) => setForm((p) => ({ ...p, active: e.target.checked }))}
                    />
                    Active in Store
                  </label>
                </div>

                <div className="flex gap-2">
                  <button
                    type="button"
                    onClick={() => setModalOpen(false)}
                    className="rounded-xl border border-slate-300 px-4 py-2 font-semibold"
                  >
                    Cancel
                  </button>
                  <button
                    type="submit"
                    disabled={saving}
                    className="rounded-xl bg-orange-500 px-5 py-2 font-bold text-white"
                  >
                    {saving ? 'Saving...' : 'Save Spare Part'}
                  </button>
                </div>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
