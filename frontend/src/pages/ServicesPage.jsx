import { useEffect, useState } from 'react';
import { Search } from 'lucide-react';
import { Link } from 'react-router-dom';
import PreviewCatalogBanner from '../components/PreviewCatalogBanner';
import ServiceCategoryCard from '../components/ServiceCategoryCard';
import { EmptyState, ErrorState, LoadingState } from '../components/StateFeedback';
import { fetchServiceCategories } from '../services/serviceCatalogService';

export default function ServicesPage() {
  const [state, setState] = useState({
    items: [],
    source: 'api',
    loading: true,
    error: null,
  });
  const [query, setQuery] = useState('');

  const loadCategories = () => {
    setState((prev) => ({ ...prev, loading: true, error: null }));
    fetchServiceCategories().then((res) => {
      setState({
        items: res.items,
        source: res.source,
        loading: false,
        error: res.error,
      });
    });
  };

  useEffect(() => {
    let active = true;
    fetchServiceCategories().then((res) => {
      if (!active) return;
      setState({
        items: res.items,
        source: res.source,
        loading: false,
        error: res.error,
      });
    });
    return () => {
      active = false;
    };
  }, []);

  const normalizedQuery = query.trim().toLowerCase();
  const filtered = state.items.filter(
    (item) =>
      item.name.toLowerCase().includes(normalizedQuery) ||
      item.summary.toLowerCase().includes(normalizedQuery) ||
      item.shortTag?.toLowerCase().includes(normalizedQuery)
  );

  return (
    <div className="bg-slate-50">
      <section className="bg-[#0A1128] py-14 text-white">
        <div className="mx-auto flex max-w-7xl flex-col justify-between gap-6 px-4 sm:px-6 lg:flex-row lg:items-end lg:px-8">
          <div>
            <p className="text-xs font-bold tracking-[0.18em] text-orange-400 uppercase">
              Workshop Service Catalog
            </p>
            <h1 className="mt-2 text-3xl font-extrabold sm:text-4xl">
              Specialized Automotive Services
            </h1>
            <p className="mt-3 max-w-2xl text-sm text-slate-300 sm:text-base">
              Explore all seven workshop departments—from mechanical diagnostics and paint
              booths to precision body and wheel alignment.
            </p>
          </div>
          <Link
            to="/book-service"
            className="inline-flex shrink-0 items-center justify-center rounded-xl bg-orange-500 px-5 py-3 text-sm font-bold text-white transition hover:bg-orange-600"
          >
            Book an Appointment
          </Link>
        </div>
      </section>

      <section className="mx-auto max-w-7xl space-y-6 px-4 py-12 sm:px-6 lg:px-8">
        <PreviewCatalogBanner source={state.source} label="service categories" />

        <div className="relative max-w-md">
          <Search className="pointer-events-none absolute top-1/2 left-3.5 h-4 w-4 -translate-y-1/2 text-slate-400" />
          <input
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search service categories (e.g. engine, paint, alignment)..."
            className="w-full rounded-xl border border-slate-300 bg-white py-2.5 pr-4 pl-10 text-sm text-slate-900 placeholder:text-slate-400 focus:border-orange-500 focus:ring-2 focus:ring-orange-500/20 focus:outline-none"
          />
        </div>

        {state.loading ? (
          <LoadingState message="Loading workshop service categories..." />
        ) : state.error ? (
          <ErrorState message={state.error} onRetry={loadCategories} />
        ) : filtered.length === 0 ? (
          <EmptyState
            title="No Matching Services Found"
            description="Try clearing your search filter to view all workshop service categories."
            action={
              query ? (
                <button
                  type="button"
                  onClick={() => setQuery('')}
                  className="rounded-xl bg-[#0A1128] px-4 py-2 text-sm font-semibold text-white"
                >
                  Reset Search
                </button>
              ) : null
            }
          />
        ) : (
          <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
            {filtered.map((category) => (
              <ServiceCategoryCard key={category.id} category={category} />
            ))}
          </div>
        )}
      </section>
    </div>
  );
}
