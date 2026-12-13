import { useCallback, useEffect, useState } from 'react';
import { Edit3, ImagePlus, Loader2, Plus, Power, Wrench, X } from 'lucide-react';
import { EmptyState } from '../components/StateFeedback';
import { resolveMediaUrl } from '../services/apiClient';
import {
  createAdminDepartment,
  createAdminService,
  fetchAdminDepartments,
  fetchAdminServices,
  updateAdminDepartment,
  updateAdminDepartmentStatus,
  updateAdminService,
  updateAdminServiceStatus,
  uploadWorkshopImage,
} from '../services/workshopService';

const emptyDeptForm = {
  name: '',
  description: '',
  imageUrl: '',
  displayOrder: 1,
  active: true,
};

const emptySvcForm = {
  departmentId: '',
  name: '',
  description: '',
  basePrice: '',
  estimatedDurationMinutes: 60,
  imageUrl: '',
  active: true,
};

export default function AdminDepartmentsTab({ onMessage }) {
  const [departments, setDepartments] = useState([]);
  const [services, setServices] = useState([]);
  const [selectedDeptId, setSelectedDeptId] = useState('');
  const [loading, setLoading] = useState(true);

  const [deptModal, setDeptModal] = useState(false);
  const [editingDeptId, setEditingDeptId] = useState(null);
  const [deptForm, setDeptForm] = useState(emptyDeptForm);
  const [savingDept, setSavingDept] = useState(false);

  const [svcModal, setSvcModal] = useState(false);
  const [editingSvcId, setEditingSvcId] = useState(null);
  const [svcForm, setSvcForm] = useState(emptySvcForm);
  const [savingSvc, setSavingSvc] = useState(false);
  const [uploadingImage, setUploadingImage] = useState(false);

  const loadData = useCallback(async () => {
    try {
      const [deptRes, svcRes] = await Promise.all([
        fetchAdminDepartments(),
        fetchAdminServices(),
      ]);
      setDepartments(Array.isArray(deptRes.data) ? deptRes.data : []);
      setServices(Array.isArray(svcRes.data) ? svcRes.data : []);
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to load departments and services.',
      });
    } finally {
      setLoading(false);
    }
  }, [onMessage]);

  useEffect(() => {
    let active = true;
    Promise.all([fetchAdminDepartments(), fetchAdminServices()])
      .then(([deptRes, svcRes]) => {
        if (!active) return;
        setDepartments(Array.isArray(deptRes.data) ? deptRes.data : []);
        setServices(Array.isArray(svcRes.data) ? svcRes.data : []);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleImageUpload = async (file, target) => {
    if (!file) return;
    setUploadingImage(true);
    try {
      const res = await uploadWorkshopImage(file, target);
      const url = res.data?.url || '';
      if (target === 'departments') {
        setDeptForm((p) => ({ ...p, imageUrl: url }));
      } else {
        setSvcForm((p) => ({ ...p, imageUrl: url }));
      }
      onMessage?.({ type: 'success', text: 'Image uploaded.' });
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Image upload failed.',
      });
    } finally {
      setUploadingImage(false);
    }
  };

  const handleSaveDept = async (e) => {
    e.preventDefault();
    setSavingDept(true);
    try {
      const payload = {
        ...deptForm,
        displayOrder: Number(deptForm.displayOrder) || 0,
      };
      if (editingDeptId) {
        await updateAdminDepartment(editingDeptId, payload);
        onMessage?.({ type: 'success', text: 'Department updated.' });
      } else {
        await createAdminDepartment(payload);
        onMessage?.({ type: 'success', text: 'Department created.' });
      }
      setDeptModal(false);
      await loadData();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Failed to save department.',
      });
    } finally {
      setSavingDept(false);
    }
  };

  const handleToggleDept = async (dept) => {
    try {
      await updateAdminDepartmentStatus(dept.id, !dept.active);
      onMessage?.({
        type: 'success',
        text: `${dept.name} is now ${!dept.active ? 'active' : 'inactive'}.`,
      });
      await loadData();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to update department status.',
      });
    }
  };

  const handleSaveSvc = async (e) => {
    e.preventDefault();
    setSavingSvc(true);
    try {
      const payload = {
        ...svcForm,
        basePrice: Number(svcForm.basePrice),
        estimatedDurationMinutes: Number(svcForm.estimatedDurationMinutes),
      };
      if (editingSvcId) {
        await updateAdminService(editingSvcId, payload);
        onMessage?.({ type: 'success', text: 'Workshop service updated.' });
      } else {
        await createAdminService(payload);
        onMessage?.({ type: 'success', text: 'Workshop service added.' });
      }
      setSvcModal(false);
      await loadData();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Failed to save service.',
      });
    } finally {
      setSavingSvc(false);
    }
  };

  const handleToggleSvc = async (svc) => {
    try {
      await updateAdminServiceStatus(svc.id, !svc.active);
      onMessage?.({
        type: 'success',
        text: `${svc.name} is now ${!svc.active ? 'active' : 'inactive'}.`,
      });
      await loadData();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to update service status.',
      });
    }
  };

  const visibleServices = selectedDeptId
    ? services.filter((s) => s.departmentId === selectedDeptId)
    : services;

  if (loading) {
    return <p className="py-8 text-center text-sm text-slate-500">Loading catalog...</p>;
  }

  return (
    <div className="space-y-8">
      {/* Departments */}
      <div className="space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h2 className="text-lg font-bold text-slate-900">Service Departments</h2>
            <p className="text-xs text-slate-500">
              Manage workshop departments dynamically—no department names are hardcoded.
            </p>
          </div>
          <button
            type="button"
            onClick={() => {
              setEditingDeptId(null);
              setDeptForm({ ...emptyDeptForm, displayOrder: departments.length + 1 });
              setDeptModal(true);
            }}
            className="inline-flex items-center gap-1.5 rounded-xl bg-[#0A1128] px-4 py-2 text-xs font-bold text-white hover:bg-orange-500"
          >
            <Plus className="h-4 w-4" />
            Add Department
          </button>
        </div>

        {departments.length === 0 ? (
          <EmptyState
            title="No Service Departments Configured"
            description="Add your workshop service departments to organize repair bays and services."
          />
        ) : (
          <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
            {departments.map((dept) => (
              <div
                key={dept.id}
                className="flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
              >
                <div>
                  <div className="flex items-start justify-between gap-2">
                    <h3 className="text-base font-bold text-slate-900">{dept.name}</h3>
                    <span
                      className={`shrink-0 rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                        dept.active
                          ? 'bg-emerald-100 text-emerald-800'
                          : 'bg-red-100 text-red-800'
                      }`}
                    >
                      {dept.active ? 'Active' : 'Inactive'}
                    </span>
                  </div>
                  <p className="mt-2 text-xs leading-relaxed text-slate-600">
                    {dept.description || 'No description'}
                  </p>
                  <p className="mt-3 text-xs font-semibold text-orange-600">
                    {dept.serviceCount} service{dept.serviceCount === 1 ? '' : 's'}
                  </p>
                </div>

                <div className="mt-4 flex flex-wrap gap-2 border-t border-slate-100 pt-3">
                  <button
                    type="button"
                    onClick={() => {
                      setEditingDeptId(dept.id);
                      setDeptForm({
                        name: dept.name,
                        description: dept.description || '',
                        imageUrl: dept.imageUrl || '',
                        displayOrder: dept.displayOrder ?? 1,
                        active: dept.active,
                      });
                      setDeptModal(true);
                    }}
                    className="inline-flex items-center gap-1 rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs font-semibold text-slate-700 hover:border-orange-400"
                  >
                    <Edit3 className="h-3.5 w-3.5" />
                    Edit
                  </button>
                  <button
                    type="button"
                    onClick={() => handleToggleDept(dept)}
                    className={`inline-flex items-center gap-1 rounded-lg px-2.5 py-1.5 text-xs font-semibold text-white ${
                      dept.active ? 'bg-red-600 hover:bg-red-700' : 'bg-emerald-600 hover:bg-emerald-700'
                    }`}
                  >
                    <Power className="h-3.5 w-3.5" />
                    {dept.active ? 'Deactivate' : 'Activate'}
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      setEditingSvcId(null);
                      setSvcForm({ ...emptySvcForm, departmentId: dept.id });
                      setSvcModal(true);
                    }}
                    className="ml-auto inline-flex items-center gap-1 rounded-lg bg-orange-50 px-2.5 py-1.5 text-xs font-semibold text-orange-700 hover:bg-orange-100"
                  >
                    <Plus className="h-3.5 w-3.5" />
                    Add Service
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      {/* Services Table */}
      <div className="space-y-4 border-t border-slate-200 pt-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h2 className="text-lg font-bold text-slate-900">Workshop Services</h2>
            <p className="text-xs text-slate-500">
              Configure descriptions, base prices, estimated durations, and service images.
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <select
              value={selectedDeptId}
              onChange={(e) => setSelectedDeptId(e.target.value)}
              className="rounded-xl border border-slate-300 bg-white px-3 py-2 text-xs font-semibold text-slate-700"
            >
              <option value="">All Departments</option>
              {departments.map((d) => (
                <option key={d.id} value={d.id}>
                  {d.name}
                </option>
              ))}
            </select>
            <button
              type="button"
              disabled={departments.length === 0}
              onClick={() => {
                setEditingSvcId(null);
                setSvcForm({
                  ...emptySvcForm,
                  departmentId: selectedDeptId || departments[0]?.id || '',
                });
                setSvcModal(true);
              }}
              className="inline-flex items-center gap-1.5 rounded-xl bg-orange-500 px-4 py-2 text-xs font-bold text-white hover:bg-orange-600 disabled:opacity-50"
            >
              <Wrench className="h-3.5 w-3.5" />
              Add Service
            </button>
          </div>
        </div>

        {visibleServices.length === 0 ? (
          <EmptyState
            title="No Services Found"
            description="Create services under your workshop departments so customers can book them."
          />
        ) : (
          <div className="overflow-x-auto rounded-2xl border border-slate-200 bg-white shadow-sm">
            <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
              <thead className="bg-slate-50 text-xs font-bold text-slate-500 uppercase">
                <tr>
                  <th className="px-5 py-3">Service</th>
                  <th className="px-5 py-3">Department</th>
                  <th className="px-5 py-3">Base Price</th>
                  <th className="px-5 py-3">Duration</th>
                  <th className="px-5 py-3">Status</th>
                  <th className="px-5 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {visibleServices.map((svc) => (
                  <tr key={svc.id} className="hover:bg-slate-50/70">
                    <td className="px-5 py-3.5">
                      <div className="flex items-center gap-3">
                        {svc.imageUrl && (
                          <img
                            src={resolveMediaUrl(svc.imageUrl)}
                            alt={svc.name}
                            className="h-10 w-10 rounded-lg object-cover"
                          />
                        )}
                        <div>
                          <p className="font-bold text-slate-900">{svc.name}</p>
                          <p className="line-clamp-1 max-w-xs text-xs text-slate-500">
                            {svc.description}
                          </p>
                        </div>
                      </div>
                    </td>
                    <td className="px-5 py-3.5 text-xs font-semibold text-slate-700">
                      {svc.departmentName}
                    </td>
                    <td className="px-5 py-3.5 font-bold text-slate-900">₹{svc.basePrice}</td>
                    <td className="px-5 py-3.5 text-slate-600">
                      {svc.estimatedDurationMinutes} mins
                    </td>
                    <td className="px-5 py-3.5">
                      <span
                        className={`rounded-full px-2.5 py-0.5 text-xs font-bold ${
                          svc.active
                            ? 'bg-emerald-100 text-emerald-800'
                            : 'bg-red-100 text-red-800'
                        }`}
                      >
                        {svc.active ? 'Active' : 'Inactive'}
                      </span>
                    </td>
                    <td className="px-5 py-3.5 text-right">
                      <div className="inline-flex gap-2">
                        <button
                          type="button"
                          onClick={() => {
                            setEditingSvcId(svc.id);
                            setSvcForm({
                              departmentId: svc.departmentId,
                              name: svc.name,
                              description: svc.description,
                              basePrice: svc.basePrice,
                              estimatedDurationMinutes: svc.estimatedDurationMinutes,
                              imageUrl: svc.imageUrl || '',
                              active: svc.active,
                            });
                            setSvcModal(true);
                          }}
                          className="rounded-lg border border-slate-300 px-2.5 py-1 text-xs font-semibold text-slate-700 hover:border-orange-400"
                        >
                          Edit
                        </button>
                        <button
                          type="button"
                          onClick={() => handleToggleSvc(svc)}
                          className={`rounded-lg px-2.5 py-1 text-xs font-semibold text-white ${
                            svc.active ? 'bg-red-600' : 'bg-emerald-600'
                          }`}
                        >
                          {svc.active ? 'Deactivate' : 'Activate'}
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Department Modal */}
      {deptModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-2xl">
            <div className="flex items-center justify-between border-b border-slate-100 pb-3">
              <h3 className="text-lg font-bold text-slate-900">
                {editingDeptId ? 'Edit Department' : 'Create Department'}
              </h3>
              <button
                type="button"
                onClick={() => setDeptModal(false)}
                className="rounded-lg p-1 text-slate-500 hover:bg-slate-100"
              >
                <X className="h-5 w-5" />
              </button>
            </div>
            <form onSubmit={handleSaveDept} className="mt-4 space-y-4">
              <div>
                <label className="text-xs font-semibold text-slate-700">Department Name *</label>
                <input
                  required
                  type="text"
                  value={deptForm.name}
                  onChange={(e) => setDeptForm((p) => ({ ...p, name: e.target.value }))}
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <div>
                <label className="text-xs font-semibold text-slate-700">Description</label>
                <textarea
                  rows={3}
                  value={deptForm.description}
                  onChange={(e) => setDeptForm((p) => ({ ...p, description: e.target.value }))}
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="text-xs font-semibold text-slate-700">Display Order</label>
                  <input
                    type="number"
                    min={0}
                    value={deptForm.displayOrder}
                    onChange={(e) =>
                      setDeptForm((p) => ({ ...p, displayOrder: e.target.value }))
                    }
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
                <div>
                  <label className="text-xs font-semibold text-slate-700">Upload Image</label>
                  <label className="mt-1 flex cursor-pointer items-center justify-center gap-1.5 rounded-xl border border-dashed border-slate-300 px-3 py-2 text-xs font-semibold text-slate-700 hover:border-orange-400">
                    <ImagePlus className="h-4 w-4 text-orange-500" />
                    {uploadingImage ? 'Uploading...' : 'Choose File'}
                    <input
                      type="file"
                      accept="image/*"
                      className="hidden"
                      onChange={(e) => handleImageUpload(e.target.files?.[0], 'departments')}
                    />
                  </label>
                </div>
              </div>
              {deptForm.imageUrl && (
                <p className="truncate text-xs text-emerald-700">Image: {deptForm.imageUrl}</p>
              )}
              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setDeptModal(false)}
                  className="rounded-xl border border-slate-300 px-4 py-2 text-xs font-semibold"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={savingDept}
                  className="inline-flex items-center gap-1.5 rounded-xl bg-orange-500 px-4 py-2 text-xs font-bold text-white"
                >
                  {savingDept && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
                  Save Department
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Service Modal */}
      {svcModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4">
          <div className="w-full max-w-lg rounded-2xl bg-white p-6 shadow-2xl">
            <div className="flex items-center justify-between border-b border-slate-100 pb-3">
              <h3 className="text-lg font-bold text-slate-900">
                {editingSvcId ? 'Edit Workshop Service' : 'Add Workshop Service'}
              </h3>
              <button
                type="button"
                onClick={() => setSvcModal(false)}
                className="rounded-lg p-1 text-slate-500 hover:bg-slate-100"
              >
                <X className="h-5 w-5" />
              </button>
            </div>
            <form onSubmit={handleSaveSvc} className="mt-4 space-y-4">
              <div>
                <label className="text-xs font-semibold text-slate-700">Department *</label>
                <select
                  required
                  value={svcForm.departmentId}
                  onChange={(e) => setSvcForm((p) => ({ ...p, departmentId: e.target.value }))}
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                >
                  <option value="">Select department...</option>
                  {departments.map((d) => (
                    <option key={d.id} value={d.id}>
                      {d.name}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="text-xs font-semibold text-slate-700">Service Name *</label>
                <input
                  required
                  type="text"
                  value={svcForm.name}
                  onChange={(e) => setSvcForm((p) => ({ ...p, name: e.target.value }))}
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <div>
                <label className="text-xs font-semibold text-slate-700">Description *</label>
                <textarea
                  required
                  rows={3}
                  value={svcForm.description}
                  onChange={(e) => setSvcForm((p) => ({ ...p, description: e.target.value }))}
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="text-xs font-semibold text-slate-700">Base Price (₹) *</label>
                  <input
                    required
                    type="number"
                    min="1"
                    step="0.01"
                    value={svcForm.basePrice}
                    onChange={(e) => setSvcForm((p) => ({ ...p, basePrice: e.target.value }))}
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
                <div>
                  <label className="text-xs font-semibold text-slate-700">
                    Duration (Minutes) *
                  </label>
                  <input
                    required
                    type="number"
                    min="15"
                    step="15"
                    value={svcForm.estimatedDurationMinutes}
                    onChange={(e) =>
                      setSvcForm((p) => ({ ...p, estimatedDurationMinutes: e.target.value }))
                    }
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
              </div>
              <div>
                <label className="text-xs font-semibold text-slate-700">Service Image</label>
                <div className="mt-1 flex items-center gap-2">
                  <input
                    type="text"
                    placeholder="Image URL or upload file..."
                    value={svcForm.imageUrl}
                    onChange={(e) => setSvcForm((p) => ({ ...p, imageUrl: e.target.value }))}
                    className="flex-1 rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  />
                  <label className="flex cursor-pointer items-center gap-1.5 rounded-xl border border-slate-300 px-3 py-2 text-xs font-semibold text-slate-700 hover:border-orange-400">
                    <ImagePlus className="h-4 w-4 text-orange-500" />
                    Upload
                    <input
                      type="file"
                      accept="image/*"
                      className="hidden"
                      onChange={(e) => handleImageUpload(e.target.files?.[0], 'services')}
                    />
                  </label>
                </div>
              </div>
              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setSvcModal(false)}
                  className="rounded-xl border border-slate-300 px-4 py-2 text-xs font-semibold"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={savingSvc}
                  className="inline-flex items-center gap-1.5 rounded-xl bg-orange-500 px-4 py-2 text-xs font-bold text-white"
                >
                  {savingSvc && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
                  Save Service
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
