import { useCallback, useEffect, useState } from 'react';
import {
  AlertCircle,
  Calendar,
  CheckCircle2,
  ClipboardList,
  IndianRupee,
  Loader2,
  Plus,
  Users,
  Wrench,
  X,
} from 'lucide-react';
import { ErrorState, LoadingState } from '../components/StateFeedback';
import { useAuth } from '../hooks/useAuth';
import {
  createAdminMechanic,
  fetchAdminCustomers,
  fetchAdminDashboard,
  fetchAdminMechanics,
  updateAdminCustomerStatus,
  updateAdminMechanic,
  updateAdminMechanicStatus,
} from '../services/dashboardService';
import { fetchAdminDepartments } from '../services/workshopService';
import AdminAnalyticsTab from './AdminAnalyticsTab';
import AdminBookingsTab from './AdminBookingsTab';
import AdminCustomersTab from './AdminCustomersTab';
import AdminDepartmentsTab from './AdminDepartmentsTab';
import AdminInspectionsTab from './AdminInspectionsTab';
import AdminInvoicesTab from './AdminInvoicesTab';
import AdminJobCardsTab from './AdminJobCardsTab';
import AdminKnowledgeQaTab from './AdminKnowledgeQaTab';
import AdminMechanicsTab from './AdminMechanicsTab';
import AdminOrdersTab from './AdminOrdersTab';
import AdminProductsTab from './AdminProductsTab';
import AdminRoadsideTab from './AdminRoadsideTab';

const emptyMechanicForm = {
  fullName: '',
  email: '',
  phone: '',
  password: '',
  employeeCode: '',
  departmentId: '',
  department: '',
  specializations: '',
  experienceYears: 2,
  experienceSummary: '',
  certifications: '',
  bio: '',
  available: true,
};

