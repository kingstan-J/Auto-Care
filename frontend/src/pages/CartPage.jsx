import { useState } from 'react';
import {
  AlertCircle,
  ArrowRight,
  Banknote,
  CheckCircle2,
  CreditCard,
  Loader2,
  PackageCheck,
  ShieldCheck,
  ShoppingBag,
  Trash2,
} from 'lucide-react';
import { Link } from 'react-router-dom';
import { EmptyState } from '../components/StateFeedback';
import { useAuth } from '../hooks/useAuth';
import { useCart } from '../hooks/useCart';
import {
  cancelMyOrder,
  placePartsOrder,
  requestLocalTestRazorpaySignature,
  verifyRazorpayPayment,
} from '../services/partsService';

export default function CartPage() {
  const { user, isAuthenticated } = useAuth();
  const isCustomer = isAuthenticated && user?.role === 'CUSTOMER';
  const { items, subtotal, updateQuantity, removeItem, clearCart } = useCart();

  const [customerName, setCustomerName] = useState(() => user?.fullName || '');
  const [phone, setPhone] = useState(() => user?.phone || '');
  const [fulfillmentType, setFulfillmentType] = useState('WORKSHOP_PICKUP');
  const [shippingAddress, setShippingAddress] = useState('');
  const [shippingCity, setShippingCity] = useState('');
  const [postalCode, setPostalCode] = useState('');
  const [notes, setNotes] = useState('');
  const [paymentMethod, setPaymentMethod] = useState('RAZORPAY');

  const [submitting, setSubmitting] = useState(false);
  const [feedback, setFeedback] = useState(null);
  const [confirmedOrder, setConfirmedOrder] = useState(null);
  const [pendingRazorpayCheckout, setPendingRazorpayCheckout] = useState(null);
  const [verifyingPayment, setVerifyingPayment] = useState(false);

  const estimatedTax = Number((subtotal * 0.1).toFixed(2));
  const estimatedTotal = Number((subtotal + estimatedTax).toFixed(2));

  const openLiveRazorpayWidget = (checkoutData) => {
    const { order, razorpayOrder } = checkoutData;
    if (typeof window.Razorpay !== 'function') {
      setFeedback({
        type: 'error',
        message: 'Razorpay SDK script is not loaded; order saved in Pending Payment state.',
      });
      return;
    }
    const rzp = new window.Razorpay({
      key: razorpayOrder.keyId,
      amount: razorpayOrder.amountMinorUnits,
      currency: razorpayOrder.currency,
      name: 'AutoCare Workshop Store',
      description: `Order ${order.orderNumber}`,
      order_id: razorpayOrder.razorpayOrderId,
      handler: async (resp) => {
        setVerifyingPayment(true);
        try {
          const verified = await verifyRazorpayPayment({
            orderId: order.id,
            razorpayOrderId: resp.razorpay_order_id,
            razorpayPaymentId: resp.razorpay_payment_id,
            razorpaySignature: resp.razorpay_signature,
          });
          clearCart();
          setPendingRazorpayCheckout(null);
          setConfirmedOrder(verified.data);
          setFeedback({
            type: 'success',
            message: `Payment verified and order ${verified.data.orderNumber} confirmed.`,
          });
        } catch (err) {
          setFeedback({
            type: 'error',
            message:
              err?.response?.data?.message || 'Payment verification failed on server.',
          });
        } finally {
          setVerifyingPayment(false);
        }
      },
      prefill: {
        name: order.customerName,
        email: order.customerEmail,
        contact: order.customerPhone,
      },
      theme: { color: '#0A1128' },
    });
    rzp.open();
  };

  const handleCheckout = async (event) => {
    event.preventDefault();
    setFeedback(null);

    if (!isCustomer) {
      setFeedback({
        type: 'error',
        message: 'Please sign in with your Customer account before placing a spare parts order.',
      });
      return;
    }

    const effectiveName = (customerName || user?.fullName || '').trim();
    const effectivePhone = (phone || user?.phone || '').trim();
    if (!effectiveName || effectivePhone.length < 7) {
      setFeedback({
        type: 'error',
        message: 'Please enter a valid contact name and phone number.',
      });
      return;
    }
    if (fulfillmentType === 'DELIVERY' && (!shippingAddress.trim() || !shippingCity.trim())) {
      setFeedback({
        type: 'error',
        message: 'Shipping address and city are required for delivery orders.',
      });
      return;
    }

    setSubmitting(true);
    try {
      const response = await placePartsOrder({
        customerName: effectiveName,
        phone: effectivePhone,
        fulfillmentType,
        shippingAddress: fulfillmentType === 'DELIVERY' ? shippingAddress.trim() : null,
        shippingCity: fulfillmentType === 'DELIVERY' ? shippingCity.trim() : null,
        postalCode: fulfillmentType === 'DELIVERY' ? postalCode.trim() : null,
        notes: notes.trim() || null,
        paymentMethod,
        items: items.map((item) => ({ productId: item.id, quantity: item.quantity })),
      });

      const checkout = response.data;
      if (checkout.order?.paymentMethod === 'CASH_ON_WORKSHOP') {
        clearCart();
        setConfirmedOrder(checkout.order);
        setFeedback({
          type: 'success',
          message: `Order ${checkout.order.orderNumber} confirmed! Pay ₹${Number(
            checkout.order.totalAmount,
          ).toFixed(2)} in cash at the workshop counter.`,
        });
      } else if (checkout.razorpayOrder?.mode === 'LIVE') {
        openLiveRazorpayWidget(checkout);
      } else {
        setPendingRazorpayCheckout(checkout);
      }
    } catch (err) {
      setFeedback({
        type: 'error',
        message: err?.response?.data?.message || 'Unable to place spare parts order.',
      });
    } finally {
      setSubmitting(false);
    }
  };

  const handleCompleteTestRazorpay = async () => {
    if (!pendingRazorpayCheckout) return;
    const { order, razorpayOrder } = pendingRazorpayCheckout;
    setVerifyingPayment(true);
    setFeedback(null);
    try {
      const signRes = await requestLocalTestRazorpaySignature(order.id);
      const { razorpayPaymentId, razorpaySignature } = signRes.data;
      const verifiedRes = await verifyRazorpayPayment({
        orderId: order.id,
        razorpayOrderId: razorpayOrder.razorpayOrderId,
        razorpayPaymentId,
        razorpaySignature,
      });
      clearCart();
      setPendingRazorpayCheckout(null);
      setConfirmedOrder(verifiedRes.data);
      setFeedback({
        type: 'success',
        message: `Razorpay payment verified and order ${verifiedRes.data.orderNumber} confirmed.`,
      });
    } catch (err) {
      setFeedback({
        type: 'error',
        message: err?.response?.data?.message || 'Razorpay payment verification failed.',
      });
    } finally {
      setVerifyingPayment(false);
    }
  };

  const handleCancelPendingRazorpay = async () => {
    if (!pendingRazorpayCheckout) return;
    setVerifyingPayment(true);
    try {
      await cancelMyOrder(pendingRazorpayCheckout.order.id);
      setPendingRazorpayCheckout(null);
      setFeedback({
        type: 'error',
        message: 'Checkout cancelled and reserved workshop stock was released.',
      });
    } catch (err) {
      setFeedback({
        type: 'error',
        message: err?.response?.data?.message || 'Could not cancel pending order.',
      });
    } finally {
      setVerifyingPayment(false);
    }
  };

  return (
    <div className="bg-slate-50">
      <section className="bg-[#0A1128] py-12 text-white">
        <div className="mx-auto max-w-6xl px-4 sm:px-6 lg:px-8">
          <p className="text-xs font-bold tracking-[0.18em] text-orange-400 uppercase">
            AutoCare Official Workshop Store
          </p>
          <h1 className="mt-2 text-3xl font-extrabold">Shopping Cart &amp; Checkout</h1>
        </div>
      </section>

      <section className="mx-auto max-w-6xl px-4 py-12 sm:px-6 lg:px-8">
        {feedback && (
          <div
            className={`mb-6 flex items-start gap-3 rounded-xl border p-4 text-sm ${
              feedback.type === 'success'
                ? 'border-emerald-200 bg-emerald-50 text-emerald-900'
                : 'border-red-200 bg-red-50 text-red-900'
            }`}
          >
            {feedback.type === 'success' ? (
              <CheckCircle2 className="mt-0.5 h-5 w-5 shrink-0 text-emerald-600" />
            ) : (
              <AlertCircle className="mt-0.5 h-5 w-5 shrink-0 text-red-600" />
            )}
            <p className="font-medium">{feedback.message}</p>
          </div>
        )}

        {confirmedOrder ? (
          <div className="rounded-2xl border border-emerald-200 bg-white p-8 shadow-sm">
            <div className="flex flex-wrap items-center justify-between gap-4 border-b border-slate-100 pb-5">
              <div className="flex items-center gap-3">
                <PackageCheck className="h-10 w-10 text-emerald-600" />
                <div>
                  <p className="text-xs font-bold tracking-wider text-emerald-700 uppercase">
                    Order Confirmation
                  </p>
                  <h2 className="text-2xl font-extrabold text-slate-900">
                    {confirmedOrder.orderNumber}
                  </h2>
                </div>
              </div>
              <div className="text-right text-xs">
                <span className="rounded-full bg-emerald-100 px-3 py-1 font-bold text-emerald-800">
                  {confirmedOrder.status}
                </span>
                <p className="mt-1 font-semibold text-slate-600">
                  Payment: {confirmedOrder.paymentMethod} ({confirmedOrder.paymentStatus})
                </p>
              </div>
            </div>

            <div className="mt-5 overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead className="border-b border-slate-200 text-slate-500 uppercase">
                  <tr>
                    <th className="py-2">Part Snapshot</th>
                    <th className="py-2">SKU</th>
                    <th className="py-2 text-right">Qty</th>
                    <th className="py-2 text-right">Unit Price</th>
                    <th className="py-2 text-right">Total</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {(confirmedOrder.items || []).map((item) => (
                    <tr key={item.productId}>
                      <td className="py-2.5 font-bold text-slate-900">{item.productName}</td>
                      <td className="py-2.5 text-slate-500">{item.sku}</td>
                      <td className="py-2.5 text-right">{item.quantity}</td>
                      <td className="py-2.5 text-right">₹{Number(item.unitPrice).toFixed(2)}</td>
                      <td className="py-2.5 text-right font-bold">
                        ₹{Number(item.lineTotal).toFixed(2)}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <div className="mt-5 flex flex-wrap items-center justify-between gap-4 border-t border-slate-100 pt-4">
              <div className="text-sm">
                <span className="text-slate-500">Subtotal: </span>
                <strong className="mr-3">₹{Number(confirmedOrder.subtotal).toFixed(2)}</strong>
                <span className="text-slate-500">Tax ({confirmedOrder.taxRatePercent}%): </span>
                <strong className="mr-3">₹{Number(confirmedOrder.taxAmount).toFixed(2)}</strong>
                <span className="text-slate-700">Total Paid/Due: </span>
                <strong className="text-lg text-orange-600">
                  ₹{Number(confirmedOrder.totalAmount).toFixed(2)}
                </strong>
              </div>
              <div className="flex gap-3">
                <Link
                  to="/customer?tab=orders"
                  className="rounded-xl bg-[#0A1128] px-5 py-2.5 text-sm font-bold text-white hover:bg-orange-500"
                >
                  Track My Orders
                </Link>
                <Link
                  to="/spare-parts"
                  onClick={() => setConfirmedOrder(null)}
                  className="rounded-xl border border-slate-300 px-5 py-2.5 text-sm font-bold text-slate-800 hover:bg-slate-50"
                >
                  Continue Shopping
                </Link>
              </div>
            </div>
          </div>
        ) : items.length === 0 ? (
          <EmptyState
            title="Your Shopping Cart is Empty"
            description="Browse genuine workshop spare parts stocked exclusively by AutoCare for pickup or delivery."
            action={
              <Link
                to="/spare-parts"
                className="inline-flex items-center gap-2 rounded-xl bg-orange-500 px-5 py-3 text-sm font-bold text-white transition hover:bg-orange-600"
              >
                <ShoppingBag className="h-4 w-4" />
                Browse Spare Parts
              </Link>
            }
          />
        ) : (
          <div className="grid gap-8 lg:grid-cols-3">
            {/* Items List */}
            <div className="space-y-4 lg:col-span-2">
              {items.map((item) => (
                <div
                  key={item.id}
                  className="flex flex-col gap-4 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm sm:flex-row sm:items-center"
                >
                  <img
                    src={item.image}
                    alt={item.name}
                    className="h-24 w-full rounded-xl object-cover sm:w-28"
                  />
                  <div className="flex-1">
                    <p className="text-xs font-bold text-orange-600">{item.sku}</p>
                    <Link
                      to={`/spare-parts/${item.id}`}
                      className="text-base font-bold text-slate-900 hover:text-orange-600"
                    >
                      {item.name}
                    </Link>
                    <p className="mt-1 text-sm font-semibold text-slate-700">
                      ₹{Number(item.price).toFixed(2)} each &bull;{' '}
                      <span className="text-xs text-slate-500">{item.stock} available</span>
                    </p>
                  </div>

                  <div className="flex items-center justify-between gap-4 sm:justify-end">
                    <div className="flex items-center rounded-lg border border-slate-300 bg-slate-50">
                      <button
                        type="button"
                        onClick={() => updateQuantity(item.id, item.quantity - 1)}
                        className="px-3 py-1.5 text-sm font-bold text-slate-700"
                      >
                        -
                      </button>
                      <span className="min-w-8 text-center text-sm font-semibold">
                        {item.quantity}
                      </span>
                      <button
                        type="button"
                        onClick={() => updateQuantity(item.id, item.quantity + 1)}
                        className="px-3 py-1.5 text-sm font-bold text-slate-700"
                      >
                        +
                      </button>
                    </div>

                    <p className="min-w-16 text-right text-base font-extrabold text-slate-900">
                      ₹{(Number(item.price) * item.quantity).toFixed(2)}
                    </p>

                    <button
                      type="button"
                      onClick={() => removeItem(item.id)}
                      aria-label={`Remove ${item.name}`}
                      className="rounded-lg p-2 text-slate-400 transition hover:bg-red-50 hover:text-red-600"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                </div>
              ))}
            </div>

            {/* Order Summary & Checkout Form */}
            <aside className="h-fit rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
              <h2 className="text-lg font-bold text-slate-900">Order Summary &amp; Checkout</h2>
              <dl className="mt-4 space-y-2 border-b border-slate-100 pb-4 text-sm">
                <div className="flex justify-between">
                  <dt className="text-slate-600">Items Subtotal</dt>
                  <dd className="font-bold text-slate-900">₹{subtotal.toFixed(2)}</dd>
                </div>
                <div className="flex justify-between">
                  <dt className="text-slate-600">Estimated Tax (10%)</dt>
                  <dd className="font-semibold text-slate-700">₹{estimatedTax.toFixed(2)}</dd>
                </div>
                <div className="flex justify-between border-t border-slate-100 pt-2 text-base font-extrabold">
                  <dt className="text-slate-900">Estimated Total</dt>
                  <dd className="text-orange-600">₹{estimatedTotal.toFixed(2)}</dd>
                </div>
              </dl>

              {!isCustomer ? (
                <div className="mt-5 rounded-xl border border-slate-200 bg-slate-50 p-4 text-center text-xs text-slate-700">
                  <p className="font-semibold">Customer sign-in required for checkout</p>
                  <Link
                    to="/login"
                    className="mt-3 inline-block w-full rounded-xl bg-[#0A1128] py-2.5 text-center font-bold text-white hover:bg-orange-500"
                  >
                    Sign In to Complete Order
                  </Link>
                </div>
              ) : (
                <form onSubmit={handleCheckout} className="mt-5 space-y-3.5">
                  <div>
                    <label className="text-xs font-semibold text-slate-700">Full Name *</label>
                    <input
                      type="text"
                      value={customerName}
                      onChange={(e) => setCustomerName(e.target.value)}
                      placeholder={user?.fullName || 'Elena Brooks'}
                      className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm focus:border-orange-500 focus:outline-none"
                    />
                  </div>
                  <div>
                    <label className="text-xs font-semibold text-slate-700">Phone *</label>
                    <input
                      type="tel"
                      value={phone}
                      onChange={(e) => setPhone(e.target.value)}
                      placeholder={user?.phone || '+1 555 010 0003'}
                      className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm focus:border-orange-500 focus:outline-none"
                    />
                  </div>
                  <div>
                    <label className="text-xs font-semibold text-slate-700">Fulfillment</label>
                    <select
                      value={fulfillmentType}
                      onChange={(e) => setFulfillmentType(e.target.value)}
                      className="mt-1 w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm focus:border-orange-500 focus:outline-none"
                    >
                      <option value="WORKSHOP_PICKUP">Workshop Counter Pickup</option>
                      <option value="DELIVERY">Local Address Delivery</option>
                    </select>
                  </div>

                  {fulfillmentType === 'DELIVERY' && (
                    <div className="space-y-2 rounded-xl border border-slate-200 bg-slate-50 p-3">
                      <input
                        required
                        type="text"
                        value={shippingAddress}
                        onChange={(e) => setShippingAddress(e.target.value)}
                        placeholder="Street Address *"
                        className="w-full rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs"
                      />
                      <div className="grid grid-cols-2 gap-2">
                        <input
                          required
                          type="text"
                          value={shippingCity}
                          onChange={(e) => setShippingCity(e.target.value)}
                          placeholder="City *"
                          className="w-full rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs"
                        />
                        <input
                          type="text"
                          value={postalCode}
                          onChange={(e) => setPostalCode(e.target.value)}
                          placeholder="Postal Code"
                          className="w-full rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs"
                        />
                      </div>
                    </div>
                  )}

                  <div>
                    <label className="text-xs font-semibold text-slate-700">Payment Method</label>
                    <div className="mt-1.5 grid grid-cols-2 gap-2 text-xs">
                      <button
                        type="button"
                        onClick={() => setPaymentMethod('RAZORPAY')}
                        className={`flex items-center justify-center gap-1.5 rounded-xl border py-2.5 font-bold transition ${
                          paymentMethod === 'RAZORPAY'
                            ? 'border-orange-500 bg-orange-50 text-orange-800'
                            : 'border-slate-200 bg-white text-slate-700'
                        }`}
                      >
                        <CreditCard className="h-3.5 w-3.5" /> Razorpay Online
                      </button>
                      <button
                        type="button"
                        onClick={() => setPaymentMethod('CASH_ON_WORKSHOP')}
                        className={`flex items-center justify-center gap-1.5 rounded-xl border py-2.5 font-bold transition ${
                          paymentMethod === 'CASH_ON_WORKSHOP'
                            ? 'border-orange-500 bg-orange-50 text-orange-800'
                            : 'border-slate-200 bg-white text-slate-700'
                        }`}
                      >
                        <Banknote className="h-3.5 w-3.5" /> Cash at Workshop
                      </button>
                    </div>
                  </div>

                  <div>
                    <label className="text-xs font-semibold text-slate-700">
                      Notes (Optional)
                    </label>
                    <input
                      type="text"
                      value={notes}
                      onChange={(e) => setNotes(e.target.value)}
                      placeholder="VIN or installation notes..."
                      className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-xs"
                    />
                  </div>

                  <button
                    type="submit"
                    disabled={submitting}
                    className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#0A1128] py-3 text-sm font-bold text-white transition hover:bg-orange-500 disabled:opacity-60"
                  >
                    {submitting ? (
                      <Loader2 className="h-4 w-4 animate-spin" />
                    ) : (
                      <ArrowRight className="h-4 w-4" />
                    )}
                    {submitting
                      ? 'Reserving Inventory...'
                      : paymentMethod === 'RAZORPAY'
                        ? 'Proceed to Razorpay Checkout'
                        : 'Confirm Cash at Workshop Order'}
                  </button>
                </form>
              )}
            </aside>
          </div>
        )}
      </section>

      {/* Razorpay Server-Verified Checkout Modal (Test Gateway Mode) */}
      {pendingRazorpayCheckout && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-2xl">
            <div className="flex items-center gap-2.5 border-b border-slate-100 pb-3">
              <ShieldCheck className="h-6 w-6 text-orange-500" />
              <div>
                <p className="text-[11px] font-bold tracking-wider text-orange-600 uppercase">
                  Razorpay Secure Verification
                </p>
                <h3 className="text-lg font-extrabold text-slate-900">
                  {pendingRazorpayCheckout.order.orderNumber}
                </h3>
              </div>
            </div>

            <div className="mt-4 space-y-2 rounded-xl border border-slate-200 bg-slate-50 p-4 text-xs">
              <p className="flex justify-between">
                <span className="text-slate-500">Razorpay Order ID:</span>
                <span className="font-mono font-bold text-slate-900">
                  {pendingRazorpayCheckout.razorpayOrder.razorpayOrderId}
                </span>
              </p>
              <p className="flex justify-between">
                <span className="text-slate-500">Currency / Amount:</span>
                <span className="font-extrabold text-orange-600">
                  {pendingRazorpayCheckout.razorpayOrder.currency} ₹
                  {Number(pendingRazorpayCheckout.order.totalAmount).toFixed(2)}
                </span>
              </p>
              <p className="pt-1 text-[11px] text-slate-500">
                Payment is confirmed only after backend HMAC-SHA256 cryptographic signature
                verification succeeds (`POST /api/v1/payments/razorpay/verify`).
              </p>
            </div>

            <div className="mt-5 flex flex-col gap-2">
              <button
                type="button"
                disabled={verifyingPayment}
                onClick={handleCompleteTestRazorpay}
                className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-emerald-600 py-3 text-sm font-bold text-white hover:bg-emerald-700 disabled:opacity-60"
              >
                {verifyingPayment && <Loader2 className="h-4 w-4 animate-spin" />}
                Complete &amp; Verify Razorpay Payment
              </button>
              <button
                type="button"
                disabled={verifyingPayment}
                onClick={handleCancelPendingRazorpay}
                className="w-full rounded-xl border border-slate-300 py-2.5 text-xs font-bold text-slate-700 hover:bg-slate-50"
              >
                Cancel Order &amp; Release Stock
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
