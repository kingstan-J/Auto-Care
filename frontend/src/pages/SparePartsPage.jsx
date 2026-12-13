import { useCallback, useEffect, useState } from 'react';
import { Car, Filter, Search, ShieldCheck, X } from 'lucide-react';
import ProductCard from '../components/ProductCard';
import { EmptyState, ErrorState, LoadingState } from '../components/StateFeedback';
import { useAuth } from '../hooks/useAuth';
import {
  addWishlistItem,
  fetchMyWishlist,
  fetchSparePartCategories,
  fetchSpareParts,
  removeWishlistItem,
} from '../services/partsService';
import { fetchMyVehicles } from '../services/workshopService';

export default function SparePartsPage() {
  const { user, isAuthenticated } = useAuth();
  const isCustomer = isAuthenticated && user?.role === 'CUSTOMER';

  const [categories, setCategories] = useState(['All']);
  const [myVehicles, setMyVehicles] = useState([]);
  const [wishlistIds, setWishlistIds] = useState(new Set());

  const [filters, setFilters] = useState({
    search: '',
    category: 'All',
    brand: '',
    model: '',
    year: '',
    fuelType: '',
    inStockOnly: false,
    sort: 'newest',
  });

  const [state, setState] = useState({
    items: [],
    loading: true,
    error: null,
  });

  const loadCatalog = useCallback(async (activeFilters) => {
    setState((prev) => ({ ...prev, loading: true, error: null }));
    const res = await fetchSpareParts(activeFilters);
    setState({
      items: res.items,
      loading: false,
      error: res.error,
    });
  }, []);

  useEffect(() => {
    let active = true;
    fetchSparePartCategories()
      .then((cats) => {
        if (active && cats.length > 0) {
          setCategories(['All', ...cats]);
        }
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    let active = true;
    fetchSpareParts(filters).then((res) => {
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
    Promise.all([fetchMyVehicles(), fetchMyWishlist()])
      .then(([vehRes, wishItems]) => {
        if (!active) return;
        setMyVehicles(Array.isArray(vehRes?.data) ? vehRes.data : []);
        setWishlistIds(new Set(wishItems.map((w) => w.id)));
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [isCustomer]);

  const handleToggleWishlist = async (product) => {
    if (!isCustomer) return;
    try {
      const updated = wishlistIds.has(product.id)
        ? await removeWishlistItem(product.id)
        : await addWishlistItem(product.id);
      setWishlistIds(new Set(updated.map((w) => w.id)));
    } catch {
      // ignore
    }
  };

  const applyRegisteredVehicle = (vehicleId) => {
    const v = myVehicles.find((item) => item.id === vehicleId);
    if (!v) return;
    setFilters((prev) => ({
      ...prev,
      brand: v.brand || '',
      model: v.model || '',
      year: v.manufacturingYear ? String(v.manufacturingYear) : '',
      fuelType: v.fuelType || '',
    }));
  };

  const resetFilters = () => {
    setFilters({
      search: '',
      category: 'All',
      brand: '',
      model: '',
      year: '',
      fuelType: '',
      inStockOnly: false,
      sort: 'newest',
    });
  };

  const hasVehicleCompatibilityActive = Boolean(
    filters.brand.trim() ||
      filters.model.trim() ||
      filters.year.trim() ||
      filters.fuelType.trim(),
  );

  return (
    <div className="bg-slate-50">
      <section className="bg-[#0A1128] py-14 text-white">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <span className="inline-flex items-center gap-1.5 rounded-full bg-orange-500/20 px-3 py-1 text-xs font-bold text-orange-400">
            <ShieldCheck className="h-3.5 w-3.5" />
            Sold Exclusively by AutoCare Workshop — No Third-Party Sellers
          </span>
          <h1 className="mt-3 text-3xl font-extrabold sm:text-4xl">Spare Parts Store</h1>
          <p className="mt-3 max-w-2xl text-sm text-slate-300 sm:text-base">
            Genuine OEM-spec parts stocked directly in our workshop inventory. Filter by verified
            vehicle fitment for workshop pickup or delivery.
          </p>
        </div>
      </section>

      <section className="mx-auto max-w-7xl space-y-6 px-4 py-10 sm:px-6 lg:px-8">
        {/* Search & Sorting Bar */}
        <div className="flex flex-col gap-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm lg:flex-row lg:items-center lg:justify-between">
          <div className="relative flex-1">
            <Search className="pointer-events-none absolute top-1/2 left-3.5 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              type="search"
              value={filters.search}
              onChange={(e) => setFilters((p) => ({ ...p, search: e.target.value }))}
              placeholder="Search part name, SKU, or specification..."
              className="w-full rounded-xl border border-slate-300 bg-white py-2.5 pr-4 pl-10 text-sm text-slate-900 focus:border-orange-500 focus:outline-none"
            />
          </div>

          <div className="flex flex-wrap items-center gap-3">
            <label className="inline-flex cursor-pointer items-center gap-2 text-xs font-semibold text-slate-700">
              <input
                type="checkbox"
                checked={filters.inStockOnly}
                onChange={(e) => setFilters((p) => ({ ...p, inStockOnly: e.target.checked }))}
                className="h-4 w-4 accent-orange-500"
              />
              In Stock Only
            </label>

            <select
              aria-label="Sort products"
              value={filters.sort}
              onChange={(e) => setFilters((p) => ({ ...p, sort: e.target.value }))}
              className="rounded-xl border border-slate-300 bg-white px-3 py-2 text-xs font-semibold text-slate-800"
            >
              <option value="newest">Sort: Newest</option>
              <option value="price_asc">Price: Low to High</option>
              <option value="price_desc">Price: High to Low</option>
              <option value="name_asc">Name: A–Z</option>
            </select>
          </div>
        </div>

        {/* Category Pills */}
        <div className="flex flex-wrap gap-2">
          {categories.map((cat) => (
            <button
              key={cat}
              type="button"
              onClick={() => setFilters((p) => ({ ...p, category: cat }))}
              className={`rounded-xl px-3.5 py-2 text-xs font-semibold transition ${
                filters.category === cat
                  ? 'bg-[#0A1128] text-white shadow-sm'
                  : 'border border-slate-200 bg-white text-slate-700 hover:border-orange-400'
              }`}
            >
              {cat}
            </button>
          ))}
        </div>

        {/* Verified Vehicle Compatibility Filter */}
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2">
              <Car className="h-5 w-5 text-orange-500" />
              <div>
                <h2 className="text-sm font-extrabold text-slate-900">
                  Vehicle Compatibility Filter (Verified Fitment Only)
                </h2>
                <p className="text-xs text-slate-500">
                  Only displays spare parts with verified compatibility records matching your vehicle.
                </p>
              </div>
            </div>

            {isCustomer && myVehicles.length > 0 && (
              <select
                defaultValue=""
                onChange={(e) => applyRegisteredVehicle(e.target.value)}
                className="rounded-xl border border-orange-300 bg-orange-50 px-3 py-1.5 text-xs font-bold text-orange-900"
              >
                <option value="">Quick-fill from My Garage...</option>
                {myVehicles.map((v) => (
                  <option key={v.id} value={v.id}>
                    {v.manufacturingYear} {v.brand} {v.model} ({v.fuelType})
                  </option>
                ))}
              </select>
            )}
          </div>

          <div className="mt-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
            <input
              type="text"
              placeholder="Brand (e.g. Honda)"
              value={filters.brand}
              onChange={(e) => setFilters((p) => ({ ...p, brand: e.target.value }))}
              className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
            />
            <input
              type="text"
              placeholder="Model (e.g. Civic)"
              value={filters.model}
              onChange={(e) => setFilters((p) => ({ ...p, model: e.target.value }))}
              className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
            />
            <input
              type="number"
              min="1950"
              max="2035"
              placeholder="Year (e.g. 2022)"
              value={filters.year}
              onChange={(e) => setFilters((p) => ({ ...p, year: e.target.value }))}
              className="rounded-xl border border-slate-300 px-3 py-2 text-xs"
            />
            <select
              value={filters.fuelType}
              onChange={(e) => setFilters((p) => ({ ...p, fuelType: e.target.value }))}
              className="rounded-xl border border-slate-300 bg-white px-3 py-2 text-xs"
            >
              <option value="">All Fuel Types</option>
              <option value="Petrol">Petrol</option>
              <option value="Diesel">Diesel</option>
              <option value="Hybrid">Hybrid</option>
              <option value="Electric">Electric</option>
            </select>
            <button
              type="button"
              onClick={resetFilters}
              className="inline-flex items-center justify-center gap-1 rounded-xl border border-slate-300 bg-slate-50 px-3 py-2 text-xs font-bold text-slate-700 hover:bg-slate-100"
            >
              <X className="h-3.5 w-3.5" /> Reset Filters
            </button>
          </div>

          {hasVehicleCompatibilityActive && (
            <p className="mt-3 flex items-center gap-1.5 text-xs font-semibold text-orange-700">
              <Filter className="h-3.5 w-3.5" />
              Showing strictly verified compatible parts for{' '}
              {[filters.year, filters.brand, filters.model, filters.fuelType].filter(Boolean).join(' ')}
            </p>
          )}
        </div>

        {/* Product Grid */}
        {state.loading ? (
          <LoadingState message="Loading workshop spare parts inventory..." />
        ) : state.error ? (
          <ErrorState message={state.error} onRetry={() => loadCatalog(filters)} />
        ) : state.items.length === 0 ? (
          <EmptyState
            title="No Matching Spare Parts Found"
            description="No verified spare parts match your current search, category, or vehicle compatibility criteria."
            action={
              <button
                type="button"
                onClick={resetFilters}
                className="rounded-xl bg-[#0A1128] px-5 py-2.5 text-sm font-semibold text-white hover:bg-orange-500"
              >
                Show All Workshop Parts
              </button>
            }
          />
        ) : (
          <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
            {state.items.map((part) => (
              <ProductCard
                key={part.id}
                product={part}
                wishlisted={wishlistIds.has(part.id)}
                onToggleWishlist={isCustomer ? handleToggleWishlist : null}
              />
            ))}
          </div>
        )}
      </section>
    </div>
  );
}
