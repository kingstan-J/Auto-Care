import { useCallback, useEffect, useState } from 'react';
import { RotateCcw, ShoppingBag, Truck } from 'lucide-react';
import { EmptyState } from '../components/StateFeedback';
import {
  fetchAdminOrders,
  refundAdminOrder,
  updateAdminOrderStatus,
} from '../services/partsService';

const ORDER_STATUS_OPTIONS = [
  'CONFIRMED',
  'PROCESSING',
  'READY_FOR_PICKUP',
  'SHIPPED',
  'DELIVERED',
  'CANCELLED',
];

export default function AdminOrdersTab({ onMessage, onRefreshDashboard }) {
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);
  const [statusSelections, setStatusSelections] = useState({});
  const [cashPaidFlags, setCashPaidFlags] = useState({});
  const [refundBox, setRefundBox] = useState(null);
  const [refundForm, setRefundForm] = useState({ restockItems: true, refundNotes: '' });

  const loadOrders = useCallback(async () => {
    try {
      const res = await fetchAdminOrders();
      setOrders(Array.isArray(res.data) ? res.data : []);
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to load spare parts orders.',
      });
    } finally {
      setLoading(false);
    }
  }, [onMessage]);

  useEffect(() => {
    let active = true;
    fetchAdminOrders()
      .then((res) => {
        if (active) setOrders(Array.isArray(res.data) ? res.data : []);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleUpdateStatus = async (order) => {
    const nextStatus = statusSelections[order.id] || order.status;
    const markCashPaid = Boolean(cashPaidFlags[order.id]);
    try {
      await updateAdminOrderStatus(order.id, nextStatus, markCashPaid);
      onMessage?.({
        type: 'success',
        text: `Order ${order.orderNumber} updated to ${nextStatus}.`,
      });
      await loadOrders();
      onRefreshDashboard?.();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to update order status.',
      });
    }
  };

  const handleRefundSubmit = async (e) => {
    e.preventDefault();
    if (!refundBox) return;
    try {
      await refundAdminOrder(refundBox.id, refundForm);
      onMessage?.({
        type: 'success',
        text: `Refund processed for ${refundBox.orderNumber}.`,
      });
      setRefundBox(null);
      await loadOrders();
      onRefreshDashboard?.();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to process refund.',
      });
    }
  };

  if (loading) {
    return <p className="py-8 text-center text-sm text-slate-500">Loading spare parts orders...</p>;
  }

  return (
    <div className="space-y-4">
      <div>
        <h2 className="text-lg font-bold text-slate-900">
          Spare Parts Orders, Fulfillment &amp; Returns ({orders.length})
        </h2>
        <p className="text-xs text-slate-500">
          Confirm, process, record cash counter payments, update delivery status, and handle returns/refunds.
        </p>
      </div>

      {orders.length === 0 ? (
        <EmptyState
          title="No Spare Parts Orders Yet"
          description="Customer orders placed through the Spare Parts Store will appear here."
        />
      ) : (
        <div className="space-y-4">
          {orders.map((order) => {
            const locked = order.status === 'CANCELLED' || order.status === 'REFUNDED';
            return (
              <div
                key={order.id}
                className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
              >
                <div className="flex flex-wrap items-start justify-between gap-3 border-b border-slate-100 pb-3">
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <ShoppingBag className="h-4 w-4 text-orange-500" />
                      <span className="font-extrabold text-[#0A1128]">{order.orderNumber}</span>
                      <span className="rounded-full bg-orange-100 px-2.5 py-0.5 text-xs font-bold text-orange-800">
                        {order.status}
                      </span>
                      <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-[11px] font-semibold text-slate-700">
                        {order.paymentMethod} ({order.paymentStatus})
                      </span>
                    </div>
                    <p className="mt-1 text-sm font-bold text-slate-900">
                      {order.customerName} &bull; {order.customerPhone}
                    </p>
                    <p className="text-xs text-slate-500">
                      {order.fulfillmentType}
                      {order.shippingAddress
                        ? ` — ${order.shippingAddress}, ${order.shippingCity} ${order.postalCode || ''}`
                        : ''}
                    </p>
                    {order.returnReason && (
                      <p className="mt-1 text-xs font-semibold text-amber-800">
                        Return Requested: {order.returnReason}
                      </p>
                    )}
                  </div>

                  <div className="text-right">
                    <p className="text-lg font-extrabold text-orange-600">
                      ₹{Number(order.totalAmount).toFixed(2)}
                    </p>
                    <p className="text-[11px] text-slate-500">
                      {order.createdAt ? new Date(order.createdAt).toLocaleString() : ''}
                    </p>
                  </div>
                </div>

                {/* Line Item Snapshots */}
                <ul className="mt-3 space-y-1 text-xs text-slate-700">
                  {(order.items || []).map((item, idx) => (
                    <li key={`${order.id}-it-${idx}`} className="flex justify-between">
                      <span>
                        <strong>{item.productName}</strong> ({item.sku}) &times; {item.quantity} @ ₹
                        {Number(item.unitPrice).toFixed(2)}
                      </span>
                      <span className="font-bold">₹{Number(item.lineTotal).toFixed(2)}</span>
                    </li>
                  ))}
                </ul>

                {!locked && (
                  <div className="mt-4 flex flex-wrap items-center justify-between gap-3 border-t border-slate-100 pt-3 text-xs">
                    <div className="flex flex-wrap items-center gap-2">
                      <select
                        value={statusSelections[order.id] || order.status}
                        onChange={(e) =>
                          setStatusSelections((p) => ({ ...p, [order.id]: e.target.value }))
                        }
                        className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 font-semibold"
                      >
                        {ORDER_STATUS_OPTIONS.map((st) => (
                          <option key={st} value={st}>
                            {st}
                          </option>
                        ))}
                      </select>

                      {order.paymentMethod === 'CASH_ON_WORKSHOP' &&
                        order.paymentStatus !== 'PAID' && (
                          <label className="inline-flex items-center gap-1.5 font-semibold text-emerald-800">
                            <input
                              type="checkbox"
                              checked={Boolean(cashPaidFlags[order.id])}
                              onChange={(e) =>
                                setCashPaidFlags((p) => ({
                                  ...p,
                                  [order.id]: e.target.checked,
                                }))
                              }
                            />
                            Mark Cash Paid
                          </label>
                        )}

                      <button
                        type="button"
                        onClick={() => handleUpdateStatus(order)}
                        className="inline-flex items-center gap-1 rounded-lg bg-[#0A1128] px-3 py-1.5 font-bold text-white hover:bg-orange-500"
                      >
                        <Truck className="h-3.5 w-3.5" /> Update Status
                      </button>
                    </div>

                    <button
                      type="button"
                      onClick={() => {
                        setRefundBox(order);
                        setRefundForm({ restockItems: true, refundNotes: '' });
                      }}
                      className="inline-flex items-center gap-1 rounded-lg border border-red-200 px-3 py-1.5 font-bold text-red-700 hover:bg-red-50"
                    >
                      <RotateCcw className="h-3.5 w-3.5" /> Return &amp; Refund
                    </button>
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}

      {refundBox && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-2xl">
            <h3 className="text-base font-bold text-slate-900">
              Process Refund: {refundBox.orderNumber}
            </h3>
            <p className="mt-1 text-xs text-slate-500">
              Refund total: ₹{Number(refundBox.totalAmount).toFixed(2)}
            </p>
            <form onSubmit={handleRefundSubmit} className="mt-4 space-y-3 text-xs">
              <label className="flex items-center gap-2 font-semibold text-slate-700">
                <input
                  type="checkbox"
                  checked={refundForm.restockItems}
                  onChange={(e) =>
                    setRefundForm((p) => ({ ...p, restockItems: e.target.checked }))
                  }
                />
                Restock returned items into workshop inventory
              </label>
              <textarea
                rows={2}
                placeholder="Refund notes..."
                value={refundForm.refundNotes}
                onChange={(e) => setRefundForm((p) => ({ ...p, refundNotes: e.target.value }))}
                className="w-full rounded-xl border border-slate-300 p-2.5"
              />
              <div className="flex justify-end gap-2">
                <button
                  type="button"
                  onClick={() => setRefundBox(null)}
                  className="rounded-xl border border-slate-300 px-4 py-2 font-semibold"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="rounded-xl bg-red-600 px-4 py-2 font-bold text-white"
                >
                  Confirm Refund
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
