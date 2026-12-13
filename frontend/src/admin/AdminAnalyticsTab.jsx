import { useEffect, useState } from 'react';
import {
  AlertTriangle,
  BarChart3,
  CheckCircle2,
  ClipboardList,
  Database,
  Package,
  TrendingUp,
  Users,
  Wrench,
} from 'lucide-react';
import { ErrorState, LoadingState } from '../components/StateFeedback';
import { fetchAdminAnalytics } from '../services/advancedService';

export default function AdminAnalyticsTab() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    let active = true;
    fetchAdminAnalytics()
      .then((res) => {
        if (active) {
          setData(res.data || null);
          setError(null);
        }
      })
      .catch((err) => {
        if (active) setError(err?.response?.data?.message || 'Unable to load garage analytics.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  if (loading) return <LoadingState message="Aggregating live workshop database analytics..." />;
  if (error) return <ErrorState message={error} />;
  if (!data) return null;

  const maxMonthlyRev = Math.max(
    1,
    ...(data.monthlyRevenue || []).map((m) => Number(m.totalRevenue || 0)),
  );
  const maxDailyBookings = Math.max(
    1,
    ...(data.dailyBookings || []).map((d) => Number(d.bookingsCount || 0)),
  );

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-2 rounded-2xl border border-slate-200 bg-white px-5 py-3 text-xs text-slate-600 shadow-sm">
        <div className="flex items-center gap-2">
          <Database className="h-4 w-4 text-orange-500" />
          <span>{data.dataSourceNote}</span>
        </div>
      </div>

      {/* Job & Commerce Summary Cards */}
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="flex items-center justify-between text-xs font-bold text-slate-500 uppercase">
            <span>Completed Jobs</span>
            <CheckCircle2 className="h-4 w-4 text-emerald-600" />
          </div>
          <p className="mt-2 text-2xl font-extrabold text-slate-900">{data.completedJobs}</p>
        </div>
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="flex items-center justify-between text-xs font-bold text-slate-500 uppercase">
            <span>Pending / Active Jobs</span>
            <ClipboardList className="h-4 w-4 text-orange-500" />
          </div>
          <p className="mt-2 text-2xl font-extrabold text-slate-900">
            {data.pendingJobs} pending &bull; {data.inProgressJobs} active
          </p>
        </div>
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="flex items-center justify-between text-xs font-bold text-slate-500 uppercase">
            <span>Spare Parts Revenue</span>
            <Package className="h-4 w-4 text-orange-500" />
          </div>
          <p className="mt-2 text-2xl font-extrabold text-slate-900">
            ₹{Number(data.sparePartsSales?.totalPartsRevenue || 0).toLocaleString()}
          </p>
          <p className="text-[11px] text-slate-500">
            {data.sparePartsSales?.paidOrders || 0} paid / {data.sparePartsSales?.totalOrders || 0}{' '}
            orders
          </p>
        </div>
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="flex items-center justify-between text-xs font-bold text-slate-500 uppercase">
            <span>Total Customers</span>
            <Users className="h-4 w-4 text-orange-500" />
          </div>
          <p className="mt-2 text-2xl font-extrabold text-slate-900">{data.totalCustomers}</p>
        </div>
      </div>

      {/* Monthly Revenue + Daily Bookings */}
      <div className="grid gap-6 lg:grid-cols-2">
        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <div className="flex items-center gap-2">
            <TrendingUp className="h-5 w-5 text-orange-500" />
            <h3 className="text-base font-bold text-slate-900">
              Monthly Revenue (Services + Spare Parts)
            </h3>
          </div>
          <div className="mt-4 space-y-3">
            {(data.monthlyRevenue || []).map((pt) => {
              const pct = Math.round((Number(pt.totalRevenue || 0) / maxMonthlyRev) * 100);
              return (
                <div key={pt.month} className="space-y-1 text-xs">
                  <div className="flex justify-between font-semibold text-slate-700">
                    <span>{pt.month}</span>
                    <span>
                      ₹{Number(pt.totalRevenue || 0).toLocaleString()} (Svc: ₹
                      {Number(pt.serviceRevenue || 0).toFixed(0)} / Parts: ₹
                      {Number(pt.partsRevenue || 0).toFixed(0)})
                    </span>
                  </div>
                  <div className="h-2.5 w-full overflow-hidden rounded-full bg-slate-100">
                    <div
                      className="h-full rounded-full bg-orange-500"
                      style={{ width: `${pct}%` }}
                    />
                  </div>
                </div>
              );
            })}
          </div>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <div className="flex items-center gap-2">
            <BarChart3 className="h-5 w-5 text-orange-500" />
            <h3 className="text-base font-bold text-slate-900">Daily Bookings (Last 14 Days)</h3>
          </div>
          <div className="mt-4 grid grid-cols-7 gap-2">
            {(data.dailyBookings || []).map((day) => {
              const heightPct = Math.max(
                8,
                Math.round((Number(day.bookingsCount || 0) / maxDailyBookings) * 100),
              );
              return (
                <div key={day.date} className="flex flex-col items-center text-[10px]">
                  <span className="font-bold text-slate-800">{day.bookingsCount}</span>
                  <div className="my-1 flex h-20 w-5 items-end rounded bg-slate-100">
                    <div
                      className="w-full rounded bg-[#0A1128]"
                      style={{ height: `${heightPct}%` }}
                    />
                  </div>
                  <span className="text-slate-500">{day.date.slice(5)}</span>
                </div>
              );
            })}
          </div>
        </div>
      </div>

      {/* Popular Services + Mechanic Workload */}
      <div className="grid gap-6 lg:grid-cols-2">
        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <h3 className="text-base font-bold text-slate-900">Popular Services</h3>
          {(data.popularServices || []).length === 0 ? (
            <p className="mt-3 text-xs text-slate-500">No service booking records yet.</p>
          ) : (
            <div className="mt-3 divide-y divide-slate-100 text-xs">
              {data.popularServices.map((svc) => (
                <div key={svc.serviceName} className="flex items-center justify-between py-2.5">
                  <span className="font-semibold text-slate-800">{svc.serviceName}</span>
                  <span className="font-bold text-orange-600">
                    {svc.bookingCount} bookings (₹{Number(svc.estimatedValue || 0).toFixed(2)})
                  </span>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <div className="flex items-center gap-2">
            <Wrench className="h-4 w-4 text-orange-500" />
            <h3 className="text-base font-bold text-slate-900">Mechanic Workload</h3>
          </div>
          <div className="mt-3 divide-y divide-slate-100 text-xs">
            {(data.mechanicWorkload || []).map((m) => (
              <div key={m.mechanicId} className="flex items-center justify-between py-2.5">
                <div>
                  <p className="font-bold text-slate-900">{m.mechanicName}</p>
                  <p className="text-[11px] text-slate-500">
                    {m.available ? 'Available' : 'Busy / Off-duty'}
                  </p>
                </div>
                <span className="font-semibold text-slate-700">
                  {m.activeTasks} active &bull; {m.completedTasks} completed
                </span>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Stock Alerts, Customer Growth & Inspection Stats */}
      <div className="grid gap-6 lg:grid-cols-3">
        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <div className="flex items-center gap-2">
            <AlertTriangle className="h-4 w-4 text-amber-600" />
            <h3 className="text-base font-bold text-slate-900">
              Product Stock Alerts ({data.stockAlerts?.length || 0})
            </h3>
          </div>
          {(data.stockAlerts || []).length === 0 ? (
            <p className="mt-3 text-xs text-emerald-700">
              All active workshop spare parts are above the low-stock threshold.
            </p>
          ) : (
            <div className="mt-3 space-y-2 text-xs">
              {data.stockAlerts.map((item) => (
                <div
                  key={item.productId}
                  className="flex items-center justify-between rounded-xl bg-amber-50 px-3 py-2"
                >
                  <div>
                    <p className="font-bold text-slate-900">{item.name}</p>
                    <p className="text-[11px] text-slate-500">{item.sku}</p>
                  </div>
                  <span className="font-extrabold text-amber-900">
                    {item.stockQuantity} left ({item.severity})
                  </span>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <h3 className="text-base font-bold text-slate-900">Customer Growth (6 Months)</h3>
          <div className="mt-3 divide-y divide-slate-100 text-xs">
            {(data.customerGrowth || []).map((cg) => (
              <div key={cg.month} className="flex justify-between py-2">
                <span className="text-slate-600">{cg.month}</span>
                <span className="font-bold text-slate-900">+{cg.newCustomers} registered</span>
              </div>
            ))}
          </div>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <h3 className="text-base font-bold text-slate-900">Used-Car Inspection Statistics</h3>
          <div className="mt-3 divide-y divide-slate-100 text-xs">
            {Object.entries(data.inspectionStats || {}).map(([status, count]) => (
              <div key={status} className="flex justify-between py-2">
                <span className="text-slate-600">{status.replace(/_/g, ' ')}</span>
                <span className="font-bold text-slate-900">{count}</span>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
