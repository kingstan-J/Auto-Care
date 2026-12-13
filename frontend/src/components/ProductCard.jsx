import { CheckCircle2, Heart, ShieldCheck, ShoppingCart } from 'lucide-react';
import { Link } from 'react-router-dom';
import partsShowcaseImg from '../assets/images/parts-showcase.jpg';
import { useCart } from '../hooks/useCart';
import { resolveMediaUrl } from '../services/apiClient';

export default function ProductCard({
  product,
  wishlisted = false,
  onToggleWishlist = null,
}) {
  const { addItem } = useCart();
  const stock = Number(product.stockQuantity ?? product.stock ?? 0);
  const imageSrc = product.imageUrl
    ? resolveMediaUrl(product.imageUrl)
    : product.image
      ? resolveMediaUrl(product.image)
      : partsShowcaseImg;

  return (
    <article className="group flex flex-col overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm transition-all duration-300 hover:-translate-y-1 hover:border-orange-300 hover:shadow-xl">
      <div className="relative h-48 overflow-hidden bg-slate-900">
        <Link to={`/spare-parts/${product.id}`} className="block h-full w-full">
          <img
            src={imageSrc}
            alt={product.name}
            loading="lazy"
            decoding="async"
            className="h-full w-full object-cover transition-transform duration-500 group-hover:scale-105"
          />
        </Link>
        <span className="absolute top-3 left-3 rounded-full bg-[#0A1128]/90 px-3 py-1 text-xs font-medium text-white">
          {product.category}
        </span>
        {onToggleWishlist && (
          <button
            type="button"
            onClick={() => onToggleWishlist(product)}
            aria-label={wishlisted ? 'Remove from wishlist' : 'Add to wishlist'}
            className={`absolute top-3 right-3 flex h-8 w-8 items-center justify-center rounded-full shadow transition ${
              wishlisted
                ? 'bg-orange-500 text-white'
                : 'bg-white/90 text-slate-700 hover:bg-orange-50 hover:text-orange-600'
            }`}
          >
            <Heart className={`h-4 w-4 ${wishlisted ? 'fill-white' : ''}`} />
          </button>
        )}
      </div>

      <div className="flex flex-1 flex-col p-5">
        <div className="flex items-center justify-between gap-2">
          <p className="text-xs font-semibold tracking-wider text-orange-600 uppercase">
            SKU: {product.sku}
          </p>
          <span className="inline-flex items-center gap-1 text-[10px] font-bold text-slate-500">
            <ShieldCheck className="h-3 w-3 text-orange-500" />
            Workshop Direct
          </span>
        </div>

        <Link
          to={`/spare-parts/${product.id}`}
          className="mt-1 text-base font-bold text-slate-900 transition hover:text-orange-600"
        >
          {product.name}
        </Link>
        <p className="mt-2 line-clamp-2 text-sm text-slate-600">{product.summary}</p>

        <div className="mt-3 text-[11px]">
          {product.hasVerifiedFitment ? (
            <span className="inline-flex items-center gap-1 rounded-md bg-emerald-50 px-2 py-0.5 font-semibold text-emerald-800">
              <CheckCircle2 className="h-3 w-3" />
              Verified Fitment ({product.compatibleVehicles?.length || 0} vehicle specs)
            </span>
          ) : product.universalFit ? (
            <span className="inline-flex items-center rounded-md bg-slate-100 px-2 py-0.5 font-semibold text-slate-700">
              General Care / Universal
            </span>
          ) : (
            <span className="inline-flex items-center rounded-md bg-amber-50 px-2 py-0.5 font-semibold text-amber-800">
              Verify Fitment With Workshop
            </span>
          )}
        </div>

        <div className="mt-auto pt-4">
          <div className="flex items-center justify-between border-t border-slate-100 pt-4">
            <div>
              <p className="text-lg font-extrabold text-slate-900">
                ₹{Number(product.price || 0).toFixed(2)}
              </p>
              <p
                className={`text-xs font-semibold ${
                  stock > 0 ? 'text-emerald-700' : 'text-red-600'
                }`}
              >
                {stock > 0 ? `${stock} in workshop stock` : 'Out of stock'}
              </p>
            </div>
            <button
              type="button"
              disabled={stock <= 0}
              onClick={() => addItem(product, 1)}
              className="inline-flex items-center gap-1.5 rounded-lg bg-[#0A1128] px-3.5 py-2 text-xs font-semibold text-white transition hover:bg-orange-500 disabled:cursor-not-allowed disabled:opacity-50"
            >
              <ShoppingCart className="h-3.5 w-3.5" />
              {stock > 0 ? 'Add to Cart' : 'Unavailable'}
            </button>
          </div>
        </div>
      </div>
    </article>
  );
}
