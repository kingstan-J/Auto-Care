import { useCallback, useEffect, useState } from 'react';
import { CheckCircle2, ClipboardCheck, ImagePlus, Save } from 'lucide-react';
import { EmptyState } from '../components/StateFeedback';
import { resolveMediaUrl } from '../services/apiClient';
import {
  completeMechanicInspection,
  fetchMechanicInspections,
  saveMechanicInspectionFindings,
} from '../services/usedCarService';
import { uploadWorkshopImage } from '../services/workshopService';

const RATINGS = ['GOOD', 'FAIR', 'ATTENTION_NEEDED', 'POOR', 'NOT_INSPECTED'];

function initDraft(insp) {
  return {
    categoryFindings: (insp.categoryFindings || []).map((f) => ({
      category: f.categoryLabel,
      conditionRating: f.conditionRating || 'NOT_INSPECTED',
      observations: f.observations || '',
    })),
    inspectionPhotos: insp.inspectionPhotos || [],
    mechanicRemarks: insp.mechanicRemarks || '',
  };
}

export default function MechanicInspectionsPanel({ onMessage }) {
  const [inspections, setInspections] = useState([]);
  const [drafts, setDrafts] = useState({});
  const [loading, setLoading] = useState(true);
  const [uploadingFor, setUploadingFor] = useState(null);

  const loadInspections = useCallback(async () => {
    try {
      const res = await fetchMechanicInspections();
      const list = Array.isArray(res.data) ? res.data : [];
      setInspections(list);
      const nextDrafts = {};
      list.forEach((insp) => {
        nextDrafts[insp.id] = initDraft(insp);
      });
      setDrafts(nextDrafts);
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to load assigned inspections.',
      });
    } finally {
      setLoading(false);
    }
  }, [onMessage]);

  useEffect(() => {
    let active = true;
    fetchMechanicInspections()
      .then((res) => {
        if (!active) return;
        const list = Array.isArray(res.data) ? res.data : [];
        setInspections(list);
        const nextDrafts = {};
        list.forEach((insp) => {
          nextDrafts[insp.id] = initDraft(insp);
        });
        setDrafts(nextDrafts);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const updateCategoryField = (inspId, idx, field, value) => {
    setDrafts((prev) => {
      const cur = prev[inspId];
      if (!cur) return prev;
      const updatedCats = cur.categoryFindings.map((cat, i) =>
        i === idx ? { ...cat, [field]: value } : cat,
      );
      return { ...prev, [inspId]: { ...cur, categoryFindings: updatedCats } };
    });
  };

  const handleUploadPhoto = async (inspId, event) => {
    const file = event.target.files?.[0];
    if (!file) return;
    setUploadingFor(inspId);
    try {
      const res = await uploadWorkshopImage(file, 'inspections');
      if (res?.data?.url) {
        setDrafts((prev) => {
          const cur = prev[inspId];
          return {
            ...prev,
            [inspId]: { ...cur, inspectionPhotos: [...(cur.inspectionPhotos || []), res.data.url] },
          };
        });
      }
      onMessage?.({ type: 'success', text: 'Inspection photo uploaded.' });
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to upload inspection photo.',
      });
    } finally {
      setUploadingFor(null);
      event.target.value = '';
    }
  };

  const handleSave = async (inspId, complete = false) => {
    const draft = drafts[inspId];
    if (!draft) return;
    try {
      if (complete) {
        await completeMechanicInspection(inspId, draft);
        onMessage?.({
          type: 'success',
          text: 'Vehicle inspection marked COMPLETED and sent for admin review.',
        });
      } else {
        await saveMechanicInspectionFindings(inspId, draft);
        onMessage?.({ type: 'success', text: 'Inspection observations saved.' });
      }
      await loadInspections();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to update inspection findings.',
      });
    }
  };

  if (loading) {
    return <p className="py-8 text-center text-sm text-slate-500">Loading assigned inspections...</p>;
  }

  if (inspections.length === 0) {
    return (
      <EmptyState
        title="No Vehicle Inspections Assigned"
        description="Used-car pre-purchase inspections assigned to you by the workshop administrator will appear here."
      />
    );
  }

  return (
    <div className="space-y-4">
      {inspections.map((insp) => {
        const draft = drafts[insp.id] || initDraft(insp);
        const locked =
          insp.status === 'COMPLETED_BY_MECHANIC' ||
          insp.status === 'PUBLISHED' ||
          insp.status === 'CANCELLED';

        return (
          <div key={insp.id} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
            <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-100 pb-3">
              <div>
                <div className="flex items-center gap-2">
                  <ClipboardCheck className="h-4 w-4 text-orange-500" />
                  <span className="font-extrabold text-[#0A1128]">{insp.inspectionNumber}</span>
                  <span className="rounded-full bg-orange-100 px-2.5 py-0.5 text-xs font-bold text-orange-800">
                    {insp.status}
                  </span>
                </div>
                <p className="mt-1 text-sm font-bold text-slate-900">
                  {insp.manufacturingYear} {insp.brand} {insp.model} ({insp.registrationMasked})
                </p>
              </div>
              <label
                className={`inline-flex cursor-pointer items-center gap-1 rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-semibold ${
                  locked ? 'pointer-events-none opacity-50' : ''
                }`}
              >
                <ImagePlus className="h-3.5 w-3.5 text-orange-500" />
                {uploadingFor === insp.id ? 'Uploading...' : 'Add Inspection Photo'}
                <input
                  type="file"
                  accept="image/*"
                  disabled={locked}
                  className="hidden"
                  onChange={(e) => handleUploadPhoto(insp.id, e)}
                />
              </label>
            </div>

            <div className="mt-4 grid gap-3 sm:grid-cols-3">
              {draft.categoryFindings.map((cat, idx) => (
                <div key={cat.category} className="rounded-xl border border-slate-200 bg-slate-50 p-3 text-xs">
                  <label className="font-bold text-slate-900">{cat.category}</label>
                  <select
                    disabled={locked}
                    value={cat.conditionRating}
                    onChange={(e) =>
                      updateCategoryField(insp.id, idx, 'conditionRating', e.target.value)
                    }
                    className="mt-1.5 w-full rounded-lg border border-slate-300 bg-white px-2 py-1"
                  >
                    {RATINGS.map((r) => (
                      <option key={r} value={r}>
                        {r}
                      </option>
                    ))}
                  </select>
                  <textarea
                    disabled={locked}
                    rows={2}
                    placeholder="Verified observations..."
                    value={cat.observations}
                    onChange={(e) =>
                      updateCategoryField(insp.id, idx, 'observations', e.target.value)
                    }
                    className="mt-1.5 w-full rounded-lg border border-slate-300 bg-white p-1.5"
                  />
                </div>
              ))}
            </div>

            {draft.inspectionPhotos?.length > 0 && (
              <div className="mt-3 flex flex-wrap gap-2">
                {draft.inspectionPhotos.map((u, idx) => (
                  <img
                    key={`mi-${idx}`}
                    src={resolveMediaUrl(u)}
                    alt="Inspection"
                    className="h-14 w-20 rounded object-cover"
                  />
                ))}
              </div>
            )}

            <div className="mt-3 text-xs">
              <label className="font-bold text-slate-700">Overall Mechanic Remarks</label>
              <textarea
                disabled={locked}
                rows={2}
                value={draft.mechanicRemarks}
                onChange={(e) =>
                  setDrafts((p) => ({
                    ...p,
                    [insp.id]: { ...draft, mechanicRemarks: e.target.value },
                  }))
                }
                placeholder="Summary of mechanical findings (no automatic perfection claim)..."
                className="mt-1 w-full rounded-xl border border-slate-300 p-2.5"
              />
            </div>

            {!locked && (
              <div className="mt-3 flex flex-wrap justify-end gap-2">
                <button
                  type="button"
                  onClick={() => handleSave(insp.id, false)}
                  className="inline-flex items-center gap-1 rounded-xl border border-slate-300 px-4 py-2 text-xs font-bold text-slate-800 hover:bg-slate-50"
                >
                  <Save className="h-3.5 w-3.5" /> Save Draft Observations
                </button>
                <button
                  type="button"
                  onClick={() => handleSave(insp.id, true)}
                  className="inline-flex items-center gap-1 rounded-xl bg-emerald-600 px-4 py-2 text-xs font-bold text-white hover:bg-emerald-700"
                >
                  <CheckCircle2 className="h-3.5 w-3.5" /> Mark Inspection Completed
                </button>
              </div>
            )}
          </div>
        );
      })}
    </div>
  );
}
