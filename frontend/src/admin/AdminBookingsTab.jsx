import { useCallback, useEffect, useState } from 'react';
import {
  CalendarClock,
  Car,
  Check,
  ClipboardPlus,
  X,
  XCircle,
} from 'lucide-react';
import { EmptyState } from '../components/StateFeedback';
import {
  confirmAdminBooking,
  createJobCardFromBooking,
  fetchAdminBookings,
  receiveAdminVehicle,
  rejectAdminBooking,
  rescheduleAdminBooking,
} from '../services/workshopService';

const BOOKING_STATUSES = [
  'All',
  'PENDING',
  'CONFIRMED',
  'VEHICLE_RECEIVED',
  'IN_PROGRESS',
  'READY_FOR_DELIVERY',
  'COMPLETED',
  'CANCELLED',
];

const STATUS_BADGE = {
  PENDING: 'bg-amber-100 text-amber-800',
  CONFIRMED: 'bg-blue-100 text-blue-800',
  VEHICLE_RECEIVED: 'bg-indigo-100 text-indigo-800',
  IN_PROGRESS: 'bg-orange-100 text-orange-800',
  READY_FOR_DELIVERY: 'bg-teal-100 text-teal-800',
  COMPLETED: 'bg-emerald-100 text-emerald-800',
  CANCELLED: 'bg-red-100 text-red-800',
};

