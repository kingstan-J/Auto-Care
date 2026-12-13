import { useCallback, useEffect, useState } from 'react';
import { CreditCard, Download, FileText } from 'lucide-react';
import { EmptyState } from '../components/StateFeedback';
import {
  downloadAdminInvoicePdf,
  fetchAdminInvoices,
  payAdminInvoice,
} from '../services/workshopService';

function triggerPdfDownload(blobData, filename) {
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

export default function AdminInvoicesTab({ onMessage, onRefreshDashboard }) {
  const [invoices, setInvoices] = useState([]);
  const [loading, setLoading] = useState(true);
  const [payMethods, setPayMethods] = useState({});
  const [busyId, setBusyId] = useState(null);

  const loadInvoices = useCallback(async () => {
    try {
      const res = await fetchAdminInvoices();
      setInvoices(Array.isArray(res.data) ? res.data : []);
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to load invoices.',
      });
    } finally {
      setLoading(false);
    }
  }, [onMessage]);

  useEffect(() => {
    let active = true;
    fetchAdminInvoices()
      .then((res) => {
        if (active) setInvoices(Array.isArray(res.data) ? res.data : []);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleDownloadPdf = async (inv) => {
    setBusyId(`pdf-${inv.id}`);
    try {
      const blob = await downloadAdminInvoicePdf(inv.id);
      triggerPdfDownload(blob, `${inv.invoiceNumber || inv.id}.pdf`);
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Failed to download PDF invoice.',
      });
    } finally {
      setBusyId(null);
    }
  };

  const handleMarkPaid = async (inv) => {
    const method = payMethods[inv.id] || 'CASH';
    setBusyId(`pay-${inv.id}`);
    try {
      await payAdminInvoice(inv.id, method);
      onMessage?.({
        type: 'success',
        text: `Payment recorded for ${inv.invoiceNumber} (${method}).`,
      });
      await loadInvoices();
      onRefreshDashboard?.();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to record invoice payment.',
      });
    } finally {
      setBusyId(null);
    }
  };

  if (loading) {
    return <p className="py-8 text-center text-sm text-slate-500">Loading digital invoices...</p>;
  }

  return (
    <div className="space-y-4">
      <div>
        <h2 className="text-lg font-bold text-slate-900">Workshop Digital Invoices</h2>
        <p className="text-xs text-slate-500">
          Review issued invoices, download PDFs, and record counter or online payments.
        </p>
      </div>

      {invoices.length === 0 ? (
        <EmptyState
          title="No Invoices Issued Yet"
          description="Generate an invoice from a completed or ready-for-delivery job card."
        />
      ) : (
        <div className="space-y-4">
          {invoices.map((inv) => {
            const isPaid = inv.paymentStatus === 'PAID';
            return (
              <div
                key={inv.id}
                className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
              >
                <div className="flex flex-wrap items-start justify-between gap-3 border-b border-slate-100 pb-3">
                  <div>
                    <div className="flex items-center gap-2">
                      <FileText className="h-4 w-4 text-orange-500" />
                      <span className="text-base font-extrabold text-[#0A1128]">
                        {inv.invoiceNumber}
                      </span>
                      <span
                        className={`rounded-full px-2.5 py-0.5 text-xs font-bold ${
                          isPaid
                            ? 'bg-emerald-100 text-emerald-800'
                            : 'bg-amber-100 text-amber-800'
                        }`}
                      >
                        {inv.paymentStatus}
                      </span>
                    </div>
                    <p className="mt-1 text-sm font-bold text-slate-900">
                      {inv.customerName} &bull; {inv.vehicleSummary} ({inv.registrationNumber})
                    </p>
                    <p className="text-xs text-slate-500">
                      Issued {inv.issuedAt ? new Date(inv.issuedAt).toLocaleString() : '—'}
                      {inv.paidAt ? ` • Paid ${new Date(inv.paidAt).toLocaleString()}` : ''}
                    </p>
                  </div>

                  <div className="flex flex-wrap items-center gap-2">
                    <button
                      type="button"
                      disabled={busyId === `pdf-${inv.id}`}
                      onClick={() => handleDownloadPdf(inv)}
                      className="inline-flex items-center gap-1.5 rounded-xl border border-slate-300 bg-white px-3 py-2 text-xs font-bold text-slate-800 hover:bg-slate-50"
                    >
                      <Download className="h-3.5 w-3.5" /> PDF
                    </button>

                    {!isPaid && (
                      <div className="flex items-center gap-2">
                        <select
                          value={payMethods[inv.id] || 'CASH'}
                          onChange={(e) =>
                            setPayMethods((p) => ({ ...p, [inv.id]: e.target.value }))
                          }
                          className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs"
                        >
                          <option value="CASH">Cash</option>
                          <option value="CARD">Card</option>
                          <option value="UPI">UPI</option>
                          <option value="BANK_TRANSFER">Bank Transfer</option>
                        </select>
                        <button
                          type="button"
                          disabled={busyId === `pay-${inv.id}`}
                          onClick={() => handleMarkPaid(inv)}
                          className="inline-flex items-center gap-1 rounded-xl bg-emerald-600 px-3.5 py-2 text-xs font-bold text-white hover:bg-emerald-700"
                        >
                          <CreditCard className="h-3.5 w-3.5" /> Record Payment
                        </button>
                      </div>
                    )}
                  </div>
                </div>

                <div className="mt-3 grid gap-2 text-xs text-slate-700 sm:grid-cols-5">
                  <div>
                    Labour: <strong>₹{Number(inv.labourCharges).toFixed(2)}</strong>
                  </div>
                  <div>
                    Parts: <strong>₹{Number(inv.sparePartsCharges).toFixed(2)}</strong>
                  </div>
                  <div>
                    Approved Extras: <strong>₹{Number(inv.additionalCharges).toFixed(2)}</strong>
                  </div>
                  <div>
                    Discount / Tax ({Number(inv.taxRatePercent)}%):{' '}
                    <strong>
                      -₹{Number(inv.discountAmount).toFixed(2)} / +₹
                      {Number(inv.taxAmount).toFixed(2)}
                    </strong>
                  </div>
                  <div className="sm:text-right">
                    Final Total:{' '}
                    <strong className="text-sm text-orange-600">
                      ₹{Number(inv.finalAmount).toFixed(2)}
                    </strong>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
