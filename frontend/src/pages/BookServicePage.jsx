import { useEffect, useMemo, useState } from 'react';
import {
  AlertCircle,
  Calendar,
  CalendarCheck,
  Car,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  Clock,
  IndianRupee,
  FileText,
  Layers,
  Loader2,
  Plus,
  ShieldCheck,
  Wrench,
} from 'lucide-react';
import { Link, useSearchParams } from 'react-router-dom';
import { CustomerLocationPicker } from '../components/WorkshopMapPanel';
import { useAuth } from '../hooks/useAuth';
import {
  addMyVehicle,
  createMyBooking,
  estimateBookingCost,
  fetchAvailableSlots,
  fetchMyVehicles,
  fetchPublicDepartments,
  fetchPublicServices,
} from '../services/workshopService';

const TODAY_ISO = new Date().toISOString().split('T')[0];

const WIZARD_STEPS = [
  { id: 1, label: 'Vehicle' },
  { id: 2, label: 'Department' },
  { id: 3, label: 'Services' },
  { id: 4, label: 'Problem' },
  { id: 5, label: 'Date' },
  { id: 6, label: 'Time Slot' },
  { id: 7, label: 'Estimate' },
  { id: 8, label: 'Submit' },
  { id: 9, label: 'Confirmed' },
];

