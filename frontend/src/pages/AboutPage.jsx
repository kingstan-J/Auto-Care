import { Award, CheckCircle2, ClipboardCheck, ShieldCheck, Wrench } from 'lucide-react';
import { Link } from 'react-router-dom';
import SectionHeader from '../components/SectionHeader';
import { workshopConfig } from '../config/workshopConfig';
import { WORKSHOP_MEDIA } from '../data/devPreviewData';

const pillars = [
  {
    icon: Wrench,
    title: 'Single Managed Workshop',
    description:
      'All operations run inside one dedicated facility led by a single workshop administrator who assigns and verifies every repair job.',
  },
  {
    icon: Award,
    title: 'Specialist Mechanics',
    description:
      'Dedicated specialists handle powertrain diagnostics, TIG/MIG welding, spray booth refinishing, wheel/body alignment, and automotive AC.',
  },
  {
    icon: ShieldCheck,
    title: 'Direct Workshop Spare Parts',
    description:
      'Spare parts are stocked and sold solely by AutoCare to ensure genuine fitment and traceable quality.',
  },
  {
    icon: ClipboardCheck,
    title: 'Inspections & Customer Car Marketplace',
    description:
      'Registered customers can list their personal used vehicles for sale and buyers can request formal pre-purchase inspections.',
  },
];

export default function AboutPage() {
  return (
    <div className="bg-slate-50">
      <section className="bg-[#0A1128] py-16 text-white sm:py-20">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <p className="text-xs font-bold tracking-[0.18em] text-orange-400 uppercase">
            About Us
          </p>
          <h1 className="mt-3 max-w-3xl text-3xl font-extrabold tracking-tight sm:text-5xl">
            Modern Workshop Discipline Meets Transparent Automotive Marketplace
          </h1>
          <p className="mt-4 max-w-2xl text-sm leading-relaxed text-slate-300 sm:text-base">
            {workshopConfig.legalTitle} is engineered around clear accountability—connecting
            vehicle owners directly with our workshop administrator and specialist mechanics.
          </p>
        </div>
      </section>

      <section className="mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:px-8">
        <div className="grid items-center gap-10 lg:grid-cols-2">
          <img
            src={WORKSHOP_MEDIA.serviceAlignment}
            alt="AutoCare alignment and inspection bay"
            className="h-80 w-full rounded-2xl object-cover shadow-lg sm:h-96"
          />
          <div>
            <SectionHeader
              eyebrow="How We Operate"
              title="One Workshop. Zero Subcontractor Confusion."
              description="Every repair booking generates a structured job card overseen by our administrator. Individual tasks are delegated to specialist mechanics while customers follow progress transparently."
            />
            <ul className="mt-6 space-y-3 text-sm text-slate-700">
              <li className="flex items-start gap-2.5">
                <CheckCircle2 className="mt-0.5 h-5 w-5 shrink-0 text-orange-500" />
                <span>Seven specialized service bays under one roof.</span>
              </li>
              <li className="flex items-start gap-2.5">
                <CheckCircle2 className="mt-0.5 h-5 w-5 shrink-0 text-orange-500" />
                <span>Workshop-exclusive spare parts catalog with verified stock.</span>
              </li>
              <li className="flex items-start gap-2.5">
                <CheckCircle2 className="mt-0.5 h-5 w-5 shrink-0 text-orange-500" />
                <span>Registered customer used-car listings with inspection support.</span>
              </li>
            </ul>
          </div>
        </div>

        <div className="mt-16 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
          {pillars.map((pillar) => {
            const Icon = pillar.icon;
            return (
              <div
                key={pillar.title}
                className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm"
              >
                <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-orange-500/10 text-orange-600">
                  <Icon className="h-5 w-5" />
                </div>
                <h2 className="mt-4 text-base font-bold text-slate-900">{pillar.title}</h2>
                <p className="mt-2 text-sm leading-relaxed text-slate-600">
                  {pillar.description}
                </p>
              </div>
            );
          })}
        </div>

        <div className="mt-16 flex flex-col items-start justify-between gap-6 rounded-2xl bg-[#0A1128] p-8 text-white sm:flex-row sm:items-center">
          <div>
            <h2 className="text-2xl font-bold">Ready to Service Your Vehicle?</h2>
            <p className="mt-1 text-sm text-slate-300">
              Schedule a bay appointment or explore our 7 specialized service categories.
            </p>
          </div>
          <div className="flex flex-wrap gap-3">
            <Link
              to="/book-service"
              className="rounded-xl bg-orange-500 px-5 py-3 text-sm font-bold text-white transition hover:bg-orange-600"
            >
              Book a Service
            </Link>
            <Link
              to="/services"
              className="rounded-xl border border-white/20 px-5 py-3 text-sm font-semibold text-white transition hover:bg-white/10"
            >
              Browse Services
            </Link>
          </div>
        </div>
      </section>
    </div>
  );
}
