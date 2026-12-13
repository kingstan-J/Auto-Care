import { useCallback, useEffect, useState } from 'react';
import { CheckCircle2, ClipboardCheck, UserCheck } from 'lucide-react';
import { EmptyState } from '../components/StateFeedback';
import { resolveMediaUrl } from '../services/apiClient';
import {
  assignAdminInspectionMechanic,
  fetchAdminInspections,
  publishAdminInspection,
} from '../services/usedCarService';

export default function AdminInspectionsTab({ mechanics, onMessage }) {
  const [inspections, setInspections] = useState([]);
  const [loading, setLoading] = useState(true);
  const [mechSelections, setMechSelections] = useState({});
  const [reviewNotes, setReviewNotes] = useState({});

  const activeMechanics = mechanics.filter((m) => m.active);

  const loadInspections = useCallback(async () => {
    try {
      const res = await fetchAdminInspections();
      setInspections(Array.isArray(res.data) ? res.data : []);
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to load vehicle inspections.',
      });
    } finally {
      setLoading(false);
    }
  }, [onMessage]);

  useEffect(() => {
    let active = true;
    fetchAdminInspections()
      .then((res) => {
        if (active) setInspections(Array.isArray(res.data) ? res.data : []);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleAssign = async (inspId) => {
    const mechanicId = mechSelections[inspId];
    if (!mechanicId) {
      onMessage?.({ type: 'error', text: 'Select an active mechanic first.' });
      return;
    }
    try {
      await assignAdminInspectionMechanic(inspId, mechanicId);
      onMessage?.({ type: 'success', text: 'Mechanic assigned to vehicle inspection.' });
      await loadInspections();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to assign mechanic.',
      });
    }
  };

  const handlePublish = async (insp) => {
    try {
      await publishAdminInspection(insp.id, reviewNotes[insp.id] || '');
      onMessage?.({
        type: 'success',
        text: `Inspection report ${insp.inspectionNumber} published.`,
      });
      await loadInspections();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to publish inspection report.',
      });
    }
  };

  if (loading) {
    return <p className="py-8 text-center text-sm text-slate-500">Loading vehicle inspections...</p>;
  }

  return (
    <div className="space-y-4">
      <div>
        <h2 className="text-lg font-bold text-slate-900">
          Workshop Pre-Purchase &amp; Vehicle Inspections ({inspections.length})
        </h2>
        <p className="text-xs text-slate-500">
          Assign specialist mechanics to inspect customer vehicles and publish verified 9-category reports.
        </p>
      </div>

      {inspections.length === 0 ? (
        <EmptyState
          title="No Inspection Requests Yet"
          description="Used-car inspection requests submitted by buyers or sellers will appear here."
        />
      ) : (
        <div className="space-y-4">
          {inspections.map((insp) => (
            <div
              key={insp.id}
              className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
            >
              <div className="flex flex-wrap items-start justify-between gap-3 border-b border-slate-100 pb-3">
                <div>
                  <div className="flex items-center gap-2">
                    <ClipboardCheck className="h-4 w-4 text-orange-500" />
                    <span className="font-extrabold text-[#0A1128]">
                      {insp.inspectionNumber}
                    </span>
                    <span className="rounded-full bg-orange-100 px-2.5 py-0.5 text-xs font-bold text-orange-800">
                      {insp.status}
                    </span>
                  </div>
                  <p className="mt-1 text-sm font-bold text-slate-900">
                    {insp.manufacturingYear} {insp.brand} {insp.model} ({insp.registrationMasked})
                  </p>
                  <p className="text-xs text-slate-500">
                    Requested by: {insp.requesterName} &bull; Mechanic:{' '}
                    <strong>{insp.assignedMechanicName || 'Unassigned'}</strong>
                  </p>
                  {insp.requestNotes && (
                    <p className="mt-1 text-xs text-slate-600">Notes: {insp.requestNotes}</p>
                  )}
                </div>

                {(insp.status === 'REQUESTED' || insp.status === 'ASSIGNED') && (
                  <div className="flex flex-wrap items-center gap-2">
                    <select
                      value={mechSelections[insp.id] || insp.assignedMechanicId || ''}
                      onChange={(e) =>
                        setMechSelections((p) => ({ ...p, [insp.id]: e.target.value }))
                      }
                      className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs"
                    >
                      <option value="">Choose mechanic...</option>
                      {activeMechanics.map((m) => (
                        <option key={m.userId} value={m.userId}>
                          {m.fullName} ({m.department})
                        </option>
                      ))}
                    </select>
                    <button
                      type="button"
                      onClick={() => handleAssign(insp.id)}
                      className="inline-flex items-center gap-1 rounded-lg bg-orange-500 px-3 py-1.5 text-xs font-bold text-white hover:bg-orange-600"
                    >
                      <UserCheck className="h-3.5 w-3.5" /> Assign
                    </button>
                  </div>
                )}
              </div>

              {(insp.status === 'COMPLETED_BY_MECHANIC' || insp.status === 'PUBLISHED') && (
                <div className="mt-4 space-y-3 text-xs">
                  <div className="grid gap-2 sm:grid-cols-3">
                    {(insp.categoryFindings || []).map((f) => (
                      <div key={f.categoryLabel} className="rounded-lg border border-slate-200 bg-slate-50 p-2.5">
                        <div className="flex justify-between font-bold text-slate-900">
                          <span>{f.categoryLabel}</span>
                          <span className="text-orange-700">{f.conditionRating}</span>
                        </div>
                        {f.observations && <p className="mt-1 text-slate-600">{f.observations}</p>}
                      </div>
                    ))}
                  </div>

                  {insp.mechanicRemarks && (
                    <p className="text-slate-700">
                      <strong>Mechanic Remarks:</strong> {insp.mechanicRemarks}
                    </p>
                  )}

                  {insp.inspectionPhotos?.length > 0 && (
                    <div className="flex flex-wrap gap-2">
                      {insp.inspectionPhotos.map((url, idx) => (
                        <img
                          key={`ad-insp-${idx}`}
                          src={resolveMediaUrl(url)}
                          alt="Inspection evidence"
                          className="h-14 w-20 rounded object-cover"
                        />
                      ))}
                    </div>
                  )}

                  {insp.status === 'COMPLETED_BY_MECHANIC' && (
                    <div className="flex flex-wrap gap-2 border-t border-slate-100 pt-3">
                      <input
                        type="text"
                        placeholder="Admin review notes (optional)..."
                        value={reviewNotes[insp.id] || ''}
                        onChange={(e) =>
                          setReviewNotes((p) => ({ ...p, [insp.id]: e.target.value }))
                        }
                        className="flex-1 rounded-lg border border-slate-300 px-3 py-1.5"
                      />
                      <button
                        type="button"
                        onClick={() => handlePublish(insp)}
                        className="inline-flex items-center gap-1 rounded-lg bg-emerald-600 px-4 py-1.5 font-bold text-white hover:bg-emerald-700"
                      >
                        <CheckCircle2 className="h-3.5 w-3.5" /> Review &amp; Publish Report
                      </button>
                    </div>
                  )}
                </div>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
