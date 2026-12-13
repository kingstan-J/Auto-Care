import { useEffect, useState } from 'react';
import { BellRing, CheckCircle2, Fuel, Plus, Trash2, Wrench } from 'lucide-react';
import { EmptyState, LoadingState } from '../components/StateFeedback';
import {
  createFuelLog,
  createMaintenanceReminder,
  deleteFuelLog,
  deleteMaintenanceReminder,
  fetchMyFuelLogs,
  fetchMyMaintenanceReminders,
  generateDefaultReminders,
  markReminderServiced,
} from '../services/advancedService';

const REMINDER_TYPES = [
  { value: 'ENGINE_OIL_CHANGE', label: 'Engine Oil Change' },
  { value: 'BRAKE_INSPECTION', label: 'Brake Inspection' },
  { value: 'TYRE_ROTATION', label: 'Tyre Rotation' },
  { value: 'BATTERY_CHECK', label: 'Battery Check' },
  { value: 'AC_SERVICING', label: 'AC Servicing' },
  { value: 'PERIODIC_MAINTENANCE', label: 'Periodic Maintenance' },
  { value: 'CUSTOM', label: 'Custom Interval' },
];

export default function CustomerFuelMaintenanceTab({ vehicles = [], onMessage }) {
  const [fuelSummary, setFuelSummary] = useState(null);
  const [reminders, setReminders] = useState([]);
  const [loading, setLoading] = useState(true);

  const [fuelForm, setFuelForm] = useState({
    vehicleId: vehicles[0]?.id || '',
    previousOdometerKm: '',
    currentOdometerKm: '',
    fuelQuantityLitres: '',
    fuelPricePerLitre: '',
    fuelExpense: '',
    notes: '',
  });

  const [remForm, setRemForm] = useState({
    vehicleId: vehicles[0]?.id || '',
    type: 'ENGINE_OIL_CHANGE',
    title: '',
    intervalKm: 10000,
    intervalDays: 180,
    notes: '',
  });

  const reloadAll = async () => {
    const [fuelRes, remRes] = await Promise.all([
      fetchMyFuelLogs(),
      fetchMyMaintenanceReminders(),
    ]);
    setFuelSummary(fuelRes.data || null);
    setReminders(Array.isArray(remRes.data) ? remRes.data : []);
  };

  useEffect(() => {
    let active = true;
    Promise.all([fetchMyFuelLogs(), fetchMyMaintenanceReminders()])
      .then(([fuelRes, remRes]) => {
        if (!active) return;
        setFuelSummary(fuelRes.data || null);
        setReminders(Array.isArray(remRes.data) ? remRes.data : []);
      })
      .catch(() => {})
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleRecordFuel = async (e) => {
    e.preventDefault();
    const targetVeh = fuelForm.vehicleId || vehicles[0]?.id;
    if (!targetVeh) {
      onMessage?.({ type: 'error', text: 'Add a vehicle first to record fuel logs.' });
      return;
    }
    try {
      await createFuelLog({
        vehicleId: targetVeh,
        previousOdometerKm: Number(fuelForm.previousOdometerKm),
        currentOdometerKm: Number(fuelForm.currentOdometerKm),
        fuelQuantityLitres: Number(fuelForm.fuelQuantityLitres),
        fuelPricePerLitre:
          fuelForm.fuelPricePerLitre !== '' ? Number(fuelForm.fuelPricePerLitre) : null,
        fuelExpense: fuelForm.fuelExpense !== '' ? Number(fuelForm.fuelExpense) : null,
        notes: fuelForm.notes,
      });
      setFuelForm((p) => ({
        ...p,
        previousOdometerKm: fuelForm.currentOdometerKm,
        currentOdometerKm: '',
        fuelQuantityLitres: '',
        fuelExpense: '',
        notes: '',
      }));
      onMessage?.({ type: 'success', text: 'Fuel mileage calculated and saved.' });
      await reloadAll();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to record fuel entry.',
      });
    }
  };

  const handleDeleteFuel = async (id) => {
    try {
      await deleteFuelLog(id);
      await reloadAll();
    } catch {
      // ignore
    }
  };

  const handleCreateReminder = async (e) => {
    e.preventDefault();
    const targetVeh = remForm.vehicleId || vehicles[0]?.id;
    if (!targetVeh) {
      onMessage?.({ type: 'error', text: 'Add a vehicle first to schedule reminders.' });
      return;
    }
    try {
      await createMaintenanceReminder({
        vehicleId: targetVeh,
        type: remForm.type,
        title: remForm.title,
        intervalKm: Number(remForm.intervalKm),
        intervalDays: Number(remForm.intervalDays),
        notes: remForm.notes,
      });
      setRemForm((p) => ({ ...p, title: '', notes: '' }));
      onMessage?.({ type: 'success', text: 'Smart maintenance reminder added.' });
      await reloadAll();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to add maintenance reminder.',
      });
    }
  };

  const handleGenerateDefaults = async () => {
    const targetVeh = remForm.vehicleId || vehicles[0]?.id;
    if (!targetVeh) {
      onMessage?.({ type: 'error', text: 'Please select a vehicle first.' });
      return;
    }
    try {
      const res = await generateDefaultReminders(targetVeh);
      const count = Array.isArray(res.data) ? res.data.length : 0;
      onMessage?.({
        type: 'success',
        text:
          count > 0
            ? `Added ${count} recommended maintenance intervals.`
            : 'All recommended maintenance reminders already exist for this vehicle.',
      });
      await reloadAll();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to initialize reminders.',
      });
    }
  };

  const handleMarkServiced = async (rem) => {
    try {
      await markReminderServiced(rem.id);
      onMessage?.({
        type: 'success',
        text: `${rem.title} marked completed and rescheduled for the next interval.`,
      });
      await reloadAll();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to update reminder.',
      });
    }
  };

  const handleDeleteReminder = async (id) => {
    try {
      await deleteMaintenanceReminder(id);
      await reloadAll();
    } catch {
      // ignore
    }
  };

  if (loading) return <LoadingState message="Loading fuel mileage & maintenance tools..." />;

  return (
    <div className="space-y-8">
      {/* SECTION 1: FUEL MILEAGE CALCULATOR */}
      <div className="space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-2">
            <Fuel className="h-5 w-5 text-orange-500" />
            <h2 className="text-lg font-bold text-slate-900">Fuel Mileage Calculator &amp; Log</h2>
          </div>
          {fuelSummary && (
            <div className="flex flex-wrap gap-3 text-xs font-bold">
              <span className="rounded-xl bg-white px-3 py-1.5 shadow-xs">
                Avg Mileage: {fuelSummary.averageMileageKmPerLitre} km/L
              </span>
              <span className="rounded-xl bg-white px-3 py-1.5 shadow-xs">
                Avg Cost: ₹{fuelSummary.averageExpensePerKm}/km
              </span>
              <span className="rounded-xl bg-white px-3 py-1.5 shadow-xs">
                Total Distance: {fuelSummary.totalDistanceKm} km
              </span>
            </div>
          )}
        </div>

        <form
          onSubmit={handleRecordFuel}
          className="grid gap-3 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:grid-cols-3 lg:grid-cols-6"
        >
          <select
            value={fuelForm.vehicleId || vehicles[0]?.id || ''}
            onChange={(e) => setFuelForm((p) => ({ ...p, vehicleId: e.target.value }))}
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
          <input
            required
            type="number"
            min={0}
            placeholder="Prev Odometer (km)"
            value={fuelForm.previousOdometerKm}
            onChange={(e) => setFuelForm((p) => ({ ...p, previousOdometerKm: e.target.value }))}
            className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
          />
          <input
            required
            type="number"
            min={1}
            placeholder="Curr Odometer (km)"
            value={fuelForm.currentOdometerKm}
            onChange={(e) => setFuelForm((p) => ({ ...p, currentOdometerKm: e.target.value }))}
            className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
          />
          <input
            required
            type="number"
            step="0.01"
            min="0.1"
            placeholder="Fuel Qty (Litres)"
            value={fuelForm.fuelQuantityLitres}
            onChange={(e) => setFuelForm((p) => ({ ...p, fuelQuantityLitres: e.target.value }))}
            className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
          />
          <input
            type="number"
            step="0.01"
            min="0"
            placeholder="Price / Litre (₹)"
            value={fuelForm.fuelPricePerLitre}
            onChange={(e) => setFuelForm((p) => ({ ...p, fuelPricePerLitre: e.target.value }))}
            className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
          />
          <button
            type="submit"
            className="inline-flex items-center justify-center gap-1 rounded-xl bg-[#0A1128] px-3 py-2 text-xs font-bold text-white hover:bg-orange-500"
          >
            <Plus className="h-3.5 w-3.5" /> Calculate &amp; Save
          </button>
        </form>

        {(fuelSummary?.logs || []).length === 0 ? (
          <EmptyState
            title="No Fuel Logs Recorded"
            description="Record consecutive fill-ups to track km/litre efficiency and fuel cost per km."
          />
        ) : (
          <div className="overflow-x-auto rounded-2xl border border-slate-200 bg-white shadow-sm">
            <table className="w-full text-left text-xs">
              <thead className="border-b border-slate-200 bg-slate-50 text-slate-600 uppercase">
                <tr>
                  <th className="px-4 py-2.5">Date &amp; Vehicle</th>
                  <th className="px-4 py-2.5">Distance</th>
                  <th className="px-4 py-2.5">Quantity</th>
                  <th className="px-4 py-2.5">Mileage</th>
                  <th className="px-4 py-2.5">Total / Cost per km</th>
                  <th className="px-4 py-2.5 text-right">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {fuelSummary.logs.map((row) => (
                  <tr key={row.id}>
                    <td className="px-4 py-2.5">
                      <p className="font-bold text-slate-900">{row.vehicleSummary}</p>
                      <p className="text-slate-500">
                        {row.fuelDate} &bull; {row.previousOdometerKm} &rarr; {row.currentOdometerKm} km
                      </p>
                    </td>
                    <td className="px-4 py-2.5 font-semibold">{row.distanceTravelledKm} km</td>
                    <td className="px-4 py-2.5">{row.fuelQuantityLitres} L</td>
                    <td className="px-4 py-2.5 font-extrabold text-emerald-700">
                      {row.mileageKmPerLitre} km/L
                    </td>
                    <td className="px-4 py-2.5">
                      ₹{row.totalFuelExpense} (₹{row.expensePerKm}/km)
                    </td>
                    <td className="px-4 py-2.5 text-right">
                      <button
                        type="button"
                        onClick={() => handleDeleteFuel(row.id)}
                        className="rounded-lg p-1 text-slate-400 hover:bg-red-50 hover:text-red-600"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* SECTION 2: SMART MAINTENANCE REMINDERS */}
      <div className="space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-2">
            <BellRing className="h-5 w-5 text-orange-500" />
            <h2 className="text-lg font-bold text-slate-900">Smart Maintenance Reminders</h2>
          </div>
          <button
            type="button"
            onClick={handleGenerateDefaults}
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-xs font-bold text-slate-800 hover:border-orange-500 hover:text-orange-600"
          >
            <Wrench className="h-3.5 w-3.5" /> Initialize Recommended Intervals
          </button>
        </div>

        <form
          onSubmit={handleCreateReminder}
          className="grid gap-3 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:grid-cols-3 lg:grid-cols-5"
        >
          <select
            value={remForm.vehicleId || vehicles[0]?.id || ''}
            onChange={(e) => setRemForm((p) => ({ ...p, vehicleId: e.target.value }))}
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
            value={remForm.type}
            onChange={(e) => setRemForm((p) => ({ ...p, type: e.target.value }))}
            className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
          >
            {REMINDER_TYPES.map((t) => (
              <option key={t.value} value={t.value}>
                {t.label}
              </option>
            ))}
          </select>
          <input
            type="number"
            min={500}
            placeholder="Interval (km)"
            value={remForm.intervalKm}
            onChange={(e) => setRemForm((p) => ({ ...p, intervalKm: e.target.value }))}
            className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
          />
          <input
            type="number"
            min={7}
            placeholder="Interval (days)"
            value={remForm.intervalDays}
            onChange={(e) => setRemForm((p) => ({ ...p, intervalDays: e.target.value }))}
            className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
          />
          <button
            type="submit"
            className="rounded-xl bg-orange-500 px-3 py-2 text-xs font-bold text-white hover:bg-orange-600"
          >
            Add Reminder
          </button>
        </form>

        {reminders.length === 0 ? (
          <EmptyState
            title="No Maintenance Reminders"
            description="Initialize standard oil, brake, tyre, battery, and AC intervals for your car."
          />
        ) : (
          <div className="grid gap-3 md:grid-cols-2">
            {reminders.map((rem) => (
              <div
                key={rem.id}
                className="flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
              >
                <div>
                  <div className="flex items-center justify-between gap-2">
                    <span
                      className={`rounded-full px-2.5 py-0.5 text-[10px] font-bold ${
                        rem.dueStatus === 'OVERDUE'
                          ? 'bg-red-100 text-red-800'
                          : rem.dueStatus === 'DUE_SOON'
                            ? 'bg-amber-100 text-amber-800'
                            : 'bg-emerald-100 text-emerald-800'
                      }`}
                    >
                      {rem.dueStatus}
                    </span>
                    <span className="text-xs text-slate-500">{rem.registrationNumber}</span>
                  </div>
                  <h3 className="mt-1.5 text-sm font-bold text-slate-900">{rem.title}</h3>
                  <p className="mt-1 text-xs text-slate-600">
                    Next due at <strong>{rem.nextDueOdometerKm} km</strong> ({rem.kmRemaining} km
                    remaining) or <strong>{rem.nextDueDate}</strong> ({rem.daysRemaining} days left)
                  </p>
                </div>

                <div className="mt-4 flex items-center justify-between border-t border-slate-100 pt-3">
                  <button
                    type="button"
                    onClick={() => handleMarkServiced(rem)}
                    className="inline-flex items-center gap-1 rounded-lg bg-[#0A1128] px-3 py-1.5 text-xs font-bold text-white hover:bg-orange-500"
                  >
                    <CheckCircle2 className="h-3.5 w-3.5" /> Mark Serviced
                  </button>
                  <button
                    type="button"
                    onClick={() => handleDeleteReminder(rem.id)}
                    className="rounded-lg p-1 text-slate-400 hover:bg-red-50 hover:text-red-600"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
