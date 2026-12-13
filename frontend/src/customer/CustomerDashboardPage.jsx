import { useCallback, useEffect, useState } from 'react';
import {
  AlertCircle,
  Bell,
  CalendarCheck,
  Car,
  Check,
  CheckCircle2,
  CreditCard,
  Download,
  FileText,
  Heart,
  History,
  Plus,
  RotateCcw,
  ShoppingBag,
  ShoppingCart,
  Tag,
  Trash2,
  UserCog,
  Wrench,
  X,
} from 'lucide-react';
import { Link, useSearchParams } from 'react-router-dom';
import { EmptyState, ErrorState, LoadingState } from '../components/StateFeedback';
import { CustomerLocationPicker } from '../components/WorkshopMapPanel';
import { useAuth } from '../hooks/useAuth';
import { useCart } from '../hooks/useCart';
import { resolveMediaUrl } from '../services/apiClient';
import { fetchCustomerDashboard, fetchCustomerProfile } from '../services/dashboardService';
import {
  cancelMyOrder,
  fetchMyOrders,
  fetchMyWishlist,
  removeWishlistItem,
  requestOrderReturn,
} from '../services/partsService';
import CustomerAskMechanicTab from './CustomerAskMechanicTab';
import CustomerDamageCheckTab from './CustomerDamageCheckTab';
import CustomerFuelMaintenanceTab from './CustomerFuelMaintenanceTab';
import CustomerLoyaltyTab from './CustomerLoyaltyTab';
import CustomerMarketplaceTab from './CustomerMarketplaceTab';
import CustomerVaultTab from './CustomerVaultTab';
import {
  addMyVehicle,
  cancelMyBooking,
  cancelRoadsideRequest,
  createRoadsideRequest,
  deleteMyVehicle,
  downloadMyInvoicePdf,
  fetchMyBookings,
  fetchMyInvoices,
  fetchMyJobCards,
  fetchMyNotifications,
  fetchMyRoadsideRequests,
  fetchMyVehicleHistory,
  fetchMyVehicles,
  initiateInvoiceRazorpayOrder,
  markAllNotificationsRead,
  markNotificationRead,
  payMyInvoice,
  requestLocalTestInvoiceSignature,
  respondToRecommendation,
  updateMyVehicle,
  verifyRazorpayInvoicePayment,
} from '../services/workshopService';

const emptyVehicleForm = {
  brand: '',
  model: '',
  manufacturingYear: 2022,
  registrationNumber: '',
  fuelType: 'Petrol',
  transmissionType: 'Manual',
  kilometresDriven: 0,
  color: '',
  notes: '',
};

const VALID_TABS = new Set([
  'overview',
  'vehicles',
  'bookings',
  'repairs',
  'damage',
  'fuel',
  'vault',
  'loyalty',
  'ask',
  'roadside',
  'orders',
  'wishlist',
  'marketplace',
  'invoices',
  'notifications',
]);

function triggerBlobDownload(blobData, filename) {
  const blob = new Blob([blobData], { type: 'application/pdf' });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  link.remove();
  URL.revokeObjectURL(url);
}