export default function AdminDashboardPage() {
  const { user } = useAuth();
  const [tab, setTab] = useState('overview');
  const [stats, setStats] = useState(null);
  const [mechanics, setMechanics] = useState([]);
  const [customers, setCustomers] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [actionMsg, setActionMsg] = useState(null);

  const [showModal, setShowModal] = useState(false);
  const [editingUserId, setEditingUserId] = useState(null);
  const [mechForm, setMechForm] = useState(emptyMechanicForm);
  const [savingMech, setSavingMech] = useState(false);

  const loadAll = useCallback(async () => {
    try {
      const [dashRes, mechRes, custRes, deptRes] = await Promise.all([
        fetchAdminDashboard(),
        fetchAdminMechanics(),
        fetchAdminCustomers(),
        fetchAdminDepartments(),
      ]);
      setStats(dashRes.data);
      setMechanics(Array.isArray(mechRes.data) ? mechRes.data : []);
      setCustomers(Array.isArray(custRes.data) ? custRes.data : []);
      setDepartments(Array.isArray(deptRes.data) ? deptRes.data : []);
      setError(null);
    } catch (err) {
      setError(err?.response?.data?.message || 'Unable to load admin workshop data.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    let active = true;
    Promise.all([
      fetchAdminDashboard(),
      fetchAdminMechanics(),
      fetchAdminCustomers(),
      fetchAdminDepartments(),
    ])
      .then(([dashRes, mechRes, custRes, deptRes]) => {
        if (!active) return;
        setStats(dashRes.data);
        setMechanics(Array.isArray(mechRes.data) ? mechRes.data : []);
        setCustomers(Array.isArray(custRes.data) ? custRes.data : []);
        setDepartments(Array.isArray(deptRes.data) ? deptRes.data : []);
        setError(null);
      })
      .catch((err) => {
        if (!active) return;
        setError(err?.response?.data?.message || 'Unable to load admin workshop data.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const openCreateModal = () => {
    setEditingUserId(null);
    setMechForm({
      ...emptyMechanicForm,
      departmentId: departments[0]?.id || '',
      department: departments[0]?.name || '',
    });
    setActionMsg(null);
    setShowModal(true);
  };

  const openEditModal = (mech) => {
    setEditingUserId(mech.userId);
    const specsText = (
      mech.specializations?.length ? mech.specializations : [mech.specialization]
    )
      .filter(Boolean)
      .join(', ');
    setMechForm({
      fullName: mech.fullName || '',
      email: mech.email || '',
      phone: mech.phone || '',
      password: '',
      employeeCode: mech.employeeCode || '',
      departmentId: mech.departmentId || '',
      department: mech.department || '',
      specializations: specsText,
      experienceYears: mech.experienceYears ?? 0,
      experienceSummary: mech.experienceSummary || '',
      certifications: (mech.certifications || []).join(', '),
      bio: mech.bio || '',
      available: Boolean(mech.available),
    });
    setActionMsg(null);
    setShowModal(true);
  };

  const handleSaveMechanic = async (e) => {
    e.preventDefault();
    setSavingMech(true);
    setActionMsg(null);

    const certs = mechForm.certifications
      .split(',')
      .map((s) => s.trim())
      .filter(Boolean);
    const specs = mechForm.specializations
      .split(',')
      .map((s) => s.trim())
      .filter(Boolean);

    try {
      const payload = {
        fullName: mechForm.fullName,
        phone: mechForm.phone,
        departmentId: mechForm.departmentId || null,
        department: mechForm.department,
        specializations: specs,
        specialization: specs[0] || '',
        experienceYears: Number(mechForm.experienceYears),
        experienceSummary: mechForm.experienceSummary,
        certifications: certs,
        bio: mechForm.bio,
        available: mechForm.available,
      };
      if (editingUserId) {
        await updateAdminMechanic(editingUserId, payload);
        setActionMsg({ type: 'success', text: 'Mechanic profile updated.' });
      } else {
        await createAdminMechanic({
          ...payload,
          email: mechForm.email,
          password: mechForm.password,
          employeeCode: mechForm.employeeCode,
        });
        setActionMsg({ type: 'success', text: 'New specialist mechanic created.' });
      }
      setShowModal(false);
      await loadAll();
    } catch (err) {
      setActionMsg({
        type: 'error',
        text: err?.response?.data?.message || 'Failed to save mechanic details.',
      });
    } finally {
      setSavingMech(false);
    }
  };

  const handleToggleMechanicStatus = async (mech) => {
    setActionMsg(null);
    try {
      await updateAdminMechanicStatus(mech.userId, !mech.active);
      setActionMsg({
        type: 'success',
        text: `${mech.fullName} is now ${!mech.active ? 'active' : 'deactivated'}.`,
      });
      await loadAll();
    } catch (err) {
      setActionMsg({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to change mechanic status.',
      });
    }
  };

  const handleToggleCustomerStatus = async (cust) => {
    setActionMsg(null);
    try {
      await updateAdminCustomerStatus(cust.userId, !cust.active);
      setActionMsg({
        type: 'success',
        text: `${cust.fullName} is now ${!cust.active ? 'active' : 'deactivated'}.`,
      });
      await loadAll();
    } catch (err) {
      setActionMsg({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to change customer status.',
      });
    }
  };

  if (loading) {
    return (
      <div className="mx-auto max-w-7xl px-4 py-12">
        <LoadingState message="Loading workshop admin dashboard..." />
      </div>
    );
  }

  if (error) {
    return (
      <div className="mx-auto max-w-7xl px-4 py-12">
        <ErrorState message={error} onRetry={loadAll} />
      </div>
    );
  }

  const statCards = [
    { label: 'Total Customers', value: stats?.totalCustomers ?? 0, icon: Users },
    { label: 'Total Mechanics', value: stats?.totalMechanics ?? 0, icon: Wrench },
    { label: "Today's Bookings", value: stats?.todaysBookings ?? 0, icon: Calendar },
    { label: 'Pending Jobs', value: stats?.pendingJobs ?? 0, icon: ClipboardList },
    { label: 'Completed Jobs', value: stats?.completedJobs ?? 0, icon: CheckCircle2 },
    {
      label: 'Revenue Overview',
      value: `₹${Number(stats?.revenueOverview ?? 0).toLocaleString()}`,
      icon: IndianRupee,
    },
  ];

  const tabs = [
    { id: 'overview', label: 'Overview' },
    { id: 'analytics', label: 'Garage Analytics' },
    { id: 'bookings', label: 'Bookings' },
    { id: 'jobcards', label: 'Job Cards & Assignments' },
    { id: 'invoices', label: 'Invoices' },
    { id: 'products', label: 'Spare Parts & Stock' },
    { id: 'orders', label: 'Parts Orders' },
    { id: 'inspections', label: 'Inspections' },
    { id: 'roadside', label: 'Roadside Dispatch' },
    { id: 'knowledge', label: 'Knowledge & Q&A' },
    { id: 'departments', label: 'Departments & Services' },
    { id: 'mechanics', label: `Mechanics (${mechanics.length})` },
    { id: 'customers', label: `Customers (${customers.length})` },
  ];

  return (
    <div className="bg-slate-50">
      <section className="bg-[#0A1128] py-10 text-white">
        <div className="mx-auto flex max-w-7xl flex-col justify-between gap-4 px-4 sm:flex-row sm:items-center sm:px-6 lg:px-8">
          <div>
            <p className="text-xs font-bold tracking-[0.18em] text-orange-400 uppercase">
              Workshop Administrator Console
            </p>
            <h1 className="mt-1 text-2xl font-extrabold sm:text-3xl">
              Welcome, {user?.fullName}
            </h1>
          </div>
          <button
            type="button"
            onClick={openCreateModal}
            className="inline-flex items-center gap-2 rounded-xl bg-orange-500 px-4 py-2.5 text-sm font-bold text-white transition hover:bg-orange-600"
          >
            <Plus className="h-4 w-4" />
            Add Mechanic
          </button>
        </div>
      </section>

      <section className="mx-auto max-w-7xl space-y-6 px-4 py-8 sm:px-6 lg:px-8">
        {actionMsg && (
          <div
            className={`flex items-center gap-2 rounded-xl border p-4 text-sm font-medium ${
              actionMsg.type === 'success'
                ? 'border-emerald-200 bg-emerald-50 text-emerald-900'
                : 'border-red-200 bg-red-50 text-red-900'
            }`}
          >
            {actionMsg.type === 'success' ? (
              <CheckCircle2 className="h-4 w-4 shrink-0" />
            ) : (
              <AlertCircle className="h-4 w-4 shrink-0" />
            )}
            <span>{actionMsg.text}</span>
          </div>
        )}

        {/* Metrics */}
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {statCards.map((card) => {
            const Icon = card.icon;
            return (
              <div
                key={card.label}
                className="flex items-center justify-between rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
              >
                <div>
                  <p className="text-xs font-semibold tracking-wider text-slate-500 uppercase">
                    {card.label}
                  </p>
                  <p className="mt-2 text-2xl font-extrabold text-slate-900">{card.value}</p>
                </div>
                <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-[#0A1128] text-orange-400">
                  <Icon className="h-5 w-5" />
                </div>
              </div>
            );
          })}
        </div>

        {/* Tabs */}
        <div className="flex flex-wrap gap-2 border-b border-slate-200 pb-3">
          {tabs.map((item) => (
            <button
              key={item.id}
              type="button"
              onClick={() => setTab(item.id)}
              className={`rounded-xl px-4 py-2 text-sm font-semibold transition ${
                tab === item.id
                  ? 'bg-[#0A1128] text-white'
                  : 'bg-white text-slate-700 hover:bg-slate-100'
              }`}
            >
              {item.label}
            </button>
          ))}
        </div>

        {tab === 'overview' && (
          <div className="grid gap-6 md:grid-cols-2">
            <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
              <h2 className="text-lg font-bold text-slate-900">Workshop Operations Overview</h2>
              <p className="mt-2 text-sm text-slate-600">
                Active mechanics: <strong>{stats?.activeMechanics ?? 0}</strong> of{' '}
                <strong>{stats?.totalMechanics ?? 0}</strong> &bull; Active departments:{' '}
                <strong>{departments.filter((d) => d.active).length}</strong>.
              </p>
              <div className="mt-4 flex flex-wrap gap-2">
                <button
                  type="button"
                  onClick={() => setTab('bookings')}
                  className="rounded-xl bg-orange-500 px-4 py-2 text-xs font-bold text-white"
                >
                  Manage Bookings
                </button>
                <button
                  type="button"
                  onClick={() => setTab('jobcards')}
                  className="rounded-xl bg-[#0A1128] px-4 py-2 text-xs font-bold text-white"
                >
                  Job Cards &amp; Assignments
                </button>
                <button
                  type="button"
                  onClick={() => setTab('departments')}
                  className="rounded-xl border border-slate-300 px-4 py-2 text-xs font-semibold text-slate-700"
                >
                  Departments &amp; Services
                </button>
              </div>
            </div>

            <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
              <h2 className="text-lg font-bold text-slate-900">Customer &amp; Fleet Directory</h2>
              <p className="mt-2 text-sm text-slate-600">
                Manage {customers.length} registered customer accounts, inspect vehicle service
                history, or register new customer vehicles.
              </p>
              <button
                type="button"
                onClick={() => setTab('customers')}
                className="mt-4 rounded-xl border border-slate-300 px-4 py-2 text-xs font-semibold text-slate-800 hover:border-orange-400"
              >
                Open Customer &amp; Vehicle Manager
              </button>
            </div>
          </div>
        )}

        {tab === 'bookings' && (
          <AdminBookingsTab
            onMessage={setActionMsg}
            onJobCardCreated={() => {
              loadAll();
              setTab('jobcards');
            }}
          />
        )}

        {tab === 'jobcards' && (
          <AdminJobCardsTab
            mechanics={mechanics}
            onMessage={setActionMsg}
            onRefreshDashboard={loadAll}
          />
        )}

        {tab === 'invoices' && (
          <AdminInvoicesTab onMessage={setActionMsg} onRefreshDashboard={loadAll} />
        )}

        {tab === 'products' && <AdminProductsTab onMessage={setActionMsg} />}

        {tab === 'orders' && (
          <AdminOrdersTab onMessage={setActionMsg} onRefreshDashboard={loadAll} />
        )}

        {tab === 'inspections' && (
          <AdminInspectionsTab mechanics={mechanics} onMessage={setActionMsg} />
        )}

        {tab === 'roadside' && <AdminRoadsideTab onMessage={setActionMsg} />}

        {tab === 'analytics' && <AdminAnalyticsTab />}

        {tab === 'knowledge' && <AdminKnowledgeQaTab onMessage={setActionMsg} />}

        {tab === 'departments' && <AdminDepartmentsTab onMessage={setActionMsg} />}

        {tab === 'mechanics' && (
          <AdminMechanicsTab
            mechanics={mechanics}
            onAddMechanic={openCreateModal}
            onEditMechanic={openEditModal}
            onToggleMechanicStatus={handleToggleMechanicStatus}
            onMessage={setActionMsg}
          />
        )}

        {tab === 'customers' && (
          <AdminCustomersTab
            customers={customers}
            onCustomersUpdated={setCustomers}
            onToggleCustomerStatus={handleToggleCustomerStatus}
            onMessage={setActionMsg}
          />
        )}
      </section>

      {/* Add / Edit Mechanic Modal */}
      {showModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4">
          <div className="max-h-[90vh] w-full max-w-xl overflow-y-auto rounded-2xl bg-white p-6 shadow-2xl">
            <div className="flex items-center justify-between border-b border-slate-100 pb-3">
              <h2 className="text-lg font-bold text-slate-900">
                {editingUserId ? 'Edit Specialist Mechanic' : 'Add Specialist Mechanic'}
              </h2>
              <button
                type="button"
                onClick={() => setShowModal(false)}
                className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <form onSubmit={handleSaveMechanic} className="mt-5 space-y-4">
              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <label className="text-xs font-semibold text-slate-700">Full Name *</label>
                  <input
                    required
                    type="text"
                    value={mechForm.fullName}
                    onChange={(e) => setMechForm((p) => ({ ...p, fullName: e.target.value }))}
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
                <div>
                  <label className="text-xs font-semibold text-slate-700">Phone *</label>
                  <input
                    required
                    type="tel"
                    value={mechForm.phone}
                    onChange={(e) => setMechForm((p) => ({ ...p, phone: e.target.value }))}
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
              </div>

              {!editingUserId && (
                <div className="grid gap-4 sm:grid-cols-2">
                  <div>
                    <label className="text-xs font-semibold text-slate-700">Email *</label>
                    <input
                      required
                      type="email"
                      value={mechForm.email}
                      onChange={(e) => setMechForm((p) => ({ ...p, email: e.target.value }))}
                      className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                    />
                  </div>
                  <div>
                    <label className="text-xs font-semibold text-slate-700">
                      Initial Password *
                    </label>
                    <input
                      required
                      minLength={8}
                      type="password"
                      value={mechForm.password}
                      onChange={(e) => setMechForm((p) => ({ ...p, password: e.target.value }))}
                      className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                    />
                  </div>
                </div>
              )}

              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <label className="text-xs font-semibold text-slate-700">Department *</label>
                  <select
                    required
                    value={mechForm.departmentId}
                    onChange={(e) => {
                      const dept = departments.find((d) => d.id === e.target.value);
                      setMechForm((p) => ({
                        ...p,
                        departmentId: e.target.value,
                        department: dept?.name || p.department,
                      }));
                    }}
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  >
                    <option value="">Choose department...</option>
                    {departments.map((d) => (
                      <option key={d.id} value={d.id}>
                        {d.name}
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="text-xs font-semibold text-slate-700">
                    Specializations (Comma-separated) *
                  </label>
                  <input
                    required
                    type="text"
                    value={mechForm.specializations}
                    onChange={(e) =>
                      setMechForm((p) => ({ ...p, specializations: e.target.value }))
                    }
                    placeholder="Engine Diagnostics, Brake Systems"
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
              </div>

              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <label className="text-xs font-semibold text-slate-700">
                    Experience (Years)
                  </label>
                  <input
                    type="number"
                    min={0}
                    max={60}
                    value={mechForm.experienceYears}
                    onChange={(e) =>
                      setMechForm((p) => ({ ...p, experienceYears: e.target.value }))
                    }
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
                <div>
                  <label className="text-xs font-semibold text-slate-700">
                    Certifications (Comma-separated)
                  </label>
                  <input
                    type="text"
                    value={mechForm.certifications}
                    onChange={(e) =>
                      setMechForm((p) => ({ ...p, certifications: e.target.value }))
                    }
                    placeholder="ASE Master, EV Safety"
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
              </div>

              <div>
                <label className="text-xs font-semibold text-slate-700">Experience Summary</label>
                <textarea
                  rows={2}
                  value={mechForm.experienceSummary}
                  onChange={(e) =>
                    setMechForm((p) => ({ ...p, experienceSummary: e.target.value }))
                  }
                  placeholder="Summary of diagnostic and repair background..."
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>

              <label className="flex items-center gap-2 text-sm text-slate-700">
                <input
                  type="checkbox"
                  checked={mechForm.available}
                  onChange={(e) => setMechForm((p) => ({ ...p, available: e.target.checked }))}
                  className="h-4 w-4 rounded border-slate-300 text-orange-500"
                />
                Available for workshop assignments
              </label>

              <div className="flex justify-end gap-3 border-t border-slate-100 pt-4">
                <button
                  type="button"
                  onClick={() => setShowModal(false)}
                  className="rounded-xl border border-slate-300 px-4 py-2 text-sm font-semibold text-slate-700"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={savingMech}
                  className="inline-flex items-center gap-2 rounded-xl bg-orange-500 px-5 py-2 text-sm font-bold text-white hover:bg-orange-600 disabled:opacity-60"
                >
                  {savingMech && <Loader2 className="h-4 w-4 animate-spin" />}
                  {editingUserId ? 'Update Mechanic' : 'Create Mechanic'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
