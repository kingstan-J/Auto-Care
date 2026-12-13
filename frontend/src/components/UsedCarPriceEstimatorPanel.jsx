import { useState } from 'react';
import { Calculator, Info, Loader2 } from 'lucide-react';
import { estimateUsedCarPrice } from '../services/advancedService';

const initialForm = {
  brand: '',
  model: '',
  year: 2021,
  kilometresDriven: 35000,
  fuelType: 'Petrol',
  transmission: 'Automatic',
  ownershipCount: 1,
  condition: 'Good',
  location: 'Springfield',
};

export default function UsedCarPriceEstimatorPanel() {
  const [form, setForm] = useState(initialForm);
  const [submitting, setSubmitting] = useState(false);
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const res = await estimateUsedCarPrice({
        ...form,
        year: Number(form.year),
        kilometresDriven: Number(form.kilometresDriven),
        ownershipCount: Number(form.ownershipCount),
      });
      setResult(res.data || null);
    } catch (err) {
      setError(err?.response?.data?.message || 'Unable to estimate used car price.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
      <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-100 pb-4">
        <div className="flex items-center gap-2.5">
          <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-[#0A1128] text-orange-400">
            <Calculator className="h-5 w-5" />
          </span>
          <div>
            <h2 className="text-lg font-extrabold text-slate-900">Used Car Price Estimator</h2>
            <p className="text-xs text-slate-500">
              Powered by replaceable ML valuation endpoint or verified marketplace comparables.
            </p>
          </div>
        </div>
        <span className="rounded-full bg-amber-100 px-3 py-1 text-[11px] font-bold text-amber-900">
          Approximate Indicative Values Only
        </span>
      </div>

      <form onSubmit={handleSubmit} className="mt-4 grid gap-3 sm:grid-cols-3 lg:grid-cols-5">
        <input
          required
          placeholder="Brand (e.g. Honda)"
          value={form.brand}
          onChange={(e) => setForm((p) => ({ ...p, brand: e.target.value }))}
          className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
        />
        <input
          required
          placeholder="Model (e.g. Civic)"
          value={form.model}
          onChange={(e) => setForm((p) => ({ ...p, model: e.target.value }))}
          className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
        />
        <input
          required
          type="number"
          min={1980}
          max={2030}
          placeholder="Year"
          value={form.year}
          onChange={(e) => setForm((p) => ({ ...p, year: e.target.value }))}
          className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
        />
        <input
          required
          type="number"
          min={0}
          placeholder="Kilometres driven"
          value={form.kilometresDriven}
          onChange={(e) => setForm((p) => ({ ...p, kilometresDriven: e.target.value }))}
          className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
        />
        <select
          value={form.fuelType}
          onChange={(e) => setForm((p) => ({ ...p, fuelType: e.target.value }))}
          className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
        >
          <option value="Petrol">Petrol</option>
          <option value="Diesel">Diesel</option>
          <option value="Hybrid">Hybrid</option>
          <option value="Electric">Electric</option>
        </select>

        <select
          value={form.transmission}
          onChange={(e) => setForm((p) => ({ ...p, transmission: e.target.value }))}
          className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
        >
          <option value="Automatic">Automatic</option>
          <option value="Manual">Manual</option>
          <option value="CVT">CVT</option>
        </select>
        <input
          required
          type="number"
          min={1}
          max={10}
          placeholder="Owners"
          value={form.ownershipCount}
          onChange={(e) => setForm((p) => ({ ...p, ownershipCount: e.target.value }))}
          className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
        />
        <select
          value={form.condition}
          onChange={(e) => setForm((p) => ({ ...p, condition: e.target.value }))}
          className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
        >
          <option value="Excellent">Excellent</option>
          <option value="Good">Good</option>
          <option value="Fair">Fair</option>
          <option value="Needs Work">Needs Work</option>
        </select>
        <input
          required
          placeholder="City / Location"
          value={form.location}
          onChange={(e) => setForm((p) => ({ ...p, location: e.target.value }))}
          className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
        />
        <button
          type="submit"
          disabled={submitting}
          className="inline-flex items-center justify-center gap-1.5 rounded-xl bg-orange-500 px-4 py-2 text-xs font-bold text-white hover:bg-orange-600 disabled:opacity-60"
        >
          {submitting && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
          Get Approximate Estimate
        </button>
      </form>

      {error && (
        <p className="mt-3 rounded-xl bg-red-50 px-3 py-2 text-xs font-medium text-red-700">
          {error}
        </p>
      )}

      {result && (
        <div className="mt-4 rounded-xl border border-slate-200 bg-slate-50 p-4 text-xs">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <span className="font-bold text-slate-900">Source: </span>
              <span className="text-slate-700">{result.source}</span>
            </div>
            <span className="rounded-full bg-slate-900 px-2.5 py-0.5 text-[10px] font-bold text-white">
              {result.status}
            </span>
          </div>

          {result.approximateMinPrice != null && result.approximateMaxPrice != null ? (
            <div className="mt-3 grid gap-3 sm:grid-cols-3">
              <div className="rounded-lg bg-white p-3 shadow-xs">
                <p className="text-[11px] text-slate-500">Approx. Range</p>
                <p className="mt-0.5 text-base font-extrabold text-orange-600">
                  {result.currency} ₹{Number(result.approximateMinPrice).toLocaleString()} – ₹
                  {Number(result.approximateMaxPrice).toLocaleString()}
                </p>
              </div>
              {result.approximateMidPrice != null && (
                <div className="rounded-lg bg-white p-3 shadow-xs">
                  <p className="text-[11px] text-slate-500">Indicative Midpoint</p>
                  <p className="mt-0.5 text-base font-extrabold text-slate-900">
                    ₹{Number(result.approximateMidPrice).toLocaleString()}
                  </p>
                </div>
              )}
              <div className="rounded-lg bg-white p-3 shadow-xs">
                <p className="text-[11px] text-slate-500">Comparables Used</p>
                <p className="mt-0.5 text-base font-extrabold text-slate-900">
                  {result.comparableListingsCount}
                </p>
              </div>
            </div>
          ) : (
            <p className="mt-3 rounded-lg border border-amber-200 bg-amber-50 p-3 text-amber-900">
              {result.confidenceNote}
            </p>
          )}

          <p className="mt-3 flex items-start gap-1.5 text-[11px] text-slate-600">
            <Info className="mt-0.5 h-3.5 w-3.5 shrink-0 text-orange-500" />
            <span>
              {result.confidenceNote} {result.disclaimer}
            </span>
          </p>
        </div>
      )}
    </div>
  );
}
