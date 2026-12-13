import { useCallback, useEffect, useState } from 'react';
import {
  CheckCircle2,
  ClipboardCheck,
  FileText,
  History,
  Plus,
  RefreshCw,
  UserCheck,
  Wrench,
} from 'lucide-react';
import { EmptyState } from '../components/StateFeedback';
import { resolveMediaUrl } from '../services/apiClient';
import {
  addJobCardAssignment,
  addJobCardRecommendation,
  assignTaskToMechanic,
  confirmAdminVehicleDelivery,
  fetchAdminDepartments,
  fetchAdminJobCards,
  generateAdminInvoice,
  reassignTaskToMechanic,
  updateAdminJobCard,
} from '../services/workshopService';

export default function AdminJobCardsTab({ mechanics, onMessage, onRefreshDashboard }) {
  const [jobCards, setJobCards] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [loading, setLoading] = useState(true);

  const [assignSelections, setAssignSelections] = useState({});
  const [reassignBox, setReassignBox] = useState(null);
  const [reassignForm, setReassignForm] = useState({ mechanicId: '', reason: '' });

  const [recForms, setRecForms] = useState({});
  const [taskForms, setTaskForms] = useState({});
  const [notesEdits, setNotesEdits] = useState({});

  const activeMechanics = mechanics.filter((m) => m.active);

  const loadJobCards = useCallback(async () => {
    try {
      const [jcRes, deptRes] = await Promise.all([
        fetchAdminJobCards(),
        fetchAdminDepartments(),
      ]);
      setJobCards(Array.isArray(jcRes.data) ? jcRes.data : []);
      setDepartments(Array.isArray(deptRes.data) ? deptRes.data : []);
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to load job cards.',
      });
    } finally {
      setLoading(false);
    }
  }, [onMessage]);

  useEffect(() => {
    let active = true;
    Promise.all([fetchAdminJobCards(), fetchAdminDepartments()])
      .then(([jcRes, deptRes]) => {
        if (!active) return;
        setJobCards(Array.isArray(jcRes.data) ? jcRes.data : []);
        setDepartments(Array.isArray(deptRes.data) ? deptRes.data : []);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleAssign = async (taskId) => {
    const mechanicId = assignSelections[taskId];
    if (!mechanicId) {
      onMessage?.({ type: 'error', text: 'Select a mechanic first.' });
      return;
    }
    try {
      await assignTaskToMechanic(taskId, mechanicId);
      onMessage?.({ type: 'success', text: 'Mechanic assigned to task.' });
      await loadJobCards();
      onRefreshDashboard?.();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to assign mechanic.',
      });
    }
  };

  const handleReassignSubmit = async (e) => {
    e.preventDefault();
    if (!reassignBox) return;
    try {
      await reassignTaskToMechanic(
        reassignBox.id,
        reassignForm.mechanicId,
        reassignForm.reason
      );
      onMessage?.({ type: 'success', text: 'Task reassigned with audit log.' });
      setReassignBox(null);
      setReassignForm({ mechanicId: '', reason: '' });
      await loadJobCards();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to reassign task.',
      });
    }
  };

  const handleSaveInspectionNotes = async (card) => {
    const notes = notesEdits[card.id] ?? card.initialInspectionNotes ?? '';
    try {
      await updateAdminJobCard(card.id, { initialInspectionNotes: notes });
      onMessage?.({ type: 'success', text: 'Inspection notes saved.' });
      await loadJobCards();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to update inspection notes.',
      });
    }
  };

  const handleAddRecommendation = async (e, cardId) => {
    e.preventDefault();
    const form = recForms[cardId];
    if (!form?.description?.trim()) return;
    try {
      await addJobCardRecommendation(cardId, {
        description: form.description,
        estimatedCost: Number(form.estimatedCost || 0),
        approved: false,
      });
      setRecForms((p) => ({ ...p, [cardId]: { description: '', estimatedCost: '' } }));
      onMessage?.({
        type: 'success',
        text: 'Repair recommendation added (awaiting customer approval).',
      });
      await loadJobCards();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to add recommendation.',
      });
    }
  };

  const handleAddTask = async (e, cardId) => {
    e.preventDefault();
    const form = taskForms[cardId];
    if (!form?.taskTitle?.trim()) return;
    try {
      await addJobCardAssignment(cardId, {
        departmentId: form.departmentId || '',
        taskTitle: form.taskTitle,
        taskDescription: form.taskDescription || '',
        estimatedCost: Number(form.estimatedCost || 0),
        estimatedDurationMinutes: Number(form.estimatedDurationMinutes || 60),
        mechanicId: form.mechanicId || '',
      });
      setTaskForms((p) => ({
        ...p,
        [cardId]: { taskTitle: '', departmentId: '', estimatedCost: '', mechanicId: '' },
      }));
      onMessage?.({ type: 'success', text: 'Additional task added to job card.' });
      await loadJobCards();
      onRefreshDashboard?.();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to add work assignment.',
      });
    }
  };

  const handleConfirmDelivery = async (card) => {
    try {
      await confirmAdminVehicleDelivery(card.id);
      onMessage?.({
        type: 'success',
        text: `Final delivery confirmed for ${card.jobCardNumber}.`,
      });
      await loadJobCards();
      onRefreshDashboard?.();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Cannot confirm vehicle delivery yet.',
      });
    }
  };

  const handleGenerateInvoice = async (card) => {
    try {
      const res = await generateAdminInvoice(card.id, {});
      onMessage?.({
        type: 'success',
        text: `Digital invoice ${res?.data?.invoiceNumber || ''} generated for ${card.jobCardNumber}.`,
      });
      await loadJobCards();
      onRefreshDashboard?.();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to generate invoice yet.',
      });
    }
  };

  if (loading) {
    return <p className="py-8 text-center text-sm text-slate-500">Loading job cards...</p>;
  }

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-lg font-bold text-slate-900">Job Cards &amp; Mechanic Assignments</h2>
        <p className="text-xs text-slate-500">
          Manually assign specialist mechanics to individual tasks, track progress, add repair
          recommendations, and confirm final vehicle delivery.
        </p>
      </div>

      {jobCards.length === 0 ? (
        <EmptyState
          title="No Job Cards Created Yet"
          description="Open a job card from any received or confirmed booking in the Bookings tab."
        />
      ) : (
        <div className="space-y-6">
          {jobCards.map((card) => {
            const allTasksDone =
              card.assignments?.length > 0 &&
              card.assignments.every((t) => t.status === 'COMPLETED');

            return (
              <article
                key={card.id}
                className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm"
              >
                {/* Header */}
                <div className="flex flex-wrap items-start justify-between gap-4 border-b border-slate-100 pb-4">
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="text-base font-extrabold text-[#0A1128]">
                        {card.jobCardNumber}
                      </span>
                      <span className="rounded-full bg-orange-100 px-3 py-0.5 text-xs font-bold text-orange-800">
                        {card.status}
                      </span>
                    </div>
                    <p className="mt-1 text-sm font-bold text-slate-900">
                      {card.vehicleYear} {card.vehicleBrand} {card.vehicleModel} (
                      {card.registrationNumber}) &bull; {Number(card.kilometresDriven).toLocaleString()} km
                    </p>
                    <p className="text-xs text-slate-500">
                      Customer: {card.customerName} ({card.customerPhone})
                    </p>
                  </div>

                  <div className="text-right">
                    <p className="text-xs text-slate-500">
                      Services: ₹{card.estimatedServiceCost} + Parts/Recs: ₹
                      {card.additionalPartsCost}
                    </p>
                    <p className="text-xl font-extrabold text-slate-900">
                      Total Est: ₹{card.totalEstimatedCost}
                    </p>
                    <div className="mt-2 flex flex-wrap justify-end gap-2">
                      {(allTasksDone || card.status === 'READY_FOR_DELIVERY' || card.status === 'COMPLETED') &&
                        !card.invoiceId && (
                          <button
                            type="button"
                            onClick={() => handleGenerateInvoice(card)}
                            className="inline-flex items-center gap-1.5 rounded-xl bg-[#0A1128] px-3.5 py-2 text-xs font-bold text-white hover:bg-orange-500"
                          >
                            <FileText className="h-4 w-4" />
                            Generate Invoice
                          </button>
                        )}
                      {card.invoiceId && (
                        <span className="inline-flex items-center gap-1 rounded-xl bg-blue-50 px-3 py-1.5 text-xs font-bold text-blue-800">
                          <FileText className="h-3.5 w-3.5" /> Invoiced
                        </span>
                      )}
                      {card.status !== 'COMPLETED' && allTasksDone && (
                        <button
                          type="button"
                          onClick={() => handleConfirmDelivery(card)}
                          className="inline-flex items-center gap-1.5 rounded-xl bg-emerald-600 px-4 py-2 text-xs font-bold text-white hover:bg-emerald-700"
                        >
                          <CheckCircle2 className="h-4 w-4" />
                          Confirm Final Delivery
                        </button>
                      )}
                    </div>
                  </div>
                </div>

                {/* Complaints & Inspection Notes */}
                <div className="mt-4 grid gap-4 md:grid-cols-2">
                  <div className="rounded-xl bg-slate-50 p-3.5 text-xs">
                    <p className="font-bold text-slate-700 uppercase">Customer Complaints</p>
                    <p className="mt-1 text-slate-600">
                      {card.customerComplaints || 'None recorded'}
                    </p>
                  </div>

                  <div className="rounded-xl bg-slate-50 p-3.5 text-xs">
                    <p className="font-bold text-slate-700 uppercase">Initial Inspection Notes</p>
                    {card.status === 'COMPLETED' ? (
                      <p className="mt-1 text-slate-600">
                        {card.initialInspectionNotes || 'None'}
                      </p>
                    ) : (
                      <div className="mt-1.5 flex gap-2">
                        <input
                          type="text"
                          value={notesEdits[card.id] ?? card.initialInspectionNotes ?? ''}
                          onChange={(e) =>
                            setNotesEdits((p) => ({ ...p, [card.id]: e.target.value }))
                          }
                          className="flex-1 rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs"
                        />
                        <button
                          type="button"
                          onClick={() => handleSaveInspectionNotes(card)}
                          className="rounded-lg bg-[#0A1128] px-3 py-1.5 text-xs font-semibold text-white"
                        >
                          Save
                        </button>
                      </div>
                    )}
                  </div>
                </div>

                {/* Individual Work Assignments */}
                <div className="mt-6">
                  <h3 className="flex items-center gap-1.5 text-sm font-bold text-slate-900">
                    <Wrench className="h-4 w-4 text-orange-500" />
                    Work Assignments ({card.assignments?.length || 0})
                  </h3>

                  <div className="mt-3 space-y-3">
                    {(card.assignments || []).map((task) => (
                      <div
                        key={task.id}
                        className="rounded-xl border border-slate-200 bg-slate-50/70 p-4"
                      >
                        <div className="flex flex-wrap items-start justify-between gap-3">
                          <div>
                            <div className="flex flex-wrap items-center gap-2">
                              <span className="text-sm font-bold text-slate-900">
                                {task.taskTitle}
                              </span>
                              <span className="rounded-full bg-white px-2.5 py-0.5 text-[11px] font-bold text-slate-700 ring-1 ring-slate-200">
                                {task.status}
                              </span>
                              {task.departmentName && (
                                <span className="text-xs text-slate-500">
                                  {task.departmentName}
                                </span>
                              )}
                            </div>
                            <p className="mt-1 text-xs text-slate-600">
                              Assigned Mechanic:{' '}
                              <strong>
                                {task.mechanicName
                                  ? `${task.mechanicName} (${task.mechanicEmployeeCode || 'Specialist'})`
                                  : 'Unassigned'}
                              </strong>
                            </p>
                          </div>

                          {/* Assign / Reassign Controls */}
                          {card.status !== 'COMPLETED' && task.status !== 'COMPLETED' && (
                            <div className="flex flex-wrap items-center gap-2">
                              {!task.mechanicId || task.status === 'REJECTED' ? (
                                <>
                                  <select
                                    value={assignSelections[task.id] || ''}
                                    onChange={(e) =>
                                      setAssignSelections((p) => ({
                                        ...p,
                                        [task.id]: e.target.value,
                                      }))
                                    }
                                    className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs"
                                  >
                                    <option value="">Select mechanic...</option>
                                    {activeMechanics.map((m) => (
                                      <option key={m.userId} value={m.userId}>
                                        {m.fullName} ({m.department})
                                      </option>
                                    ))}
                                  </select>
                                  <button
                                    type="button"
                                    onClick={() => handleAssign(task.id)}
                                    className="inline-flex items-center gap-1 rounded-lg bg-orange-500 px-3 py-1.5 text-xs font-bold text-white hover:bg-orange-600"
                                  >
                                    <UserCheck className="h-3.5 w-3.5" />
                                    Assign
                                  </button>
                                </>
                              ) : (
                                <button
                                  type="button"
                                  onClick={() => {
                                    setReassignBox(task);
                                    setReassignForm({ mechanicId: '', reason: '' });
                                  }}
                                  className="inline-flex items-center gap-1 rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 hover:border-orange-400"
                                >
                                  <RefreshCw className="h-3.5 w-3.5" />
                                  Reassign
                                </button>
                              )}
                            </div>
                          )}
                        </div>

                        {/* Notes, Parts, Photos, Reassignment Audit */}
                        {(task.mechanicNotes?.length > 0 ||
                          task.partsUsed?.length > 0 ||
                          task.beforePhotos?.length > 0 ||
                          task.afterPhotos?.length > 0 ||
                          task.reassignmentHistory?.length > 0) && (
                          <div className="mt-3 space-y-2 border-t border-slate-200 pt-2.5 text-xs text-slate-600">
                            {task.mechanicNotes?.map((n, idx) => (
                              <p key={idx}>
                                <strong>{n.authorName}:</strong> {n.note}
                              </p>
                            ))}
                            {task.partsUsed?.length > 0 && (
                              <p>
                                <strong>Parts Used:</strong>{' '}
                                {task.partsUsed
                                  .map((p) => `${p.partName} x${p.quantity} (₹${p.unitCost})`)
                                  .join(', ')}
                              </p>
                            )}
                            {(task.beforePhotos?.length > 0 || task.afterPhotos?.length > 0) && (
                              <div className="flex flex-wrap gap-2 pt-1">
                                {task.beforePhotos?.map((url, idx) => (
                                  <a
                                    key={`b-${idx}`}
                                    href={resolveMediaUrl(url)}
                                    target="_blank"
                                    rel="noreferrer"
                                    className="inline-flex items-center gap-1 rounded bg-white px-2 py-1 text-[11px] font-semibold text-blue-700 ring-1 ring-slate-200"
                                  >
                                    Before Photo #{idx + 1}
                                  </a>
                                ))}
                                {task.afterPhotos?.map((url, idx) => (
                                  <a
                                    key={`a-${idx}`}
                                    href={resolveMediaUrl(url)}
                                    target="_blank"
                                    rel="noreferrer"
                                    className="inline-flex items-center gap-1 rounded bg-white px-2 py-1 text-[11px] font-semibold text-emerald-700 ring-1 ring-slate-200"
                                  >
                                    After Photo #{idx + 1}
                                  </a>
                                ))}
                              </div>
                            )}
                            {task.reassignmentHistory?.length > 0 && (
                              <div className="rounded-lg bg-amber-50 p-2 text-[11px] text-amber-900">
                                <p className="flex items-center gap-1 font-bold">
                                  <History className="h-3 w-3" />
                                  Reassignment Audit:
                                </p>
                                {task.reassignmentHistory.map((audit, idx) => (
                                  <p key={idx}>
                                    {audit.previousMechanicName} &rarr; {audit.newMechanicName} (
                                    {audit.reason})
                                  </p>
                                ))}
                              </div>
                            )}
                          </div>
                        )}
                      </div>
                    ))}
                  </div>
                </div>

                {/* Add Task & Add Recommendation */}
                {card.status !== 'COMPLETED' && (
                  <div className="mt-5 grid gap-4 border-t border-slate-100 pt-4 lg:grid-cols-2">
                    <form
                      onSubmit={(e) => handleAddTask(e, card.id)}
                      className="space-y-2 rounded-xl border border-slate-200 p-3.5"
                    >
                      <p className="flex items-center gap-1 text-xs font-bold text-slate-800">
                        <Plus className="h-3.5 w-3.5 text-orange-500" />
                        Add Additional Work Task
                      </p>
                      <div className="grid gap-2 sm:grid-cols-2">
                        <input
                          required
                          type="text"
                          placeholder="Task title (e.g. AC Filter Swap)"
                          value={taskForms[card.id]?.taskTitle || ''}
                          onChange={(e) =>
                            setTaskForms((p) => ({
                              ...p,
                              [card.id]: { ...(p[card.id] || {}), taskTitle: e.target.value },
                            }))
                          }
                          className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs"
                        />
                        <select
                          value={taskForms[card.id]?.departmentId || ''}
                          onChange={(e) =>
                            setTaskForms((p) => ({
                              ...p,
                              [card.id]: { ...(p[card.id] || {}), departmentId: e.target.value },
                            }))
                          }
                          className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs"
                        >
                          <option value="">Department (optional)...</option>
                          {departments.map((d) => (
                            <option key={d.id} value={d.id}>
                              {d.name}
                            </option>
                          ))}
                        </select>
                      </div>
                      <div className="flex gap-2">
                        <input
                          type="number"
                          min="0"
                          placeholder="Est. Cost (₹)"
                          value={taskForms[card.id]?.estimatedCost || ''}
                          onChange={(e) =>
                            setTaskForms((p) => ({
                              ...p,
                              [card.id]: { ...(p[card.id] || {}), estimatedCost: e.target.value },
                            }))
                          }
                          className="w-28 rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs"
                        />
                        <select
                          value={taskForms[card.id]?.mechanicId || ''}
                          onChange={(e) =>
                            setTaskForms((p) => ({
                              ...p,
                              [card.id]: { ...(p[card.id] || {}), mechanicId: e.target.value },
                            }))
                          }
                          className="flex-1 rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs"
                        >
                          <option value="">Assign later...</option>
                          {activeMechanics.map((m) => (
                            <option key={m.userId} value={m.userId}>
                              {m.fullName}
                            </option>
                          ))}
                        </select>
                        <button
                          type="submit"
                          className="rounded-lg bg-[#0A1128] px-3 py-1.5 text-xs font-bold text-white"
                        >
                          Add Task
                        </button>
                      </div>
                    </form>

                    <form
                      onSubmit={(e) => handleAddRecommendation(e, card.id)}
                      className="space-y-2 rounded-xl border border-slate-200 p-3.5"
                    >
                      <p className="flex items-center gap-1 text-xs font-bold text-slate-800">
                        <ClipboardCheck className="h-3.5 w-3.5 text-orange-500" />
                        Additional Repair Recommendation
                      </p>
                      <div className="flex gap-2">
                        <input
                          required
                          type="text"
                          placeholder="Recommended repair..."
                          value={recForms[card.id]?.description || ''}
                          onChange={(e) =>
                            setRecForms((p) => ({
                              ...p,
                              [card.id]: { ...(p[card.id] || {}), description: e.target.value },
                            }))
                          }
                          className="flex-1 rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs"
                        />
                        <input
                          type="number"
                          min="0"
                          placeholder="Cost (₹)"
                          value={recForms[card.id]?.estimatedCost || ''}
                          onChange={(e) =>
                            setRecForms((p) => ({
                              ...p,
                              [card.id]: { ...(p[card.id] || {}), estimatedCost: e.target.value },
                            }))
                          }
                          className="w-24 rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs"
                        />
                        <button
                          type="submit"
                          className="rounded-lg bg-orange-500 px-3 py-1.5 text-xs font-bold text-white"
                        >
                          Add
                        </button>
                      </div>
                      {(card.additionalRecommendations || []).length > 0 && (
                        <ul className="space-y-1 text-[11px] text-slate-600">
                          {card.additionalRecommendations.map((rec) => (
                            <li key={rec.id} className="flex items-center justify-between gap-2">
                              <span>
                                &bull; {rec.description} (₹{rec.estimatedCost})
                              </span>
                              <span
                                className={`rounded-full px-2 py-0.5 text-[10px] font-bold ${
                                  rec.approved
                                    ? 'bg-emerald-100 text-emerald-800'
                                    : rec.declined
                                      ? 'bg-red-100 text-red-700'
                                      : 'bg-amber-100 text-amber-800'
                                }`}
                              >
                                {rec.approved
                                  ? 'Approved'
                                  : rec.declined
                                    ? 'Declined'
                                    : 'Pending Approval'}
                              </span>
                            </li>
                          ))}
                        </ul>
                      )}
                    </form>
                  </div>
                )}
              </article>
            );
          })}
        </div>
      )}

      {/* Reassign Audit Modal */}
      {reassignBox && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-2xl">
            <h3 className="text-base font-bold text-slate-900">
              Reassign Task: {reassignBox.taskTitle}
            </h3>
            <p className="mt-1 text-xs text-slate-500">
              Current mechanic: {reassignBox.mechanicName}. A reassignment audit record will be
              logged.
            </p>
            <form onSubmit={handleReassignSubmit} className="mt-4 space-y-3">
              <div>
                <label className="text-xs font-semibold text-slate-700">New Mechanic *</label>
                <select
                  required
                  value={reassignForm.mechanicId}
                  onChange={(e) =>
                    setReassignForm((p) => ({ ...p, mechanicId: e.target.value }))
                  }
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                >
                  <option value="">Choose mechanic...</option>
                  {activeMechanics
                    .filter((m) => m.userId !== reassignBox.mechanicId)
                    .map((m) => (
                      <option key={m.userId} value={m.userId}>
                        {m.fullName} ({m.department})
                      </option>
                    ))}
                </select>
              </div>
              <div>
                <label className="text-xs font-semibold text-slate-700">
                  Audit Reason *
                </label>
                <textarea
                  required
                  rows={2}
                  value={reassignForm.reason}
                  onChange={(e) =>
                    setReassignForm((p) => ({ ...p, reason: e.target.value }))
                  }
                  placeholder="Reason for reassignment..."
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setReassignBox(null)}
                  className="rounded-xl border border-slate-300 px-4 py-2 text-xs font-semibold"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="rounded-xl bg-orange-500 px-4 py-2 text-xs font-bold text-white"
                >
                  Confirm Reassignment
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
