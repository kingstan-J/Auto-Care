import { useCallback, useEffect, useState } from 'react';
import { PlusCircle, Search, X } from 'lucide-react';
import { Link } from 'react-router-dom';
import { EmptyState, ErrorState, LoadingState } from '../components/StateFeedback';
import UsedCarCard from '../components/UsedCarCard';
import UsedCarPriceEstimatorPanel from '../components/UsedCarPriceEstimatorPanel';
import { useAuth } from '../hooks/useAuth';
import {
  addFavouriteListing,
  fetchFavouriteListings,
  fetchUsedCars,
  removeFavouriteListing,
} from '../services/usedCarService';

export default function UsedCarsPage() {
  const { user, isAuthenticated } = useAuth();
  const isCustomer = isAuthenticated && user?.role === 'CUSTOMER';

  const [favouriteIds, setFavouriteIds] = useState(new Set());
  const [filters, setFilters] = useState({
    search: '',
    minPrice: '',
    maxPrice: '',
    minYear: '',
    fuelType: 'All',
    transmission: 'All',
    maxKm: '',
    location: '',
    sort: 'newest',
  });

  const [state, setState] = useState({
    items: [],
    loading: true,
    error: null,
  });

  const loadCars = useCallback(async (activeFilters) => {
    setState((prev) => ({ ...prev, loading: true, error: null }));
    const res = await fetchUsedCars(activeFilters);
    setState({
      items: res.items,
      loading: false,
      error: res.error,
    });
  }, []);

  useEffect(() => {
    let active = true;
    fetchUsedCars(filters).then((res) => {
      if (!active) return;
      setState({
        items: res.items,
        loading: false,
        error: res.error,
      });
    });
    return () => {
      active = false;
    };
  }, [filters]);

  useEffect(() => {
    let active = true;
    if (!isCustomer) return undefined;
    fetchFavouriteListings()
      .then((items) => {
        if (active) setFavouriteIds(new Set(items.map((c) => c.id)));
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [isCustomer]);

  const handleToggleFavourite = async (car) => {
    if (!isCustomer) return;
    try {
      const updated = favouriteIds.has(car.id)
        ? await removeFavouriteListing(car.id)
        : await addFavouriteListing(car.id);
      setFavouriteIds(new Set(updated.map((c) => c.id)));
    } catch {
      // ignore
    }
  };

  const resetFilters = () => {
    setFilters({
      search: '',
      minPrice: '',
      maxPrice: '',
      minYear: '',
      fuelType: 'All',
      transmission: 'All',
      maxKm: '',
      location: '',
      sort: 'newest',
    });
  };

  return (
    <div className="bg-slate-50">
      <section className="bg-[#0A1128] py-14 text-white">
        <div className="mx-auto flex max-w-7xl flex-col justify-between gap-6 px-4 sm:px-6 lg:flex-row lg:items-end lg:px-8">
          <div>
            <p className="text-xs font-bold tracking-[0.18em] text-orange-400 uppercase">
              Customer-to-Customer Marketplace
            </p>
            <h1 className="mt-2 text-3xl font-extrabold sm:text-4xl">Buy Used Cars</h1>
            <p className="mt-3 max-w-2xl text-sm text-slate-300 sm:text-base">
              Vehicles listed directly by registered owners—AutoCare never takes ownership and
              provides optional, impartial mechanic inspection reports.
            </p>
          </div>
          <Link
            to="/sell-car"
            className="inline-flex shrink-0 items-center gap-2 rounded-xl bg-orange-500 px-5 py-3 text-sm font-bold text-white transition hover:bg-orange-600"
          >
            <PlusCircle className="h-4 w-4" />
            Sell Your Car
          </Link>
        </div>
      </section>

      <section className="mx-auto max-w-7xl space-y-6 px-4 py-10 sm:px-6 lg:px-8">
        {/* Search & Comprehensive Marketplace Filters */}
        <div className="space-y-3 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="flex flex-col gap-3 md:flex-row">
            <div className="relative flex-1">
              <Search className="pointer-events-none absolute top-1/2 left-3.5 h-4 w-4 -translate-y-1/2 text-slate-400" />
              <input
                type="search"
                value={filters.search}
                onChange={(e) => setFilters((p) => ({ ...p, search: e.target.value }))}
                placeholder="Search brand, model, variant, or keyword..."
                className="w-full rounded-xl border border-slate-300 bg-white py-2.5 pr-4 pl-10 text-sm text-slate-900 focus:border-orange-500 focus:outline-none"
              />
            </div>
            <select
              aria-label="Sort used cars"
              value={filters.sort}
              onChange={(e) => setFilters((p) => ({ ...p, sort: e.target.value }))}
              className="rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-xs font-semibold text-slate-800"
            >
              <option value="newest">Sort: Newest Listing</option>
              <option value="price_asc">Price: Low to High</option>
              <option value="price_desc">Price: High to Low</option>
            </select>
          </div>

          <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-7">
            <input
              type="number"
              min="0"
              placeholder="Min Price (₹)"
              value={filters.minPrice}
              onChange={(e) => setFilters((p) => ({ ...p, minPrice: e.target.value }))}
              className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
            />
            <input
              type="number"
              min="0"
              placeholder="Max Price (₹)"
              value={filters.maxPrice}
              onChange={(e) => setFilters((p) => ({ ...p, maxPrice: e.target.value }))}
              className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
            />
            <input
              type="number"
              min="1970"
              placeholder="Min Year"
              value={filters.minYear}
              onChange={(e) => setFilters((p) => ({ ...p, minYear: e.target.value }))}
              className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
            />
            <select
              aria-label="Fuel type"
              value={filters.fuelType}
              onChange={(e) => setFilters((p) => ({ ...p, fuelType: e.target.value }))}
              className="rounded-xl border border-slate-300 bg-white px-3 py-2 text-xs"
            >
              <option value="All">All Fuels</option>
              <option value="Petrol">Petrol</option>
              <option value="Diesel">Diesel</option>
              <option value="Hybrid">Hybrid</option>
              <option value="Electric">Electric</option>
            </select>
            <select
              aria-label="Transmission"
              value={filters.transmission}
              onChange={(e) => setFilters((p) => ({ ...p, transmission: e.target.value }))}
              className="rounded-xl border border-slate-300 bg-white px-3 py-2 text-xs"
            >
              <option value="All">All Transmissions</option>
              <option value="Automatic">Automatic</option>
              <option value="CVT">CVT</option>
              <option value="Manual">Manual</option>
            </select>
            <input
              type="number"
              min="0"
              placeholder="Max km"
              value={filters.maxKm}
              onChange={(e) => setFilters((p) => ({ ...p, maxKm: e.target.value }))}
              className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
            />
            <div className="flex gap-2">
              <input
                type="text"
                placeholder="City / Location"
                value={filters.location}
                onChange={(e) => setFilters((p) => ({ ...p, location: e.target.value }))}
                className="w-full rounded-xl border border-slate-300 px-3 py-2 text-xs"
              />
              <button
                type="button"
                onClick={resetFilters}
                aria-label="Reset filters"
                className="rounded-xl border border-slate-300 bg-slate-50 px-2.5 text-slate-600 hover:bg-slate-100"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
          </div>
        </div>

        {state.loading ? (
          <LoadingState message="Loading customer used car listings..." />
        ) : state.error ? (
          <ErrorState message={state.error} onRetry={() => loadCars(filters)} />
        ) : state.items.length === 0 ? (
          <EmptyState
            title="No Used Car Listings Match Your Filters"
            description="Adjust your price range, year, fuel type, or mileage filters to see available listings."
            action={
              <button
                type="button"
                onClick={resetFilters}
                className="rounded-xl bg-[#0A1128] px-5 py-2.5 text-sm font-semibold text-white"
              >
                Reset All Filters
              </button>
            }
          />
        ) : (
          <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-3">
            {state.items.map((car) => (
              <UsedCarCard
                key={car.id}
                car={car}
                favourited={favouriteIds.has(car.id)}
                onToggleFavourite={isCustomer ? handleToggleFavourite : null}
              />
            ))}
          </div>
        )}

        <UsedCarPriceEstimatorPanel />
      </section>
    </div>
  );
}