export default function CustomerDashboardPage() {
  const { user } = useAuth();
  const { addItem } = useCart();
  const [searchParams, setSearchParams] = useSearchParams();
  const queryTab = searchParams.get('tab');
  const tab = queryTab && VALID_TABS.has(queryTab) ? queryTab : 'overview';

  const [stats, setStats] = useState(null);
  const [profile, setProfile] = useState(null);
  const [vehicles, setVehicles] = useState([]);
  const [bookings, setBookings] = useState([]);
  const [jobCards, setJobCards] = useState([]);
  const [orders, setOrders] = useState([]);
  const [wishlist, setWishlist] = useState([]);
  const [returnInputs, setReturnInputs] = useState({});
  const [invoices, setInvoices] = useState([]);
  const [roadsideRequests, setRoadsideRequests] = useState([]);
  const [roadsideForm, setRoadsideForm] = useState({
    vehicleId: '',
    breakdownCategory: 'FLAT_TYRE',
    contactNumber: '',
    issueDescription: '',
    address: '',
    latitude: '',
    longitude: '',
  });
  const [pendingInvoiceRzp, setPendingInvoiceRzp] = useState(null);
  const [notificationFeed, setNotificationFeed] = useState({ items: [], unreadCount: 0 });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [msg, setMsg] = useState(null);

  const [vehicleModal, setVehicleModal] = useState(false);
  const [editingVehicleId, setEditingVehicleId] = useState(null);
  const [vehicleForm, setVehicleForm] = useState(emptyVehicleForm);
  const [savingVehicle, setSavingVehicle] = useState(false);

  const [historyVehicle, setHistoryVehicle] = useState(null);
  const [historyEntries, setHistoryEntries] = useState([]);
  const [paymentMethods, setPaymentMethods] = useState({});
  const [busyId, setBusyId] = useState(null);

  const setTab = (nextTab) => {
    setSearchParams({ tab: nextTab });
  };

  const loadData = useCallback(async () => {
    try {
      const [
        dashRes,
        profRes,
        vehRes,
        bookRes,
        jcRes,
        ordRes,
        wishItems,
        invRes,
        notifRes,
        roadsideRes,
      ] = await Promise.all([
        fetchCustomerDashboard(),
        fetchCustomerProfile(),
        fetchMyVehicles(),
        fetchMyBookings(),
        fetchMyJobCards(),
        fetchMyOrders(),
        fetchMyWishlist(),
        fetchMyInvoices(),
        fetchMyNotifications(),
        fetchMyRoadsideRequests(),
      ]);
      setStats(dashRes.data);
      setProfile(profRes.data);
      setVehicles(Array.isArray(vehRes.data) ? vehRes.data : []);
      setBookings(Array.isArray(bookRes.data) ? bookRes.data : []);
      setJobCards(Array.isArray(jcRes.data) ? jcRes.data : []);
      setOrders(Array.isArray(ordRes.data) ? ordRes.data : []);
      setWishlist(Array.isArray(wishItems) ? wishItems : []);
      setInvoices(Array.isArray(invRes.data) ? invRes.data : []);
      setNotificationFeed(notifRes.data || { items: [], unreadCount: 0 });
      setRoadsideRequests(Array.isArray(roadsideRes.data) ? roadsideRes.data : []);
      setError(null);
    } catch (err) {
      setError(err?.response?.data?.message || 'Unable to load customer dashboard.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    let active = true;
    Promise.all([
      fetchCustomerDashboard(),
      fetchCustomerProfile(),
      fetchMyVehicles(),
      fetchMyBookings(),
      fetchMyJobCards(),
      fetchMyOrders(),
      fetchMyWishlist(),
      fetchMyInvoices(),
      fetchMyNotifications(),
      fetchMyRoadsideRequests(),
    ])
      .then(([dashRes, profRes, vehRes, bookRes, jcRes, ordRes, wishItems, invRes, notifRes, roadsideRes]) => {
        if (!active) return;
        setStats(dashRes.data);
        setProfile(profRes.data);
        setVehicles(Array.isArray(vehRes.data) ? vehRes.data : []);
        setBookings(Array.isArray(bookRes.data) ? bookRes.data : []);
        setJobCards(Array.isArray(jcRes.data) ? jcRes.data : []);
        setOrders(Array.isArray(ordRes.data) ? ordRes.data : []);
        setWishlist(Array.isArray(wishItems) ? wishItems : []);
        setInvoices(Array.isArray(invRes.data) ? invRes.data : []);
        setNotificationFeed(notifRes.data || { items: [], unreadCount: 0 });
        setRoadsideRequests(Array.isArray(roadsideRes.data) ? roadsideRes.data : []);
        setError(null);
      })
      .catch((err) => {
        if (!active) return;
        setError(err?.response?.data?.message || 'Unable to load customer dashboard.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleSaveVehicle = async (e) => {
    e.preventDefault();
    setSavingVehicle(true);
    setMsg(null);
    try {
      const payload = {
        ...vehicleForm,
        manufacturingYear: Number(vehicleForm.manufacturingYear),
        kilometresDriven: Number(vehicleForm.kilometresDriven),
      };
      if (editingVehicleId) {
        await updateMyVehicle(editingVehicleId, payload);
        setMsg({ type: 'success', text: 'Vehicle updated.' });
      } else {
        await addMyVehicle(payload);
        setMsg({ type: 'success', text: 'Vehicle added to your garage.' });
      }
      setVehicleModal(false);
      await loadData();
    } catch (err) {
      setMsg({
        type: 'error',
        text: err?.response?.data?.message || 'Failed to save vehicle.',
      });
    } finally {
      setSavingVehicle(false);
    }
  };

  const handleDeleteVehicle = async (vehicle) => {
    setMsg(null);
    setBusyId(vehicle.id);
    try {
      await deleteMyVehicle(vehicle.id);
      if (historyVehicle?.id === vehicle.id) {
        setHistoryVehicle(null);
        setHistoryEntries([]);
      }
      setMsg({
        type: 'success',
        text: `${vehicle.brand} ${vehicle.model} (${vehicle.registrationNumber}) removed.`,
      });
      await loadData();
    } catch (err) {
      setMsg({
        type: 'error',
        text:
          err?.response?.data?.message ||
          'Cannot delete vehicle while active bookings or open job cards exist.',
      });
    } finally {
      setBusyId(null);
    }
  };

  const handleCancelBooking = async (booking) => {
    setMsg(null);
    try {
      await cancelMyBooking(booking.id);
      setMsg({ type: 'success', text: `Booking ${booking.bookingNumber} cancelled.` });
      await loadData();
    } catch (err) {
      setMsg({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to cancel booking.',
      });
    }
  };

  const openHistory = async (vehicle) => {
    setHistoryVehicle(vehicle);
    try {
      const res = await fetchMyVehicleHistory(vehicle.id);
      setHistoryEntries(Array.isArray(res.data) ? res.data : []);
    } catch {
      setHistoryEntries([]);
    }
  };

  const handleRecommendationResponse = async (jobCardId, recId, approved) => {
    setMsg(null);
    setBusyId(recId);
    try {
      await respondToRecommendation(jobCardId, recId, approved);
      setMsg({
        type: 'success',
        text: approved
          ? 'Additional repair approved and added to repair scope.'
          : 'Additional repair declined and excluded from billing.',
      });
      await loadData();
    } catch (err) {
      setMsg({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to submit recommendation response.',
      });
    } finally {
      setBusyId(null);
    }
  };

  const handleDownloadPdf = async (invoiceId, invoiceNumber) => {
    setMsg(null);
    setBusyId(`pdf-${invoiceId}`);
    try {
      const blobData = await downloadMyInvoicePdf(invoiceId);
      triggerBlobDownload(blobData, `${invoiceNumber || invoiceId}.pdf`);
    } catch (err) {
      setMsg({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to download PDF invoice.',
      });
    } finally {
      setBusyId(null);
    }
  };

  const handlePayInvoice = async (invoice) => {
    const method = paymentMethods[invoice.id] || 'CARD';
    setMsg(null);
    setBusyId(`pay-${invoice.id}`);
    try {
      await payMyInvoice(invoice.id, method);
      setMsg({
        type: 'success',
        text: `Invoice ${invoice.invoiceNumber} paid successfully via ${method}.`,
      });
      await loadData();
    } catch (err) {
      setMsg({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to process invoice payment.',
      });
    } finally {
      setBusyId(null);
    }
  };

  const handleRazorpayInvoiceOrder = async (invoice) => {
    setMsg(null);
    setBusyId(`rzp-${invoice.id}`);
    try {
      const res = await initiateInvoiceRazorpayOrder(invoice.id);
      const razorpayOrder = res.data;
      if (razorpayOrder?.mode === 'LIVE' && typeof window.Razorpay === 'function') {
        const options = {
          key: razorpayOrder.keyId,
          amount: razorpayOrder.amountMinorUnits,
          currency: razorpayOrder.currency,
          name: 'AutoCare Workshop',
          description: `Invoice ${invoice.invoiceNumber}`,
          order_id: razorpayOrder.razorpayOrderId,
          handler: async (rzpResponse) => {
            await verifyRazorpayInvoicePayment({
              orderId: invoice.id,
              razorpayOrderId: rzpResponse.razorpay_order_id,
              razorpayPaymentId: rzpResponse.razorpay_payment_id,
              razorpaySignature: rzpResponse.razorpay_signature,
            });
            setMsg({ type: 'success', text: `Invoice ${invoice.invoiceNumber} paid via Razorpay.` });
            await loadData();
          },
        };
        const rzp = new window.Razorpay(options);
        rzp.open();
      } else {
        setPendingInvoiceRzp({ invoice, razorpayOrder });
      }
    } catch (err) {
      setMsg({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to initiate Razorpay invoice payment.',
      });
    } finally {
      setBusyId(null);
    }
  };

  const handleCompleteTestInvoiceRzp = async () => {
    if (!pendingInvoiceRzp?.invoice) return;
    const inv = pendingInvoiceRzp.invoice;
    setBusyId(`rzp-verify-${inv.id}`);
    try {
      const signRes = await requestLocalTestInvoiceSignature(inv.id);
      const { razorpayPaymentId, razorpaySignature } = signRes.data;
      await verifyRazorpayInvoicePayment({
        orderId: inv.id,
        razorpayOrderId: pendingInvoiceRzp.razorpayOrder?.razorpayOrderId,
        razorpayPaymentId,
        razorpaySignature,
      });
      setPendingInvoiceRzp(null);
      setMsg({ type: 'success', text: `Invoice ${inv.invoiceNumber} verified & paid online.` });
      await loadData();
    } catch (err) {
      setMsg({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to verify online invoice payment.',
      });
    } finally {
      setBusyId(null);
    }
  };

  const handleCreateRoadside = async (e) => {
    e.preventDefault();
    setMsg(null);
    if (!roadsideForm.issueDescription.trim()) {
      setMsg({ type: 'error', text: 'Please describe the breakdown or emergency issue.' });
      return;
    }
    if (roadsideForm.latitude === '' || roadsideForm.longitude === '') {
      setMsg({ type: 'error', text: 'Please capture or enter GPS coordinates to share your pin.' });
      return;
    }
    setBusyId('roadside-create');
    try {
      const res = await createRoadsideRequest({
        vehicleId: roadsideForm.vehicleId || null,
        breakdownCategory: roadsideForm.breakdownCategory || 'OTHER',
        contactNumber: roadsideForm.contactNumber.trim() || user?.phone || null,
        issueDescription: roadsideForm.issueDescription.trim(),
        locationLabel: roadsideForm.address.trim() || null,
        latitude: Number(roadsideForm.latitude),
        longitude: Number(roadsideForm.longitude),
      });
      setMsg({
        type: 'success',
        text: `Roadside request ${res.data?.requestNumber} sent with shared Google Maps location.`,
      });
      setRoadsideForm({
        vehicleId: '',
        breakdownCategory: 'FLAT_TYRE',
        contactNumber: '',
        issueDescription: '',
        address: '',
        latitude: '',
        longitude: '',
      });
      await loadData();
    } catch (err) {
      setMsg({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to submit roadside assistance request.',
      });
    } finally {
      setBusyId(null);
    }
  };

  const handleCancelRoadside = async (requestId) => {
    setBusyId(`roadside-cancel-${requestId}`);
    try {
      await cancelRoadsideRequest(requestId);
      setMsg({ type: 'success', text: 'Roadside request cancelled.' });
      await loadData();
    } catch (err) {
      setMsg({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to cancel roadside request.',
      });
    } finally {
      setBusyId(null);
    }
  };

  const handleMarkRead = async (notifId) => {
    try {
      await markNotificationRead(notifId);
      await loadData();
    } catch {
      // ignore
    }
  };

  const handleMarkAllRead = async () => {
    try {
      await markAllNotificationsRead();
      await loadData();
    } catch {
      // ignore
    }
  };

  const handleCancelOrder = async (order) => {
    setMsg(null);
    try {
      await cancelMyOrder(order.id);
      setMsg({
        type: 'success',
        text: `Order ${order.orderNumber} cancelled and reserved stock released.`,
      });
      await loadData();
    } catch (err) {
      setMsg({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to cancel order.',
      });
    }
  };

  const handleRequestReturn = async (order) => {
    const reason = (returnInputs[order.id] || '').trim();
    if (!reason) {
      setMsg({ type: 'error', text: 'Please enter a return reason first.' });
      return;
    }
    try {
      await requestOrderReturn(order.id, reason);
      setMsg({
        type: 'success',
        text: `Return request submitted for ${order.orderNumber}.`,
      });
      setReturnInputs((p) => ({ ...p, [order.id]: '' }));
      await loadData();
    } catch (err) {
      setMsg({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to submit return request.',
      });
    }
  };

  const handleRemoveWishlist = async (productId) => {
    try {
      const updated = await removeWishlistItem(productId);
      setWishlist(Array.isArray(updated) ? updated : []);
    } catch {
      // ignore
    }
  };

  if (loading) {
    return (
      <div className="mx-auto max-w-6xl px-4 py-12">
        <LoadingState message="Loading your customer portal..." />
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
    { label: 'My Vehicles', value: stats?.myVehiclesCount ?? 0, icon: Car },
    { label: 'My Bookings', value: stats?.myBookingsCount ?? 0, icon: CalendarCheck },
    { label: 'Service History', value: stats?.serviceHistoryCount ?? 0, icon: History },
    { label: 'My Orders', value: orders.length || stats?.myOrdersCount || 0, icon: ShoppingBag },
    { label: 'My Used-Car Listings', value: stats?.myUsedCarListingsCount ?? 0, icon: Tag },
    { label: 'My Invoices', value: invoices.length || stats?.myInvoicesCount || 0, icon: FileText },
  ];

  const unreadCount = notificationFeed?.unreadCount || 0;
  const notificationItems = Array.isArray(notificationFeed?.items) ? notificationFeed.items : [];

  return (
    <div className="bg-slate-50">
      <section className="bg-[#0A1128] py-10 text-white">
        <div className="mx-auto flex max-w-6xl flex-col justify-between gap-4 px-4 sm:flex-row sm:items-center sm:px-6 lg:px-8">
          <div>
            <p className="text-xs font-bold tracking-[0.18em] text-orange-400 uppercase">
              Customer Portal
            </p>
            <h1 className="mt-1 text-2xl font-extrabold sm:text-3xl">
              Welcome back, {user?.fullName}
            </h1>
            <p className="mt-1 text-sm text-slate-300">
              {profile?.city ? `${profile.city} • ` : ''}
              {user?.email}
            </p>
          </div>
          <div className="flex flex-wrap gap-2">
            <Link
              to="/book-service"
              className="inline-flex items-center gap-2 rounded-xl bg-orange-500 px-4 py-2.5 text-sm font-bold text-white hover:bg-orange-600"
            >
              <CalendarCheck className="h-4 w-4" />
              Book a Service
            </Link>
            <Link
              to="/reviews"
              className="inline-flex items-center gap-2 rounded-xl border border-white/20 bg-white/10 px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-white/20"
            >
              Review Services
            </Link>
            <Link
              to="/profile"
              className="inline-flex items-center gap-2 rounded-xl border border-white/20 bg-white/10 px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-white/20"
            >
              <UserCog className="h-4 w-4 text-orange-400" />
              Profile &amp; Password
            </Link>
          </div>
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
                <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-orange-500/10 text-orange-600">
                  <Icon className="h-5 w-5" />
                </div>
              </div>
            );
          })}
        </div>

        {/* Navigation Tabs */}
        <div className="flex flex-wrap gap-2 border-b border-slate-200 pb-3">
          {[
            { id: 'overview', label: 'Overview' },
            { id: 'vehicles', label: `My Vehicles (${vehicles.length})` },
            { id: 'bookings', label: `My Bookings (${bookings.length})` },
            { id: 'repairs', label: `Repair Tracker (${jobCards.length})` },
            { id: 'damage', label: 'Damage AI' },
            { id: 'fuel', label: 'Fuel & Maintenance' },
            { id: 'vault', label: 'Document Vault' },
            { id: 'loyalty', label: 'Loyalty & Rewards' },
            { id: 'ask', label: 'Ask a Mechanic' },
            { id: 'roadside', label: `Roadside Help (${roadsideRequests.length})` },
            { id: 'orders', label: `My Orders (${orders.length})` },
            { id: 'wishlist', label: `Wishlist (${wishlist.length})` },
            { id: 'marketplace', label: 'Used Cars & Inspections' },
            { id: 'invoices', label: `My Invoices (${invoices.length})` },
            {
              id: 'notifications',
              label: unreadCount > 0 ? `Notifications (${unreadCount} new)` : 'Notifications',
            },
          ].map((item) => (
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

        {/* TAB: OVERVIEW */}
        {tab === 'overview' && (
          <div className="grid gap-6 lg:grid-cols-3">
            <div className="space-y-6 lg:col-span-2">
              <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
                <h2 className="text-lg font-bold text-slate-900">Workshop Activity</h2>
                {bookings.length === 0 ? (
                  <div className="mt-4">
                    <EmptyState
                      title="No Service Bookings Yet"
                      description="Add a vehicle to your garage and schedule a multi-service workshop appointment."
                      action={
                        <div className="flex flex-wrap justify-center gap-3">
                          <button
                            type="button"
                            onClick={() => setTab('vehicles')}
                            className="rounded-xl bg-[#0A1128] px-4 py-2.5 text-sm font-semibold text-white"
                          >
                            Manage My Vehicles
                          </button>
                          <Link
                            to="/book-service"
                            className="rounded-xl bg-orange-500 px-4 py-2.5 text-sm font-bold text-white"
                          >
                            Book a Service
                          </Link>
                        </div>
                      }
                    />
                  </div>
                ) : (
                  <div className="mt-4 space-y-3">
                    {bookings.slice(0, 3).map((b) => (
                      <div
                        key={b.id}
                        className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-slate-200 p-4 text-sm"
                      >
                        <div>
                          <p className="font-bold text-slate-900">
                            {b.bookingNumber} &bull; {b.vehicleSummary}
                          </p>
                          <p className="text-xs text-slate-500">
                            {b.scheduledDate} at {b.timeSlot} &bull; {b.services?.length || 0}{' '}
                            service(s)
                          </p>
                        </div>
                        <span className="rounded-full bg-orange-100 px-3 py-1 text-xs font-bold text-orange-800">
                          {b.status}
                        </span>
                      </div>
                    ))}
                  </div>
                )}
              </div>

              {notificationItems.length > 0 && (
                <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
                  <div className="flex items-center justify-between">
                    <h2 className="flex items-center gap-2 text-base font-bold text-slate-900">
                      <Bell className="h-4 w-4 text-orange-500" /> Latest Workshop Updates
                    </h2>
                    <button
                      type="button"
                      onClick={() => setTab('notifications')}
                      className="text-xs font-bold text-orange-600 hover:underline"
                    >
                      View all ({notificationItems.length})
                    </button>
                  </div>
                  <div className="mt-3 space-y-2">
                    {notificationItems.slice(0, 3).map((n) => (
                      <div
                        key={n.id}
                        className={`rounded-xl border p-3 text-xs ${
                          n.read
                            ? 'border-slate-100 bg-slate-50 text-slate-600'
                            : 'border-orange-200 bg-orange-50/70 text-slate-900'
                        }`}
                      >
                        <p className="font-bold">{n.title}</p>
                        <p className="mt-0.5">{n.message}</p>
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </div>

            <aside className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
              <h2 className="text-base font-bold text-slate-900">My Contact Profile</h2>
              <dl className="mt-4 space-y-3 text-sm">
                <div>
                  <dt className="text-xs text-slate-500">Phone</dt>
                  <dd className="font-semibold text-slate-900">{profile?.phone}</dd>
                </div>
                <div>
                  <dt className="text-xs text-slate-500">Address</dt>
                  <dd className="font-semibold text-slate-900">
                    {profile?.address || 'Not provided yet'}
                  </dd>
                </div>
                <div>
                  <dt className="text-xs text-slate-500">Preferred Contact</dt>
                  <dd className="font-semibold text-slate-900">
                    {profile?.preferredContactMethod || 'EMAIL'}
                  </dd>
                </div>
              </dl>
              <Link
                to="/profile"
                className="mt-5 block w-full rounded-xl bg-slate-100 py-2.5 text-center text-xs font-bold text-slate-800 hover:bg-orange-500 hover:text-white"
              >
                Update Contact Details
              </Link>
            </aside>
          </div>
        )}

        {/* TAB: VEHICLES & HISTORY */}
        {tab === 'vehicles' && (
          <div className="space-y-4">
            <div className="flex items-center justify-between">
              <h2 className="text-lg font-bold text-slate-900">My Vehicles</h2>
              <button
                type="button"
                onClick={() => {
                  setEditingVehicleId(null);
                  setVehicleForm(emptyVehicleForm);
                  setVehicleModal(true);
                }}
                className="inline-flex items-center gap-1.5 rounded-xl bg-orange-500 px-4 py-2 text-xs font-bold text-white"
              >
                <Plus className="h-4 w-4" />
                Add Vehicle
              </button>
            </div>

            {vehicles.length === 0 ? (
              <EmptyState
                title="No Vehicles Added Yet"
                description="Register your car details to book workshop services and track repair history."
              />
            ) : (
              <div className="grid gap-4 md:grid-cols-2">
                {vehicles.map((v) => (
                  <div
                    key={v.id}
                    className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
                  >
                    <div className="flex items-start justify-between">
                      <div>
                        <h3 className="text-base font-bold text-slate-900">
                          {v.manufacturingYear} {v.brand} {v.model}
                        </h3>
                        <p className="text-xs font-bold text-orange-600">{v.registrationNumber}</p>
                      </div>
                      <span className="text-xs font-semibold text-slate-600">
                        {Number(v.kilometresDriven).toLocaleString()} km
                      </span>
                    </div>
                    <p className="mt-2 text-xs text-slate-600">
                      {v.fuelType} &bull; {v.transmissionType}
                    </p>
                    <div className="mt-4 flex flex-wrap gap-2">
                      <button
                        type="button"
                        onClick={() => {
                          setEditingVehicleId(v.id);
                          setVehicleForm({
                            brand: v.brand,
                            model: v.model,
                            manufacturingYear: v.manufacturingYear,
                            registrationNumber: v.registrationNumber,
                            fuelType: v.fuelType,
                            transmissionType: v.transmissionType,
                            kilometresDriven: v.kilometresDriven,
                            color: v.color || '',
                            notes: v.notes || '',
                          });
                          setVehicleModal(true);
                        }}
                        className="rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-semibold hover:bg-slate-50"
                      >
                        Edit
                      </button>
                      <button
                        type="button"
                        onClick={() => openHistory(v)}
                        className="rounded-lg bg-[#0A1128] px-3 py-1.5 text-xs font-semibold text-white hover:bg-slate-800"
                      >
                        Service History
                      </button>
                      <button
                        type="button"
                        disabled={busyId === v.id}
                        onClick={() => handleDeleteVehicle(v)}
                        className="inline-flex items-center gap-1 rounded-lg border border-red-200 px-2.5 py-1.5 text-xs font-semibold text-red-600 hover:bg-red-50 disabled:opacity-50"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                        Delete
                      </button>
                      <Link
                        to="/book-service"
                        className="ml-auto rounded-lg bg-orange-50 px-3 py-1.5 text-xs font-bold text-orange-700 hover:bg-orange-100"
                      >
                        Book Service
                      </Link>
                    </div>
                  </div>
                ))}
              </div>
            )}

            {historyVehicle && (
              <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
                <div className="flex items-center justify-between border-b border-slate-100 pb-3">
                  <h3 className="text-base font-bold text-slate-900">
                    Service History: {historyVehicle.manufacturingYear} {historyVehicle.brand}{' '}
                    {historyVehicle.model} ({historyVehicle.registrationNumber})
                  </h3>
                  <button
                    type="button"
                    onClick={() => setHistoryVehicle(null)}
                    className="text-xs font-semibold text-slate-500 hover:text-slate-900"
                  >
                    Close
                  </button>
                </div>
                {historyEntries.length === 0 ? (
                  <p className="mt-3 text-xs text-slate-500">
                    No completed service records yet for this vehicle.
                  </p>
                ) : (
                  <div className="mt-4 space-y-3">
                    {historyEntries.map((entry) => (
                      <div
                        key={entry.jobCardId}
                        className="rounded-xl border border-slate-200 bg-slate-50 p-4 text-xs"
                      >
                        <div className="flex flex-wrap items-start justify-between gap-2">
                          <div>
                            <p className="font-extrabold text-[#0A1128]">
                              {entry.jobCardNumber} &bull;{' '}
                              {entry.serviceDate
                                ? new Date(entry.serviceDate).toLocaleDateString()
                                : '—'}
                            </p>
                            <p className="mt-1 font-semibold text-slate-800">
                              Services: {(entry.servicesPerformed || []).join(', ') || '—'}
                            </p>
                            {entry.partsReplaced?.length > 0 && (
                              <p className="mt-1 text-slate-600">
                                Parts Replaced: {entry.partsReplaced.join(', ')}
                              </p>
                            )}
                            {entry.mechanicNotes?.length > 0 && (
                              <p className="mt-1 text-slate-600">
                                Mechanic Notes: {entry.mechanicNotes.join(' | ')}
                              </p>
                            )}
                          </div>
                          <div className="text-right">
                            <p className="text-sm font-extrabold text-orange-700">
                              ₹{Number(entry.amountPaid ?? entry.totalEstimatedCost ?? 0).toFixed(2)}
                            </p>
                            {entry.invoiceNumber && (
                              <p className="text-[11px] font-semibold text-slate-500">
                                {entry.invoiceNumber} ({entry.paymentStatus || 'ISSUED'})
                              </p>
                            )}
                            {entry.invoiceId && (
                              <button
                                type="button"
                                onClick={() =>
                                  handleDownloadPdf(entry.invoiceId, entry.invoiceNumber)
                                }
                                className="mt-2 inline-flex items-center gap-1 rounded-lg bg-[#0A1128] px-2.5 py-1 text-[11px] font-bold text-white hover:bg-orange-500"
                              >
                                <Download className="h-3 w-3" /> PDF Invoice
                              </button>
                            )}
                          </div>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            )}
          </div>
        )}

        {/* TAB: BOOKINGS */}
        {tab === 'bookings' && (
          <div className="space-y-4">
            {bookings.length === 0 ? (
              <EmptyState
                title="No Appointments Booked"
                description="Book one or multiple workshop services in a single appointment."
                action={
                  <Link
                    to="/book-service"
                    className="rounded-xl bg-orange-500 px-5 py-2.5 text-sm font-bold text-white"
                  >
                    Book a Service
                  </Link>
                }
              />
            ) : (
              bookings.map((b) => (
                <div
                  key={b.id}
                  className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
                >
                  <div className="flex flex-wrap items-start justify-between gap-3">
                    <div>
                      <div className="flex items-center gap-2">
                        <span className="font-extrabold text-[#0A1128]">{b.bookingNumber}</span>
                        <span className="rounded-full bg-orange-100 px-2.5 py-0.5 text-xs font-bold text-orange-800">
                          {b.status}
                        </span>
                      </div>
                      <p className="mt-1 text-sm font-bold text-slate-900">
                        {b.vehicleSummary} ({b.registrationNumber})
                      </p>
                      <p className="text-xs text-slate-500">
                        {b.scheduledDate} at {b.timeSlot} &bull; Est. Total: ₹
                        {Number(b.estimatedTotalCost || 0).toFixed(2)}
                      </p>
                    </div>

                    {(b.status === 'PENDING' || b.status === 'CONFIRMED') && (
                      <button
                        type="button"
                        onClick={() => handleCancelBooking(b)}
                        className="rounded-lg border border-red-300 px-3 py-1.5 text-xs font-semibold text-red-700 hover:bg-red-50"
                      >
                        Cancel Booking
                      </button>
                    )}
                  </div>
                  <div className="mt-3 flex flex-wrap gap-2">
                    {(b.services || []).map((svc) => (
                      <span
                        key={svc.serviceId || svc.serviceName}
                        className="rounded-lg bg-slate-100 px-2.5 py-1 text-xs font-medium text-slate-700"
                      >
                        {svc.serviceName} (₹{Number(svc.basePrice || 0).toFixed(2)})
                      </span>
                    ))}
                  </div>
                </div>
              ))
            )}
          </div>
        )}

        {/* TAB: REPAIR TRACKER */}
        {tab === 'repairs' && (
          <div className="space-y-4">
            {jobCards.length === 0 ? (
              <EmptyState
                title="No Active Job Cards"
                description="Once the workshop receives your vehicle and opens a job card, live task progress, approval requests, and delivery updates will appear here."
              />
            ) : (
              jobCards.map((card) => {
                const progressPct =
                  card.totalTasks > 0
                    ? Math.round((card.completedTasksCount / card.totalTasks) * 100)
                    : 0;
                return (
                  <div
                    key={card.id}
                    className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm"
                  >
                    <div className="flex flex-wrap items-start justify-between gap-3 border-b border-slate-100 pb-4">
                      <div>
                        <div className="flex flex-wrap items-center gap-2">
                          <span className="text-base font-extrabold text-[#0A1128]">
                            {card.jobCardNumber}
                          </span>
                          <span className="rounded-full bg-orange-100 px-3 py-0.5 text-xs font-bold text-orange-800">
                            {card.status}
                          </span>
                          {card.bookingStatus && (
                            <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-[11px] font-semibold text-slate-700">
                              Booking: {card.bookingStatus}
                            </span>
                          )}
                        </div>
                        <p className="mt-1 text-sm font-bold text-slate-900">
                          {card.vehicleYear} {card.vehicleBrand} {card.vehicleModel} (
                          {card.registrationNumber})
                        </p>
                        <div className="mt-1 flex flex-wrap gap-3 text-xs text-slate-500">
                          <span>
                            Received:{' '}
                            {card.vehicleReceivedAt
                              ? new Date(card.vehicleReceivedAt).toLocaleString()
                              : 'Pending drop-off'}
                          </span>
                          {card.estimatedCompletionDate && (
                            <span>Est. Completion: {card.estimatedCompletionDate}</span>
                          )}
                          {card.deliveredAt && (
                            <span className="font-semibold text-emerald-700">
                              Delivered: {new Date(card.deliveredAt).toLocaleString()}
                            </span>
                          )}
                        </div>
                      </div>
                      <div className="text-right">
                        <p className="text-lg font-extrabold text-slate-900">
                          Est. Total: ₹{Number(card.totalEstimatedCost || 0).toFixed(2)}
                        </p>
                        <p className="text-[11px] text-slate-500">
                          {card.completedTasksCount}/{card.totalTasks} tasks complete &bull;{' '}
                          {card.pendingTasksCount} pending
                        </p>
                        {card.invoiceId && (
                          <button
                            type="button"
                            onClick={() => setTab('invoices')}
                            className="mt-1.5 inline-flex items-center gap-1 rounded-lg bg-emerald-600 px-3 py-1 text-xs font-bold text-white hover:bg-emerald-700"
                          >
                            <FileText className="h-3.5 w-3.5" /> View Invoice
                          </button>
                        )}
                      </div>
                    </div>

                    {/* Progress bar */}
                    <div className="mt-4">
                      <div className="h-2 w-full overflow-hidden rounded-full bg-slate-100">
                        <div
                          className="h-full rounded-full bg-orange-500 transition-all"
                          style={{ width: `${progressPct}%` }}
                        />
                      </div>
                    </div>

                    {/* Additional Repair Recommendations requiring approval */}
                    {card.additionalRecommendations?.length > 0 && (
                      <div className="mt-4 space-y-2 rounded-xl border border-amber-200 bg-amber-50/70 p-4">
                        <p className="text-xs font-extrabold tracking-wider text-amber-900 uppercase">
                          Additional Repair Approvals
                        </p>
                        {card.additionalRecommendations.map((rec) => {
                          const pendingApproval = !rec.approved && !rec.declined;
                          return (
                            <div
                              key={rec.id}
                              className="flex flex-wrap items-center justify-between gap-3 rounded-lg border border-amber-200 bg-white p-3 text-xs"
                            >
                              <div>
                                <p className="font-bold text-slate-900">{rec.description}</p>
                                <p className="text-slate-600">
                                  Estimated Cost: ₹{Number(rec.estimatedCost || 0).toFixed(2)}
                                </p>
                              </div>
                              {pendingApproval ? (
                                <div className="flex gap-2">
                                  <button
                                    type="button"
                                    disabled={busyId === rec.id}
                                    onClick={() =>
                                      handleRecommendationResponse(card.id, rec.id, true)
                                    }
                                    className="inline-flex items-center gap-1 rounded-lg bg-emerald-600 px-3 py-1.5 font-bold text-white hover:bg-emerald-700"
                                  >
                                    <Check className="h-3.5 w-3.5" /> Approve
                                  </button>
                                  <button
                                    type="button"
                                    disabled={busyId === rec.id}
                                    onClick={() =>
                                      handleRecommendationResponse(card.id, rec.id, false)
                                    }
                                    className="inline-flex items-center gap-1 rounded-lg border border-red-300 px-3 py-1.5 font-bold text-red-700 hover:bg-red-50"
                                  >
                                    <X className="h-3.5 w-3.5" /> Decline
                                  </button>
                                </div>
                              ) : (
                                <span
                                  className={`rounded-full px-2.5 py-0.5 font-bold ${
                                    rec.approved
                                      ? 'bg-emerald-100 text-emerald-800'
                                      : 'bg-slate-200 text-slate-700'
                                  }`}
                                >
                                  {rec.approved ? 'Approved' : 'Declined'}
                                </span>
                              )}
                            </div>
                          );
                        })}
                      </div>
                    )}

                    {/* Individual Task Progress */}
                    <div className="mt-4 space-y-2.5">
                      <p className="flex items-center gap-1.5 text-xs font-bold text-slate-700 uppercase">
                        <Wrench className="h-3.5 w-3.5 text-orange-500" />
                        Assigned Service Tasks
                      </p>
                      {(card.tasks || []).map((task) => (
                        <div
                          key={task.id}
                          className="rounded-xl border border-slate-200 bg-slate-50 p-3.5 text-xs"
                        >
                          <div className="flex flex-wrap items-center justify-between gap-2">
                            <span className="font-bold text-slate-900">
                              {task.taskTitle}{' '}
                              {task.departmentName ? (
                                <span className="font-normal text-slate-500">
                                  ({task.departmentName})
                                </span>
                              ) : null}
                            </span>
                            <span className="rounded-full bg-white px-2.5 py-0.5 font-bold text-slate-700 ring-1 ring-slate-200">
                              {task.status}
                            </span>
                          </div>
                          <p className="mt-1 text-slate-600">
                            Assigned Specialist: {task.assignedSpecialistFirstName}
                          </p>
                          {task.notes?.length > 0 && (
                            <p className="mt-1 text-slate-600">
                              Latest Update: {task.notes[task.notes.length - 1].note}
                            </p>
                          )}
                          {task.partsUsed?.length > 0 && (
                            <p className="mt-1 text-slate-600">
                              Parts Used:{' '}
                              {task.partsUsed.map((p) => `${p.partName} (x${p.quantity})`).join(', ')}
                            </p>
                          )}
                          {(task.beforePhotos?.length > 0 || task.afterPhotos?.length > 0) && (
                            <div className="mt-2 flex flex-wrap gap-2">
                              {task.beforePhotos?.map((url, idx) => (
                                <img
                                  key={`cb-${idx}`}
                                  src={resolveMediaUrl(url)}
                                  alt="Before service"
                                  className="h-12 w-16 rounded object-cover"
                                />
                              ))}
                              {task.afterPhotos?.map((url, idx) => (
                                <img
                                  key={`ca-${idx}`}
                                  src={resolveMediaUrl(url)}
                                  alt="After service"
                                  className="h-12 w-16 rounded object-cover"
                                />
                              ))}
                            </div>
                          )}
                        </div>
                      ))}
                    </div>
                  </div>
                );
              })
            )}
          </div>
        )}

        {/* TAB: MY ORDERS */}
        {tab === 'orders' && (
          <div className="space-y-4">
            {orders.length === 0 ? (
              <EmptyState
                title="No Spare Parts Orders Yet"
                description="Browse genuine workshop spare parts for pickup or delivery."
                action={
                  <Link
                    to="/spare-parts"
                    className="rounded-xl bg-orange-500 px-5 py-2.5 text-sm font-bold text-white"
                  >
                    Shop Spare Parts
                  </Link>
                }
              />
            ) : (
              orders.map((ord) => {
                const canCancel =
                  ord.status === 'PENDING_PAYMENT' ||
                  ord.status === 'CONFIRMED' ||
                  ord.status === 'PROCESSING';
                return (
                  <div
                    key={ord.id}
                    className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm"
                  >
                    <div className="flex flex-wrap items-start justify-between gap-3 border-b border-slate-100 pb-4">
                      <div>
                        <div className="flex flex-wrap items-center gap-2">
                          <span className="text-base font-extrabold text-[#0A1128]">
                            {ord.orderNumber}
                          </span>
                          <span className="rounded-full bg-orange-100 px-3 py-0.5 text-xs font-bold text-orange-800">
                            {ord.status}
                          </span>
                          <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-[11px] font-semibold text-slate-700">
                            {ord.paymentMethod} ({ord.paymentStatus})
                          </span>
                        </div>
                        <p className="mt-1 text-xs text-slate-500">
                          {ord.fulfillmentType}
                          {ord.shippingAddress
                            ? ` • ${ord.shippingAddress}, ${ord.shippingCity}`
                            : ' • Workshop Counter'}
                        </p>
                      </div>
                      <div className="text-right">
                        <p className="text-lg font-extrabold text-orange-600">
                          ₹{Number(ord.totalAmount || 0).toFixed(2)}
                        </p>
                        {canCancel && (
                          <button
                            type="button"
                            onClick={() => handleCancelOrder(ord)}
                            className="mt-1 rounded-lg border border-red-300 px-3 py-1 text-xs font-bold text-red-700 hover:bg-red-50"
                          >
                            Cancel Order
                          </button>
                        )}
                      </div>
                    </div>

                    <div className="mt-3 space-y-1.5 text-xs">
                      {(ord.items || []).map((item, idx) => (
                        <div
                          key={`${ord.id}-item-${idx}`}
                          className="flex justify-between text-slate-700"
                        >
                          <span>
                            <strong>{item.productName}</strong> ({item.sku}) &times;{' '}
                            {item.quantity} @ ₹{Number(item.unitPrice).toFixed(2)}
                          </span>
                          <span className="font-bold">
                            ₹{Number(item.lineTotal).toFixed(2)}
                          </span>
                        </div>
                      ))}
                    </div>

                    {ord.status === 'DELIVERED' && (
                      <div className="mt-4 flex flex-wrap gap-2 border-t border-slate-100 pt-3">
                        <input
                          type="text"
                          placeholder="Reason for return..."
                          value={returnInputs[ord.id] || ''}
                          onChange={(e) =>
                            setReturnInputs((p) => ({ ...p, [ord.id]: e.target.value }))
                          }
                          className="flex-1 rounded-lg border border-slate-300 px-3 py-1.5 text-xs"
                        />
                        <button
                          type="button"
                          onClick={() => handleRequestReturn(ord)}
                          className="inline-flex items-center gap-1 rounded-lg bg-[#0A1128] px-3 py-1.5 text-xs font-bold text-white hover:bg-orange-500"
                        >
                          <RotateCcw className="h-3.5 w-3.5" /> Request Return
                        </button>
                      </div>
                    )}
                  </div>
                );
              })
            )}
          </div>
        )}

        {/* TAB: WISHLIST */}
        {tab === 'wishlist' && (
          <div className="space-y-4">
            {wishlist.length === 0 ? (
              <EmptyState
                title="Your Wishlist is Empty"
                description="Tap the heart icon on any workshop spare part to save it for later."
                action={
                  <Link
                    to="/spare-parts"
                    className="rounded-xl bg-orange-500 px-5 py-2.5 text-sm font-bold text-white"
                  >
                    Explore Spare Parts
                  </Link>
                }
              />
            ) : (
              <div className="grid gap-4 sm:grid-cols-2">
                {wishlist.map((item) => (
                  <div
                    key={item.id}
                    className="flex items-center justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm"
                  >
                    <div>
                      <p className="text-[11px] font-bold text-orange-600">{item.sku}</p>
                      <Link
                        to={`/spare-parts/${item.id}`}
                        className="text-sm font-extrabold text-slate-900 hover:text-orange-600"
                      >
                        {item.name}
                      </Link>
                      <p className="mt-1 text-xs font-bold text-slate-700">
                        ₹{Number(item.price || 0).toFixed(2)} &bull; {item.stockQuantity} in stock
                      </p>
                    </div>
                    <div className="flex flex-col gap-1.5">
                      <button
                        type="button"
                        disabled={item.stockQuantity <= 0}
                        onClick={() => addItem(item, 1)}
                        className="inline-flex items-center gap-1 rounded-lg bg-[#0A1128] px-3 py-1.5 text-xs font-bold text-white hover:bg-orange-500 disabled:opacity-50"
                      >
                        <ShoppingCart className="h-3.5 w-3.5" /> Add
                      </button>
                      <button
                        type="button"
                        onClick={() => handleRemoveWishlist(item.id)}
                        className="inline-flex items-center justify-center gap-1 rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-600 hover:text-red-600"
                      >
                        <Heart className="h-3.5 w-3.5" /> Remove
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        )}

        {/* TAB: USED-CAR MARKETPLACE & INSPECTIONS */}
        {tab === 'marketplace' && (
          <CustomerMarketplaceTab onMessage={setMsg} onRefreshDashboard={loadData} />
        )}

        {/* TAB: MY INVOICES */}
        {tab === 'invoices' && (
          <div className="space-y-4">
            {invoices.length === 0 ? (
              <EmptyState
                title="No Digital Invoices Yet"
                description="Invoices are issued once workshop services finish and are ready for billing."
              />
            ) : (
              invoices.map((inv) => {
                const isPaid = inv.paymentStatus === 'PAID';
                return (
                  <div
                    key={inv.id}
                    className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm"
                  >
                    <div className="flex flex-wrap items-start justify-between gap-3 border-b border-slate-100 pb-4">
                      <div>
                        <div className="flex items-center gap-2">
                          <span className="text-base font-extrabold text-[#0A1128]">
                            {inv.invoiceNumber}
                          </span>
                          <span
                            className={`rounded-full px-3 py-0.5 text-xs font-bold ${
                              isPaid
                                ? 'bg-emerald-100 text-emerald-800'
                                : 'bg-amber-100 text-amber-800'
                            }`}
                          >
                            {inv.paymentStatus}
                          </span>
                        </div>
                        <p className="mt-1 text-sm font-bold text-slate-900">
                          {inv.vehicleSummary} ({inv.registrationNumber})
                        </p>
                        <p className="text-xs text-slate-500">
                          {inv.workshopName} &bull; Issued{' '}
                          {inv.issuedAt ? new Date(inv.issuedAt).toLocaleDateString() : '—'}
                        </p>
                      </div>

                      <div className="flex flex-wrap items-center gap-2">
                        <button
                          type="button"
                          disabled={busyId === `pdf-${inv.id}`}
                          onClick={() => handleDownloadPdf(inv.id, inv.invoiceNumber)}
                          className="inline-flex items-center gap-1.5 rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-xs font-bold text-slate-800 hover:bg-slate-50"
                        >
                          <Download className="h-3.5 w-3.5" /> Download PDF
                        </button>
                        {!isPaid && (
                          <div className="flex items-center gap-2">
                            <select
                              value={paymentMethods[inv.id] || 'CARD'}
                              onChange={(e) =>
                                setPaymentMethods((p) => ({ ...p, [inv.id]: e.target.value }))
                              }
                              className="rounded-lg border border-slate-300 px-2.5 py-2 text-xs font-semibold"
                            >
                              <option value="CARD">Card</option>
                              <option value="UPI">UPI</option>
                              <option value="CASH">Cash</option>
                              <option value="BANK_TRANSFER">Bank Transfer</option>
                            </select>
                            <button
                              type="button"
                              disabled={busyId === `pay-${inv.id}`}
                              onClick={() => handlePayInvoice(inv)}
                              className="inline-flex items-center gap-1.5 rounded-xl bg-orange-500 px-4 py-2 text-xs font-bold text-white hover:bg-orange-600"
                            >
                              <CreditCard className="h-3.5 w-3.5" /> Pay ₹
                              {Number(inv.finalAmount || 0).toFixed(2)}
                            </button>
                            <button
                              type="button"
                              disabled={busyId === `rzp-${inv.id}`}
                              onClick={() => handleRazorpayInvoiceOrder(inv)}
                              className="inline-flex items-center gap-1.5 rounded-xl bg-[#0A1128] px-3.5 py-2 text-xs font-bold text-white hover:bg-orange-500"
                            >
                              Pay via Razorpay
                            </button>
                          </div>
                        )}
                      </div>
                    </div>

                    {pendingInvoiceRzp?.invoice?.id === inv.id && (
                      <div className="mt-4 flex flex-wrap items-center justify-between gap-3 rounded-xl border border-orange-300 bg-orange-50 p-4 text-xs">
                        <div>
                          <p className="font-bold text-slate-900">
                            Razorpay Order Ready ({pendingInvoiceRzp.razorpayOrder?.razorpayOrderId})
                          </p>
                          <p className="text-slate-600">
                            Local/test sandbox signature verification for ₹
                            {Number(inv.finalAmount || 0).toFixed(2)}.
                          </p>
                        </div>
                        <div className="flex gap-2">
                          <button
                            type="button"
                            disabled={busyId === `rzp-verify-${inv.id}`}
                            onClick={handleCompleteTestInvoiceRzp}
                            className="rounded-lg bg-emerald-600 px-3.5 py-2 font-bold text-white hover:bg-emerald-700"
                          >
                            Complete Test Razorpay Payment
                          </button>
                          <button
                            type="button"
                            onClick={() => setPendingInvoiceRzp(null)}
                            className="rounded-lg border border-slate-300 bg-white px-3 py-2 font-semibold text-slate-700"
                          >
                            Cancel
                          </button>
                        </div>
                      </div>
                    )}

                    <div className="mt-4 overflow-x-auto">
                      <table className="w-full text-left text-xs">
                        <thead className="border-b border-slate-200 text-slate-500 uppercase">
                          <tr>
                            <th className="py-2">Description</th>
                            <th className="py-2">Category</th>
                            <th className="py-2 text-right">Qty</th>
                            <th className="py-2 text-right">Total</th>
                          </tr>
                        </thead>
                        <tbody className="divide-y divide-slate-100">
                          {(inv.lineItems || []).map((li, i) => (
                            <tr key={`${inv.id}-li-${i}`}>
                              <td className="py-2 font-medium text-slate-800">{li.description}</td>
                              <td className="py-2 text-slate-500">{li.category}</td>
                              <td className="py-2 text-right text-slate-700">{li.quantity}</td>
                              <td className="py-2 text-right font-bold text-slate-900">
                                ₹{Number(li.totalPrice || 0).toFixed(2)}
                              </td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>

                    <div className="mt-4 grid gap-2 border-t border-slate-100 pt-3 text-xs sm:grid-cols-5">
                      <div>
                        <span className="text-slate-500">Labour: </span>
                        <span className="font-bold">₹{Number(inv.labourCharges).toFixed(2)}</span>
                      </div>
                      <div>
                        <span className="text-slate-500">Parts: </span>
                        <span className="font-bold">
                          ₹{Number(inv.sparePartsCharges).toFixed(2)}
                        </span>
                      </div>
                      <div>
                        <span className="text-slate-500">Approved Extras: </span>
                        <span className="font-bold">
                          ₹{Number(inv.additionalCharges).toFixed(2)}
                        </span>
                      </div>
                      <div>
                        <span className="text-slate-500">
                          Discount / Tax ({Number(inv.taxRatePercent)}%):{' '}
                        </span>
                        <span className="font-bold">
                          -₹{Number(inv.discountAmount).toFixed(2)} / +₹
                          {Number(inv.taxAmount).toFixed(2)}
                        </span>
                      </div>
                      <div className="sm:text-right">
                        <span className="text-slate-500">Final Amount: </span>
                        <span className="text-sm font-extrabold text-orange-600">
                          ₹{Number(inv.finalAmount).toFixed(2)}
                        </span>
                      </div>
                    </div>
                  </div>
                );
              })
            )}
          </div>
        )}

        {/* TAB: ROADSIDE ASSISTANCE */}
        {tab === 'roadside' && (
          <div className="grid gap-6 lg:grid-cols-2">
            <form
              onSubmit={handleCreateRoadside}
              className="space-y-4 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm"
            >
              <div>
                <h2 className="text-lg font-bold text-slate-900">
                  Share Roadside Location Pin
                </h2>
                <p className="text-xs text-slate-500">
                  Send your live GPS or Google Maps coordinates directly to the AutoCare dispatch
                  desk.
                </p>
              </div>

              <div>
                <label className="text-xs font-semibold text-slate-700">Vehicle (Optional)</label>
                <select
                  value={roadsideForm.vehicleId}
                  onChange={(e) => setRoadsideForm((p) => ({ ...p, vehicleId: e.target.value }))}
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-xs"
                >
                  <option value="">Select registered vehicle (optional)</option>
                  {vehicles.map((v) => (
                    <option key={v.id} value={v.id}>
                      {v.manufacturingYear} {v.brand} {v.model} ({v.registrationNumber})
                    </option>
                  ))}
                </select>
              </div>

              <div className="grid gap-3 sm:grid-cols-2">
                <div>
                  <label className="text-xs font-semibold text-slate-700">Breakdown Category *</label>
                  <select
                    value={roadsideForm.breakdownCategory}
                    onChange={(e) =>
                      setRoadsideForm((p) => ({ ...p, breakdownCategory: e.target.value }))
                    }
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-xs"
                  >
                    <option value="BATTERY_JUMP_START">Battery Jump-Start</option>
                    <option value="FLAT_TYRE">Flat Tyre</option>
                    <option value="TOWING">Towing</option>
                    <option value="EMERGENCY_MECHANIC">Emergency Mechanic</option>
                    <option value="OTHER">Other Breakdown</option>
                  </select>
                </div>
                <div>
                  <label className="text-xs font-semibold text-slate-700">Contact Number</label>
                  <input
                    type="tel"
                    value={roadsideForm.contactNumber}
                    onChange={(e) =>
                      setRoadsideForm((p) => ({ ...p, contactNumber: e.target.value }))
                    }
                    placeholder={user?.phone || '+1 555 010 0003'}
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-xs"
                  />
                </div>
              </div>

              <div>
                <label className="text-xs font-semibold text-slate-700">
                  Breakdown / Assistance Issue *
                </label>
                <textarea
                  required
                  rows={3}
                  value={roadsideForm.issueDescription}
                  onChange={(e) =>
                    setRoadsideForm((p) => ({ ...p, issueDescription: e.target.value }))
                  }
                  placeholder="e.g., Flat front-left tyre or engine stalling near highway exit..."
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-xs"
                />
              </div>

              <CustomerLocationPicker
                addressValue={roadsideForm.address}
                latitudeValue={roadsideForm.latitude}
                longitudeValue={roadsideForm.longitude}
                onChange={(loc) => setRoadsideForm((p) => ({ ...p, ...loc }))}
                label="Your Current Location Pin *"
              />

              <button
                type="submit"
                disabled={busyId === 'roadside-create'}
                className="w-full rounded-xl bg-orange-500 py-2.5 text-sm font-bold text-white hover:bg-orange-600 disabled:opacity-60"
              >
                {busyId === 'roadside-create'
                  ? 'Sending Location...'
                  : 'Request Roadside Assistance'}
              </button>
            </form>

            <div className="space-y-3">
              <h2 className="text-lg font-bold text-slate-900">
                My Roadside Requests ({roadsideRequests.length})
              </h2>
              {roadsideRequests.length === 0 ? (
                <EmptyState
                  title="No Roadside Requests"
                  description="If you ever need recovery or emergency roadside support, share your GPS pin here."
                />
              ) : (
                roadsideRequests.map((item) => (
                  <div
                    key={item.id}
                    className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
                  >
                    <div className="flex flex-wrap items-start justify-between gap-2">
                      <div>
                        <span className="font-mono text-xs font-bold text-slate-700">
                          {item.requestNumber}
                        </span>
                        <span className="ml-2 rounded-full bg-orange-100 px-2.5 py-0.5 text-[11px] font-bold text-orange-800">
                          {item.status}
                        </span>
                        <p className="mt-1 text-sm font-bold text-slate-900">
                          {item.issueDescription}
                        </p>
                        <p className="mt-0.5 text-xs text-slate-500">
                          Pin: {item.locationLabel} ({Number(item.latitude).toFixed(4)},{' '}
                          {Number(item.longitude).toFixed(4)})
                        </p>
                        {item.assignedNote && (
                          <p className="mt-1 text-xs font-semibold text-emerald-700">
                            Workshop Dispatch Note: {item.assignedNote}
                          </p>
                        )}
                      </div>
                      <div className="flex flex-col items-end gap-2">
                        <a
                          href={item.googleMapsUrl}
                          target="_blank"
                          rel="noreferrer"
                          className="text-xs font-bold text-orange-600 hover:underline"
                        >
                          View on Google Maps &rarr;
                        </a>
                        {item.status === 'REQUESTED' && (
                          <button
                            type="button"
                            disabled={busyId === `roadside-cancel-${item.id}`}
                            onClick={() => handleCancelRoadside(item.id)}
                            className="rounded-lg border border-slate-300 px-2.5 py-1 text-xs font-semibold text-slate-700 hover:bg-slate-100"
                          >
                            Cancel Request
                          </button>
                        )}
                      </div>
                    </div>
                  </div>
                ))
              )}
            </div>
          </div>
        )}

        {/* PHASE 9 CUSTOMER TABS */}
        {tab === 'damage' && <CustomerDamageCheckTab vehicles={vehicles} onMessage={setMsg} />}

        {tab === 'fuel' && <CustomerFuelMaintenanceTab vehicles={vehicles} onMessage={setMsg} />}

        {tab === 'vault' && <CustomerVaultTab vehicles={vehicles} onMessage={setMsg} />}

        {tab === 'loyalty' && <CustomerLoyaltyTab onMessage={setMsg} />}

        {tab === 'ask' && <CustomerAskMechanicTab vehicles={vehicles} onMessage={setMsg} />}

        {/* TAB: NOTIFICATIONS */}
        {tab === 'notifications' && (
          <div className="space-y-4">
            <div className="flex items-center justify-between">
              <h2 className="text-lg font-bold text-slate-900">
                Service Notifications ({unreadCount} unread)
              </h2>
              {unreadCount > 0 && (
                <button
                  type="button"
                  onClick={handleMarkAllRead}
                  className="rounded-xl bg-[#0A1128] px-4 py-2 text-xs font-bold text-white hover:bg-orange-500"
                >
                  Mark All Read
                </button>
              )}
            </div>

            {notificationItems.length === 0 ? (
              <EmptyState
                title="All Caught Up"
                description="Booking confirmations, appointment reminders, repair milestones, and invoice alerts will appear here."
              />
            ) : (
              <div className="space-y-3">
                {notificationItems.map((n) => (
                  <div
                    key={n.id}
                    className={`flex flex-wrap items-start justify-between gap-3 rounded-2xl border p-4 text-sm ${
                      n.read
                        ? 'border-slate-200 bg-white text-slate-600'
                        : 'border-orange-300 bg-orange-50/70 text-slate-900'
                    }`}
                  >
                    <div>
                      <div className="flex items-center gap-2">
                        <span className="rounded-md bg-slate-900 px-2 py-0.5 text-[10px] font-bold text-white">
                          {n.type}
                        </span>
                        <span className="font-bold">{n.title}</span>
                      </div>
                      <p className="mt-1 text-xs">{n.message}</p>
                      <p className="mt-1 text-[11px] text-slate-400">
                        {n.createdAt ? new Date(n.createdAt).toLocaleString() : ''}
                      </p>
                    </div>
                    {!n.read && (
                      <button
                        type="button"
                        onClick={() => handleMarkRead(n.id)}
                        className="rounded-lg border border-orange-300 bg-white px-3 py-1 text-xs font-bold text-orange-700 hover:bg-orange-50"
                      >
                        Mark Read
                      </button>
                    )}
                  </div>
                ))}
              </div>
            )}
          </div>
        )}
      </section>

      {/* Add / Edit Vehicle Modal */}
      {vehicleModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4">
          <div className="w-full max-w-lg rounded-2xl bg-white p-6 shadow-2xl">
            <div className="flex items-center justify-between border-b border-slate-100 pb-3">
              <h3 className="text-lg font-bold text-slate-900">
                {editingVehicleId ? 'Edit Vehicle' : 'Add Vehicle to Garage'}
              </h3>
              <button
                type="button"
                onClick={() => setVehicleModal(false)}
                className="rounded-lg p-1 text-slate-500 hover:bg-slate-100"
              >
                <X className="h-5 w-5" />
              </button>
            </div>
            <form onSubmit={handleSaveVehicle} className="mt-4 space-y-3">
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="text-xs font-semibold text-slate-700">Brand *</label>
                  <input
                    required
                    type="text"
                    value={vehicleForm.brand}
                    onChange={(e) => setVehicleForm((p) => ({ ...p, brand: e.target.value }))}
                    placeholder="Hyundai"
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
                <div>
                  <label className="text-xs font-semibold text-slate-700">Model *</label>
                  <input
                    required
                    type="text"
                    value={vehicleForm.model}
                    onChange={(e) => setVehicleForm((p) => ({ ...p, model: e.target.value }))}
                    placeholder="i20"
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="text-xs font-semibold text-slate-700">Year *</label>
                  <input
                    required
                    type="number"
                    min="1950"
                    max="2030"
                    value={vehicleForm.manufacturingYear}
                    onChange={(e) =>
                      setVehicleForm((p) => ({ ...p, manufacturingYear: e.target.value }))
                    }
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
                <div>
                  <label className="text-xs font-semibold text-slate-700">
                    Registration Number *
                  </label>
                  <input
                    required
                    type="text"
                    value={vehicleForm.registrationNumber}
                    onChange={(e) =>
                      setVehicleForm((p) => ({ ...p, registrationNumber: e.target.value }))
                    }
                    placeholder="ABC-1234"
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
              </div>
              <div className="grid grid-cols-3 gap-3">
                <div>
                  <label className="text-xs font-semibold text-slate-700">Fuel</label>
                  <select
                    value={vehicleForm.fuelType}
                    onChange={(e) => setVehicleForm((p) => ({ ...p, fuelType: e.target.value }))}
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  >
                    <option value="Petrol">Petrol</option>
                    <option value="Diesel">Diesel</option>
                    <option value="Hybrid">Hybrid</option>
                    <option value="Electric">Electric</option>
                  </select>
                </div>
                <div>
                  <label className="text-xs font-semibold text-slate-700">Transmission</label>
                  <select
                    value={vehicleForm.transmissionType}
                    onChange={(e) =>
                      setVehicleForm((p) => ({ ...p, transmissionType: e.target.value }))
                    }
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  >
                    <option value="Manual">Manual</option>
                    <option value="Automatic">Automatic</option>
                    <option value="CVT">CVT</option>
                  </select>
                </div>
                <div>
                  <label className="text-xs font-semibold text-slate-700">Kilometres *</label>
                  <input
                    required
                    type="number"
                    min="0"
                    value={vehicleForm.kilometresDriven}
                    onChange={(e) =>
                      setVehicleForm((p) => ({ ...p, kilometresDriven: e.target.value }))
                    }
                    className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
              </div>
              <div className="flex justify-end gap-2 pt-3">
                <button
                  type="button"
                  onClick={() => setVehicleModal(false)}
                  className="rounded-xl border border-slate-300 px-4 py-2 text-xs font-semibold"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={savingVehicle}
                  className="rounded-xl bg-orange-500 px-4 py-2 text-xs font-bold text-white"
                >
                  Save Vehicle
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
