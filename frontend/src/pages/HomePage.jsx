import { useEffect, useState } from 'react';
import {
  ArrowRight,
  CalendarCheck,
  Car,
  CheckCircle2,
  ClipboardCheck,
  Clock,
  Mail,
  MapPin,
  MessageSquareQuote,
  Phone,
  ShieldCheck,
  Users,
  Wrench,
} from 'lucide-react';
import { Link } from 'react-router-dom';
import PreviewCatalogBanner from '../components/PreviewCatalogBanner';
import ProductCard from '../components/ProductCard';
import SectionHeader from '../components/SectionHeader';
import ServiceCategoryCard from '../components/ServiceCategoryCard';
import { EmptyState, LoadingState } from '../components/StateFeedback';
import UsedCarCard from '../components/UsedCarCard';
import WorkshopMapPanel from '../components/WorkshopMapPanel';
import { workshopConfig } from '../config/workshopConfig';
import { WORKSHOP_MEDIA } from '../data/devPreviewData';
import { fetchSpareParts } from '../services/partsService';
import { fetchVerifiedReviews } from '../services/reviewService';
import { fetchServiceCategories } from '../services/serviceCatalogService';
import { fetchUsedCars } from '../services/usedCarService';

const whyChooseItems = [
  {
    icon: Users,
    title: 'Specialist Mechanic Teams',
    description:
      'Every repair task is assigned by our workshop administrator to the specialist mechanic best qualified for your vehicle system.',
  },
  {
    icon: ShieldCheck,
    title: 'Workshop-Verified Spare Parts',
    description:
      'All replacement parts are sourced directly from our own workshop inventory—never unverified third-party sellers.',
  },
  {
    icon: ClipboardCheck,
    title: 'Live Repair Progress Tracking',
    description:
      'Follow job card milestones from initial inspection and teardown to quality testing and final handover.',
  },
  {
    icon: Car,
    title: 'Pre-Purchase Inspections & Marketplace',
    description:
      'Buy customer-listed used cars with confidence or request a dedicated workshop inspection before purchasing.',
  },
];

const workflowSteps = [
  {
    step: '01',
    title: 'Book Online',
    description: 'Select a service category, pick a preferred bay date, and describe your vehicle symptoms.',
  },
  {
    step: '02',
    title: 'Admin Task Assignment',
    description: 'Our workshop administrator opens a job card and assigns individual tasks to specialist mechanics.',
  },
  {
    step: '03',
    title: 'Precision Service & Tracking',
    description: 'Track live repair status, inspection notes, and approved parts as work progresses in the bay.',
  },
  {
    step: '04',
    title: 'Quality Check & Handover',
    description: 'Final diagnostic verification, itemized digital invoice, and road-ready vehicle handover.',
  },
];

