import { ArrowRight, CheckCircle2, Fuel, Gauge, Heart, MapPin, User } from 'lucide-react';
import { Link } from 'react-router-dom';
import heroWorkshopImg from '../assets/images/hero-workshop.jpg';
import { resolveMediaUrl } from '../services/apiClient';

export default function UsedCarCard({
  car,
  favourited = false,
  onToggleFavourite = null,
}) {
  const imageSrc = car.images?.[0]
    ? resolveMediaUrl(car.images[0])
    : car.image
      ? resolveMediaUrl(car.image)
      : heroWorkshopImg;
  const price = Number(car.expectedPrice ?? car.price ?? 0);
  const km = Number(car.kilometresDriven ?? car.mileageKm ?? 0);

  return (
    <article className="group flex flex-col overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm transition-all duration-300 hover:-translate-y-1 hover:border-orange-300 hover:shadow-xl">
      <div className="relative h-52 overflow-hidden bg-slate-900">
        <Link to={`/used-cars/${car.id}`} className="block h-full w-full">
          <img
            src={imageSrc}
            alt={car.title}
            loading="lazy"
            decoding="async"
            className="h-full w-full object-cover transition-transform duration-500 group-hover:scale-105"
          />
        </Link>
        <span className="absolute top-3 left-3 inline-flex items-center gap-1 rounded-full bg-[#0A1128]/90 px-3 py-1 text-xs font-semibold text-orange-400">
          <User className="h-3.5 w-3.5" />
          Seller: {car.sellerFirstName || 'Customer'}
        </span>

        {car.publishedInspection && (
          <span className="absolute bottom-3 left-3 inline-flex items-center gap-1 rounded-full bg-emerald-600/95 px-2.5 py-1 text-[11px] font-bold text-white shadow">
            <CheckCircle2 className="h-3.5 w-3.5" />
            Workshop Inspection Published
          </span>
        )}

        {onToggleFavourite && (
          <button
            type="button"
            onClick={() => onToggleFavourite(car)}
            aria-label={favourited ? 'Remove favourite' : 'Save favourite'}
            className={`absolute top-3 right-3 flex h-8 w-8 items-center justify-center rounded-full shadow transition ${
              favourited
                ? 'bg-orange-500 text-white'
                : 'bg-white/90 text-slate-700 hover:bg-orange-50 hover:text-orange-600'
            }`}
          >
            <Heart className={`h-4 w-4 ${favourited ? 'fill-white' : ''}`} />
          </button>
        )}
      </div>

      <div className="flex flex-1 flex-col p-6">
        <div className="flex items-start justify-between gap-3">
          <Link
            to={`/used-cars/${car.id}`}
            className="text-lg font-bold text-slate-900 transition hover:text-orange-600"
          >
            {car.title}
          </Link>
          <span className="shrink-0 text-lg font-extrabold text-orange-600">
            ₹{price.toLocaleString()}
          </span>
        </div>

        <p className="mt-1 flex items-center gap-1 text-xs font-medium text-slate-500">
          <MapPin className="h-3.5 w-3.5 text-orange-500" />
          {car.location || car.sellerCity || 'Springfield'} &bull;{' '}
          {car.ownershipCount ? `${car.ownershipCount} owner(s)` : 'Customer Listing'}
        </p>

        <p className="mt-2 line-clamp-2 text-sm text-slate-600">
          {car.description || car.summary}
        </p>

        <div className="mt-4 grid grid-cols-2 gap-2 rounded-xl bg-slate-50 p-3 text-xs text-slate-700">
          <span className="flex items-center gap-1.5">
            <Gauge className="h-3.5 w-3.5 text-orange-500" />
            {km.toLocaleString()} km
          </span>
          <span className="flex items-center gap-1.5">
            <Fuel className="h-3.5 w-3.5 text-orange-500" />
            {car.fuelType}
          </span>
        </div>

        <div className="mt-5 flex items-center justify-between border-t border-slate-100 pt-4">
          <span className="text-xs font-medium text-slate-500">{car.transmission}</span>
          <Link
            to={`/used-cars/${car.id}`}
            className="inline-flex items-center gap-1 text-sm font-semibold text-[#0A1128] transition hover:text-orange-600"
          >
            View Details
            <ArrowRight className="h-4 w-4" />
          </Link>
        </div>
      </div>
    </article>
  );
}
