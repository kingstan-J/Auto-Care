import { useEffect, useState } from 'react';
import { AlertTriangle, Camera, Loader2, ShieldAlert } from 'lucide-react';
import { EmptyState, LoadingState } from '../components/StateFeedback';
import { resolveMediaUrl } from '../services/apiClient';
import {
  analyzeVehicleDamagePhoto,
  fetchMyDamageAssessments,
} from '../services/advancedService';

export default function CustomerDamageCheckTab({ vehicles = [], onMessage }) {
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [file, setFile] = useState(null);
  const [vehicleId, setVehicleId] = useState('');
  const [notes, setNotes] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    let active = true;
    fetchMyDamageAssessments()
      .then((res) => {
        if (active) setItems(Array.isArray(res.data) ? res.data : []);
      })
      .catch(() => {})
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleAnalyze = async (e) => {
    e.preventDefault();
    if (!file) {
      onMessage?.({ type: 'error', text: 'Please select a vehicle exterior photo first.' });
      return;
    }
    setSubmitting(true);
    try {
      const res = await analyzeVehicleDamagePhoto(file, vehicleId, notes);
      if (res.data) {
        setItems((prev) => [res.data, ...prev]);
      }
      setFile(null);
      setNotes('');
      onMessage?.({
        type: 'success',
        text: 'Exterior photo assessment saved. Review findings and disclaimer below.',
      });
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to process vehicle photograph.',
      });
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) return <LoadingState message="Loading exterior damage photo checks..." />;

  return (
    <div className="space-y-6">
      <div className="rounded-2xl border border-amber-200 bg-amber-50 p-4 text-xs text-amber-950">
        <div className="flex items-start gap-2.5">
          <ShieldAlert className="mt-0.5 h-4 w-4 shrink-0 text-amber-700" />
          <div>
            <p className="font-bold">AI Visual Inspection Limitations &amp; Disclaimer</p>
            <p className="mt-0.5 leading-relaxed">
              Computer vision can only assist with visible exterior scratches, dents, or panel marks
              when a vision provider is configured. Photographs cannot detect hidden mechanical,
              structural, electrical, or internal issues, and AutoCare never generates guaranteed
              repair cost quotes from photographs.
            </p>
          </div>
        </div>
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <form
          onSubmit={handleAnalyze}
          className="space-y-4 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm"
        >
          <div className="flex items-center gap-2">
            <Camera className="h-5 w-5 text-orange-500" />
            <h2 className="text-lg font-bold text-slate-900">Upload Exterior Vehicle Photo</h2>
          </div>

          <div>
            <label className="text-xs font-semibold text-slate-700">Vehicle (Optional)</label>
            <select
              value={vehicleId}
              onChange={(e) => setVehicleId(e.target.value)}
              className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-xs"
            >
              <option value="">Select vehicle (optional)</option>
              {vehicles.map((v) => (
                <option key={v.id} value={v.id}>
                  {v.manufacturingYear} {v.brand} {v.model} ({v.registrationNumber})
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="text-xs font-semibold text-slate-700">
              Exterior Photograph (JPG, PNG, WebP, max 5 MB) *
            </label>
            <input
              required
              type="file"
              accept="image/jpeg,image/png,image/webp"
              onChange={(e) => setFile(e.target.files?.[0] || null)}
              className="mt-1 w-full rounded-xl border border-slate-300 bg-slate-50 p-2 text-xs"
            />
          </div>

          <div>
            <label className="text-xs font-semibold text-slate-700">Notes (Optional)</label>
            <textarea
              rows={2}
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              placeholder="e.g., Rear bumper parking scrape..."
              className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-xs"
            />
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#0A1128] py-2.5 text-sm font-bold text-white hover:bg-orange-500 disabled:opacity-60"
          >
            {submitting && <Loader2 className="h-4 w-4 animate-spin" />}
            Run Visual Damage Check
          </button>
        </form>

        <div className="space-y-3">
          <h2 className="text-lg font-bold text-slate-900">
            Assessment History ({items.length})
          </h2>
          {items.length === 0 ? (
            <EmptyState
              title="No Photo Assessments Yet"
              description="Upload an exterior vehicle photo to log a visual surface check."
            />
          ) : (
            items.map((item) => (
              <div
                key={item.id}
                className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
              >
                <div className="flex flex-wrap items-start justify-between gap-2">
                  <div>
                    <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-[11px] font-bold text-slate-800">
                      {item.analysisStatus}
                    </span>
                    <span className="ml-2 text-xs text-slate-500">{item.providerName}</span>
                    {item.vehicleSummary && (
                      <p className="mt-1 text-sm font-bold text-slate-900">{item.vehicleSummary}</p>
                    )}
                  </div>
                  {item.imageUrl && (
                    <img
                      src={resolveMediaUrl(item.imageUrl)}
                      alt="Uploaded vehicle exterior"
                      className="h-16 w-24 rounded-lg border border-slate-200 object-cover"
                    />
                  )}
                </div>

                <p className="mt-2 text-xs text-slate-700">{item.summary}</p>

                {Array.isArray(item.detectedAreas) && item.detectedAreas.length > 0 && (
                  <div className="mt-3 space-y-1.5">
                    {item.detectedAreas.map((area, idx) => (
                      <div
                        key={`${item.id}-area-${idx}`}
                        className="flex flex-wrap items-center justify-between gap-2 rounded-lg bg-orange-50 px-3 py-2 text-xs"
                      >
                        <div>
                          <span className="font-bold text-orange-900">
                            {area.damageType} • {area.panelLocation}
                          </span>
                          <p className="text-slate-700">{area.description}</p>
                        </div>
                        <span className="rounded-md bg-white px-2 py-0.5 font-mono text-[11px] font-bold text-slate-800">
                          {area.severity} ({area.confidencePercent}%)
                        </span>
                      </div>
                    ))}
                  </div>
                )}

                <p className="mt-3 flex items-start gap-1.5 border-t border-slate-100 pt-2 text-[11px] text-slate-500">
                  <AlertTriangle className="mt-0.5 h-3.5 w-3.5 shrink-0 text-amber-600" />
                  <span>{item.disclaimer}</span>
                </p>
              </div>
            ))
          )}
        </div>
      </div>
    </div>
  );
}
