import { useCallback, useEffect, useState } from 'react';
import { ExternalLink, MapPin, Navigation } from 'lucide-react';
import { EmptyState, LoadingState } from '../components/StateFeedback';
import { fetchAdminRoadsideRequests, updateAdminRoadsideStatus } from '../services/workshopService';

export default function AdminRoadsideTab({ onMessage }) {
  const [requests, setRequests] = useState([]);
  const [loading, setLoading] = useState(true);
  const [notes, setNotes] = useState({});
  const [busyId, setBusyId] = useState(null);

  const loadRequests = useCallback(async () => {
    try {
      const res = await fetchAdminRoadsideRequests();
      setRequests(Array.isArray(res.data) ? res.data : []);
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to load roadside assistance requests.',
      });
    } finally {
      setLoading(false);
    }
  }, [onMessage]);

  useEffect(() => {
    let active = true;
    fetchAdminRoadsideRequests()
      .then((res) => {
        if (active) setRequests(Array.isArray(res.data) ? res.data : []);
      })
      .catch((err) => {
        if (active) {
          onMessage?.({
            type: 'error',
            text: err?.response?.data?.message || 'Unable to load roadside assistance requests.',
          });
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [onMessage]);

  const handleStatusChange = async (reqId, nextStatus) => {
    setBusyId(reqId);
    try {
      await updateAdminRoadsideStatus(reqId, {
        status: nextStatus,
        assignedNote: notes[reqId] ?? undefined,
      });
      onMessage?.({ type: 'success', text: `Roadside request marked ${nextStatus}.` });
      await loadRequests();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to update roadside request.',
      });
    } finally {
      setBusyId(null);
    }
  };

  if (loading) return <LoadingState message="Loading roadside assistance dispatch queue..." />;

  return (
    <div className="space-y-4">
      <div>
        <h2 className="text-lg font-bold text-slate-900">
          Roadside Assistance &amp; Location Pins ({requests.length})
        </h2>
        <p className="text-xs text-slate-500">
          Open shared customer Google Maps coordinates and dispatch recovery technicians.
        </p>
      </div>

      {requests.length === 0 ? (
        <EmptyState
          title="No Roadside Assistance Requests"
          description="Customer emergency location pins submitted from the portal will appear here."
        />
      ) : (
        <div className="space-y-3">
          {requests.map((item) => (
            <div
              key={item.id}
              className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
            >
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <div className="flex items-center gap-2">
                    <span className="font-mono text-xs font-bold text-slate-700">
                      {item.requestNumber}
                    </span>
                    <span className="rounded-full bg-orange-100 px-2.5 py-0.5 text-[11px] font-bold text-orange-800">
                      {item.status}
                    </span>
                    <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-[11px] font-bold text-slate-700">
                      {(item.breakdownCategory || 'OTHER').replace(/_/g, ' ')}
                    </span>
                  </div>
                  <p className="mt-1 text-sm font-bold text-slate-900">
                    {item.customerName} &bull; {item.contactNumber || item.customerPhone}
                  </p>
                  {item.vehicleSummary && (
                    <p className="text-xs font-semibold text-slate-600">
                      {item.vehicleSummary} ({item.registrationNumber})
                    </p>
                  )}
                  <p className="mt-1 text-xs text-slate-700">{item.issueDescription}</p>
                  <p className="mt-1 inline-flex items-center gap-1 text-xs text-slate-500">
                    <MapPin className="h-3.5 w-3.5 text-orange-500" />
                    {item.locationLabel} ({Number(item.latitude).toFixed(4)},{' '}
                    {Number(item.longitude).toFixed(4)})
                  </p>
                </div>

                <a
                  href={item.googleMapsUrl}
                  target="_blank"
                  rel="noreferrer"
                  className="inline-flex items-center gap-1.5 rounded-xl bg-[#0A1128] px-3.5 py-2 text-xs font-bold text-white hover:bg-orange-500"
                >
                  <Navigation className="h-3.5 w-3.5" />
                  Open in Google Maps
                  <ExternalLink className="h-3 w-3" />
                </a>
              </div>

              <div className="mt-4 flex flex-wrap items-center gap-2 border-t border-slate-100 pt-3">
                <input
                  type="text"
                  value={notes[item.id] ?? item.assignedNote ?? ''}
                  onChange={(e) => setNotes((p) => ({ ...p, [item.id]: e.target.value }))}
                  placeholder="Dispatch note / ETA / recovery unit..."
                  className="min-w-[220px] flex-1 rounded-lg border border-slate-300 px-3 py-1.5 text-xs"
                />
                {['DISPATCHED', 'EN_ROUTE', 'RESOLVED'].map((st) => (
                  <button
                    key={st}
                    type="button"
                    disabled={busyId === item.id || item.status === st}
                    onClick={() => handleStatusChange(item.id, st)}
                    className="rounded-lg border border-slate-300 bg-slate-50 px-3 py-1.5 text-xs font-bold text-slate-800 hover:bg-orange-500 hover:text-white disabled:opacity-40"
                  >
                    Mark {st.replace('_', ' ')}
                  </button>
                ))}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