export default function HomePage() {
  const [servicesState, setServicesState] = useState({ items: [], source: 'api', loading: true });
  const [partsState, setPartsState] = useState({ items: [], source: 'api', loading: true });
  const [carsState, setCarsState] = useState({ items: [], source: 'api', loading: true });
  const [reviewsState, setReviewsState] = useState({ items: [], loading: true, unavailable: false });

  useEffect(() => {
    let active = true;

    fetchServiceCategories().then((res) => {
      if (active) setServicesState({ items: res.items, source: res.source, loading: false });
    });

    fetchSpareParts().then((res) => {
      if (active) setPartsState({ items: res.items.slice(0, 4), source: res.source, loading: false });
    });

    fetchUsedCars().then((res) => {
      if (active) setCarsState({ items: res.items.slice(0, 3), source: res.source, loading: false });
    });

    fetchVerifiedReviews()
      .then((res) => {
        if (!active) return;
        const list = Array.isArray(res?.data) ? res.data : [];
        setReviewsState({ items: list.slice(0, 3), loading: false, unavailable: false });
      })
      .catch(() => {
        if (!active) return;
        setReviewsState({ items: [], loading: false, unavailable: true });
      });

    return () => {
      active = false;
    };
  }, []);

  const hasPreviewCatalog =
    servicesState.source === 'preview' ||
    partsState.source === 'preview' ||
    carsState.source === 'preview';

  return (
    <div className="bg-slate-50">
      {/* 1. Hero Section */}
      <section className="relative overflow-hidden bg-[#060B19] text-white">
        <div className="absolute inset-0">
          <img
            src={WORKSHOP_MEDIA.heroWorkshop}
            alt={`${workshopConfig.name} workshop bay`}
            className="h-full w-full object-cover opacity-45"
          />
          <div className="absolute inset-0 bg-gradient-to-r from-[#060B19] via-[#0A1128]/90 to-[#0A1128]/55" />
        </div>

        <div className="relative mx-auto max-w-7xl px-4 py-20 sm:px-6 sm:py-28 lg:px-8 lg:py-32">
          <div className="max-w-2xl animate-fade-in-up">
            <span className="inline-flex items-center gap-2 rounded-full border border-orange-500/40 bg-orange-500/15 px-3.5 py-1.5 text-xs font-bold tracking-wider text-orange-400 uppercase">
              <Wrench className="h-3.5 w-3.5" />
              Single-Workshop Precision &amp; Marketplace
            </span>

            <h1 className="mt-5 text-4xl font-extrabold tracking-tight text-white sm:text-5xl lg:text-6xl">
              Expert Automotive Care.{' '}
              <span className="text-orange-500">Engineered for Trust.</span>
            </h1>

            <p className="mt-5 text-base leading-relaxed text-slate-300 sm:text-lg">
              {workshopConfig.name} brings specialist mechanical repairs, body &amp; wheel
              alignment, genuine workshop spare parts, and customer-listed used vehicles
              together under one managed service roof.
            </p>

            <div className="mt-8 flex flex-wrap gap-4">
              <Link
                to="/book-service"
                className="inline-flex items-center gap-2 rounded-xl bg-orange-500 px-6 py-3.5 text-sm font-bold text-white shadow-lg shadow-orange-500/25 transition hover:bg-orange-600"
              >
                <CalendarCheck className="h-4 w-4" />
                Book a Service
              </Link>
              <Link
                to="/services"
                className="inline-flex items-center gap-2 rounded-xl border border-white/25 bg-white/10 px-6 py-3.5 text-sm font-semibold text-white backdrop-blur-sm transition hover:bg-white/20"
              >
                Explore Services
                <ArrowRight className="h-4 w-4" />
              </Link>
            </div>

            <div className="mt-10 grid grid-cols-2 gap-4 border-t border-white/15 pt-8 sm:grid-cols-3">
              <div>
                <p className="text-xl font-extrabold text-white">7 Core Bays</p>
                <p className="text-xs text-slate-400">Mechanical, Paint, Alignment &amp; AC</p>
              </div>
              <div>
                <p className="text-xl font-extrabold text-white">100% Workshop Parts</p>
                <p className="text-xs text-slate-400">Direct OEM-spec spare parts inventory</p>
              </div>
              <div className="col-span-2 sm:col-span-1">
                <p className="text-xl font-extrabold text-white">Live Job Tracking</p>
                <p className="text-xs text-slate-400">Transparent mechanic progress</p>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* 2. Workshop Introduction */}
      <section className="mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:px-8 lg:py-20">
        <div className="grid items-center gap-10 lg:grid-cols-2">
          <div className="relative overflow-hidden rounded-2xl bg-[#0A1128] shadow-xl">
            <img
              src={WORKSHOP_MEDIA.serviceEngine}
              alt="Specialist mechanic inspecting engine diagnostics"
              className="h-80 w-full object-cover sm:h-96"
            />
            <div className="absolute right-4 bottom-4 left-4 rounded-xl bg-[#0A1128]/90 p-4 text-white backdrop-blur-sm">
              <p className="text-xs font-bold tracking-wider text-orange-400 uppercase">
                Managed Workshop Workflow
              </p>
              <p className="mt-1 text-sm text-slate-200">
                One dedicated administrator coordinates specialist mechanics across every bay
                for consistent turnaround and accountability.
              </p>
            </div>
          </div>

          <div>
            <SectionHeader
              eyebrow="About The Workshop"
              title={`Built Around Accountability at ${workshopConfig.name}`}
              description="Unlike fragmented multi-vendor directories, AutoCare powers a single dedicated automobile workshop. Every service booking, spare part, and vehicle inspection is backed by our on-site team."
            />

            <ul className="mt-6 space-y-3 text-sm text-slate-700">
              <li className="flex items-start gap-3">
                <CheckCircle2 className="mt-0.5 h-5 w-5 shrink-0 text-orange-500" />
                <span>
                  Individual repair tasks are assigned by the workshop admin directly to
                  certified specialist mechanics.
                </span>
              </li>
              <li className="flex items-start gap-3">
                <CheckCircle2 className="mt-0.5 h-5 w-5 shrink-0 text-orange-500" />
                <span>
                  Spare parts are stocked and sold exclusively by the workshop for guaranteed
                  compatibility and quality.
                </span>
              </li>
              <li className="flex items-start gap-3">
                <CheckCircle2 className="mt-0.5 h-5 w-5 shrink-0 text-orange-500" />
                <span>
                  Registered customers can list their used cars for sale and request formal
                  pre-purchase vehicle inspections.
                </span>
              </li>
            </ul>

            <div className="mt-7 flex flex-wrap gap-3">
              <Link
                to="/about"
                className="rounded-xl bg-[#0A1128] px-5 py-3 text-sm font-semibold text-white transition hover:bg-[#111C3D]"
              >
                Learn About Our Workshop
              </Link>
              <Link
                to="/contact"
                className="rounded-xl border border-slate-300 bg-white px-5 py-3 text-sm font-semibold text-slate-800 transition hover:border-orange-400 hover:text-orange-600"
              >
                Contact Our Team
              </Link>
            </div>
          </div>
        </div>
      </section>

      {/* Preview mode notice (shown only if catalog endpoints are not yet live) */}
      {hasPreviewCatalog && (
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <PreviewCatalogBanner source="preview" label="services, spare parts, and used car listings" />
        </div>
      )}

      {/* 3. Main Service Categories */}
      <section className="mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:px-8">
        <SectionHeader
          eyebrow="Workshop Capabilities"
          title="Complete Automotive Service Categories"
          description="Seven specialized bays equipped for mechanical diagnostics, detailing, fabrication, painting, body geometry, wheel alignment, and electrical/AC care."
          action={
            <Link
              to="/services"
              className="inline-flex items-center gap-1.5 text-sm font-bold text-orange-600 hover:text-orange-700"
            >
              View All 7 Categories
              <ArrowRight className="h-4 w-4" />
            </Link>
          }
        />

        <div className="mt-10">
          {servicesState.loading ? (
            <LoadingState message="Loading workshop service categories..." />
          ) : (
            <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
              {servicesState.items.map((category) => (
                <ServiceCategoryCard key={category.id} category={category} />
              ))}
            </div>
          )}
        </div>
      </section>

      {/* 4. Featured Spare Parts */}
      <section className="border-y border-slate-200 bg-white py-16 lg:py-20">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <SectionHeader
            eyebrow="Official Workshop Inventory"
            title="Featured Genuine Spare Parts"
            description="Every spare part in our store is stocked, inspected, and sold exclusively by the AutoCare workshop."
            action={
              <Link
                to="/spare-parts"
                className="inline-flex items-center gap-1.5 rounded-xl bg-[#0A1128] px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-orange-500"
              >
                Browse Parts Store
                <ArrowRight className="h-4 w-4" />
              </Link>
            }
          />

          <div className="mt-10">
            {partsState.loading ? (
              <LoadingState message="Loading spare parts..." />
            ) : (
              <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
                {partsState.items.map((part) => (
                  <ProductCard key={part.id} product={part} source={partsState.source} />
                ))}
              </div>
            )}
          </div>
        </div>
      </section>

      {/* 5. Used Cars Marketplace Preview */}
      <section className="mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:px-8 lg:py-20">
        <SectionHeader
          eyebrow="Customer Marketplace"
          title="Used Cars Listed by Registered Owners"
          description="Browse pre-owned vehicles listed directly by registered customers, with optional workshop pre-purchase inspections."
          action={
            <div className="flex flex-wrap gap-3">
              <Link
                to="/sell-car"
                className="rounded-xl border border-orange-500 px-4 py-2.5 text-sm font-semibold text-orange-600 transition hover:bg-orange-50"
              >
                Sell Your Car
              </Link>
              <Link
                to="/used-cars"
                className="inline-flex items-center gap-1.5 rounded-xl bg-[#0A1128] px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-orange-500"
              >
                View All Cars
                <ArrowRight className="h-4 w-4" />
              </Link>
            </div>
          }
        />

        <div className="mt-10">
          {carsState.loading ? (
            <LoadingState message="Loading used car listings..." />
          ) : (
            <div className="grid gap-6 md:grid-cols-3">
              {carsState.items.map((car) => (
                <UsedCarCard key={car.id} car={car} />
              ))}
            </div>
          )}
        </div>
      </section>

      {/* 6. Why Choose AutoCare & How Our Service Works */}
      <section className="bg-[#0A1128] py-16 text-white lg:py-20">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="max-w-2xl">
            <p className="text-xs font-bold tracking-[0.18em] text-orange-400 uppercase">
              Why Choose {workshopConfig.name}
            </p>
            <h2 className="mt-2 text-2xl font-bold tracking-tight text-white sm:text-3xl">
              Structured Workshop Operations Without Guesswork
            </h2>
          </div>

          <div className="mt-10 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
            {whyChooseItems.map((item) => {
              const Icon = item.icon;
              return (
                <div
                  key={item.title}
                  className="rounded-2xl border border-white/10 bg-[#111C3D] p-6 transition hover:border-orange-500/60"
                >
                  <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-orange-500/20 text-orange-400">
                    <Icon className="h-5 w-5" />
                  </div>
                  <h3 className="mt-4 text-base font-bold text-white">{item.title}</h3>
                  <p className="mt-2 text-sm leading-relaxed text-slate-300">
                    {item.description}
                  </p>
                </div>
              );
            })}
          </div>

          {/* How Our Service Works */}
          <div className="mt-16 border-t border-white/10 pt-14">
            <div className="max-w-2xl">
              <p className="text-xs font-bold tracking-[0.18em] text-orange-400 uppercase">
                How Our Service Works
              </p>
              <h2 className="mt-2 text-2xl font-bold text-white sm:text-3xl">
                Four Clear Steps From Booking to Road-Ready
              </h2>
            </div>

            <div className="mt-10 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
              {workflowSteps.map((step) => (
                <div
                  key={step.step}
                  className="relative rounded-2xl border border-white/10 bg-white/5 p-6"
                >
                  <span className="text-3xl font-extrabold text-orange-500">{step.step}</span>
                  <h3 className="mt-3 text-base font-bold text-white">{step.title}</h3>
                  <p className="mt-2 text-sm leading-relaxed text-slate-300">
                    {step.description}
                  </p>
                </div>
              ))}
            </div>
          </div>
        </div>
      </section>

      {/* 7. Customer Testimonials (Live API Only — Never Hardcoded) */}
      <section className="mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:px-8">
        <SectionHeader
          eyebrow="Verified Feedback"
          title="Customer Reviews"
          description="Reviews are published exclusively from verified completed workshop services and orders."
          action={
            <Link
              to="/reviews"
              className="inline-flex items-center gap-1.5 text-sm font-bold text-orange-600 hover:text-orange-700"
            >
              View Reviews Page
              <ArrowRight className="h-4 w-4" />
            </Link>
          }
        />

        <div className="mt-8">
          {reviewsState.loading ? (
            <LoadingState message="Checking for verified customer reviews..." />
          ) : reviewsState.items.length > 0 ? (
            <div className="grid gap-6 md:grid-cols-3">
              {reviewsState.items.map((review) => (
                <div
                  key={review.id}
                  className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm"
                >
                  <MessageSquareQuote className="h-6 w-6 text-orange-500" />
                  <p className="mt-3 text-sm leading-relaxed text-slate-700">
                    {review.comment}
                  </p>
                  <p className="mt-4 text-xs font-bold text-slate-900">
                    {review.customerName} &bull; {review.rating}/5
                  </p>
                </div>
              ))}
            </div>
          ) : (
            <EmptyState
              title="No Verified Customer Reviews Published Yet"
              description={
                reviewsState.unavailable
                  ? 'Customer reviews will load here automatically once the backend review endpoint is connected and customers complete workshop services.'
                  : 'Verified customer reviews appear here once workshop services are completed and rated.'
              }
              action={
                <Link
                  to="/reviews"
                  className="rounded-xl bg-[#0A1128] px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-orange-500"
                >
                  Open Reviews Center
                </Link>
              }
            />
          )}
        </div>
      </section>

      {/* 8. Contact Information & Workshop Location Section */}
      <section className="border-t border-slate-200 bg-white py-16 lg:py-20">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="grid gap-8 lg:grid-cols-2">
            <div className="rounded-2xl border border-slate-200 bg-slate-50 p-8">
              <p className="text-xs font-bold tracking-[0.18em] text-orange-600 uppercase">
                Visit Or Call The Workshop
              </p>
              <h2 className="mt-2 text-2xl font-bold text-slate-900">
                Contact &amp; Workshop Hours
              </h2>
              {workshopConfig.isPlaceholderDetails && (
                <p className="mt-2 rounded-lg bg-orange-50 px-3 py-2 text-xs text-orange-800">
                  {workshopConfig.placeholderNotice}
                </p>
              )}

              <dl className="mt-6 space-y-4 text-sm text-slate-700">
                <div className="flex items-start gap-3">
                  <MapPin className="mt-0.5 h-5 w-5 shrink-0 text-orange-500" />
                  <div>
                    <dt className="font-semibold text-slate-900">Workshop Address</dt>
                    <dd>
                      {workshopConfig.contact.addressLine1},{' '}
                      {workshopConfig.contact.addressLine2},{' '}
                      {workshopConfig.contact.cityRegion}
                    </dd>
                  </div>
                </div>
                <div className="flex items-start gap-3">
                  <Phone className="mt-0.5 h-5 w-5 shrink-0 text-orange-500" />
                  <div>
                    <dt className="font-semibold text-slate-900">Service Desk</dt>
                    <dd>{workshopConfig.contact.phone}</dd>
                  </div>
                </div>
                <div className="flex items-start gap-3">
                  <Mail className="mt-0.5 h-5 w-5 shrink-0 text-orange-500" />
                  <div>
                    <dt className="font-semibold text-slate-900">Email</dt>
                    <dd>{workshopConfig.contact.email}</dd>
                  </div>
                </div>
                <div className="flex items-start gap-3">
                  <Clock className="mt-0.5 h-5 w-5 shrink-0 text-orange-500" />
                  <div>
                    <dt className="font-semibold text-slate-900">Operating Hours</dt>
                    <dd>{workshopConfig.contact.hoursWeekday}</dd>
                    <dd className="text-slate-500">{workshopConfig.contact.hoursWeekend}</dd>
                  </div>
                </div>
              </dl>

              <div className="mt-7 flex flex-wrap gap-3">
                <Link
                  to="/book-service"
                  className="rounded-xl bg-orange-500 px-5 py-3 text-sm font-bold text-white transition hover:bg-orange-600"
                >
                  Schedule Appointment
                </Link>
                <Link
                  to="/contact"
                  className="rounded-xl border border-slate-300 bg-white px-5 py-3 text-sm font-semibold text-slate-800 transition hover:border-orange-400"
                >
                  Send Inquiry
                </Link>
              </div>
            </div>

            {/* Configurable Workshop Location Panel */}
            <WorkshopMapPanel dark showServiceLocations />
          </div>
        </div>
      </section>
    </div>
  );
}
