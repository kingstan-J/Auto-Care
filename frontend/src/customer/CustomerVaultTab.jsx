import { useEffect, useState } from 'react';
import { Download, FileKey2, Lock, Trash2, Upload } from 'lucide-react';
import { EmptyState, LoadingState } from '../components/StateFeedback';
import {
  deleteVehicleDocument,
  downloadVehicleDocumentBlob,
  fetchMyVehicleDocuments,
  uploadVehicleDocument,
} from '../services/advancedService';

const DOC_CATEGORIES = [
  { value: 'REGISTRATION_CERTIFICATE', label: 'Registration Certificate (RC)' },
  { value: 'INSURANCE', label: 'Insurance Policy' },
  { value: 'POLLUTION_CERTIFICATE', label: 'Pollution Certificate (PUC)' },
  { value: 'WARRANTY', label: 'Warranty Document' },
  { value: 'SERVICE_RECEIPT', label: 'Service Receipt' },
  { value: 'OTHER', label: 'Other Vehicle Document' },
];

export default function CustomerVaultTab({ vehicles = [], onMessage }) {
  const [docs, setDocs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [uploading, setUploading] = useState(false);
  const [file, setFile] = useState(null);
  const [form, setForm] = useState({
    vehicleId: vehicles[0]?.id || '',
    category: 'INSURANCE',
    title: '',
    documentNumber: '',
    issuerName: '',
    expiryDate: '',
  });

  const reloadDocs = async () => {
    const res = await fetchMyVehicleDocuments();
    setDocs(Array.isArray(res.data) ? res.data : []);
  };

  useEffect(() => {
    let active = true;
    fetchMyVehicleDocuments()
      .then((res) => {
        if (active) setDocs(Array.isArray(res.data) ? res.data : []);
      })
      .catch(() => {})
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleUpload = async (e) => {
    e.preventDefault();
    const targetVeh = form.vehicleId || vehicles[0]?.id;
    if (!targetVeh || !file) {
      onMessage?.({ type: 'error', text: 'Select a vehicle and document file (PDF/image).' });
      return;
    }
    setUploading(true);
    try {
      const fd = new FormData();
      fd.append('file', file);
      fd.append('vehicleId', targetVeh);
      fd.append('category', form.category);
      if (form.title.trim()) fd.append('title', form.title.trim());
      if (form.documentNumber.trim()) fd.append('documentNumber', form.documentNumber.trim());
      if (form.issuerName.trim()) fd.append('issuerName', form.issuerName.trim());
      if (form.expiryDate) fd.append('expiryDate', form.expiryDate);

      await uploadVehicleDocument(fd);
      setFile(null);
      setForm((p) => ({ ...p, title: '', documentNumber: '', issuerName: '', expiryDate: '' }));
      onMessage?.({ type: 'success', text: 'Document saved in your authorized private vault.' });
      await reloadDocs();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to upload vehicle document.',
      });
    } finally {
      setUploading(false);
    }
  };

  const handleDownload = async (doc) => {
    try {
      const blob = await downloadVehicleDocumentBlob(doc.id);
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = doc.originalFilename || `${doc.title || 'document'}`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      URL.revokeObjectURL(url);
    } catch {
      onMessage?.({ type: 'error', text: 'Unable to download private document.' });
    }
  };

  const handleDelete = async (id) => {
    try {
      await deleteVehicleDocument(id);
      await reloadDocs();
    } catch {
      // ignore
    }
  };

  if (loading) return <LoadingState message="Loading encrypted access vehicle vault..." />;

  return (
    <div className="grid gap-6 lg:grid-cols-2">
      <form
        onSubmit={handleUpload}
        className="space-y-4 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm"
      >
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2">
            <FileKey2 className="h-5 w-5 text-orange-500" />
            <h2 className="text-lg font-bold text-slate-900">Vehicle Document Vault</h2>
          </div>
          <span className="inline-flex items-center gap-1 rounded-full bg-slate-100 px-2.5 py-0.5 text-[11px] font-bold text-slate-700">
            <Lock className="h-3 w-3" /> Owner-Only Access
          </span>
        </div>

        <div className="grid gap-3 sm:grid-cols-2">
          <select
            value={form.vehicleId || vehicles[0]?.id || ''}
            onChange={(e) => setForm((p) => ({ ...p, vehicleId: e.target.value }))}
            className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
          >
            {vehicles.length === 0 ? (
              <option value="">No vehicles</option>
            ) : (
              vehicles.map((v) => (
                <option key={v.id} value={v.id}>
                  {v.brand} {v.model} ({v.registrationNumber})
                </option>
              ))
            )}
          </select>
          <select
            value={form.category}
            onChange={(e) => setForm((p) => ({ ...p, category: e.target.value }))}
            className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
          >
            {DOC_CATEGORIES.map((c) => (
              <option key={c.value} value={c.value}>
                {c.label}
              </option>
            ))}
          </select>
          <input
            placeholder="Title (e.g. Comprehensive Policy 2026)"
            value={form.title}
            onChange={(e) => setForm((p) => ({ ...p, title: e.target.value }))}
            className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
          />
          <input
            placeholder="Document / Policy Number"
            value={form.documentNumber}
            onChange={(e) => setForm((p) => ({ ...p, documentNumber: e.target.value }))}
            className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
          />
          <input
            placeholder="Issuer (e.g. State DMV / Insurer)"
            value={form.issuerName}
            onChange={(e) => setForm((p) => ({ ...p, issuerName: e.target.value }))}
            className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
          />
          <div>
            <input
              type="date"
              value={form.expiryDate}
              onChange={(e) => setForm((p) => ({ ...p, expiryDate: e.target.value }))}
              className="w-full rounded-xl border border-slate-300 px-3 py-2 text-xs"
              aria-label="Expiry Date"
            />
          </div>
        </div>

        <div>
          <label className="text-xs font-semibold text-slate-700">
            Document File (PDF, JPG, PNG, WebP, max 8 MB) *
          </label>
          <input
            required
            type="file"
            accept="application/pdf,image/jpeg,image/png,image/webp"
            onChange={(e) => setFile(e.target.files?.[0] || null)}
            className="mt-1 w-full rounded-xl border border-slate-300 bg-slate-50 p-2 text-xs"
          />
        </div>

        <button
          type="submit"
          disabled={uploading}
          className="inline-flex w-full items-center justify-center gap-1.5 rounded-xl bg-[#0A1128] py-2.5 text-sm font-bold text-white hover:bg-orange-500 disabled:opacity-60"
        >
          <Upload className="h-4 w-4" />
          {uploading ? 'Storing Securely...' : 'Upload to Private Vault'}
        </button>
      </form>

      <div className="space-y-3">
        <h2 className="text-lg font-bold text-slate-900">Stored Documents ({docs.length})</h2>
        {docs.length === 0 ? (
          <EmptyState
            title="Vault Is Empty"
            description="Store your Registration Certificate (RC), Insurance, and Pollution Certificate with expiry alerts."
          />
        ) : (
          docs.map((doc) => (
            <div
              key={doc.id}
              className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
            >
              <div className="flex flex-wrap items-start justify-between gap-2">
                <div>
                  <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-[10px] font-bold text-slate-700">
                    {doc.category.replace(/_/g, ' ')}
                  </span>
                  {doc.expiryStatus !== 'NO_EXPIRY' && (
                    <span
                      className={`ml-2 rounded-full px-2.5 py-0.5 text-[10px] font-bold ${
                        doc.expiryStatus === 'EXPIRED'
                          ? 'bg-red-100 text-red-800'
                          : doc.expiryStatus === 'EXPIRING_SOON'
                            ? 'bg-amber-100 text-amber-800'
                            : 'bg-emerald-100 text-emerald-800'
                      }`}
                    >
                      {doc.expiryStatus} ({doc.expiryDate})
                    </span>
                  )}
                  <h3 className="mt-1.5 text-sm font-bold text-slate-900">{doc.title}</h3>
                  <p className="text-xs text-slate-500">
                    {doc.vehicleSummary} &bull; {doc.originalFilename}
                  </p>
                </div>

                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    onClick={() => handleDownload(doc)}
                    className="inline-flex items-center gap-1 rounded-xl border border-slate-300 px-3 py-1.5 text-xs font-bold text-slate-800 hover:bg-slate-50"
                  >
                    <Download className="h-3.5 w-3.5" /> Download
                  </button>
                  <button
                    type="button"
                    onClick={() => handleDelete(doc.id)}
                    className="rounded-lg p-1.5 text-slate-400 hover:bg-red-50 hover:text-red-600"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </div>
            </div>
          ))
        )}
      </div>
    </div>
  );
}
