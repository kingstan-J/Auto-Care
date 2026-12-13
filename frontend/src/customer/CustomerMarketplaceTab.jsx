import { useCallback, useEffect, useState } from 'react';
import {
  Car,
  CheckCircle2,
  ClipboardCheck,
  Edit,
  Heart,
  MessageSquare,
  Plus,
  Send,
  X,
} from 'lucide-react';
import { Link } from 'react-router-dom';
import { EmptyState } from '../components/StateFeedback';
import { resolveMediaUrl } from '../services/apiClient';
import {
  fetchFavouriteListings,
  fetchMyInspections,
  fetchMyUsedCarListings,
  fetchReceivedEnquiries,
  fetchSentEnquiries,
  removeFavouriteListing,
  replyToListingEnquiry,
  requestVehicleInspection,
  updateUsedCarListing,
  updateUsedCarListingStatus,
} from '../services/usedCarService';

export default function CustomerMarketplaceTab({ onMessage, onRefreshDashboard }) {
  const [listings, setListings] = useState([]);
  const [favourites, setFavourites] = useState([]);
  const [receivedEnquiries, setReceivedEnquiries] = useState([]);
  const [sentEnquiries, setSentEnquiries] = useState([]);
  const [inspections, setInspections] = useState([]);
  const [loading, setLoading] = useState(true);

  const [editModal, setEditModal] = useState(null);
  const [replyInputs, setReplyInputs] = useState({});
  const [savingEdit, setSavingEdit] = useState(false);

  const loadAll = useCallback(async () => {
    try {
      const [myRes, favList, recRes, sentRes, inspRes] = await Promise.all([
        fetchMyUsedCarListings(),
        fetchFavouriteListings(),
        fetchReceivedEnquiries(),
        fetchSentEnquiries(),
        fetchMyInspections(),
      ]);
      setListings(Array.isArray(myRes.data) ? myRes.data : []);
      setFavourites(Array.isArray(favList) ? favList : []);
      setReceivedEnquiries(Array.isArray(recRes.data) ? recRes.data : []);
      setSentEnquiries(Array.isArray(sentRes.data) ? sentRes.data : []);
      setInspections(Array.isArray(inspRes.data) ? inspRes.data : []);
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to load marketplace activity.',
      });
    } finally {
      setLoading(false);
    }
  }, [onMessage]);

  useEffect(() => {
    let active = true;
    Promise.all([
      fetchMyUsedCarListings(),
      fetchFavouriteListings(),
      fetchReceivedEnquiries(),
      fetchSentEnquiries(),
      fetchMyInspections(),
    ])
      .then(([myRes, favList, recRes, sentRes, inspRes]) => {
        if (!active) return;
        setListings(Array.isArray(myRes.data) ? myRes.data : []);
        setFavourites(Array.isArray(favList) ? favList : []);
        setReceivedEnquiries(Array.isArray(recRes.data) ? recRes.data : []);
        setSentEnquiries(Array.isArray(sentRes.data) ? sentRes.data : []);
        setInspections(Array.isArray(inspRes.data) ? inspRes.data : []);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleStatusChange = async (car, targetStatus) => {
    try {
      await updateUsedCarListingStatus(car.id, targetStatus);
      onMessage?.({
        type: 'success',
        text: `Listing ${car.listingCode} marked ${targetStatus}.`,
      });
      await loadAll();
      onRefreshDashboard?.();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to update listing status.',
      });
    }
  };

  const handleRequestInspectionForCar = async (car) => {
    try {
      const res = await requestVehicleInspection({
        listingId: car.id,
        requestNotes: `Seller inspection request for ${car.listingCode}`,
      });
      onMessage?.({
        type: 'success',
        text: `Workshop inspection ${res?.data?.inspectionNumber || ''} requested for ${car.title}.`,
      });
      await loadAll();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to request inspection.',
      });
    }
  };

  const handleSaveEdit = async (e) => {
    e.preventDefault();
    if (!editModal) return;
    setSavingEdit(true);
    try {
      await updateUsedCarListing(editModal.id, {
        title: editModal.title,
        brand: editModal.brand,
        model: editModal.model,
        variant: editModal.variant || null,
        manufacturingYear: Number(editModal.manufacturingYear),
        kilometresDriven: Number(editModal.kilometresDriven),
        fuelType: editModal.fuelType,
        transmission: editModal.transmission,
        ownershipCount: Number(editModal.ownershipCount),
        expectedPrice: Number(editModal.expectedPrice),
        location: editModal.location,
        insuranceDetails: editModal.insuranceDetails || null,
        registrationDetails: editModal.fullRegistrationDetails || 'ON-FILE',
        color: editModal.color || null,
        description: editModal.description,
        images: editModal.images || [],
      });
      onMessage?.({ type: 'success', text: 'Used car listing updated.' });
      setEditModal(null);
      await loadAll();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Failed to update listing.',
      });
    } finally {
      setSavingEdit(false);
    }
  };

  const handleReplyEnquiry = async (enquiry) => {
    const reply = (replyInputs[enquiry.id] || '').trim();
    if (!reply) return;
    try {
      await replyToListingEnquiry(enquiry.id, {
        sellerReply: reply,
        status: enquiry.type === 'TEST_DRIVE' ? 'TEST_DRIVE_SCHEDULED' : 'RESPONDED',
      });
      setReplyInputs((p) => ({ ...p, [enquiry.id]: '' }));
      onMessage?.({ type: 'success', text: 'Reply sent to buyer.' });
      await loadAll();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to send reply.',
      });
    }
  };

  const handleRemoveFavourite = async (carId) => {
    try {
      const updated = await removeFavouriteListing(carId);
      setFavourites(Array.isArray(updated) ? updated : []);
    } catch {
      // ignore
    }
  };

  if (loading) {
    return <p className="py-8 text-center text-sm text-slate-500">Loading used-car portal...</p>;
  }

  return (
    <div className="space-y-8">
      {/* 1. My Listed Used Cars */}
      <div className="space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
              <Car className="h-5 w-5 text-orange-500" />
              My Used-Car Listings ({listings.length})
            </h2>
            <p className="text-xs text-slate-500">
              Edit details, mark sold, deactivate, or request an optional AutoCare workshop inspection.
            </p>
          </div>
          <Link
            to="/sell-car"
            className="inline-flex items-center gap-1.5 rounded-xl bg-orange-500 px-4 py-2 text-xs font-bold text-white hover:bg-orange-600"
          >
            <Plus className="h-4 w-4" /> List Another Car
          </Link>
        </div>

        {listings.length === 0 ? (
          <EmptyState
            title="No Used-Car Listings Yet"
            description="List your personal vehicle in the customer-to-customer marketplace."
            action={
              <Link
                to="/sell-car"
                className="rounded-xl bg-orange-500 px-5 py-2.5 text-sm font-bold text-white"
              >
                Sell Your Car
              </Link>
            }
          />
        ) : (
          <div className="grid gap-4 md:grid-cols-2">
            {listings.map((car) => (
              <div
                key={car.id}
                className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
              >
                <div className="flex items-start justify-between gap-3">
                  <div>
                    <span className="text-[11px] font-bold text-orange-600">
                      {car.listingCode}
                    </span>
                    <h3 className="text-base font-extrabold text-slate-900">{car.title}</h3>
                    <p className="text-xs text-slate-500">
                      {car.manufacturingYear} &bull; {Number(car.kilometresDriven).toLocaleString()}{' '}
                      km &bull; Reg: {car.fullRegistrationDetails}
                    </p>
                  </div>
                  <div className="text-right">
                    <span className="rounded-full bg-orange-100 px-2.5 py-0.5 text-xs font-bold text-orange-800">
                      {car.status}
                    </span>
                    <p className="mt-1 text-base font-extrabold text-slate-900">
                      ₹{Number(car.expectedPrice).toLocaleString()}
                    </p>
                  </div>
                </div>

                {car.publishedInspection && (
                  <p className="mt-2 inline-flex items-center gap-1 rounded-lg bg-emerald-50 px-2.5 py-1 text-[11px] font-bold text-emerald-800">
                    <CheckCircle2 className="h-3.5 w-3.5" />
                    Workshop Inspection Published ({car.publishedInspection.inspectionNumber})
                  </p>
                )}

                <div className="mt-4 flex flex-wrap gap-2 border-t border-slate-100 pt-3 text-xs">
                  <button
                    type="button"
                    onClick={() => setEditModal({ ...car })}
                    className="inline-flex items-center gap-1 rounded-lg border border-slate-300 px-2.5 py-1.5 font-semibold"
                  >
                    <Edit className="h-3.5 w-3.5" /> Edit
                  </button>
                  {car.status !== 'SOLD' && (
                    <button
                      type="button"
                      onClick={() => handleStatusChange(car, 'SOLD')}
                      className="rounded-lg bg-emerald-600 px-2.5 py-1.5 font-bold text-white hover:bg-emerald-700"
                    >
                      Mark Sold
                    </button>
                  )}
                  <button
                    type="button"
                    onClick={() =>
                      handleStatusChange(car, car.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE')
                    }
                    className="rounded-lg border border-slate-300 px-2.5 py-1.5 font-semibold text-slate-700"
                  >
                    {car.status === 'ACTIVE' ? 'Deactivate' : 'Reactivate'}
                  </button>
                  {!car.publishedInspection && (
                    <button
                      type="button"
                      onClick={() => handleRequestInspectionForCar(car)}
                      className="inline-flex items-center gap-1 rounded-lg bg-[#0A1128] px-2.5 py-1.5 font-bold text-white hover:bg-orange-500"
                    >
                      <ClipboardCheck className="h-3.5 w-3.5" /> Request Inspection
                    </button>
                  )}
                  <Link
                    to={`/used-cars/${car.id}`}
                    className="ml-auto rounded-lg bg-slate-100 px-2.5 py-1.5 font-bold text-slate-800"
                  >
                    View
                  </Link>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      {/* 2. Incoming Buyer Enquiries & Test Drives (Seller View) */}
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
        <h3 className="flex items-center gap-2 text-base font-bold text-slate-900">
          <MessageSquare className="h-4 w-4 text-orange-500" />
          Buyer Enquiries Received ({receivedEnquiries.length})
        </h3>
        {receivedEnquiries.length === 0 ? (
          <p className="mt-2 text-xs text-slate-500">No buyer messages or test-drive requests yet.</p>
        ) : (
          <div className="mt-3 space-y-3">
            {receivedEnquiries.map((eq) => (
              <div key={eq.id} className="rounded-xl border border-slate-200 bg-slate-50 p-4 text-xs">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="font-extrabold text-[#0A1128]">
                    {eq.listingTitle} &bull; From {eq.buyerFirstName} ({eq.type})
                  </span>
                  <span className="rounded-full bg-orange-100 px-2.5 py-0.5 font-bold text-orange-800">
                    {eq.status}
                  </span>
                </div>
                <p className="mt-1.5 text-slate-700">{eq.message}</p>
                {eq.preferredTestDriveDate && (
                  <p className="mt-1 font-semibold text-orange-700">
                    Preferred Test Drive Date: {eq.preferredTestDriveDate}
                  </p>
                )}
                {eq.preferredContactNote && (
                  <p className="mt-0.5 text-slate-500">Buyer Note: {eq.preferredContactNote}</p>
                )}
                {eq.sellerReply ? (
                  <p className="mt-2 rounded-lg bg-emerald-50 p-2 font-semibold text-emerald-900">
                    Your Reply: {eq.sellerReply}
                  </p>
                ) : (
                  <div className="mt-3 flex gap-2">
                    <input
                      type="text"
                      placeholder="Write a reply or confirm test-drive location/time..."
                      value={replyInputs[eq.id] || ''}
                      onChange={(e) =>
                        setReplyInputs((p) => ({ ...p, [eq.id]: e.target.value }))
                      }
                      className="flex-1 rounded-lg border border-slate-300 bg-white px-3 py-1.5"
                    />
                    <button
                      type="button"
                      onClick={() => handleReplyEnquiry(eq)}
                      className="inline-flex items-center gap-1 rounded-lg bg-[#0A1128] px-3 py-1.5 font-bold text-white hover:bg-orange-500"
                    >
                      <Send className="h-3 w-3" /> Send Reply
                    </button>
                  </div>
                )}
              </div>
            ))}
          </div>
        )}
      </div>

      {/* 3. Buyer Sent Enquiries + Saved Favourites */}
      <div className="grid gap-6 lg:grid-cols-2">
        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <h3 className="text-base font-bold text-slate-900">
            My Sent Buyer Enquiries ({sentEnquiries.length})
          </h3>
          {sentEnquiries.length === 0 ? (
            <p className="mt-2 text-xs text-slate-500">No enquiries sent to sellers yet.</p>
          ) : (
            <div className="mt-3 space-y-2.5">
              {sentEnquiries.map((eq) => (
                <div key={eq.id} className="rounded-xl border border-slate-200 bg-slate-50 p-3 text-xs">
                  <div className="flex justify-between font-bold text-slate-900">
                    <span>{eq.listingTitle}</span>
                    <span className="text-orange-700">{eq.status}</span>
                  </div>
                  <p className="mt-1 text-slate-600">{eq.message}</p>
                  {eq.sellerReply && (
                    <p className="mt-1.5 rounded bg-emerald-50 p-2 font-semibold text-emerald-900">
                      Seller Reply: {eq.sellerReply}
                    </p>
                  )}
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <h3 className="flex items-center gap-1.5 text-base font-bold text-slate-900">
            <Heart className="h-4 w-4 text-orange-500" />
            Saved Favourite Cars ({favourites.length})
          </h3>
          {favourites.length === 0 ? (
            <p className="mt-2 text-xs text-slate-500">No saved favourite vehicles yet.</p>
          ) : (
            <div className="mt-3 space-y-2.5">
              {favourites.map((car) => (
                <div
                  key={car.id}
                  className="flex items-center justify-between gap-2 rounded-xl border border-slate-200 bg-slate-50 p-3 text-xs"
                >
                  <div>
                    <Link
                      to={`/used-cars/${car.id}`}
                      className="font-bold text-slate-900 hover:text-orange-600"
                    >
                      {car.title}
                    </Link>
                    <p className="text-slate-500">
                      ₹{Number(car.expectedPrice).toLocaleString()} &bull; {car.location}
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={() => handleRemoveFavourite(car.id)}
                    className="rounded border border-slate-300 bg-white px-2.5 py-1 font-semibold text-slate-600 hover:text-red-600"
                  >
                    Remove
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {/* 4. My Vehicle Inspection Requests */}
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
        <h3 className="flex items-center gap-2 text-base font-bold text-slate-900">
          <ClipboardCheck className="h-4 w-4 text-orange-500" />
          My Workshop Vehicle Inspections ({inspections.length})
        </h3>
        {inspections.length === 0 ? (
          <p className="mt-2 text-xs text-slate-500">
            Request an AutoCare 9-category inspection on any used car or listing.
          </p>
        ) : (
          <div className="mt-3 space-y-3">
            {inspections.map((insp) => (
              <div key={insp.id} className="rounded-xl border border-slate-200 bg-slate-50 p-4 text-xs">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="font-extrabold text-[#0A1128]">
                    {insp.inspectionNumber} &bull; {insp.manufacturingYear} {insp.brand}{' '}
                    {insp.model}
                  </span>
                  <span className="rounded-full bg-orange-100 px-2.5 py-0.5 font-bold text-orange-800">
                    {insp.status}
                  </span>
                </div>
                {insp.assignedMechanicFirstName && (
                  <p className="mt-1 text-slate-600">
                    Assigned Specialist: {insp.assignedMechanicFirstName}
                  </p>
                )}
                {insp.status === 'PUBLISHED' && (
                  <div className="mt-3 space-y-2 border-t border-slate-200 pt-2">
                    <div className="grid gap-2 sm:grid-cols-3">
                      {(insp.categoryFindings || []).map((f) => (
                        <div key={f.categoryLabel} className="rounded bg-white p-2 ring-1 ring-slate-200">
                          <span className="font-bold text-slate-900">{f.categoryLabel}: </span>
                          <span className="font-bold text-orange-700">{f.conditionRating}</span>
                          {f.observations && <p className="mt-0.5 text-slate-600">{f.observations}</p>}
                        </div>
                      ))}
                    </div>
                    {insp.mechanicRemarks && (
                      <p className="font-semibold text-slate-800">
                        Mechanic Remarks: {insp.mechanicRemarks}
                      </p>
                    )}
                    {insp.inspectionPhotos?.length > 0 && (
                      <div className="flex flex-wrap gap-2">
                        {insp.inspectionPhotos.map((u, idx) => (
                          <img
                            key={`ci-${idx}`}
                            src={resolveMediaUrl(u)}
                            alt="Inspection"
                            className="h-12 w-16 rounded object-cover"
                          />
                        ))}
                      </div>
                    )}
                    <p className="text-[11px] text-amber-800">{insp.disclaimer}</p>
                  </div>
                )}
              </div>
            ))}
          </div>
        )}
      </div>

      {/* Edit Listing Modal */}
      {editModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center overflow-y-auto bg-black/60 p-4">
          <div className="w-full max-w-lg rounded-2xl bg-white p-6 shadow-2xl">
            <div className="flex items-center justify-between border-b border-slate-100 pb-3">
              <h3 className="text-base font-bold text-slate-900">
                Edit Listing: {editModal.listingCode}
              </h3>
              <button type="button" onClick={() => setEditModal(null)}>
                <X className="h-5 w-5 text-slate-500" />
              </button>
            </div>
            <form onSubmit={handleSaveEdit} className="mt-4 space-y-3 text-xs">
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="font-semibold text-slate-700">Expected Price (₹) *</label>
                  <input
                    required
                    type="number"
                    value={editModal.expectedPrice}
                    onChange={(e) =>
                      setEditModal((p) => ({ ...p, expectedPrice: e.target.value }))
                    }
                    className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2"
                  />
                </div>
                <div>
                  <label className="font-semibold text-slate-700">Kilometres *</label>
                  <input
                    required
                    type="number"
                    value={editModal.kilometresDriven}
                    onChange={(e) =>
                      setEditModal((p) => ({ ...p, kilometresDriven: e.target.value }))
                    }
                    className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2"
                  />
                </div>
              </div>
              <div>
                <label className="font-semibold text-slate-700">Location *</label>
                <input
                  required
                  value={editModal.location}
                  onChange={(e) => setEditModal((p) => ({ ...p, location: e.target.value }))}
                  className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2"
                />
              </div>
              <div>
                <label className="font-semibold text-slate-700">Description *</label>
                <textarea
                  required
                  rows={3}
                  value={editModal.description}
                  onChange={(e) =>
                    setEditModal((p) => ({ ...p, description: e.target.value }))
                  }
                  className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2"
                />
              </div>
              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setEditModal(null)}
                  className="rounded-xl border border-slate-300 px-4 py-2 font-semibold"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={savingEdit}
                  className="rounded-xl bg-orange-500 px-4 py-2 font-bold text-white"
                >
                  {savingEdit ? 'Saving...' : 'Save Changes'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
