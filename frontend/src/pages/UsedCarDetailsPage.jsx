import { useEffect, useState } from 'react';
import {
  AlertCircle,
  ArrowLeft,
  Calendar,
  CheckCircle2,
  ClipboardCheck,
  Fuel,
  Gauge,
  Heart,
  MapPin,
  MessageSquare,
  Palette,
  Settings2,
  ShieldAlert,
  User,
} from 'lucide-react';
import { Link, useParams } from 'react-router-dom';
import heroWorkshopImg from '../assets/images/hero-workshop.jpg';
import { ErrorState, LoadingState } from '../components/StateFeedback';
import { useAuth } from '../hooks/useAuth';
import { resolveMediaUrl } from '../services/apiClient';
import {
  addFavouriteListing,
  fetchFavouriteListings,
  fetchUsedCarById,
  removeFavouriteListing,
  requestVehicleInspection,
  sendListingEnquiry,
} from '../services/usedCarService';

const RATING_STYLES = {
  GOOD: 'bg-emerald-100 text-emerald-800',
  FAIR: 'bg-blue-100 text-blue-800',
  ATTENTION_NEEDED: 'bg-amber-100 text-amber-800',
  POOR: 'bg-red-100 text-red-800',
  NOT_INSPECTED: 'bg-slate-100 text-slate-600',
};

