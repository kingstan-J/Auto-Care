import { useEffect, useState } from 'react';
import { ArrowLeft, CalendarCheck, CheckCircle2, Clock } from 'lucide-react';
import { Link, useParams } from 'react-router-dom';
import PreviewCatalogBanner from '../components/PreviewCatalogBanner';
import { ErrorState, LoadingState } from '../components/StateFeedback';
import { fetchServiceCategoryBySlug } from '../services/serviceCatalogService';

export default function ServiceDetailsPage() {
  const { slug } = useParams();
  const [state, setState] = useState({
    loadedSlug: null,
    item: null,
    source: 'api',
    error: null,
  });

  useEffect(() => {
    let active = true;

    fetchServiceCategoryBySlug(slug).then((res) => {
      if (!active) return;
      setState({
        loadedSlug: slug,
        item: res.item,
        source: res.source,
        error: res.error,
      });
    });

    return () => {
      active = false;
    };
  }, [slug]);

  if (state.loadedSlug !== slug) {
    return (
      <div className="mx-auto max-w-5xl px-4 py-12">
        <LoadingState message="Loading service details..." />
      </div>
    );
  }

  if (state.error || !state.item) {
    return (
      <div className="mx-auto max-w-5xl px-4 py-12">
        <ErrorState
          title="Service Category Not Found"
          message={state.error || 'The requested service category could not be found.'}
        />
        <div className="mt-6 text-center">
          <Link to="/services" className="text-sm font-semibold text-orange-600 hover:underline">
            &larr; Back to Services
          </Link>
        </div>
      </div>
    );
  }

  const category = state.item;

  return (
    <div className="bg-slate-50">
      <section className="bg-[#0A1128] py-12 text-white">
        <div className="mx-auto max-w-6xl px-4 sm:px-6 lg:px-8">
          <Link
            to="/services"
            className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-300 transition hover:text-orange-400"
          >
            <ArrowLeft className="h-4 w-4" />
            All Service Categories
          </Link>
          <div className="mt-4 flex flex-col justify-between gap-6 lg:flex-row lg:items-end">
            <div>
              <span className="inline-block rounded-full bg-orange-500/20 px-3 py-1 text-xs font-bold text-orange-400">
                {category.shortTag}
              </span>
              <h1 className="mt-3 text-3xl font-extrabold sm:text-4xl">{category.name}</h1>
              <p className="mt-3 max-w-2xl text-sm text-slate-300 sm:text-base">
                {category.summary}
              </p>
            </div>
            <Link
              to={`/book-service?category=${category.slug}`}
              className="inline-flex shrink-0 items-center gap-2 rounded-xl bg-orange-500 px-6 py-3.5 text-sm font-bold text-white shadow-lg transition hover:bg-orange-600"
            >
              <CalendarCheck className="h-4 w-4" />
              Book This Service
            </Link>
          </div>
        </div>
      </section>

      <section className="mx-auto max-w-6xl space-y-8 px-4 py-12 sm:px-6 lg:px-8">
        <PreviewCatalogBanner source={state.source} label="service category details" />

        <div className="grid gap-8 lg:grid-cols-3">
          <div className="space-y-6 lg:col-span-2">
            <img
              src={category.image}
              alt={category.name}
              className="h-72 w-full rounded-2xl object-cover shadow-md sm:h-88"
            />

            <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
              <h2 className="text-xl font-bold text-slate-900">
                Included Services &amp; Approximate Starting Prices
              </h2>
              <p className="mt-1 text-xs text-slate-500">
                Final quotes are confirmed after workshop diagnostic inspection.
              </p>

              <div className="mt-5 divide-y divide-slate-100">
                {(category.services || []).map((svc) => (
                  <div
                    key={svc.name}
                    className="flex flex-col justify-between gap-2 py-4 sm:flex-row sm:items-center"
                  >
                    <div>
                      <p className="text-sm font-semibold text-slate-900">{svc.name}</p>
                      <p className="mt-0.5 flex items-center gap-1.5 text-xs text-slate-500">
                        <Clock className="h-3.5 w-3.5 text-orange-500" />
                        Estimated duration: {svc.duration}
                      </p>
                    </div>
                    <span className="inline-flex w-fit rounded-lg bg-slate-100 px-3 py-1.5 text-sm font-bold text-[#0A1128]">
                      From ₹{svc.startingPrice}
                    </span>
                  </div>
                ))}
              </div>
            </div>
          </div>

          <aside className="space-y-6">
            <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
              <p className="text-xs font-bold tracking-wider text-orange-600 uppercase">
                Category Overview
              </p>
              <p className="mt-2 text-3xl font-extrabold text-slate-900">
                From ₹{category.startingPrice}
              </p>
              <p className="mt-1 text-xs text-slate-500">
                Typical bay duration: {category.estimatedDuration}
              </p>

              <ul className="mt-6 space-y-3 border-t border-slate-100 pt-5 text-sm text-slate-700">
                {(category.highlights || []).map((point) => (
                  <li key={point} className="flex items-start gap-2.5">
                    <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-orange-500" />
                    <span>{point}</span>
                  </li>
                ))}
              </ul>

              <Link
                to={`/book-service?category=${category.slug}`}
                className="mt-6 block w-full rounded-xl bg-[#0A1128] py-3 text-center text-sm font-bold text-white transition hover:bg-orange-500"
              >
                Schedule Appointment
              </Link>
            </div>
          </aside>
        </div>
      </section>
    </div>
  );
}
