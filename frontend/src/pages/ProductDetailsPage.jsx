import { useEffect, useState } from 'react';
import {
  AlertTriangle,
  ArrowLeft,
  Car,
  CheckCircle2,
  Heart,
  ShieldCheck,
  ShoppingCart,
} from 'lucide-react';
import { Link, useParams } from 'react-router-dom';
import partsShowcaseImg from '../assets/images/parts-showcase.jpg';
import { ErrorState, LoadingState } from '../components/StateFeedback';
import { useAuth } from '../hooks/useAuth';
import { useCart } from '../hooks/useCart';
import { resolveMediaUrl } from '../services/apiClient';
import {
  addWishlistItem,
  fetchMyWishlist,
  fetchSparePartById,
  removeWishlistItem,
} from '../services/partsService';

export default function ProductDetailsPage() {
  const { id } = useParams();
  const { user, isAuthenticated } = useAuth();
  const isCustomer = isAuthenticated && user?.role === 'CUSTOMER';
  const { addItem } = useCart();

  const [quantity, setQuantity] = useState(1);
  const [addedFeedback, setAddedFeedback] = useState(false);
  const [wishlisted, setWishlisted] = useState(false);
  const [state, setState] = useState({
    loadedId: null,
    item: null,
    error: null,
  });

  useEffect(() => {
    let active = true;
    fetchSparePartById(id).then((res) => {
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
    fetchMyWishlist()
      .then((items) => {
        if (active) setWishlisted(items.some((w) => w.id === id));
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [id, isCustomer]);

  if (state.loadedId !== id) {
    return (
      <div className="mx-auto max-w-6xl px-4 py-12">
        <LoadingState message="Loading product details..." />
      </div>
    );
  }

  if (state.error || !state.item) {
    return (
      <div className="mx-auto max-w-6xl px-4 py-12">
        <ErrorState
          title="Spare Part Not Found"
          message={state.error || 'The requested spare part could not be located.'}
        />
        <div className="mt-6 text-center">
          <Link to="/spare-parts" className="text-sm font-semibold text-orange-600 hover:underline">
            &larr; Back to Spare Parts Store
          </Link>
        </div>
      </div>
    );
  }

  const product = state.item;
  const stock = Number(product.stockQuantity ?? 0);
  const heroImage = product.imageUrl ? resolveMediaUrl(product.imageUrl) : partsShowcaseImg;

  const handleAdd = () => {
    addItem(product, quantity);
    setAddedFeedback(true);
    setTimeout(() => setAddedFeedback(false), 2500);
  };

  const handleToggleWishlist = async () => {
    if (!isCustomer) return;
    try {
      const updated = wishlisted
        ? await removeWishlistItem(product.id)
        : await addWishlistItem(product.id);
      setWishlisted(updated.some((w) => w.id === product.id));
    } catch {
      // ignore
    }
  };

  return (
    <div className="bg-slate-50 py-10">
      <div className="mx-auto max-w-6xl space-y-6 px-4 sm:px-6 lg:px-8">
        <Link
          to="/spare-parts"
          className="inline-flex items-center gap-1.5 text-sm font-semibold text-slate-600 transition hover:text-orange-600"
        >
          <ArrowLeft className="h-4 w-4" />
          Back to Spare Parts Store
        </Link>

        <div className="grid gap-8 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm lg:grid-cols-2 lg:p-8">
          <div className="space-y-3">
            <div className="overflow-hidden rounded-xl bg-slate-900">
              <img src={heroImage} alt={product.name} className="h-80 w-full object-cover" />
            </div>
            {product.images?.length > 0 && (
              <div className="grid grid-cols-4 gap-2">
                {product.images.map((url, idx) => (
                  <img
                    key={`gal-${idx}`}
                    src={resolveMediaUrl(url)}
                    alt={`${product.name} view ${idx + 1}`}
                    className="h-16 w-full rounded-lg border border-slate-200 object-cover"
                  />
                ))}
              </div>
            )}
          </div>

          <div className="flex flex-col">
            <div className="flex flex-wrap items-center gap-2">
              <span className="rounded-full bg-slate-100 px-3 py-1 text-xs font-semibold text-slate-800">
                {product.category}
              </span>
              <span className="text-xs font-bold text-orange-600">SKU: {product.sku}</span>
              <span className="text-xs font-semibold text-slate-500">&bull; {product.brand}</span>
            </div>

            <h1 className="mt-3 text-2xl font-extrabold text-slate-900 sm:text-3xl">
              {product.name}
            </h1>

            <p className="mt-4 text-sm leading-relaxed text-slate-600">
              {product.description || product.summary}
            </p>

            <div className="mt-6 flex items-baseline gap-4 border-y border-slate-100 py-4">
              <span className="text-3xl font-extrabold text-slate-900">
                ₹{Number(product.price || 0).toFixed(2)}
              </span>
              <span
                className={`text-sm font-semibold ${stock > 0 ? 'text-emerald-700' : 'text-red-600'}`}
              >
                {stock > 0 ? `${stock} units in workshop stock` : 'Currently out of stock'}
              </span>
            </div>

            {/* Quantity, Add to Cart & Wishlist */}
            <div className="mt-6 flex flex-wrap items-center gap-3">
              <div className="flex items-center rounded-xl border border-slate-300 bg-slate-50">
                <button
                  type="button"
                  onClick={() => setQuantity((q) => Math.max(1, q - 1))}
                  className="px-3.5 py-2.5 text-sm font-bold text-slate-700 hover:text-orange-600"
                >
                  -
                </button>
                <span className="min-w-10 text-center text-sm font-bold">{quantity}</span>
                <button
                  type="button"
                  onClick={() => setQuantity((q) => Math.min(Math.max(1, stock), q + 1))}
                  className="px-3.5 py-2.5 text-sm font-bold text-slate-700 hover:text-orange-600"
                >
                  +
                </button>
              </div>

              <button
                type="button"
                disabled={stock <= 0}
                onClick={handleAdd}
                className="inline-flex flex-1 items-center justify-center gap-2 rounded-xl bg-orange-500 px-6 py-3 text-sm font-bold text-white shadow-md transition hover:bg-orange-600 disabled:cursor-not-allowed disabled:opacity-50"
              >
                <ShoppingCart className="h-4 w-4" />
                {stock > 0 ? 'Add to Shopping Cart' : 'Out of Stock'}
              </button>

              {isCustomer && (
                <button
                  type="button"
                  onClick={handleToggleWishlist}
                  className={`inline-flex items-center gap-1.5 rounded-xl border px-4 py-3 text-sm font-bold transition ${
                    wishlisted
                      ? 'border-orange-500 bg-orange-50 text-orange-700'
                      : 'border-slate-300 bg-white text-slate-700 hover:border-orange-400'
                  }`}
                >
                  <Heart className={`h-4 w-4 ${wishlisted ? 'fill-orange-500 text-orange-500' : ''}`} />
                  {wishlisted ? 'Saved' : 'Wishlist'}
                </button>
              )}
            </div>

            {addedFeedback && (
              <p className="mt-3 flex items-center gap-1.5 text-sm font-semibold text-emerald-700">
                <CheckCircle2 className="h-4 w-4" />
                Added to cart.{' '}
                <Link to="/cart" className="underline">
                  View Shopping Cart &rarr;
                </Link>
              </p>
            )}

            {/* Verified Vehicle Compatibility */}
            <div className="mt-8">
              <h2 className="flex items-center gap-1.5 text-sm font-bold tracking-wider text-slate-900 uppercase">
                <Car className="h-4 w-4 text-orange-500" />
                Verified Vehicle Compatibility
              </h2>
              {product.compatibleVehicles?.length > 0 ? (
                <div className="mt-3 overflow-x-auto rounded-xl border border-slate-200">
                  <table className="w-full text-left text-xs">
                    <thead className="bg-slate-50 text-slate-500 uppercase">
                      <tr>
                        <th className="px-3 py-2">Brand</th>
                        <th className="px-3 py-2">Model</th>
                        <th className="px-3 py-2">Years</th>
                        <th className="px-3 py-2">Fuel Type</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {product.compatibleVehicles.map((fit, idx) => (
                        <tr key={`fit-${idx}`}>
                          <td className="px-3 py-2 font-bold text-slate-900">{fit.brand}</td>
                          <td className="px-3 py-2 text-slate-700">{fit.model}</td>
                          <td className="px-3 py-2 text-slate-700">
                            {fit.yearFrom || '—'} – {fit.yearTo || 'Current'}
                          </td>
                          <td className="px-3 py-2 text-slate-700">{fit.fuelType || 'Any'}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              ) : product.universalFit ? (
                <p className="mt-2 rounded-xl border border-slate-200 bg-slate-50 p-3 text-xs text-slate-700">
                  Universal car-care / general workshop item suitable across vehicle types.
                </p>
              ) : (
                <div className="mt-2 flex items-start gap-2 rounded-xl border border-amber-200 bg-amber-50 p-3 text-xs text-amber-900">
                  <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-amber-600" />
                  <span>
                    Specific vehicle fitment data has not yet been attached to this SKU. Contact
                    the AutoCare workshop counter with your VIN/registration before purchase.
                  </span>
                </div>
              )}
            </div>

            {/* Specifications */}
            {product.specs && Object.keys(product.specs).length > 0 && (
              <div className="mt-6">
                <h2 className="text-sm font-bold tracking-wider text-slate-900 uppercase">
                  Technical Specifications
                </h2>
                <dl className="mt-2 divide-y divide-slate-100 rounded-xl border border-slate-200 bg-slate-50 px-4">
                  {Object.entries(product.specs).map(([key, val]) => (
                    <div key={key} className="flex justify-between gap-4 py-2 text-xs">
                      <dt className="font-medium text-slate-500">{key}</dt>
                      <dd className="text-right font-semibold text-slate-900">{val}</dd>
                    </div>
                  ))}
                </dl>
              </div>
            )}

            <div className="mt-6 flex items-center gap-2 text-xs text-slate-500">
              <ShieldCheck className="h-4 w-4 text-orange-500" />
              <span>
                Sold directly and exclusively by AutoCare Workshop — never third-party sellers.
              </span>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