export default function UsedCarDetailsPage() {
  const { id } = useParams();
  const { user, isAuthenticated } = useAuth();
  const isCustomer = isAuthenticated && user?.role === 'CUSTOMER';

  const [state, setState] = useState({
    loadedId: null,
    item: null,
    error: null,
  });
  const [activePhotoIdx, setActivePhotoIdx] = useState(0);
  const [favourited, setFavourited] = useState(false);

  // Buyer Enquiry / Test Drive
  const [enquiryForm, setEnquiryForm] = useState({
    type: 'GENERAL_ENQUIRY',
    message: '',
    preferredTestDriveDate: '',
    preferredContactNote: '',
  });
  const [submittingEnquiry, setSubmittingEnquiry] = useState(false);
  const [requestingInsp, setRequestingInsp] = useState(false);
  const [actionBanner, setActionBanner] = useState(null);

  useEffect(() => {
    let active = true;
    fetchUsedCarById(id).then((res) => {
      if (!active) return;
      setState({
        loadedId: id,
        item: res.item,
        error: res.error,
      });
    });
    return () => {
      active = false;
    };
  }, [id]);

  useEffect(() => {
    let active = true;
    if (!isCustomer) return undefined;
    fetchFavouriteListings()
      .then((favs) => {
        if (active) setFavourited(favs.some((c) => c.id === id));
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [id, isCustomer]);

  if (state.loadedId !== id) {
    return (
      <div className="mx-auto max-w-6xl px-4 py-12">
        <LoadingState message="Loading vehicle listing details..." />
      </div>
    );
  }

  if (state.error || !state.item) {
    return (
      <div className="mx-auto max-w-6xl px-4 py-12">
        <ErrorState
          title="Vehicle Listing Not Found"
          message={state.error || 'This used car listing could not be found.'}
        />
        <div className="mt-6 text-center">
          <Link to="/used-cars" className="text-sm font-semibold text-orange-600 hover:underline">
            &larr; Back to Used Cars
          </Link>
        </div>
      </div>
    );
  }

  const car = state.item;
  const photos = car.images?.length > 0 ? car.images : [heroWorkshopImg];
  const heroPhoto = photos[activePhotoIdx]
    ? resolveMediaUrl(photos[activePhotoIdx])
    : heroWorkshopImg;
  const inspection = car.publishedInspection;

  const handleToggleFavourite = async () => {
    if (!isCustomer) return;
    try {
      const updated = favourited
        ? await removeFavouriteListing(car.id)
        : await addFavouriteListing(car.id);
      setFavourited(updated.some((c) => c.id === car.id));
    } catch {
      // ignore
    }
  };

  const handleEnquirySubmit = async (e) => {
    e.preventDefault();
    setActionBanner(null);
    setSubmittingEnquiry(true);
    try {
      const res = await sendListingEnquiry(car.id, {
        type: enquiryForm.type,
        message: enquiryForm.message,
        preferredTestDriveDate:
          enquiryForm.type === 'TEST_DRIVE' && enquiryForm.preferredTestDriveDate
            ? enquiryForm.preferredTestDriveDate
            : null,
        preferredContactNote: enquiryForm.preferredContactNote || null,
      });
      setActionBanner({
        type: 'success',
        text: res?.message || 'Your message was sent privately to the customer seller.',
      });
      setEnquiryForm({
        type: 'GENERAL_ENQUIRY',
        message: '',
        preferredTestDriveDate: '',
        preferredContactNote: '',
      });
    } catch (err) {
      setActionBanner({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to send enquiry to seller.',
      });
    } finally {
      setSubmittingEnquiry(false);
    }
  };

  const handleRequestInspection = async () => {
    setActionBanner(null);
    setRequestingInsp(true);
    try {
      const res = await requestVehicleInspection({
        listingId: car.id,
        requestNotes: `Pre-purchase workshop inspection requested for ${car.listingCode}`,
      });
      setActionBanner({
        type: 'success',
        text: `Workshop inspection ${res?.data?.inspectionNumber || ''} requested! Track progress in your Customer Portal.`,
      });
    } catch (err) {
      setActionBanner({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to request vehicle inspection.',
      });
    } finally {
      setRequestingInsp(false);
    }
  };

  return (
    <div className="bg-slate-50 py-10">
      <div className="mx-auto max-w-6xl space-y-6 px-4 sm:px-6 lg:px-8">
        <Link
          to="/used-cars"
          className="inline-flex items-center gap-1.5 text-sm font-semibold text-slate-600 transition hover:text-orange-600"
        >
          <ArrowLeft className="h-4 w-4" />
          Back to Used Cars Marketplace
        </Link>

        {actionBanner && (
          <div
            className={`flex items-start gap-2.5 rounded-xl border p-4 text-sm font-medium ${
              actionBanner.type === 'success'
                ? 'border-emerald-200 bg-emerald-50 text-emerald-900'
                : 'border-red-200 bg-red-50 text-red-900'
            }`}
          >
            {actionBanner.type === 'success' ? (
              <CheckCircle2 className="mt-0.5 h-5 w-5 shrink-0 text-emerald-600" />
            ) : (
              <AlertCircle className="mt-0.5 h-5 w-5 shrink-0 text-red-600" />
            )}
            <span>{actionBanner.text}</span>
          </div>
        )}

        <div className="grid gap-8 lg:grid-cols-3">
          {/* Left 2 Columns: Photos + Seller Details + Workshop Inspection Report */}
          <div className="space-y-6 lg:col-span-2">
            <div>
              <img
                src={heroPhoto}
                alt={car.title}
                className="h-80 w-full rounded-2xl object-cover shadow-md sm:h-96"
              />
              {photos.length > 1 && (
                <div className="mt-3 grid grid-cols-5 gap-2">
                  {photos.map((url, idx) => (
                    <button
                      key={`thumb-${idx}`}
                      type="button"
                      onClick={() => setActivePhotoIdx(idx)}
                      className={`overflow-hidden rounded-xl border-2 transition ${
                        activePhotoIdx === idx ? 'border-orange-500' : 'border-transparent'
                      }`}
                    >
                      <img
                        src={resolveMediaUrl(url)}
                        alt={`${car.title} view ${idx + 1}`}
                        className="h-16 w-full object-cover"
                      />
                    </button>
                  ))}
                </div>
              )}
            </div>

            {/* Seller-Provided Listing Details */}
            <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
              <div className="flex flex-wrap items-start justify-between gap-4">
                <div>
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="inline-flex items-center gap-1 rounded-full bg-orange-50 px-3 py-1 text-xs font-bold text-orange-700">
                      <User className="h-3.5 w-3.5" />
                      Customer-Listed Vehicle (Not Workshop-Owned)
                    </span>
                    <span className="rounded-full bg-slate-100 px-2.5 py-1 text-xs font-bold text-slate-700">
                      {car.status}
                    </span>
                  </div>
                  <h1 className="mt-2 text-2xl font-extrabold text-slate-900 sm:text-3xl">
                    {car.title}
                  </h1>
                  <p className="mt-1 text-xs text-slate-500">
                    Listed by <strong>{car.sellerFirstName}</strong> &bull; {car.location} &bull;{' '}
                    Ref: {car.listingCode}
                  </p>
                </div>

                <div className="flex items-center gap-3">
                  <p className="text-3xl font-extrabold text-orange-600">
                    ₹{Number(car.expectedPrice).toLocaleString()}
                  </p>
                  {isCustomer && (
                    <button
                      type="button"
                      onClick={handleToggleFavourite}
                      className={`flex h-10 w-10 items-center justify-center rounded-xl border transition ${
                        favourited
                          ? 'border-orange-500 bg-orange-50 text-orange-600'
                          : 'border-slate-300 text-slate-600 hover:border-orange-400'
                      }`}
                      aria-label={favourited ? 'Remove from favourites' : 'Save to favourites'}
                    >
                      <Heart className={`h-5 w-5 ${favourited ? 'fill-orange-500' : ''}`} />
                    </button>
                  )}
                </div>
              </div>

              <div className="mt-5 grid grid-cols-2 gap-3 rounded-xl bg-slate-50 p-4 text-xs sm:grid-cols-4 sm:text-sm">
                <div className="flex items-center gap-2">
                  <Calendar className="h-4 w-4 text-orange-500" />
                  <span>{car.manufacturingYear}</span>
                </div>
                <div className="flex items-center gap-2">
                  <Gauge className="h-4 w-4 text-orange-500" />
                  <span>{Number(car.kilometresDriven).toLocaleString()} km</span>
                </div>
                <div className="flex items-center gap-2">
                  <Fuel className="h-4 w-4 text-orange-500" />
                  <span>{car.fuelType}</span>
                </div>
                <div className="flex items-center gap-2">
                  <Settings2 className="h-4 w-4 text-orange-500" />
                  <span>{car.transmission}</span>
                </div>
              </div>

              <div className="mt-5 grid gap-3 rounded-xl border border-slate-100 p-4 text-xs sm:grid-cols-2">
                <p>
                  <span className="text-slate-500">Brand / Model / Variant: </span>
                  <strong className="text-slate-900">
                    {car.brand} {car.model} {car.variant || ''}
                  </strong>
                </p>
                <p>
                  <span className="text-slate-500">Ownership Count: </span>
                  <strong className="text-slate-900">{car.ownershipCount} Owner(s)</strong>
                </p>
                <p>
                  <span className="text-slate-500">Masked Registration: </span>
                  <strong className="text-slate-900">{car.maskedRegistration}</strong>
                </p>
                <p className="flex items-center gap-1">
                  <Palette className="h-3.5 w-3.5 text-orange-500" />
                  <span className="text-slate-500">Color: </span>
                  <strong className="text-slate-900">{car.color || 'Not specified'}</strong>
                </p>
                <p className="sm:col-span-2">
                  <span className="text-slate-500">Seller-Declared Insurance: </span>
                  <strong className="text-slate-900">
                    {car.insuranceDetails || 'Not provided'}
                  </strong>
                </p>
                <p className="flex items-center gap-1 sm:col-span-2">
                  <MapPin className="h-3.5 w-3.5 text-orange-500" />
                  <span className="text-slate-500">Seller Location: </span>
                  <strong className="text-slate-900">{car.location}</strong>
                </p>
              </div>

              <div className="mt-5">
                <h2 className="text-sm font-bold tracking-wider text-slate-900 uppercase">
                  Seller Description (Seller-Provided)
                </h2>
                <p className="mt-2 text-sm leading-relaxed text-slate-700">{car.description}</p>
              </div>
            </div>

            {/* Verified AutoCare Inspection Report (Strictly Separated) */}
            <div className="rounded-2xl border-2 border-[#0A1128]/15 bg-white p-6 shadow-sm">
              <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-100 pb-4">
                <div>
                  <p className="text-xs font-extrabold tracking-wider text-emerald-700 uppercase">
                    Independent Workshop Verification
                  </p>
                  <h2 className="mt-0.5 text-xl font-extrabold text-[#0A1128]">
                    AutoCare Workshop Inspection Report
                  </h2>
                </div>
                {inspection && (
                  <span className="rounded-full bg-emerald-100 px-3 py-1 text-xs font-bold text-emerald-800">
                    {inspection.inspectionNumber} &bull; Published
                  </span>
                )}
              </div>

              {inspection ? (
                <div className="mt-4 space-y-4">
                  <div className="flex flex-wrap gap-4 text-xs text-slate-600">
                    <span>
                      Inspecting Mechanic:{' '}
                      <strong>{inspection.assignedMechanicFirstName || 'AutoCare Specialist'}</strong>
                    </span>
                    <span>
                      Published:{' '}
                      <strong>
                        {inspection.publishedAt
                          ? new Date(inspection.publishedAt).toLocaleDateString()
                          : '—'}
                      </strong>
                    </span>
                  </div>

                  <div className="grid gap-3 sm:grid-cols-3">
                    {(inspection.categoryFindings || []).map((f) => (
                      <div
                        key={f.categoryLabel}
                        className="rounded-xl border border-slate-200 bg-slate-50 p-3 text-xs"
                      >
                        <div className="flex items-center justify-between gap-2">
                          <span className="font-bold text-slate-900">{f.categoryLabel}</span>
                          <span
                            className={`rounded-full px-2 py-0.5 text-[10px] font-bold ${
                              RATING_STYLES[f.conditionRating] || RATING_STYLES.NOT_INSPECTED
                            }`}
                          >
                            {f.conditionRating}
                          </span>
                        </div>
                        <p className="mt-1.5 text-slate-600">
                          {f.observations || 'No extra remarks recorded.'}
                        </p>
                      </div>
                    ))}
                  </div>

                  {inspection.mechanicRemarks && (
                    <div className="rounded-xl border border-slate-200 bg-white p-3.5 text-xs">
                      <p className="font-bold text-slate-900">Mechanic Summary Remarks</p>
                      <p className="mt-1 text-slate-700">{inspection.mechanicRemarks}</p>
                    </div>
                  )}

                  {inspection.adminReviewNotes && (
                    <div className="rounded-xl border border-slate-200 bg-white p-3.5 text-xs">
                      <p className="font-bold text-slate-900">Workshop Review Notes</p>
                      <p className="mt-1 text-slate-700">{inspection.adminReviewNotes}</p>
                    </div>
                  )}

                  {inspection.inspectionPhotos?.length > 0 && (
                    <div className="flex flex-wrap gap-2">
                      {inspection.inspectionPhotos.map((url, idx) => (
                        <a
                          key={`insp-img-${idx}`}
                          href={resolveMediaUrl(url)}
                          target="_blank"
                          rel="noreferrer"
                          className="overflow-hidden rounded-lg border border-slate-200"
                        >
                          <img
                            src={resolveMediaUrl(url)}
                            alt={`Inspection evidence ${idx + 1}`}
                            className="h-20 w-28 object-cover"
                          />
                        </a>
                      ))}
                    </div>
                  )}

                  <div className="flex items-start gap-2 rounded-xl border border-amber-200 bg-amber-50 p-3.5 text-xs text-amber-950">
                    <ShieldAlert className="mt-0.5 h-4 w-4 shrink-0 text-amber-700" />
                    <p>{inspection.disclaimer}</p>
                  </div>
                </div>
              ) : (
                <div className="mt-4 rounded-xl border border-dashed border-slate-300 bg-slate-50 p-5 text-xs text-slate-600">
                  No AutoCare workshop inspection has been published for this vehicle yet. Seller
                  specifications above are self-declared by the vehicle owner. Request a 9-category
                  workshop inspection on the right before finalizing your purchase.
                </div>
              )}
            </div>
          </div>

          {/* Right Sidebar: Contact Seller + Request Test Drive + Workshop Inspection */}
          <aside className="space-y-6">
            {/* Contact Seller / Test Drive Card */}
            <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
              <div className="flex items-center gap-2">
                <MessageSquare className="h-5 w-5 text-orange-500" />
                <h2 className="text-lg font-extrabold text-slate-900">Contact Seller</h2>
              </div>
              <p className="mt-1 text-xs text-slate-500">
                Messages and test-drive requests go through AutoCare&apos;s privacy-protected portal;
                seller phone numbers are kept confidential unless shared by the seller.
              </p>

              {!isCustomer ? (
                <div className="mt-4 rounded-xl border border-slate-200 bg-slate-50 p-4 text-center text-xs text-slate-700">
                  <p>Sign in with your Customer account to contact the seller or book a test drive.</p>
                  <Link
                    to="/login"
                    className="mt-3 inline-block w-full rounded-xl bg-[#0A1128] py-2.5 font-bold text-white hover:bg-orange-500"
                  >
                    Customer Login
                  </Link>
                </div>
              ) : (
                <form onSubmit={handleEnquirySubmit} className="mt-4 space-y-3 text-xs">
                  <div>
                    <label className="font-semibold text-slate-700">Enquiry Type</label>
                    <select
                      value={enquiryForm.type}
                      onChange={(e) =>
                        setEnquiryForm((p) => ({ ...p, type: e.target.value }))
                      }
                      className="mt-1 w-full rounded-xl border border-slate-300 bg-white px-3 py-2"
                    >
                      <option value="GENERAL_ENQUIRY">General Enquiry</option>
                      <option value="INTEREST">Express Buying Interest</option>
                      <option value="TEST_DRIVE">Request Test Drive</option>
                    </select>
                  </div>

                  {enquiryForm.type === 'TEST_DRIVE' && (
                    <div>
                      <label className="font-semibold text-slate-700">Preferred Date *</label>
                      <input
                        required
                        type="date"
                        value={enquiryForm.preferredTestDriveDate}
                        onChange={(e) =>
                          setEnquiryForm((p) => ({
                            ...p,
                            preferredTestDriveDate: e.target.value,
                          }))
                        }
                        className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2"
                      />
                    </div>
                  )}

                  <div>
                    <label className="font-semibold text-slate-700">Your Message *</label>
                    <textarea
                      required
                      rows={3}
                      value={enquiryForm.message}
                      onChange={(e) =>
                        setEnquiryForm((p) => ({ ...p, message: e.target.value }))
                      }
                      placeholder="Ask about service history, inspection availability, or propose a time..."
                      className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2"
                    />
                  </div>

                  <div>
                    <label className="font-semibold text-slate-700">
                      Preferred Contact Window (Optional)
                    </label>
                    <input
                      type="text"
                      value={enquiryForm.preferredContactNote}
                      onChange={(e) =>
                        setEnquiryForm((p) => ({ ...p, preferredContactNote: e.target.value }))
                      }
                      placeholder="Weekdays after 6 PM"
                      className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2"
                    />
                  </div>

                  <button
                    type="submit"
                    disabled={submittingEnquiry || car.status !== 'ACTIVE'}
                    className="w-full rounded-xl bg-orange-500 py-2.5 text-sm font-bold text-white hover:bg-orange-600 disabled:opacity-50"
                  >
                    {submittingEnquiry
                      ? 'Sending...'
                      : enquiryForm.type === 'TEST_DRIVE'
                        ? 'Request Test Drive'
                        : 'Send Message to Seller'}
                  </button>
                </form>
              )}
            </div>

            {/* Optional AutoCare 9-Point Inspection Card */}
            <div className="rounded-2xl bg-[#0A1128] p-6 text-white shadow-lg">
              <p className="text-xs font-bold tracking-wider text-orange-400 uppercase">
                Optional Workshop Service
              </p>
              <h2 className="mt-2 text-xl font-bold">Request 9-Category Inspection</h2>
              <p className="mt-2 text-xs leading-relaxed text-slate-300">
                Have an AutoCare mechanic inspect Engine, Brakes, Tyres, Battery, AC, Exterior,
                Interior, Electrical, and Suspension before buying.
              </p>
              {isCustomer ? (
                <button
                  type="button"
                  disabled={requestingInsp}
                  onClick={handleRequestInspection}
                  className="mt-5 inline-flex w-full items-center justify-center gap-2 rounded-xl bg-orange-500 py-3 text-sm font-bold text-white transition hover:bg-orange-600 disabled:opacity-60"
                >
                  <ClipboardCheck className="h-4 w-4" />
                  {requestingInsp ? 'Submitting Request...' : 'Request Vehicle Inspection'}
                </button>
              ) : (
                <Link
                  to="/login"
                  className="mt-5 inline-flex w-full items-center justify-center gap-2 rounded-xl bg-orange-500 py-3 text-sm font-bold text-white hover:bg-orange-600"
                >
                  <ClipboardCheck className="h-4 w-4" />
                  Login to Request Inspection
                </Link>
              )}
            </div>
          </aside>
        </div>
      </div>
    </div>
  );
}
