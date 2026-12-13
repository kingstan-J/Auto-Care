import { useCallback, useEffect, useState } from 'react';
import {
  AlertCircle,
  Check,
  CheckCircle2,
  ClipboardList,
  Clock,
  History,
  ImagePlus,
  PauseCircle,
  PlayCircle,
  Plus,
  Wrench,
  XCircle,
} from 'lucide-react';
import { EmptyState, ErrorState, LoadingState } from '../components/StateFeedback';
import { useAuth } from '../hooks/useAuth';
import { resolveMediaUrl } from '../services/apiClient';
import {
  fetchMechanicDashboard,
  fetchMechanicProfile,
  updateMechanicSelfProfile,
} from '../services/dashboardService';
import {
  acceptMechanicTask,
  addMechanicTaskNote,
  addMechanicTaskPhoto,
  completeMechanicTask,
  fetchMechanicAssignments,
  holdMechanicTask,
  rejectMechanicTask,
  reportMechanicPartUsed,
  startMechanicTask,
  uploadWorkshopImage,
} from '../services/workshopService';
import MechanicInspectionsPanel from './MechanicInspectionsPanel';
import MechanicQaTab from './MechanicQaTab';

export default function MechanicDashboardPage() {
  const { user } = useAuth();
  const [stats, setStats] = useState(null);
  const [profile, setProfile] = useState(null);
  const [tasks, setTasks] = useState([]);
  const [tab, setTab] = useState('active');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [msg, setMsg] = useState(null);
  const [togglingAvail, setTogglingAvail] = useState(false);

  const [noteInputs, setNoteInputs] = useState({});
  const [partForms, setPartForms] = useState({});
  const [rejectInputs, setRejectInputs] = useState({});
  const [uploadingPhotoFor, setUploadingPhotoFor] = useState(null);

  const loadData = useCallback(async () => {
    try {
      const [dashRes, profRes, tasksRes] = await Promise.all([
        fetchMechanicDashboard(),
        fetchMechanicProfile(),
        fetchMechanicAssignments(),
      ]);
      setStats(dashRes.data);
      setProfile(profRes.data);
      setTasks(Array.isArray(tasksRes.data) ? tasksRes.data : []);
      setError(null);
    } catch (err) {
      setError(err?.response?.data?.message || 'Unable to load mechanic workspace.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    let active = true;
    Promise.all([
      fetchMechanicDashboard(),
      fetchMechanicProfile(),
      fetchMechanicAssignments(),
    ])
      .then(([dashRes, profRes, tasksRes]) => {
        if (!active) return;
        setStats(dashRes.data);
        setProfile(profRes.data);
        setTasks(Array.isArray(tasksRes.data) ? tasksRes.data : []);
        setError(null);
      })
      .catch((err) => {
        if (!active) return;
        setError(err?.response?.data?.message || 'Unable to load mechanic workspace.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleToggleAvailability = async () => {
    if (!profile) return;
    setTogglingAvail(true);
    try {
      const res = await updateMechanicSelfProfile({
        phone: profile.phone,
        bio: profile.bio || '',
        available: !profile.available,
      });
      setProfile(res.data);
    } finally {
      setTogglingAvail(false);
    }
  };

  const runTaskAction = async (fn, successText) => {
    setMsg(null);
    try {
      await fn();
      setMsg({ type: 'success', text: successText });
      await loadData();
    } catch (err) {
      setMsg({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to update work assignment.',
      });
    }
  };

  const handlePhotoUpload = async (taskId, photoType, file) => {
    if (!file) return;
    setUploadingPhotoFor(`${taskId}-${photoType}`);
    setMsg(null);
    try {
      const uploadRes = await uploadWorkshopImage(file, 'assignments');
      const url = uploadRes.data?.url;
      if (url) {
        await addMechanicTaskPhoto(taskId, photoType, url);
        setMsg({ type: 'success', text: `${photoType} photo uploaded and attached.` });
        await loadData();
      }
    } catch (err) {
      setMsg({
        type: 'error',
        text: err?.response?.data?.message || 'Photo upload failed.',
      });
    } finally {
      setUploadingPhotoFor(null);
    }
  };

  if (loading) {
    return (
      <div className="mx-auto max-w-6xl px-4 py-12">
        <LoadingState message="Loading mechanic workspace..." />
      </div>
    );
  }

  if (error) {
    return (
      <div className="mx-auto max-w-6xl px-4 py-12">
        <ErrorState message={error} onRetry={loadData} />
      </div>
    );
  }

  const statCards = [
    { label: 'Assigned Jobs', value: stats?.assignedJobsCount ?? 0, icon: Wrench },
    { label: 'Pending Tasks', value: stats?.pendingTasksCount ?? 0, icon: Clock },
    { label: 'In-Progress Tasks', value: stats?.inProgressTasksCount ?? 0, icon: PlayCircle },
    { label: 'Completed Tasks', value: stats?.completedTasksCount ?? 0, icon: CheckCircle2 },
    { label: 'Work History', value: stats?.workHistoryCount ?? 0, icon: History },
  ];

  const activeTasks = tasks.filter(
    (t) => t.status !== 'COMPLETED' && t.status !== 'REJECTED'
  );
  const historyTasks = tasks.filter(
    (t) => t.status === 'COMPLETED' || t.status === 'REJECTED'
  );
  const shownTasks = tab === 'active' ? activeTasks : historyTasks;

  return (
    <div className="bg-slate-50">
      <section className="bg-[#0A1128] py-10 text-white">
        <div className="mx-auto flex max-w-6xl flex-col justify-between gap-4 px-4 sm:flex-row sm:items-center sm:px-6 lg:px-8">
          <div>
            <p className="text-xs font-bold tracking-[0.18em] text-orange-400 uppercase">
              Specialist Mechanic Workspace
            </p>
            <h1 className="mt-1 text-2xl font-extrabold sm:text-3xl">
              {user?.fullName} &bull; {profile?.employeeCode || 'Specialist'}
            </h1>
            <p className="mt-1 text-sm text-slate-300">
              {profile?.department} — {profile?.specialization}
            </p>
          </div>

          <button
            type="button"
            disabled={togglingAvail}
            onClick={handleToggleAvailability}
            className={`rounded-xl px-4 py-2.5 text-sm font-bold transition ${
              profile?.available
                ? 'bg-emerald-500 text-white hover:bg-emerald-600'
                : 'bg-slate-600 text-white hover:bg-slate-500'
            }`}
          >
            {profile?.available ? 'Status: Available for Tasks' : 'Status: Busy / Unavailable'}
          </button>
        </div>
      </section>

      <section className="mx-auto max-w-6xl space-y-6 px-4 py-8 sm:px-6 lg:px-8">
        {msg && (
          <div
            className={`flex items-center gap-2 rounded-xl border p-4 text-sm font-medium ${
              msg.type === 'success'
                ? 'border-emerald-200 bg-emerald-50 text-emerald-900'
                : 'border-red-200 bg-red-50 text-red-900'
            }`}
          >
            {msg.type === 'success' ? (
              <CheckCircle2 className="h-4 w-4 shrink-0" />
            ) : (
              <AlertCircle className="h-4 w-4 shrink-0" />
            )}
            <span>{msg.text}</span>
          </div>
        )}

        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
          {statCards.map((card) => {
            const Icon = card.icon;
            return (
              <div
                key={card.label}
                className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
              >
                <div className="flex items-center justify-between">
                  <span className="text-xs font-semibold text-slate-500 uppercase">
                    {card.label}
                  </span>
                  <Icon className="h-4 w-4 text-orange-500" />
                </div>
                <p className="mt-2 text-2xl font-extrabold text-slate-900">{card.value}</p>
              </div>
            );
          })}
        </div>

        <div className="grid gap-6 lg:grid-cols-3">
          <div className="space-y-4 lg:col-span-2">
            <div className="flex items-center justify-between">
              <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
                <ClipboardList className="h-5 w-5 text-orange-500" />
                My Assigned Work
              </h2>
              <div className="flex gap-2">
                <button
                  type="button"
                  onClick={() => setTab('active')}
                  className={`rounded-xl px-3.5 py-1.5 text-xs font-bold ${
                    tab === 'active'
                      ? 'bg-[#0A1128] text-white'
                      : 'bg-white text-slate-700 ring-1 ring-slate-200'
                  }`}
                >
                  Active Queue ({activeTasks.length})
                </button>
                <button
                  type="button"
                  onClick={() => setTab('history')}
                  className={`rounded-xl px-3.5 py-1.5 text-xs font-bold ${
                    tab === 'history'
                      ? 'bg-[#0A1128] text-white'
                      : 'bg-white text-slate-700 ring-1 ring-slate-200'
                  }`}
                >
                  Work History ({historyTasks.length})
                </button>
                <button
                  type="button"
                  onClick={() => setTab('inspections')}
                  className={`rounded-xl px-3.5 py-1.5 text-xs font-bold ${
                    tab === 'inspections'
                      ? 'bg-[#0A1128] text-white'
                      : 'bg-white text-slate-700 ring-1 ring-slate-200'
                  }`}
                >
                  Vehicle Inspections
                </button>
                <button
                  type="button"
                  onClick={() => setTab('qa')}
                  className={`rounded-xl px-3.5 py-1.5 text-xs font-bold ${
                    tab === 'qa'
                      ? 'bg-[#0A1128] text-white'
                      : 'bg-white text-slate-700 ring-1 ring-slate-200'
                  }`}
                >
                  Ask a Mechanic Q&amp;A
                </button>
              </div>
            </div>

            {tab === 'inspections' ? (
              <MechanicInspectionsPanel onMessage={setMsg} />
            ) : tab === 'qa' ? (
              <MechanicQaTab onMessage={setMsg} />
            ) : shownTasks.length === 0 ? (
              <EmptyState
                title={
                  tab === 'active'
                    ? 'No Active Repair Tasks Assigned'
                    : 'No Completed or Rejected History Yet'
                }
                description="Tasks assigned exclusively to your mechanic profile by the workshop administrator will appear here."
              />
            ) : (
              <div className="space-y-4">
                {shownTasks.map((task) => (
                  <article
                    key={task.id}
                    className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
                  >
                    <div className="flex flex-wrap items-start justify-between gap-3 border-b border-slate-100 pb-4">
                      <div>
                        <div className="flex flex-wrap items-center gap-2">
                          <h3 className="text-base font-bold text-slate-900">
                            {task.taskTitle}
                          </h3>
                          <span className="rounded-full bg-orange-100 px-2.5 py-0.5 text-xs font-bold text-orange-800">
                            {task.status}
                          </span>
                        </div>
                        <p className="mt-1 text-xs font-semibold text-slate-700">
                          {task.vehicleSummary} ({task.registrationNumber}) &bull;{' '}
                          {task.departmentName}
                        </p>
                        {task.taskDescription && (
                          <p className="mt-1 text-xs text-slate-500">{task.taskDescription}</p>
                        )}
                      </div>

                      {/* Workflow Action Buttons */}
                      <div className="flex flex-wrap gap-2">
                        {task.status === 'ASSIGNED' && (
                          <>
                            <button
                              type="button"
                              onClick={() =>
                                runTaskAction(
                                  () => acceptMechanicTask(task.id),
                                  `Accepted task: ${task.taskTitle}`
                                )
                              }
                              className="inline-flex items-center gap-1 rounded-lg bg-emerald-600 px-3 py-1.5 text-xs font-bold text-white hover:bg-emerald-700"
                            >
                              <Check className="h-3.5 w-3.5" />
                              Accept
                            </button>
                            <button
                              type="button"
                              onClick={() => {
                                const reason = rejectInputs[task.id];
                                if (!reason?.trim()) {
                                  setMsg({
                                    type: 'error',
                                    text: 'Enter a rejection reason in the note box below first.',
                                  });
                                  return;
                                }
                                runTaskAction(
                                  () => rejectMechanicTask(task.id, reason),
                                  `Rejected task: ${task.taskTitle}`
                                );
                              }}
                              className="inline-flex items-center gap-1 rounded-lg bg-red-600 px-3 py-1.5 text-xs font-bold text-white hover:bg-red-700"
                            >
                              <XCircle className="h-3.5 w-3.5" />
                              Reject
                            </button>
                          </>
                        )}

                        {(task.status === 'ACCEPTED' ||
                          task.status === 'ON_HOLD' ||
                          task.status === 'ASSIGNED') && (
                          <button
                            type="button"
                            onClick={() =>
                              runTaskAction(
                                () => startMechanicTask(task.id),
                                `Started work on: ${task.taskTitle}`
                              )
                            }
                            className="inline-flex items-center gap-1 rounded-lg bg-orange-500 px-3 py-1.5 text-xs font-bold text-white hover:bg-orange-600"
                          >
                            <PlayCircle className="h-3.5 w-3.5" />
                            Start Work
                          </button>
                        )}

                        {task.status === 'IN_PROGRESS' && (
                          <>
                            <button
                              type="button"
                              onClick={() =>
                                runTaskAction(
                                  () => holdMechanicTask(task.id, noteInputs[task.id] || ''),
                                  `Task placed on hold.`
                                )
                              }
                              className="inline-flex items-center gap-1 rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700"
                            >
                              <PauseCircle className="h-3.5 w-3.5" />
                              Hold
                            </button>
                            <button
                              type="button"
                              onClick={() =>
                                runTaskAction(
                                  () => completeMechanicTask(task.id),
                                  `Marked completed: ${task.taskTitle}`
                                )
                              }
                              className="inline-flex items-center gap-1 rounded-lg bg-emerald-600 px-3 py-1.5 text-xs font-bold text-white hover:bg-emerald-700"
                            >
                              <CheckCircle2 className="h-3.5 w-3.5" />
                              Mark Completed
                            </button>
                          </>
                        )}
                      </div>
                    </div>

                    {/* Reject Reason helper when ASSIGNED */}
                    {task.status === 'ASSIGNED' && (
                      <div className="mt-3">
                        <input
                          type="text"
                          placeholder="Optional rejection reason (required only if rejecting)..."
                          value={rejectInputs[task.id] || ''}
                          onChange={(e) =>
                            setRejectInputs((p) => ({ ...p, [task.id]: e.target.value }))
                          }
                          className="w-full rounded-lg border border-slate-200 bg-slate-50 px-3 py-1.5 text-xs"
                        />
                      </div>
                    )}

                    {/* Notes, Parts & Photos */}
                    <div className="mt-4 space-y-4 text-xs">
                      {task.mechanicNotes?.length > 0 && (
                        <div className="rounded-xl bg-slate-50 p-3">
                          <p className="font-bold text-slate-700 uppercase">Work Notes</p>
                          <ul className="mt-1 space-y-1 text-slate-600">
                            {task.mechanicNotes.map((n, idx) => (
                              <li key={idx}>&bull; {n.note}</li>
                            ))}
                          </ul>
                        </div>
                      )}

                      {task.partsUsed?.length > 0 && (
                        <div className="rounded-xl bg-slate-50 p-3">
                          <p className="font-bold text-slate-700 uppercase">Parts Used</p>
                          <ul className="mt-1 space-y-1 text-slate-600">
                            {task.partsUsed.map((part, idx) => (
                              <li key={idx}>
                                &bull; {part.partName}{' '}
                                {part.partNumber ? `(${part.partNumber})` : ''} &times;{' '}
                                {part.quantity} @ ₹{part.unitCost}
                              </li>
                            ))}
                          </ul>
                        </div>
                      )}

                      {(task.beforePhotos?.length > 0 || task.afterPhotos?.length > 0) && (
                        <div className="flex flex-wrap gap-3">
                          {task.beforePhotos?.map((url, idx) => (
                            <div key={`b-${idx}`} className="space-y-1">
                              <span className="block text-[10px] font-bold text-blue-700 uppercase">
                                Before #{idx + 1}
                              </span>
                              <img
                                src={resolveMediaUrl(url)}
                                alt="Before repair"
                                className="h-16 w-24 rounded-lg border border-slate-200 object-cover"
                              />
                            </div>
                          ))}
                          {task.afterPhotos?.map((url, idx) => (
                            <div key={`a-${idx}`} className="space-y-1">
                              <span className="block text-[10px] font-bold text-emerald-700 uppercase">
                                After #{idx + 1}
                              </span>
                              <img
                                src={resolveMediaUrl(url)}
                                alt="After repair"
                                className="h-16 w-24 rounded-lg border border-slate-200 object-cover"
                              />
                            </div>
                          ))}
                        </div>
                      )}

                      {task.status !== 'COMPLETED' && task.status !== 'REJECTED' && (
                        <div className="grid gap-3 border-t border-slate-100 pt-3 sm:grid-cols-2">
                          {/* Add Note */}
                          <form
                            onSubmit={(e) => {
                              e.preventDefault();
                              const val = noteInputs[task.id];
                              if (!val?.trim()) return;
                              runTaskAction(
                                () => addMechanicTaskNote(task.id, val),
                                'Work note added.'
                              ).then(() =>
                                setNoteInputs((p) => ({ ...p, [task.id]: '' }))
                              );
                            }}
                            className="flex gap-2"
                          >
                            <input
                              type="text"
                              placeholder="Add work note..."
                              value={noteInputs[task.id] || ''}
                              onChange={(e) =>
                                setNoteInputs((p) => ({ ...p, [task.id]: e.target.value }))
                              }
                              className="flex-1 rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs"
                            />
                            <button
                              type="submit"
                              className="rounded-lg bg-[#0A1128] px-3 py-1.5 text-xs font-bold text-white"
                            >
                              Note
                            </button>
                          </form>

                          {/* Before / After Photo Upload */}
                          <div className="flex flex-wrap items-center gap-2">
                            <label className="inline-flex cursor-pointer items-center gap-1 rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs font-semibold text-slate-700 hover:border-blue-400">
                              <ImagePlus className="h-3.5 w-3.5 text-blue-600" />
                              {uploadingPhotoFor === `${task.id}-BEFORE`
                                ? 'Uploading...'
                                : 'Before Photo'}
                              <input
                                type="file"
                                accept="image/*"
                                className="hidden"
                                onChange={(e) =>
                                  handlePhotoUpload(task.id, 'BEFORE', e.target.files?.[0])
                                }
                              />
                            </label>
                            <label className="inline-flex cursor-pointer items-center gap-1 rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs font-semibold text-slate-700 hover:border-emerald-400">
                              <ImagePlus className="h-3.5 w-3.5 text-emerald-600" />
                              {uploadingPhotoFor === `${task.id}-AFTER`
                                ? 'Uploading...'
                                : 'After Photo'}
                              <input
                                type="file"
                                accept="image/*"
                                className="hidden"
                                onChange={(e) =>
                                  handlePhotoUpload(task.id, 'AFTER', e.target.files?.[0])
                                }
                              />
                            </label>
                          </div>

                          {/* Report Part Used */}
                          <form
                            onSubmit={(e) => {
                              e.preventDefault();
                              const pf = partForms[task.id];
                              if (!pf?.partName?.trim()) return;
                              runTaskAction(
                                () =>
                                  reportMechanicPartUsed(task.id, {
                                    partName: pf.partName,
                                    partNumber: pf.partNumber || '',
                                    quantity: Number(pf.quantity || 1),
                                    unitCost: Number(pf.unitCost || 0),
                                  }),
                                'Part usage reported.'
                              ).then(() =>
                                setPartForms((p) => ({
                                  ...p,
                                  [task.id]: {
                                    partName: '',
                                    partNumber: '',
                                    quantity: 1,
                                    unitCost: '',
                                  },
                                }))
                              );
                            }}
                            className="flex flex-wrap gap-2 sm:col-span-2"
                          >
                            <input
                              type="text"
                              placeholder="Part used (e.g. Oil Filter)"
                              value={partForms[task.id]?.partName || ''}
                              onChange={(e) =>
                                setPartForms((p) => ({
                                  ...p,
                                  [task.id]: { ...(p[task.id] || {}), partName: e.target.value },
                                }))
                              }
                              className="flex-1 rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs"
                            />
                            <input
                              type="number"
                              min="1"
                              placeholder="Qty"
                              value={partForms[task.id]?.quantity ?? 1}
                              onChange={(e) =>
                                setPartForms((p) => ({
                                  ...p,
                                  [task.id]: { ...(p[task.id] || {}), quantity: e.target.value },
                                }))
                              }
                              className="w-16 rounded-lg border border-slate-300 px-2 py-1.5 text-xs"
                            />
                            <input
                              type="number"
                              min="0"
                              step="0.01"
                              placeholder="Unit ₹"
                              value={partForms[task.id]?.unitCost || ''}
                              onChange={(e) =>
                                setPartForms((p) => ({
                                  ...p,
                                  [task.id]: { ...(p[task.id] || {}), unitCost: e.target.value },
                                }))
                              }
                              className="w-24 rounded-lg border border-slate-300 px-2 py-1.5 text-xs"
                            />
                            <button
                              type="submit"
                              className="inline-flex items-center gap-1 rounded-lg bg-orange-500 px-3 py-1.5 text-xs font-bold text-white"
                            >
                              <Plus className="h-3.5 w-3.5" />
                              Report Part
                            </button>
                          </form>
                        </div>
                      )}
                    </div>
                  </article>
                ))}
              </div>
            )}
          </div>

          <aside className="h-fit rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
            <h2 className="text-base font-bold text-slate-900">Specialist Profile</h2>
            <dl className="mt-4 space-y-3 text-sm">
              <div>
                <dt className="text-xs text-slate-500">Employee Code</dt>
                <dd className="font-semibold text-slate-900">{profile?.employeeCode}</dd>
              </div>
              <div>
                <dt className="text-xs text-slate-500">Department</dt>
                <dd className="font-semibold text-slate-900">{profile?.department}</dd>
              </div>
              <div>
                <dt className="text-xs text-slate-500">Specializations</dt>
                <dd className="mt-1 flex flex-wrap gap-1.5">
                  {(profile?.specializations?.length
                    ? profile.specializations
                    : [profile?.specialization]
                  )
                    .filter(Boolean)
                    .map((sp) => (
                      <span
                        key={sp}
                        className="rounded-md bg-slate-100 px-2 py-0.5 text-xs font-semibold text-slate-700"
                      >
                        {sp}
                      </span>
                    ))}
                </dd>
              </div>
              <div>
                <dt className="text-xs text-slate-500">Experience</dt>
                <dd className="font-semibold text-slate-900">
                  {profile?.experienceYears ?? 0} years
                </dd>
                {profile?.experienceSummary && (
                  <p className="mt-1 text-xs text-slate-500">{profile.experienceSummary}</p>
                )}
              </div>
              {profile?.certifications?.length > 0 && (
                <div>
                  <dt className="text-xs text-slate-500">Certifications</dt>
                  <dd className="mt-1 flex flex-wrap gap-1.5">
                    {profile.certifications.map((c) => (
                      <span
                        key={c}
                        className="rounded-full bg-orange-50 px-2.5 py-0.5 text-xs font-semibold text-orange-700"
                      >
                        {c}
                      </span>
                    ))}
                  </dd>
                </div>
              )}
            </dl>
          </aside>
        </div>
      </section>
    </div>
  );
}
