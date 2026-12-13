import { useState } from 'react';
import { BarChart3, Edit3, Plus, Power, X } from 'lucide-react';
import { EmptyState } from '../components/StateFeedback';
import { fetchAdminMechanicPerformance } from '../services/workshopService';

export default function AdminMechanicsTab({
  mechanics,
  onAddMechanic,
  onEditMechanic,
  onToggleMechanicStatus,
  onMessage,
}) {
  const [perfData, setPerfData] = useState(null);
  const [loadingPerf, setLoadingPerf] = useState(false);

  const openPerformance = async (mech) => {
    setLoadingPerf(true);
    try {
      const res = await fetchAdminMechanicPerformance(mech.userId);
      setPerfData(res.data);
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to load mechanic performance.',
      });
    } finally {
      setLoadingPerf(false);
    }
  };

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-lg font-bold text-slate-900">Specialist Mechanics</h2>
          <p className="text-xs text-slate-500">
            Manage specializations, availability, active status, and review assigned/completed
            job metrics.
          </p>
        </div>
        <button
          type="button"
          onClick={onAddMechanic}
          className="inline-flex items-center gap-1.5 rounded-xl bg-orange-500 px-4 py-2 text-xs font-bold text-white hover:bg-orange-600"
        >
          <Plus className="h-4 w-4" />
          Add Mechanic
        </button>
      </div>

      {mechanics.length === 0 ? (
        <EmptyState
          title="No Mechanics Registered Yet"
          description="Add specialist mechanics to assign repair tasks and vehicle inspections."
        />
      ) : (
        <div className="overflow-x-auto rounded-2xl border border-slate-200 bg-white shadow-sm">
          <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
            <thead className="bg-slate-50 text-xs font-bold text-slate-500 uppercase">
              <tr>
                <th className="px-5 py-3.5">Mechanic</th>
                <th className="px-5 py-3.5">Department &amp; Specializations</th>
                <th className="px-5 py-3.5">Experience</th>
                <th className="px-5 py-3.5">Availability</th>
                <th className="px-5 py-3.5">Account</th>
                <th className="px-5 py-3.5 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {mechanics.map((mech) => (
                <tr key={mech.userId} className="hover:bg-slate-50/70">
                  <td className="px-5 py-4">
                    <p className="font-bold text-slate-900">{mech.fullName}</p>
                    <p className="text-xs text-slate-500">
                      {mech.employeeCode} &bull; {mech.email}
                    </p>
                  </td>
                  <td className="px-5 py-4">
                    <p className="font-medium text-slate-800">{mech.department}</p>
                    <div className="mt-1 flex flex-wrap gap-1">
                      {(mech.specializations?.length
                        ? mech.specializations
                        : [mech.specialization]
                      )
                        .filter(Boolean)
                        .map((sp) => (
                          <span
                            key={sp}
                            className="rounded-md bg-slate-100 px-2 py-0.5 text-[11px] font-medium text-slate-700"
                          >
                            {sp}
                          </span>
                        ))}
                    </div>
                  </td>
                  <td className="px-5 py-4 text-xs text-slate-700">
                    <p className="font-semibold">{mech.experienceYears} yrs</p>
                    {mech.experienceSummary && (
                      <p className="line-clamp-1 max-w-44 text-slate-500">
                        {mech.experienceSummary}
                      </p>
                    )}
                  </td>
                  <td className="px-5 py-4">
                    <span
                      className={`inline-flex rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                        mech.available
                          ? 'bg-blue-50 text-blue-700'
                          : 'bg-slate-100 text-slate-600'
                      }`}
                    >
                      {mech.available ? 'Available' : 'Busy'}
                    </span>
                  </td>
                  <td className="px-5 py-4">
                    <span
                      className={`inline-flex rounded-full px-2.5 py-1 text-xs font-bold ${
                        mech.active
                          ? 'bg-emerald-100 text-emerald-800'
                          : 'bg-red-100 text-red-800'
                      }`}
                    >
                      {mech.active ? 'Active' : 'Deactivated'}
                    </span>
                  </td>
                  <td className="px-5 py-4 text-right">
                    <div className="inline-flex flex-wrap justify-end gap-1.5">
                      <button
                        type="button"
                        onClick={() => openPerformance(mech)}
                        className="inline-flex items-center gap-1 rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs font-semibold text-slate-700 hover:border-blue-400"
                      >
                        <BarChart3 className="h-3.5 w-3.5 text-blue-600" />
                        Performance
                      </button>
                      <button
                        type="button"
                        onClick={() => onEditMechanic(mech)}
                        className="inline-flex items-center gap-1 rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs font-semibold text-slate-700 hover:border-orange-400"
                      >
                        <Edit3 className="h-3.5 w-3.5" />
                        Edit
                      </button>
                      <button
                        type="button"
                        onClick={() => onToggleMechanicStatus(mech)}
                        className={`inline-flex items-center gap-1 rounded-lg px-2.5 py-1.5 text-xs font-semibold text-white ${
                          mech.active
                            ? 'bg-red-600 hover:bg-red-700'
                            : 'bg-emerald-600 hover:bg-emerald-700'
                        }`}
                      >
                        <Power className="h-3.5 w-3.5" />
                        {mech.active ? 'Deactivate' : 'Activate'}
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* Performance Modal */}
      {(loadingPerf || perfData) && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4">
          <div className="max-h-[85vh] w-full max-w-2xl overflow-y-auto rounded-2xl bg-white p-6 shadow-2xl">
            <div className="flex items-center justify-between border-b border-slate-100 pb-3">
              <h3 className="text-lg font-bold text-slate-900">
                Mechanic Performance &amp; Jobs
              </h3>
              <button
                type="button"
                onClick={() => setPerfData(null)}
                className="rounded-lg p-1 text-slate-500 hover:bg-slate-100"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            {loadingPerf ? (
              <p className="py-10 text-center text-sm text-slate-500">
                Loading mechanic metrics...
              </p>
            ) : (
              <div className="mt-4 space-y-5">
                <div className="flex items-center justify-between">
                  <div>
                    <p className="text-base font-bold text-slate-900">{perfData.fullName}</p>
                    <p className="text-xs text-slate-500">{perfData.employeeCode}</p>
                  </div>
                  <span className="rounded-full bg-orange-50 px-3 py-1 text-xs font-bold text-orange-700">
                    Completion Rate: {perfData.completionRatePercent}%
                  </span>
                </div>

                <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
                  <div className="rounded-xl bg-slate-50 p-3">
                    <p className="text-[11px] font-semibold text-slate-500 uppercase">Assigned</p>
                    <p className="mt-1 text-xl font-extrabold">{perfData.totalAssignedCount}</p>
                  </div>
                  <div className="rounded-xl bg-blue-50 p-3">
                    <p className="text-[11px] font-semibold text-blue-700 uppercase">Active</p>
                    <p className="mt-1 text-xl font-extrabold text-blue-900">
                      {perfData.activeCount}
                    </p>
                  </div>
                  <div className="rounded-xl bg-emerald-50 p-3">
                    <p className="text-[11px] font-semibold text-emerald-700 uppercase">
                      Completed
                    </p>
                    <p className="mt-1 text-xl font-extrabold text-emerald-900">
                      {perfData.completedCount}
                    </p>
                  </div>
                  <div className="rounded-xl bg-red-50 p-3">
                    <p className="text-[11px] font-semibold text-red-700 uppercase">Rejected</p>
                    <p className="mt-1 text-xl font-extrabold text-red-900">
                      {perfData.rejectedCount}
                    </p>
                  </div>
                </div>

                <div>
                  <h4 className="text-sm font-bold text-slate-900">Assigned &amp; Completed Jobs</h4>
                  {perfData.recentAssignments?.length === 0 ? (
                    <p className="mt-2 text-xs text-slate-500">No tasks assigned yet.</p>
                  ) : (
                    <div className="mt-2 divide-y divide-slate-100 rounded-xl border border-slate-200">
                      {perfData.recentAssignments.map((task) => (
                        <div
                          key={task.id}
                          className="flex items-center justify-between gap-3 px-4 py-2.5 text-xs"
                        >
                          <div>
                            <p className="font-bold text-slate-900">{task.taskTitle}</p>
                            <p className="text-slate-500">
                              {task.vehicleSummary} ({task.registrationNumber})
                            </p>
                          </div>
                          <span className="rounded-full bg-slate-100 px-2.5 py-0.5 font-bold text-slate-700">
                            {task.status}
                          </span>
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