export default function AdminBookingsTab({ onMessage, onJobCardCreated }) {
  const [bookings, setBookings] = useState([]);
  const [statusFilter, setStatusFilter] = useState('All');
  const [loading, setLoading] = useState(true);

  const [rejectTarget, setRejectTarget] = useState(null);
  const [rejectReason, setRejectReason] = useState('');

  const [rescheduleTarget, setRescheduleTarget] = useState(null);
  const [rescheduleForm, setRescheduleForm] = useState({ scheduledDate: '', timeSlot: '09:00 AM' });

  const [jobCardTarget, setJobCardTarget] = useState(null);
  const [inspectionNotes, setInspectionNotes] = useState('');

  const loadBookings = useCallback(async () => {
    try {
      const res = await fetchAdminBookings(statusFilter === 'All' ? '' : statusFilter);
      setBookings(Array.isArray(res.data) ? res.data : []);
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to load bookings.',
      });
    } finally {
      setLoading(false);
    }
  }, [statusFilter, onMessage]);

  useEffect(() => {
    let active = true;
    fetchAdminBookings(statusFilter === 'All' ? '' : statusFilter)
      .then((res) => {
        if (active) setBookings(Array.isArray(res.data) ? res.data : []);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [statusFilter]);

  const runAction = async (fn, successMsg) => {
    try {
      await fn();
      onMessage?.({ type: 'success', text: successMsg });
      await loadBookings();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Booking action failed.',
      });
    }
  };

  const handleRejectSubmit = async (e) => {
    e.preventDefault();
    if (!rejectTarget) return;
    await runAction(
      () => rejectAdminBooking(rejectTarget.id, rejectReason),
      `Booking ${rejectTarget.bookingNumber} rejected.`
    );
    setRejectTarget(null);
    setRejectReason('');
  };

  const handleRescheduleSubmit = async (e) => {
    e.preventDefault();
    if (!rescheduleTarget) return;
    await runAction(
      () => rescheduleAdminBooking(rescheduleTarget.id, rescheduleForm),
      `Booking ${rescheduleTarget.bookingNumber} rescheduled.`
    );
    setRescheduleTarget(null);
  };

  const handleCreateJobCard = async (e) => {
    e.preventDefault();
    if (!jobCardTarget) return;
    try {
      await createJobCardFromBooking(jobCardTarget.id, {
        initialInspectionNotes: inspectionNotes,
      });
      onMessage?.({
        type: 'success',
        text: `Job card created for ${jobCardTarget.bookingNumber}.`,
      });
      setJobCardTarget(null);
      setInspectionNotes('');
      await loadBookings();
      onJobCardCreated?.();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to create job card.',
      });
    }
  };

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-lg font-bold text-slate-900">Workshop Bookings</h2>
          <p className="text-xs text-slate-500">
            Confirm, reject, reschedule appointments, receive vehicles, and open job cards.
          </p>
        </div>

        <div className="flex flex-wrap gap-1.5">
          {BOOKING_STATUSES.map((st) => (
            <button
              key={st}
              type="button"
              onClick={() => setStatusFilter(st)}
              className={`rounded-lg px-2.5 py-1.5 text-[11px] font-bold transition ${
                statusFilter === st
                  ? 'bg-[#0A1128] text-white'
                  : 'border border-slate-200 bg-white text-slate-600 hover:border-orange-400'
              }`}
            >
              {st.replaceAll('_', ' ')}
            </button>
          ))}
        </div>
      </div>

      {loading ? (
        <p className="py-8 text-center text-sm text-slate-500">Loading bookings...</p>
      ) : bookings.length === 0 ? (
        <EmptyState
          title="No Bookings Found"
          description="Customer service bookings will appear here for confirmation and job card creation."
        />
      ) : (
        <div className="space-y-4">
          {bookings.map((b) => (
            <div
              key={b.id}
              className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
            >
              <div className="flex flex-wrap items-start justify-between gap-4">
                <div>
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="text-sm font-extrabold text-[#0A1128]">
                      {b.bookingNumber}
                    </span>
                    <span
                      className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                        STATUS_BADGE[b.status] || 'bg-slate-100 text-slate-700'
                      }`}
                    >
                      {b.status}
                    </span>
                    {b.inspectionRequested && (
                      <span className="rounded-full bg-orange-50 px-2.5 py-0.5 text-[11px] font-semibold text-orange-700">
                        Inspection Requested
                      </span>
                    )}
                  </div>
                  <p className="mt-1.5 text-sm font-bold text-slate-900">
                    {b.customerName} ({b.customerPhone}) &bull; {b.vehicleSummary} [
                    {b.registrationNumber}]
                  </p>
                  <p className="mt-1 text-xs text-slate-500">
                    Scheduled: <strong>{b.scheduledDate}</strong> at{' '}
                    <strong>{b.timeSlot}</strong> &bull; Est. Total:{' '}
                    <strong>₹{b.estimatedTotal}</strong>
                  </p>
                </div>

                <div className="flex flex-wrap gap-2">
                  {b.status === 'PENDING' && (
                    <button
                      type="button"
                      onClick={() =>
                        runAction(
                          () => confirmAdminBooking(b.id),
                          `Booking ${b.bookingNumber} confirmed.`
                        )
                      }
                      className="inline-flex items-center gap-1 rounded-lg bg-blue-600 px-3 py-1.5 text-xs font-bold text-white hover:bg-blue-700"
                    >
                      <Check className="h-3.5 w-3.5" />
                      Confirm
                    </button>
                  )}

                  {(b.status === 'PENDING' || b.status === 'CONFIRMED') && (
                    <>
                      <button
                        type="button"
                        onClick={() =>
                          runAction(
                            () => receiveAdminVehicle(b.id),
                            `Vehicle received for ${b.bookingNumber}.`
                          )
                        }
                        className="inline-flex items-center gap-1 rounded-lg bg-indigo-600 px-3 py-1.5 text-xs font-bold text-white hover:bg-indigo-700"
                      >
                        <Car className="h-3.5 w-3.5" />
                        Receive Vehicle
                      </button>
                      <button
                        type="button"
                        onClick={() => {
                          setRescheduleTarget(b);
                          setRescheduleForm({
                            scheduledDate: b.scheduledDate,
                            timeSlot: b.timeSlot,
                          });
                        }}
                        className="inline-flex items-center gap-1 rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700"
                      >
                        <CalendarClock className="h-3.5 w-3.5" />
                        Reschedule
                      </button>
                      <button
                        type="button"
                        onClick={() => setRejectTarget(b)}
                        className="inline-flex items-center gap-1 rounded-lg bg-red-600 px-3 py-1.5 text-xs font-bold text-white hover:bg-red-700"
                      >
                        <XCircle className="h-3.5 w-3.5" />
                        Reject
                      </button>
                    </>
                  )}

                  {!b.jobCardId &&
                    b.status !== 'CANCELLED' &&
                    b.status !== 'COMPLETED' && (
                      <button
                        type="button"
                        onClick={() => setJobCardTarget(b)}
                        className="inline-flex items-center gap-1 rounded-lg bg-orange-500 px-3 py-1.5 text-xs font-bold text-white hover:bg-orange-600"
                      >
                        <ClipboardPlus className="h-3.5 w-3.5" />
                        Create Job Card
                      </button>
                    )}
                </div>
              </div>

              <div className="mt-3 flex flex-wrap gap-2">
                {(b.services || []).map((svc) => (
                  <span
                    key={svc.serviceId || svc.serviceName}
                    className="rounded-lg bg-slate-100 px-2.5 py-1 text-xs font-medium text-slate-700"
                  >
                    {svc.serviceName} (₹{svc.basePrice})
                  </span>
                ))}
              </div>

              {b.customerComplaints && (
                <p className="mt-2.5 text-xs text-slate-600">
                  <strong>Complaints:</strong> {b.customerComplaints}
                </p>
              )}
              {b.rejectionReason && (
                <p className="mt-1 text-xs text-red-600">
                  <strong>Rejection / Cancel Note:</strong> {b.rejectionReason}
                </p>
              )}
            </div>
          ))}
        </div>
      )}

      {/* Reject Modal */}
      {rejectTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-2xl">
            <div className="flex items-center justify-between border-b border-slate-100 pb-3">
              <h3 className="text-base font-bold">Reject Booking {rejectTarget.bookingNumber}</h3>
              <button type="button" onClick={() => setRejectTarget(null)}>
                <X className="h-5 w-5 text-slate-500" />
              </button>
            </div>
            <form onSubmit={handleRejectSubmit} className="mt-4 space-y-4">
              <div>
                <label className="text-xs font-semibold text-slate-700">Reason *</label>
                <textarea
                  required
                  rows={3}
                  value={rejectReason}
                  onChange={(e) => setRejectReason(e.target.value)}
                  placeholder="Provide reason for customer..."
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <div className="flex justify-end gap-2">
                <button
                  type="button"
                  onClick={() => setRejectTarget(null)}
                  className="rounded-xl border border-slate-300 px-4 py-2 text-xs font-semibold"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="rounded-xl bg-red-600 px-4 py-2 text-xs font-bold text-white"
                >
                  Confirm Rejection
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Reschedule Modal */}
      {rescheduleTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-2xl">
            <div className="flex items-center justify-between border-b border-slate-100 pb-3">
              <h3 className="text-base font-bold">
                Reschedule {rescheduleTarget.bookingNumber}
              </h3>
              <button type="button" onClick={() => setRescheduleTarget(null)}>
                <X className="h-5 w-5 text-slate-500" />
              </button>
            </div>
            <form onSubmit={handleRescheduleSubmit} className="mt-4 space-y-4">
              <div>
                <label className="text-xs font-semibold text-slate-700">New Date *</label>
                <input
                  required
                  type="date"
                  value={rescheduleForm.scheduledDate}
                  onChange={(e) =>
                    setRescheduleForm((p) => ({ ...p, scheduledDate: e.target.value }))
                  }
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <div>
                <label className="text-xs font-semibold text-slate-700">New Slot *</label>
                <select
                  value={rescheduleForm.timeSlot}
                  onChange={(e) =>
                    setRescheduleForm((p) => ({ ...p, timeSlot: e.target.value }))
                  }
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                >
                  <option value="09:00 AM">09:00 AM</option>
                  <option value="11:30 AM">11:30 AM</option>
                  <option value="02:30 PM">02:30 PM</option>
                  <option value="04:30 PM">04:30 PM</option>
                </select>
              </div>
              <div className="flex justify-end gap-2">
                <button
                  type="button"
                  onClick={() => setRescheduleTarget(null)}
                  className="rounded-xl border border-slate-300 px-4 py-2 text-xs font-semibold"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="rounded-xl bg-[#0A1128] px-4 py-2 text-xs font-bold text-white"
                >
                  Save Schedule
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Create Job Card Modal */}
      {jobCardTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-2xl">
            <div className="flex items-center justify-between border-b border-slate-100 pb-3">
              <h3 className="text-base font-bold">
                Create Job Card ({jobCardTarget.bookingNumber})
              </h3>
              <button type="button" onClick={() => setJobCardTarget(null)}>
                <X className="h-5 w-5 text-slate-500" />
              </button>
            </div>
            <form onSubmit={handleCreateJobCard} className="mt-4 space-y-4">
              <p className="text-xs text-slate-600">
                Opening a job card generates {jobCardTarget.services?.length || 0} individual
                work assignment(s) ready for mechanic allocation.
              </p>
              <div>
                <label className="text-xs font-semibold text-slate-700">
                  Initial Inspection Notes
                </label>
                <textarea
                  rows={3}
                  value={inspectionNotes}
                  onChange={(e) => setInspectionNotes(e.target.value)}
                  placeholder="Odometer check, exterior walk-around notes, warning lights..."
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <div className="flex justify-end gap-2">
                <button
                  type="button"
                  onClick={() => setJobCardTarget(null)}
                  className="rounded-xl border border-slate-300 px-4 py-2 text-xs font-semibold"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="rounded-xl bg-orange-500 px-4 py-2 text-xs font-bold text-white"
                >
                  Open Job Card
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
