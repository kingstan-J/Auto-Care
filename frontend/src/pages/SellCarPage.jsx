import { useState } from 'react';
import {
  AlertCircle,
  Car,
  CheckCircle2,
  Loader2,
  Trash2,
  Upload,
} from 'lucide-react';
import { Link } from 'react-router-dom';
import { resolveMediaUrl } from '../services/apiClient';
import { createUsedCarListing } from '../services/usedCarService';
import { uploadWorkshopImage } from '../services/workshopService';

const CURRENT_YEAR = new Date().getFullYear();

const initialForm = {
  title: '',
  brand: '',
  model: '',
  variant: '',
  manufacturingYear: '',
  kilometresDriven: '',
  fuelType: 'Petrol',
  transmission: 'Automatic',
  ownershipCount: 1,
  expectedPrice: '',
  location: '',
  insuranceDetails: '',
  registrationDetails: '',
  color: '',
  description: '',
};

export default function SellCarPage() {
  const [form, setForm] = useState(initialForm);
  const [images, setImages] = useState([]);
  const [uploading, setUploading] = useState(false);
  const [errors, setErrors] = useState({});
  const [submitting, setSubmitting] = useState(false);
  const [feedback, setFeedback] = useState(null);

  const validate = () => {
    const next = {};
    if (!form.brand.trim()) next.brand = 'Brand is required.';
    if (!form.model.trim()) next.model = 'Model is required.';
    const yearNum = Number(form.manufacturingYear);
    if (!yearNum || yearNum < 1970 || yearNum > CURRENT_YEAR + 1) {
      next.manufacturingYear = 'Enter a valid year.';
    }
    if (!Number(form.expectedPrice) || Number(form.expectedPrice) < 100) {
      next.expectedPrice = 'Enter a valid expected price.';
    }
    if (form.kilometresDriven === '' || Number(form.kilometresDriven) < 0) {
      next.kilometresDriven = 'Enter vehicle kilometres driven.';
    }
    if (!form.location.trim()) next.location = 'Location is required.';
    if (!form.registrationDetails.trim()) {
      next.registrationDetails = 'Vehicle registration details are required.';
    }
    if (form.description.trim().length < 15) {
      next.description = 'Provide at least 15 characters describing vehicle condition.';
    }
    setErrors(next);
    return Object.keys(next).length === 0;
  };

  const handleChange = (field) => (event) => {
    setForm((prev) => ({ ...prev, [field]: event.target.value }));
    if (errors[field]) setErrors((prev) => ({ ...prev, [field]: undefined }));
  };

  const handlePhotoUpload = async (event) => {
    const files = Array.from(event.target.files || []);
    if (files.length === 0) return;
    setUploading(true);
    setFeedback(null);
    try {
      const uploadedUrls = [];
      for (const file of files) {
        const res = await uploadWorkshopImage(file, 'used-cars');
        if (res?.data?.url) uploadedUrls.push(res.data.url);
      }
      setImages((prev) => [...prev, ...uploadedUrls]);
    } catch (err) {
      setFeedback({
        type: 'error',
        message: err?.response?.data?.message || 'Unable to upload vehicle photo.',
      });
    } finally {
      setUploading(false);
      event.target.value = '';
    }
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setFeedback(null);
    if (!validate()) return;

    setSubmitting(true);
    try {
      const response = await createUsedCarListing({
        title: form.title.trim() || null,
        brand: form.brand.trim(),
        model: form.model.trim(),
        variant: form.variant.trim() || null,
        manufacturingYear: Number(form.manufacturingYear),
        kilometresDriven: Number(form.kilometresDriven),
        fuelType: form.fuelType,
        transmission: form.transmission,
        ownershipCount: Number(form.ownershipCount),
        expectedPrice: Number(form.expectedPrice),
        location: form.location.trim(),
        insuranceDetails: form.insuranceDetails.trim() || null,
        registrationDetails: form.registrationDetails.trim(),
        color: form.color.trim() || null,
        description: form.description.trim(),
        images,
      });
      setFeedback({
        type: 'success',
        message: `Listing ${response?.data?.listingCode || ''} published under your seller account! Manage listings & enquiries in your Customer Portal.`,
      });
      setForm(initialForm);
      setImages([]);
    } catch (err) {
      setFeedback({
        type: 'error',
        message: err?.response?.data?.message || 'Unable to publish listing right now.',
      });
    } finally {
      setSubmitting(false);
    }
  };

  const inputClass = (field) =>
    `mt-1.5 w-full rounded-xl border px-3.5 py-2.5 text-sm text-slate-900 focus:outline-none focus:ring-2 ${
      errors[field]
        ? 'border-red-400 bg-red-50/40 focus:border-red-500 focus:ring-red-200'
        : 'border-slate-300 bg-white focus:border-orange-500 focus:ring-orange-500/20'
    }`;

  return (
    <div className="bg-slate-50">
      <section className="bg-[#0A1128] py-14 text-white">
        <div className="mx-auto max-w-4xl px-4 sm:px-6 lg:px-8">
          <p className="text-xs font-bold tracking-[0.18em] text-orange-400 uppercase">
            Customer-to-Customer Marketplace
          </p>
          <h1 className="mt-2 text-3xl font-extrabold sm:text-4xl">Sell Your Used Car</h1>
          <p className="mt-3 text-sm text-slate-300 sm:text-base">
            You remain the direct seller of your vehicle. AutoCare protects your phone and full
            registration plate in public listings and offers optional workshop inspections.
          </p>
        </div>
      </section>

      <section className="mx-auto max-w-4xl px-4 py-12 sm:px-6 lg:px-8">
        <form
          onSubmit={handleSubmit}
          noValidate
          className="space-y-5 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8"
        >
          {feedback && (
            <div
              className={`flex items-start gap-3 rounded-xl border p-4 text-sm ${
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
              <div>
                <p className="font-semibold">{feedback.message}</p>
                {feedback.type === 'success' && (
                  <Link
                    to="/customer?tab=marketplace"
                    className="mt-1 inline-block text-xs font-bold underline"
                  >
                    Open My Listings &amp; Enquiries &rarr;
                  </Link>
                )}
              </div>
            </div>
          )}

          <div className="grid gap-4 sm:grid-cols-4">
            <div>
              <label className="text-xs font-semibold text-slate-700">Brand *</label>
              <input
                type="text"
                value={form.brand}
                onChange={handleChange('brand')}
                placeholder="Hyundai"
                className={inputClass('brand')}
              />
              {errors.brand && <p className="mt-1 text-xs text-red-600">{errors.brand}</p>}
            </div>
            <div>
              <label className="text-xs font-semibold text-slate-700">Model *</label>
              <input
                type="text"
                value={form.model}
                onChange={handleChange('model')}
                placeholder="Elantra"
                className={inputClass('model')}
              />
              {errors.model && <p className="mt-1 text-xs text-red-600">{errors.model}</p>}
            </div>
            <div>
              <label className="text-xs font-semibold text-slate-700">Variant</label>
              <input
                type="text"
                value={form.variant}
                onChange={handleChange('variant')}
                placeholder="SEL 2.0L"
                className={inputClass('variant')}
              />
            </div>
            <div>
              <label className="text-xs font-semibold text-slate-700">Year *</label>
              <input
                type="number"
                value={form.manufacturingYear}
                onChange={handleChange('manufacturingYear')}
                placeholder="2020"
                className={inputClass('manufacturingYear')}
              />
              {errors.manufacturingYear && (
                <p className="mt-1 text-xs text-red-600">{errors.manufacturingYear}</p>
              )}
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <div>
              <label className="text-xs font-semibold text-slate-700">Expected Price (₹) *</label>
              <input
                type="number"
                value={form.expectedPrice}
                onChange={handleChange('expectedPrice')}
                placeholder="950000"
                className={inputClass('expectedPrice')}
              />
              {errors.expectedPrice && (
                <p className="mt-1 text-xs text-red-600">{errors.expectedPrice}</p>
              )}
            </div>
            <div>
              <label className="text-xs font-semibold text-slate-700">Kilometres Driven *</label>
              <input
                type="number"
                value={form.kilometresDriven}
                onChange={handleChange('kilometresDriven')}
                placeholder="48000"
                className={inputClass('kilometresDriven')}
              />
              {errors.kilometresDriven && (
                <p className="mt-1 text-xs text-red-600">{errors.kilometresDriven}</p>
              )}
            </div>
            <div>
              <label className="text-xs font-semibold text-slate-700">Fuel Type</label>
              <select
                value={form.fuelType}
                onChange={handleChange('fuelType')}
                className={inputClass('fuelType')}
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
                value={form.transmission}
                onChange={handleChange('transmission')}
                className={inputClass('transmission')}
              >
                <option value="Automatic">Automatic</option>
                <option value="CVT">CVT</option>
                <option value="Manual">Manual</option>
              </select>
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-3">
            <div>
              <label className="text-xs font-semibold text-slate-700">Ownership Count *</label>
              <input
                type="number"
                min="1"
                max="10"
                value={form.ownershipCount}
                onChange={handleChange('ownershipCount')}
                className={inputClass('ownershipCount')}
              />
            </div>
            <div>
              <label className="text-xs font-semibold text-slate-700">City / Location *</label>
              <input
                type="text"
                value={form.location}
                onChange={handleChange('location')}
                placeholder="Springfield"
                className={inputClass('location')}
              />
              {errors.location && <p className="mt-1 text-xs text-red-600">{errors.location}</p>}
            </div>
            <div>
              <label className="text-xs font-semibold text-slate-700">Color</label>
              <input
                type="text"
                value={form.color}
                onChange={handleChange('color')}
                placeholder="Pearl White"
                className={inputClass('color')}
              />
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="text-xs font-semibold text-slate-700">
                Registration Details * (masked in public listing)
              </label>
              <input
                type="text"
                value={form.registrationDetails}
                onChange={handleChange('registrationDetails')}
                placeholder="SP-04-AB-5521"
                className={inputClass('registrationDetails')}
              />
              {errors.registrationDetails && (
                <p className="mt-1 text-xs text-red-600">{errors.registrationDetails}</p>
              )}
            </div>
            <div>
              <label className="text-xs font-semibold text-slate-700">Insurance Details</label>
              <input
                type="text"
                value={form.insuranceDetails}
                onChange={handleChange('insuranceDetails')}
                placeholder="Comprehensive valid through Aug 2027"
                className={inputClass('insuranceDetails')}
              />
            </div>
          </div>

          <div>
            <label className="text-xs font-semibold text-slate-700">
              Headline Title (Optional — auto-generated if blank)
            </label>
            <input
              type="text"
              value={form.title}
              onChange={handleChange('title')}
              placeholder="2020 Hyundai Elantra SEL — Single Owner"
              className={inputClass('title')}
            />
          </div>

          {/* Multi-Photograph Uploader */}
          <div className="rounded-xl border border-slate-200 bg-slate-50 p-4">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div>
                <p className="text-xs font-bold text-slate-800">
                  Vehicle Photographs ({images.length} uploaded)
                </p>
                <p className="text-[11px] text-slate-500">
                  Upload exterior, interior, odometer, and tyre photographs (JPG/PNG/WebP).
                </p>
              </div>
              <label className="inline-flex cursor-pointer items-center gap-1.5 rounded-xl bg-[#0A1128] px-3.5 py-2 text-xs font-bold text-white hover:bg-orange-500">
                <Upload className="h-3.5 w-3.5" />
                {uploading ? 'Uploading...' : 'Upload Photos'}
                <input
                  type="file"
                  accept="image/*"
                  multiple
                  className="hidden"
                  onChange={handlePhotoUpload}
                />
              </label>
            </div>
            {images.length > 0 && (
              <div className="mt-3 grid grid-cols-3 gap-2 sm:grid-cols-5">
                {images.map((url, idx) => (
                  <div key={`up-${idx}`} className="relative overflow-hidden rounded-lg border">
                    <img
                      src={resolveMediaUrl(url)}
                      alt={`Upload ${idx + 1}`}
                      className="h-20 w-full object-cover"
                    />
                    <button
                      type="button"
                      onClick={() => setImages((p) => p.filter((_, i) => i !== idx))}
                      className="absolute top-1 right-1 rounded bg-black/70 p-1 text-white hover:bg-red-600"
                    >
                      <Trash2 className="h-3 w-3" />
                    </button>
                  </div>
                ))}
              </div>
            )}
          </div>

          <div>
            <label className="text-xs font-semibold text-slate-700">Vehicle Description *</label>
            <textarea
              rows={4}
              value={form.description}
              onChange={handleChange('description')}
              placeholder="Share service history, ownership details, tyre tread, and inspection readiness..."
              className={inputClass('description')}
            />
            {errors.description && (
              <p className="mt-1 text-xs text-red-600">{errors.description}</p>
            )}
          </div>

          <div className="flex justify-end border-t border-slate-100 pt-5">
            <button
              type="submit"
              disabled={submitting}
              className="inline-flex items-center gap-2 rounded-xl bg-orange-500 px-6 py-3 text-sm font-bold text-white shadow-md transition hover:bg-orange-600 disabled:opacity-60"
            >
              {submitting ? <Loader2 className="h-4 w-4 animate-spin" /> : <Car className="h-4 w-4" />}
              {submitting ? 'Publishing Listing...' : 'Publish Used Car Listing'}
            </button>
          </div>
        </form>
      </section>
    </div>
  );
}
