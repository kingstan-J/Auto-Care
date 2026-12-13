import { ArrowRight, Clock } from 'lucide-react';
import { Link } from 'react-router-dom';

export default function ServiceCategoryCard({ category }) {
  return (
    <article className="group flex flex-col overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm transition-all duration-300 hover:-translate-y-1 hover:border-orange-300 hover:shadow-xl">
      <div className="relative h-48 overflow-hidden bg-[#0A1128]">
        <img
          src={category.image}
          alt={category.name}
          className="h-full w-full object-cover transition-transform duration-500 group-hover:scale-105"
        />
        <div className="absolute inset-0 bg-gradient-to-t from-[#0A1128]/80 via-[#0A1128]/20 to-transparent" />
        <span className="absolute top-3 left-3 rounded-full bg-[#0A1128]/85 px-3 py-1 text-xs font-semibold text-orange-400 backdrop-blur-sm">
          {category.shortTag}
        </span>
        <span className="absolute right-3 bottom-3 rounded-lg bg-orange-500 px-2.5 py-1 text-xs font-bold text-white shadow">
          From ₹{category.startingPrice}
        </span>
      </div>

      <div className="flex flex-1 flex-col p-6">
        <h3 className="text-lg font-bold text-slate-900 group-hover:text-orange-600 transition-colors">
          {category.name}
        </h3>
        <p className="mt-2 line-clamp-3 text-sm leading-relaxed text-slate-600">
          {category.summary}
        </p>

        <div className="mt-4 flex items-center gap-2 text-xs font-medium text-slate-500">
          <Clock className="h-3.5 w-3.5 text-orange-500" />
          <span>Est. duration: {category.estimatedDuration}</span>
        </div>

        <div className="mt-5 flex items-center justify-between border-t border-slate-100 pt-4">
          <Link
            to={`/services/${category.slug}`}
            className="inline-flex items-center gap-1.5 text-sm font-semibold text-[#0A1128] transition hover:text-orange-600"
          >
            View Services
            <ArrowRight className="h-4 w-4 transition-transform group-hover:translate-x-0.5" />
          </Link>
          <Link
            to={`/book-service?category=${category.slug}`}
            className="rounded-lg bg-slate-100 px-3 py-1.5 text-xs font-semibold text-slate-800 transition hover:bg-orange-500 hover:text-white"
          >
            Book Now
          </Link>
        </div>
      </div>
    </article>
  );
}