export default function BookServicePage() {
  const { user, isAuthenticated, loadingAuth } = useAuth();
  const [searchParams] = useSearchParams();
  const initialDeptSlug = searchParams.get('category') || '';

  const [step, setStep] = useState(1);
  const [departments, setDepartments] = useState([]);
  const [services, setServices] = useState([]);
  const [vehicles, setVehicles] = useState([]);
  const [loadingCatalog, setLoadingCatalog] = useState(true);

  // Wizard fields
  const [selectedVehicleId, setSelectedVehicleId] = useState('');
  const [selectedDepartmentId, setSelectedDepartmentId] = useState('ALL');
  const [selectedServiceIds, setSelectedServiceIds] = useState([]);
  const [customerComplaints, setCustomerComplaints] = useState('');
  const [inspectionRequested, setInspectionRequested] = useState(false);
  const [pickupLocation, setPickupLocation] = useState({
    address: '',
    latitude: '',
    longitude: '',
  });
  const [scheduledDate, setScheduledDate] = useState('');
  const [slots, setSlots] = useState([]);
  const [loadingSlots, setLoadingSlots] = useState(false);
  const [timeSlot, setTimeSlot] = useState('');

  // Estimate state
  const [estimate, setEstimate] = useState(null);
  const [loadingEstimate, setLoadingEstimate] = useState(false);

  // Add vehicle inline
  const [showAddVehicle, setShowAddVehicle] = useState(false);
  const [newVehicle, setNewVehicle] = useState({
    brand: '',
    model: '',
    manufacturingYear: 2022,
    registrationNumber: '',
    fuelType: 'Petrol',
    transmissionType: 'Manual',
    kilometresDriven: 0,
  });

  // Submission & confirmation
  const [submitting, setSubmitting] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');
  const [confirmedBooking, setConfirmedBooking] = useState(null);

  useEffect(() => {
    let active = true;
    Promise.all([fetchPublicDepartments(), fetchPublicServices()])
      .then(([deptRes, svcRes]) => {
        if (!active) return;
        const depts = Array.isArray(deptRes.data) ? deptRes.data : [];
        const svcs = Array.isArray(svcRes.data) ? svcRes.data : [];
        setDepartments(depts);
        setServices(svcs);
        if (initialDeptSlug) {
          const matchedDept = depts.find((d) => d.slug === initialDeptSlug);
          if (matchedDept) {
            setSelectedDepartmentId(matchedDept.id);
            const firstSvc = svcs.find((s) => s.departmentId === matchedDept.id);
            if (firstSvc) setSelectedServiceIds([firstSvc.id]);
          }
        }
      })
      .catch(() => {})
      .finally(() => {
        if (active) setLoadingCatalog(false);
      });

    return () => {
      active = false;
    };
  }, [initialDeptSlug]);

  useEffect(() => {
    let active = true;
    if (!isAuthenticated || user?.role !== 'CUSTOMER') return undefined;
    fetchMyVehicles()
      .then((res) => {
        if (!active) return;
        const list = Array.isArray(res.data) ? res.data : [];
        setVehicles(list);
        if (list.length > 0) setSelectedVehicleId(list[0].id);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [isAuthenticated, user?.role]);

  const loadSlotsForDate = async (dateStr) => {
    setScheduledDate(dateStr);
    setTimeSlot('');
    setSlots([]);
    if (!dateStr) return;
    setLoadingSlots(true);
    setErrorMsg('');
    try {
      const res = await fetchAvailableSlots(dateStr);
      const list = Array.isArray(res.data) ? res.data : [];
      setSlots(list);
      const firstOpen = list.find((s) => s.available);
      if (firstOpen) setTimeSlot(firstOpen.timeSlot);
    } catch (err) {
      setErrorMsg(err?.response?.data?.message || 'Unable to load available slots for this date.');
    } finally {
      setLoadingSlots(false);
    }
  };

  const loadEstimate = async () => {
    if (selectedServiceIds.length === 0) return;
    setLoadingEstimate(true);
    setErrorMsg('');
    try {
      const res = await estimateBookingCost(selectedServiceIds, inspectionRequested);
      setEstimate(res.data || null);
    } catch (err) {
      setErrorMsg(err?.response?.data?.message || 'Unable to compute service cost estimate.');
    } finally {
      setLoadingEstimate(false);
    }
  };

  const toggleService = (serviceId) => {
    setSelectedServiceIds((prev) =>
      prev.includes(serviceId) ? prev.filter((id) => id !== serviceId) : [...prev, serviceId],
    );
  };

  const handleQuickAddVehicle = async (e) => {
    e.preventDefault();
    setErrorMsg('');
    try {
      const res = await addMyVehicle({
        ...newVehicle,
        manufacturingYear: Number(newVehicle.manufacturingYear),
        kilometresDriven: Number(newVehicle.kilometresDriven),
      });
      const created = res.data;
      setVehicles((prev) => [created, ...prev]);
      setSelectedVehicleId(created.id);
      setShowAddVehicle(false);
      setNewVehicle({
        brand: '',
        model: '',
        manufacturingYear: 2022,
        registrationNumber: '',
        fuelType: 'Petrol',
        transmissionType: 'Manual',
        kilometresDriven: 0,
      });
    } catch (err) {
      setErrorMsg(err?.response?.data?.message || 'Unable to register vehicle.');
    }
  };

  const filteredServices = useMemo(() => {
    if (selectedDepartmentId === 'ALL') return services;
    return services.filter((s) => s.departmentId === selectedDepartmentId);
  }, [services, selectedDepartmentId]);

  const selectedVehicle = useMemo(
    () => vehicles.find((v) => v.id === selectedVehicleId) || null,
    [vehicles, selectedVehicleId],
  );

  const selectedServiceObjects = useMemo(
    () => services.filter((s) => selectedServiceIds.includes(s.id)),
    [services, selectedServiceIds],
  );

  const goToStep = async (targetStep) => {
    setErrorMsg('');
    if (targetStep === 2 && !selectedVehicleId) {
      setErrorMsg('Please select or register a vehicle before continuing.');
      return;
    }
    if (targetStep > 3 && selectedServiceIds.length === 0) {
      setErrorMsg('Please select at least one workshop service.');
      return;
    }
    if (targetStep > 5 && !scheduledDate) {
      setErrorMsg('Please pick a preferred appointment date.');
      return;
    }
    if (targetStep > 6 && !timeSlot) {
      setErrorMsg('Please select an available time slot.');
      return;
    }
    if (targetStep === 7) {
      await loadEstimate();
    }
    setStep(targetStep);
  };

  const handleSubmitBooking = async () => {
    setErrorMsg('');
    setSubmitting(true);
    try {
      const res = await createMyBooking({
        vehicleId: selectedVehicleId,
        serviceIds: selectedServiceIds,
        scheduledDate,
        timeSlot,
        customerComplaints,
        inspectionRequested,
        pickupAddress: pickupLocation.address.trim() || null,
        pickupLatitude:
          pickupLocation.latitude !== '' ? Number(pickupLocation.latitude) : null,
        pickupLongitude:
          pickupLocation.longitude !== '' ? Number(pickupLocation.longitude) : null,
      });
      setConfirmedBooking(res.data || null);
      setStep(9);
    } catch (err) {
      setErrorMsg(err?.response?.data?.message || 'Unable to submit service booking.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleResetWizard = () => {
    setConfirmedBooking(null);
    setSelectedServiceIds([]);
    setCustomerComplaints('');
    setInspectionRequested(false);
    setPickupLocation({ address: '', latitude: '', longitude: '' });
    setScheduledDate('');
    setSlots([]);
    setTimeSlot('');
    setEstimate(null);
    setErrorMsg('');
    setStep(1);
  };

  return (
    <div className="bg-slate-50">
      <section className="bg-[#0A1128] py-12 text-white">
        <div className="mx-auto max-w-5xl px-4 sm:px-6 lg:px-8">
          <p className="text-xs font-bold tracking-[0.18em] text-orange-400 uppercase">
            9-Step Guided Appointment Wizard
          </p>
          <h1 className="mt-2 text-3xl font-extrabold sm:text-4xl">Book a Vehicle Service</h1>
          <p className="mt-2 text-sm text-slate-300 sm:text-base">
            Select your vehicle, department, and services, review an itemized estimate with live
            slot availability, and track every repair task online.
          </p>
        </div>
      </section>

      <section className="mx-auto max-w-5xl px-4 py-10 sm:px-6 lg:px-8">
        {loadingAuth ? (
          <div className="rounded-2xl border border-slate-200 bg-white p-12 text-center shadow-sm">
            <Loader2 className="mx-auto h-8 w-8 animate-spin text-orange-500" />
            <p className="mt-3 text-sm font-medium text-slate-600">Checking your session...</p>
          </div>
        ) : !isAuthenticated || user?.role !== 'CUSTOMER' ? (
          <div className="rounded-2xl border border-slate-200 bg-white p-8 text-center shadow-sm">
            <Car className="mx-auto h-10 w-10 text-orange-500" />
            <h2 className="mt-3 text-xl font-bold text-slate-900">
              Sign In With Your Customer Account to Book
            </h2>
            <p className="mt-2 text-sm text-slate-600">
              Service bookings link directly to your registered vehicle, cost approval alerts, and
              digital PDF invoices.
            </p>
            <div className="mt-6 flex flex-wrap justify-center gap-3">
              <Link
                to="/login"
                className="rounded-xl bg-[#0A1128] px-5 py-3 text-sm font-bold text-white hover:bg-orange-500"
              >
                Customer Login
              </Link>
              <Link
                to="/register"
                className="rounded-xl bg-orange-500 px-5 py-3 text-sm font-bold text-white hover:bg-orange-600"
              >
                Create Customer Account
              </Link>
            </div>
          </div>
        ) : (
          <div className="space-y-6">
            {/* Step Progress Indicator */}
            <nav aria-label="Booking progress" className="overflow-x-auto rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
              <ol className="flex min-w-[680px] items-center justify-between gap-2">
                {WIZARD_STEPS.map((s) => {
                  const isCurrent = step === s.id;
                  const isDone = step > s.id || (step === 9 && s.id === 9);
                  const canJump = s.id < step && step < 9;
                  return (
                    <li key={s.id} className="flex flex-1 flex-col items-center text-center">
                      <button
                        type="button"
                        disabled={!canJump}
                        onClick={() => canJump && goToStep(s.id)}
                        className={`flex h-8 w-8 items-center justify-center rounded-full text-xs font-extrabold transition ${
                          isCurrent
                            ? 'bg-orange-500 text-white ring-4 ring-orange-100'
                            : isDone
                              ? 'bg-emerald-600 text-white'
                              : 'bg-slate-100 text-slate-500'
                        } ${canJump ? 'cursor-pointer hover:opacity-90' : 'cursor-default'}`}
                      >
                        {isDone && !isCurrent ? '✓' : s.id}
                      </button>
                      <span
                        className={`mt-1.5 text-[11px] font-bold ${
                          isCurrent ? 'text-orange-600' : isDone ? 'text-emerald-700' : 'text-slate-400'
                        }`}
                      >
                        {s.label}
                      </span>
                    </li>
                  );
                })}
              </ol>
            </nav>

            {errorMsg && (
              <div className="flex items-start gap-3 rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-900">
                <AlertCircle className="mt-0.5 h-5 w-5 shrink-0 text-red-600" />
                <p className="font-semibold">{errorMsg}</p>
              </div>
            )}

            <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
              {/* STEP 1: SELECT OR ADD VEHICLE */}
              {step === 1 && (
                <div className="space-y-5">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div>
                      <h2 className="text-xl font-extrabold text-slate-900">
                        Step 1: Select or Register Vehicle
                      </h2>
                      <p className="text-xs text-slate-500">
                        Choose an existing car in your garage or register a new one.
                      </p>
                    </div>
                    <button
                      type="button"
                      onClick={() => setShowAddVehicle((v) => !v)}
                      className="inline-flex items-center gap-1.5 rounded-xl bg-slate-100 px-3.5 py-2 text-xs font-bold text-slate-800 hover:bg-orange-50 hover:text-orange-700"
                    >
                      <Plus className="h-4 w-4" />
                      {showAddVehicle ? 'Close Vehicle Form' : 'Add New Vehicle'}
                    </button>
                  </div>

                  {vehicles.length === 0 ? (
                    <div className="rounded-xl border border-dashed border-slate-300 bg-slate-50 p-6 text-center text-sm text-slate-500">
                      No vehicles registered yet. Click &ldquo;Add New Vehicle&rdquo; to continue.
                    </div>
                  ) : (
                    <div className="grid gap-3 sm:grid-cols-2">
                      {vehicles.map((v) => {
                        const chosen = selectedVehicleId === v.id;
                        return (
                          <button
                            key={v.id}
                            type="button"
                            onClick={() => setSelectedVehicleId(v.id)}
                            className={`rounded-xl border p-4 text-left transition ${
                              chosen
                                ? 'border-orange-500 bg-orange-50/70 ring-2 ring-orange-200'
                                : 'border-slate-200 bg-white hover:border-slate-300'
                            }`}
                          >
                            <p className="font-bold text-slate-900">
                              {v.manufacturingYear} {v.brand} {v.model}
                            </p>
                            <p className="mt-1 text-xs font-semibold text-orange-700">
                              {v.registrationNumber}
                            </p>
                            <p className="mt-1 text-xs text-slate-500">
                              {v.fuelType} • {v.transmissionType} •{' '}
                              {Number(v.kilometresDriven || 0).toLocaleString()} km
                            </p>
                          </button>
                        );
                      })}
                    </div>
                  )}

                  {showAddVehicle && (
                    <form
                      onSubmit={handleQuickAddVehicle}
                      className="grid gap-3 rounded-xl border border-slate-200 bg-slate-50 p-4 sm:grid-cols-3"
                    >
                      <input
                        required
                        placeholder="Brand (e.g. Hyundai)"
                        value={newVehicle.brand}
                        onChange={(e) => setNewVehicle((p) => ({ ...p, brand: e.target.value }))}
                        className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-xs"
                      />
                      <input
                        required
                        placeholder="Model (e.g. i20)"
                        value={newVehicle.model}
                        onChange={(e) => setNewVehicle((p) => ({ ...p, model: e.target.value }))}
                        className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-xs"
                      />
                      <input
                        required
                        placeholder="Reg. No (e.g. KA-01-AB-1234)"
                        value={newVehicle.registrationNumber}
                        onChange={(e) =>
                          setNewVehicle((p) => ({ ...p, registrationNumber: e.target.value }))
                        }
                        className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-xs"
                      />
                      <input
                        required
                        type="number"
                        placeholder="Year"
                        value={newVehicle.manufacturingYear}
                        onChange={(e) =>
                          setNewVehicle((p) => ({ ...p, manufacturingYear: e.target.value }))
                        }
                        className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-xs"
                      />
                      <select
                        value={newVehicle.fuelType}
                        onChange={(e) => setNewVehicle((p) => ({ ...p, fuelType: e.target.value }))}
                        className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-xs"
                      >
                        <option value="Petrol">Petrol</option>
                        <option value="Diesel">Diesel</option>
                        <option value="Hybrid">Hybrid</option>
                        <option value="Electric">Electric</option>
                      </select>
                      <select
                        value={newVehicle.transmissionType}
                        onChange={(e) =>
                          setNewVehicle((p) => ({ ...p, transmissionType: e.target.value }))
                        }
                        className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-xs"
                      >
                        <option value="Manual">Manual</option>
                        <option value="Automatic">Automatic</option>
                        <option value="CVT">CVT</option>
                      </select>
                      <input
                        required
                        type="number"
                        min={0}
                        placeholder="Kilometres driven"
                        value={newVehicle.kilometresDriven}
                        onChange={(e) =>
                          setNewVehicle((p) => ({ ...p, kilometresDriven: e.target.value }))
                        }
                        className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-xs"
                      />
                      <button
                        type="submit"
                        className="rounded-lg bg-[#0A1128] px-4 py-2 text-xs font-bold text-white hover:bg-orange-500 sm:col-span-2"
                      >
                        Save Vehicle &amp; Select
                      </button>
                    </form>
                  )}

                  <div className="flex justify-end pt-2">
                    <button
                      type="button"
                      onClick={() => goToStep(2)}
                      className="inline-flex items-center gap-1.5 rounded-xl bg-orange-500 px-5 py-2.5 text-sm font-bold text-white hover:bg-orange-600"
                    >
                      Next: Department
                      <ChevronRight className="h-4 w-4" />
                    </button>
                  </div>
                </div>
              )}

              {/* STEP 2: SELECT SERVICE DEPARTMENT */}
              {step === 2 && (
                <div className="space-y-5">
                  <div>
                    <h2 className="text-xl font-extrabold text-slate-900">
                      Step 2: Select Service Department
                    </h2>
                    <p className="text-xs text-slate-500">
                      Filter services by workshop specialty, or browse all departments together.
                    </p>
                  </div>

                  {loadingCatalog ? (
                    <div className="flex items-center gap-2 text-sm text-slate-500">
                      <Loader2 className="h-4 w-4 animate-spin" /> Loading departments...
                    </div>
                  ) : (
                    <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
                      <button
                        type="button"
                        onClick={() => setSelectedDepartmentId('ALL')}
                        className={`rounded-xl border p-4 text-left transition ${
                          selectedDepartmentId === 'ALL'
                            ? 'border-orange-500 bg-orange-50 ring-2 ring-orange-200'
                            : 'border-slate-200 bg-white hover:border-slate-300'
                        }`}
                      >
                        <Layers className="h-5 w-5 text-orange-500" />
                        <p className="mt-2 font-bold text-slate-900">All Workshop Departments</p>
                        <p className="mt-1 text-xs text-slate-500">
                          Combine services across multiple specialties in one appointment.
                        </p>
                      </button>

                      {departments.map((dept) => {
                        const active = selectedDepartmentId === dept.id;
                        return (
                          <button
                            key={dept.id}
                            type="button"
                            onClick={() => setSelectedDepartmentId(dept.id)}
                            className={`rounded-xl border p-4 text-left transition ${
                              active
                                ? 'border-orange-500 bg-orange-50 ring-2 ring-orange-200'
                                : 'border-slate-200 bg-white hover:border-slate-300'
                            }`}
                          >
                            <Wrench className="h-5 w-5 text-orange-500" />
                            <p className="mt-2 font-bold text-slate-900">{dept.name}</p>
                            {dept.description && (
                              <p className="mt-1 line-clamp-2 text-xs text-slate-500">
                                {dept.description}
                              </p>
                            )}
                          </button>
                        );
                      })}
                    </div>
                  )}

                  <div className="flex justify-between pt-2">
                    <button
                      type="button"
                      onClick={() => goToStep(1)}
                      className="inline-flex items-center gap-1 rounded-xl border border-slate-300 px-4 py-2.5 text-sm font-bold text-slate-700 hover:bg-slate-50"
                    >
                      <ChevronLeft className="h-4 w-4" /> Back
                    </button>
                    <button
                      type="button"
                      onClick={() => goToStep(3)}
                      className="inline-flex items-center gap-1.5 rounded-xl bg-orange-500 px-5 py-2.5 text-sm font-bold text-white hover:bg-orange-600"
                    >
                      Next: Choose Services <ChevronRight className="h-4 w-4" />
                    </button>
                  </div>
                </div>
              )}

              {/* STEP 3: SELECT ONE OR MULTIPLE SERVICES */}
              {step === 3 && (
                <div className="space-y-5">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div>
                      <h2 className="text-xl font-extrabold text-slate-900">
                        Step 3: Select Workshop Services
                      </h2>
                      <p className="text-xs text-slate-500">
                        Choose one or multiple services. Selected services across departments are
                        kept together.
                      </p>
                    </div>
                    <select
                      value={selectedDepartmentId}
                      onChange={(e) => setSelectedDepartmentId(e.target.value)}
                      className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700"
                    >
                      <option value="ALL">All Departments</option>
                      {departments.map((d) => (
                        <option key={d.id} value={d.id}>
                          {d.name}
                        </option>
                      ))}
                    </select>
                  </div>

                  <div className="grid gap-3 sm:grid-cols-2">
                    {filteredServices.map((svc) => {
                      const checked = selectedServiceIds.includes(svc.id);
                      return (
                        <label
                          key={svc.id}
                          className={`flex cursor-pointer items-start gap-3 rounded-xl border p-4 transition ${
                            checked
                              ? 'border-orange-500 bg-orange-50/70'
                              : 'border-slate-200 bg-white hover:border-slate-300'
                          }`}
                        >
                          <input
                            type="checkbox"
                            checked={checked}
                            onChange={() => toggleService(svc.id)}
                            className="mt-1 h-4 w-4 accent-orange-500"
                          />
                          <div className="flex-1">
                            <div className="flex items-start justify-between gap-2">
                              <span className="text-sm font-bold text-slate-900">{svc.name}</span>
                              <span className="text-sm font-extrabold text-orange-600">
                                ₹{Number(svc.basePrice).toFixed(2)}
                              </span>
                            </div>
                            <p className="mt-0.5 text-[11px] font-semibold text-slate-500">
                              {svc.departmentName} • ~{svc.estimatedDurationMinutes} mins
                            </p>
                            {svc.description && (
                              <p className="mt-1 text-xs text-slate-600">{svc.description}</p>
                            )}
                          </div>
                        </label>
                      );
                    })}
                  </div>

                  {selectedServiceObjects.length > 0 && (
                    <div className="rounded-xl bg-slate-50 p-3 text-xs text-slate-700">
                      <span className="font-bold">Selected ({selectedServiceObjects.length}): </span>
                      {selectedServiceObjects.map((s) => s.name).join(', ')}
                    </div>
                  )}

                  <div className="flex justify-between pt-2">
                    <button
                      type="button"
                      onClick={() => goToStep(2)}
                      className="inline-flex items-center gap-1 rounded-xl border border-slate-300 px-4 py-2.5 text-sm font-bold text-slate-700 hover:bg-slate-50"
                    >
                      <ChevronLeft className="h-4 w-4" /> Back
                    </button>
                    <button
                      type="button"
                      onClick={() => goToStep(4)}
                      className="inline-flex items-center gap-1.5 rounded-xl bg-orange-500 px-5 py-2.5 text-sm font-bold text-white hover:bg-orange-600"
                    >
                      Next: Describe Issue <ChevronRight className="h-4 w-4" />
                    </button>
                  </div>
                </div>
              )}

              {/* STEP 4: DESCRIBE VEHICLE PROBLEM */}
              {step === 4 && (
                <div className="space-y-5">
                  <div>
                    <h2 className="text-xl font-extrabold text-slate-900">
                      Step 4: Describe the Vehicle Problem
                    </h2>
                    <p className="text-xs text-slate-500">
                      Share symptoms, noises, warning lights, or special requests to guide initial
                      diagnostics.
                    </p>
                  </div>

                  <div>
                    <label
                      htmlFor="complaints-input"
                      className="block text-xs font-bold text-slate-700"
                    >
                      Customer Complaints &amp; Notes
                    </label>
                    <textarea
                      id="complaints-input"
                      rows={4}
                      value={customerComplaints}
                      onChange={(e) => setCustomerComplaints(e.target.value)}
                      placeholder="e.g., Grinding sound from front right wheel when braking, check engine warning light on since yesterday..."
                      className="mt-1.5 w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:border-orange-500 focus:outline-none"
                    />
                  </div>

                  <label className="flex cursor-pointer items-start gap-3 rounded-xl border border-slate-200 bg-slate-50 p-4">
                    <input
                      type="checkbox"
                      checked={inspectionRequested}
                      onChange={(e) => setInspectionRequested(e.target.checked)}
                      className="mt-0.5 h-4 w-4 accent-orange-500"
                    />
                    <div>
                      <p className="text-sm font-bold text-slate-900">
                        Request Pre-Service Multi-Point Diagnostic Inspection (+₹499.00)
                      </p>
                      <p className="text-xs text-slate-600">
                        Recommended when experiencing unknown vibrations, leaks, or dashboard
                        warnings.
                      </p>
                    </div>
                  </label>

                  <CustomerLocationPicker
                    addressValue={pickupLocation.address}
                    latitudeValue={pickupLocation.latitude}
                    longitudeValue={pickupLocation.longitude}
                    onChange={setPickupLocation}
                    label="Customer Pickup / Vehicle Location Pin (Optional)"
                  />

                  <div className="flex justify-between pt-2">
                    <button
                      type="button"
                      onClick={() => goToStep(3)}
                      className="inline-flex items-center gap-1 rounded-xl border border-slate-300 px-4 py-2.5 text-sm font-bold text-slate-700 hover:bg-slate-50"
                    >
                      <ChevronLeft className="h-4 w-4" /> Back
                    </button>
                    <button
                      type="button"
                      onClick={() => goToStep(5)}
                      className="inline-flex items-center gap-1.5 rounded-xl bg-orange-500 px-5 py-2.5 text-sm font-bold text-white hover:bg-orange-600"
                    >
                      Next: Preferred Date <ChevronRight className="h-4 w-4" />
                    </button>
                  </div>
                </div>
              )}

              {/* STEP 5: SELECT PREFERRED DATE */}
              {step === 5 && (
                <div className="space-y-5">
                  <div>
                    <h2 className="text-xl font-extrabold text-slate-900">
                      Step 5: Choose Preferred Appointment Date
                    </h2>
                    <p className="text-xs text-slate-500">
                      Select today or an upcoming workshop day to check real-time bay availability.
                    </p>
                  </div>

                  <div className="max-w-sm">
                    <label htmlFor="date-input" className="block text-xs font-bold text-slate-700">
                      Appointment Date
                    </label>
                    <div className="relative mt-1.5">
                      <Calendar className="pointer-events-none absolute top-3 left-3 h-4 w-4 text-slate-400" />
                      <input
                        id="date-input"
                        type="date"
                        min={TODAY_ISO}
                        value={scheduledDate}
                        onChange={(e) => loadSlotsForDate(e.target.value)}
                        className="w-full rounded-xl border border-slate-300 py-2.5 pr-3.5 pl-10 text-sm focus:border-orange-500 focus:outline-none"
                      />
                    </div>
                  </div>

                  <div className="flex justify-between pt-2">
                    <button
                      type="button"
                      onClick={() => goToStep(4)}
                      className="inline-flex items-center gap-1 rounded-xl border border-slate-300 px-4 py-2.5 text-sm font-bold text-slate-700 hover:bg-slate-50"
                    >
                      <ChevronLeft className="h-4 w-4" /> Back
                    </button>
                    <button
                      type="button"
                      onClick={() => goToStep(6)}
                      className="inline-flex items-center gap-1.5 rounded-xl bg-orange-500 px-5 py-2.5 text-sm font-bold text-white hover:bg-orange-600"
                    >
                      Next: Time Slot <ChevronRight className="h-4 w-4" />
                    </button>
                  </div>
                </div>
              )}

              {/* STEP 6: SELECT AVAILABLE APPOINTMENT SLOT */}
              {step === 6 && (
                <div className="space-y-5">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div>
                      <h2 className="text-xl font-extrabold text-slate-900">
                        Step 6: Select an Available Slot ({scheduledDate})
                      </h2>
                      <p className="text-xs text-slate-500">
                        Real-time bay capacity based on active workshop bookings.
                      </p>
                    </div>
                    <button
                      type="button"
                      onClick={() => loadSlotsForDate(scheduledDate)}
                      className="rounded-lg bg-slate-100 px-3 py-1.5 text-xs font-bold text-slate-700 hover:bg-slate-200"
                    >
                      Refresh Slots
                    </button>
                  </div>

                  {loadingSlots ? (
                    <div className="flex items-center gap-2 py-8 text-sm text-slate-500">
                      <Loader2 className="h-5 w-5 animate-spin text-orange-500" />
                      Checking slot capacity for {scheduledDate}...
                    </div>
                  ) : (
                    <div className="grid gap-3 sm:grid-cols-3">
                      {slots.map((slot) => {
                        const selected = timeSlot === slot.timeSlot;
                        return (
                          <button
                            key={slot.timeSlot}
                            type="button"
                            disabled={!slot.available}
                            onClick={() => setTimeSlot(slot.timeSlot)}
                            className={`rounded-xl border p-4 text-left transition ${
                              !slot.available
                                ? 'cursor-not-allowed border-slate-200 bg-slate-100 opacity-60'
                                : selected
                                  ? 'border-orange-500 bg-orange-50 ring-2 ring-orange-200'
                                  : 'border-slate-200 bg-white hover:border-orange-300'
                            }`}
                          >
                            <div className="flex items-center justify-between">
                              <span className="inline-flex items-center gap-1.5 font-extrabold text-slate-900">
                                <Clock className="h-4 w-4 text-orange-500" />
                                {slot.timeSlot}
                              </span>
                              <span
                                className={`rounded-full px-2 py-0.5 text-[10px] font-bold ${
                                  slot.available
                                    ? 'bg-emerald-100 text-emerald-800'
                                    : 'bg-red-100 text-red-700'
                                }`}
                              >
                                {slot.available ? `${slot.remainingSpots} left` : 'Full'}
                              </span>
                            </div>
                            <p className="mt-1.5 text-xs text-slate-500">
                              {slot.bookedCount} / {slot.capacity} bays reserved
                            </p>
                          </button>
                        );
                      })}
                    </div>
                  )}

                  <div className="flex justify-between pt-2">
                    <button
                      type="button"
                      onClick={() => goToStep(5)}
                      className="inline-flex items-center gap-1 rounded-xl border border-slate-300 px-4 py-2.5 text-sm font-bold text-slate-700 hover:bg-slate-50"
                    >
                      <ChevronLeft className="h-4 w-4" /> Back
                    </button>
                    <button
                      type="button"
                      onClick={() => goToStep(7)}
                      className="inline-flex items-center gap-1.5 rounded-xl bg-orange-500 px-5 py-2.5 text-sm font-bold text-white hover:bg-orange-600"
                    >
                      Next: Review Estimate <ChevronRight className="h-4 w-4" />
                    </button>
                  </div>
                </div>
              )}

              {/* STEP 7: REVIEW ESTIMATED PRICING */}
              {step === 7 && (
                <div className="space-y-5">
                  <div>
                    <h2 className="text-xl font-extrabold text-slate-900">
                      Step 7: Review Cost Estimate
                    </h2>
                    <p className="text-xs text-slate-500">
                      Calculated live from current workshop service rates.
                    </p>
                  </div>

                  {loadingEstimate ? (
                    <div className="flex items-center gap-2 py-8 text-sm text-slate-500">
                      <Loader2 className="h-5 w-5 animate-spin text-orange-500" />
                      Calculating estimate...
                    </div>
                  ) : estimate ? (
                    <div className="space-y-4">
                      <div className="rounded-xl border border-slate-200 bg-slate-50 p-4">
                        <h3 className="text-xs font-extrabold tracking-wider text-slate-500 uppercase">
                          Selected Services (~{estimate.totalEstimatedDurationMinutes} mins total)
                        </h3>
                        <ul className="mt-2 divide-y divide-slate-200 text-sm">
                          {estimate.selectedServices.map((item) => (
                            <li key={item.serviceId} className="flex justify-between py-2">
                              <div>
                                <p className="font-bold text-slate-900">{item.serviceName}</p>
                                <p className="text-xs text-slate-500">{item.departmentName}</p>
                              </div>
                              <span className="font-bold text-slate-900">
                                ₹{Number(item.basePrice).toFixed(2)}
                              </span>
                            </li>
                          ))}
                        </ul>
                      </div>

                      <div className="rounded-xl border border-slate-200 bg-white p-4 text-sm">
                        <div className="flex justify-between py-1 text-slate-700">
                          <span>Estimated Labour Cost</span>
                          <span className="font-semibold">
                            ₹{Number(estimate.estimatedLabourCost).toFixed(2)}
                          </span>
                        </div>
                        <div className="flex justify-between py-1 text-slate-700">
                          <span>Estimated Spare-Parts Cost (Initial)</span>
                          <span className="font-semibold">
                            ₹{Number(estimate.estimatedSparePartsCost).toFixed(2)}
                          </span>
                        </div>
                        <div className="flex justify-between py-1 text-slate-700">
                          <span>Additional Charges (Pre-Service Inspection)</span>
                          <span className="font-semibold">
                            ₹{Number(estimate.additionalCharges).toFixed(2)}
                          </span>
                        </div>
                        <div className="mt-2 flex justify-between border-t border-slate-200 pt-2.5 text-base font-extrabold text-[#0A1128]">
                          <span>Estimated Total</span>
                          <span className="text-orange-600">
                            ₹{Number(estimate.estimatedTotal).toFixed(2)}
                          </span>
                        </div>
                      </div>

                      <div className="flex items-start gap-2.5 rounded-xl border border-amber-300 bg-amber-50 p-4 text-xs text-amber-950">
                        <ShieldCheck className="mt-0.5 h-5 w-5 shrink-0 text-amber-700" />
                        <div>
                          <p className="font-extrabold">Important Estimate Notice</p>
                          <p className="mt-0.5">{estimate.disclaimer}</p>
                        </div>
                      </div>
                    </div>
                  ) : null}

                  <div className="flex justify-between pt-2">
                    <button
                      type="button"
                      onClick={() => goToStep(6)}
                      className="inline-flex items-center gap-1 rounded-xl border border-slate-300 px-4 py-2.5 text-sm font-bold text-slate-700 hover:bg-slate-50"
                    >
                      <ChevronLeft className="h-4 w-4" /> Back
                    </button>
                    <button
                      type="button"
                      onClick={() => goToStep(8)}
                      className="inline-flex items-center gap-1.5 rounded-xl bg-orange-500 px-5 py-2.5 text-sm font-bold text-white hover:bg-orange-600"
                    >
                      Next: Final Review <ChevronRight className="h-4 w-4" />
                    </button>
                  </div>
                </div>
              )}

              {/* STEP 8: SUBMIT BOOKING */}
              {step === 8 && (
                <div className="space-y-5">
                  <div>
                    <h2 className="text-xl font-extrabold text-slate-900">
                      Step 8: Confirm &amp; Submit Booking
                    </h2>
                    <p className="text-xs text-slate-500">
                      Verify your appointment summary before sending it to the workshop desk.
                    </p>
                  </div>

                  <div className="grid gap-4 rounded-xl border border-slate-200 bg-slate-50 p-5 text-sm sm:grid-cols-2">
                    <div>
                      <p className="text-xs font-bold text-slate-500 uppercase">Vehicle</p>
                      <p className="mt-1 font-bold text-slate-900">
                        {selectedVehicle
                          ? `${selectedVehicle.manufacturingYear} ${selectedVehicle.brand} ${selectedVehicle.model} (${selectedVehicle.registrationNumber})`
                          : '—'}
                      </p>
                    </div>
                    <div>
                      <p className="text-xs font-bold text-slate-500 uppercase">
                        Appointment Date &amp; Slot
                      </p>
                      <p className="mt-1 font-bold text-slate-900">
                        {scheduledDate} at {timeSlot}
                      </p>
                    </div>
                    <div className="sm:col-span-2">
                      <p className="text-xs font-bold text-slate-500 uppercase">Services</p>
                      <p className="mt-1 font-semibold text-slate-800">
                        {selectedServiceObjects.map((s) => s.name).join(', ')}
                      </p>
                    </div>
                    <div className="sm:col-span-2">
                      <p className="text-xs font-bold text-slate-500 uppercase">
                        Problem Description &amp; Inspection
                      </p>
                      <p className="mt-1 text-slate-700">
                        {customerComplaints || 'No additional notes provided.'}{' '}
                        {inspectionRequested ? '(Pre-service inspection requested)' : ''}
                      </p>
                    </div>
                    <div className="flex items-center justify-between border-t border-slate-200 pt-3 sm:col-span-2">
                      <span className="inline-flex items-center gap-1.5 font-bold text-slate-900">
                        <IndianRupee className="h-4 w-4 text-orange-500" />
                        Estimated Total (Before Taxes / Approved Additions)
                      </span>
                      <span className="text-lg font-extrabold text-orange-600">
                        ₹{Number(estimate?.estimatedTotal || 0).toFixed(2)}
                      </span>
                    </div>
                  </div>

                  <div className="flex justify-between pt-2">
                    <button
                      type="button"
                      onClick={() => goToStep(7)}
                      className="inline-flex items-center gap-1 rounded-xl border border-slate-300 px-4 py-2.5 text-sm font-bold text-slate-700 hover:bg-slate-50"
                    >
                      <ChevronLeft className="h-4 w-4" /> Back
                    </button>
                    <button
                      type="button"
                      disabled={submitting}
                      onClick={handleSubmitBooking}
                      className="inline-flex items-center gap-2 rounded-xl bg-[#0A1128] px-6 py-3 text-sm font-bold text-white transition hover:bg-orange-500 disabled:opacity-60"
                    >
                      {submitting ? (
                        <Loader2 className="h-4 w-4 animate-spin" />
                      ) : (
                        <CalendarCheck className="h-4 w-4" />
                      )}
                      {submitting ? 'Submitting Booking...' : 'Confirm & Book Appointment'}
                    </button>
                  </div>
                </div>
              )}

              {/* STEP 9: BOOKING CONFIRMATION */}
              {step === 9 && confirmedBooking && (
                <div className="py-4 text-center">
                  <CheckCircle2 className="mx-auto h-14 w-14 text-emerald-600" />
                  <p className="mt-3 text-xs font-extrabold tracking-widest text-emerald-700 uppercase">
                    Step 9: Booking Confirmed
                  </p>
                  <h2 className="mt-1 text-2xl font-extrabold text-slate-900">
                    Reference {confirmedBooking.bookingNumber}
                  </h2>
                  <p className="mx-auto mt-2 max-w-lg text-sm text-slate-600">
                    Your service request for{' '}
                    <span className="font-bold text-slate-900">
                      {confirmedBooking.vehicleBrand} {confirmedBooking.vehicleModel} (
                      {confirmedBooking.registrationNumber})
                    </span>{' '}
                    on <span className="font-bold">{confirmedBooking.scheduledDate}</span> at{' '}
                    <span className="font-bold">{confirmedBooking.timeSlot}</span> has been
                    received.
                  </p>

                  <div className="mx-auto mt-6 max-w-md rounded-xl border border-slate-200 bg-slate-50 p-4 text-left text-xs text-slate-700">
                    <p className="font-bold text-slate-900">
                      Status: <span className="text-orange-600">{confirmedBooking.status}</span>
                    </p>
                    <p className="mt-1">
                      Estimated Cost: ₹
                      {Number(confirmedBooking.estimatedTotalCost || 0).toFixed(2)} (Estimate only;
                      final invoice issued after work completion)
                    </p>
                  </div>

                  <div className="mt-7 flex flex-wrap justify-center gap-3">
                    <Link
                      to="/customer"
                      className="inline-flex items-center gap-2 rounded-xl bg-[#0A1128] px-5 py-3 text-sm font-bold text-white hover:bg-orange-500"
                    >
                      <FileText className="h-4 w-4" /> Track in Customer Portal
                    </Link>
                    <button
                      type="button"
                      onClick={handleResetWizard}
                      className="rounded-xl border border-slate-300 bg-white px-5 py-3 text-sm font-bold text-slate-800 hover:bg-slate-50"
                    >
                      Book Another Service
                    </button>
                  </div>
                </div>
              )}
            </div>
          </div>
        )}
      </section>
    </div>
  );
}
