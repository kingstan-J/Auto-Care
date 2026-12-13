import { Mail, MapPin, Phone, Wrench } from 'lucide-react';
import { Link } from 'react-router-dom';
import { workshopConfig } from '../config/workshopConfig';

const CURRENT_YEAR = new Date().getFullYear();

export default function Footer() {
  return (
    <footer className="border-t border-white/10 bg-[#060B19] text-slate-300">
      <div className="mx-auto max-w-7xl px-4 py-14 sm:px-6 lg:px-8">
        <div className="grid gap-10 md:grid-cols-2 lg:grid-cols-4">
          {/* Brand */}
          <div>
            <Link to="/" className="flex items-center gap-2.5 text-xl font-extrabold text-white">
              <span className="flex h-9 w-9 items-center justify-center rounded-lg bg-orange-500 text-white">
                <Wrench className="h-5 w-5" />
              </span>
              <span>{workshopConfig.name}</span>
            </Link>
            <p className="mt-4 text-sm leading-relaxed text-slate-400">
              {workshopConfig.tagline}
            </p>
            <div className="mt-5 flex flex-wrap gap-2">
              {workshopConfig.social.map((item) => (
                <a
                  key={item.label}
                  href={item.href}
                  aria-label={item.label}
                  className="rounded-lg border border-white/10 bg-white/5 px-3 py-1.5 text-xs font-medium text-slate-300 transition hover:border-orange-500 hover:text-orange-400"
                >
                  {item.label}
                </a>
              ))}
            </div>
          </div>

          {/* Quick Links */}
          <div>
            <h3 className="text-sm font-bold tracking-wider text-white uppercase">
              Workshop &amp; Services
            </h3>
            <ul className="mt-4 space-y-2.5 text-sm">
              <li>
                <Link to="/services" className="transition hover:text-orange-400">
                  All Service Categories
                </Link>
              </li>
              <li>
                <Link to="/book-service" className="transition hover:text-orange-400">
                  Book a Service
                </Link>
              </li>
              <li>
                <Link to="/about" className="transition hover:text-orange-400">
                  About Workshop
                </Link>
              </li>
              <li>
                <Link to="/reviews" className="transition hover:text-orange-400">
                  Customer Reviews
                </Link>
              </li>
              <li>
                <Link to="/knowledge-hub" className="transition hover:text-orange-400">
                  Knowledge Hub
                </Link>
              </li>
            </ul>
          </div>

          {/* Marketplace */}
          <div>
            <h3 className="text-sm font-bold tracking-wider text-white uppercase">
              Marketplace
            </h3>
            <ul className="mt-4 space-y-2.5 text-sm">
              <li>
                <Link to="/spare-parts" className="transition hover:text-orange-400">
                  Workshop Spare Parts
                </Link>
              </li>
              <li>
                <Link to="/used-cars" className="transition hover:text-orange-400">
                  Buy Used Cars
                </Link>
              </li>
              <li>
                <Link to="/sell-car" className="transition hover:text-orange-400">
                  Sell Your Used Car
                </Link>
              </li>
              <li>
                <Link to="/cart" className="transition hover:text-orange-400">
                  Shopping Cart
                </Link>
              </li>
            </ul>
          </div>

          {/* Contact */}
          <div>
            <h3 className="text-sm font-bold tracking-wider text-white uppercase">
              Workshop Contact
            </h3>
            <ul className="mt-4 space-y-3 text-sm text-slate-400">
              <li className="flex items-start gap-2.5">
                <MapPin className="mt-0.5 h-4 w-4 shrink-0 text-orange-500" />
                <span>
                  {workshopConfig.contact.addressLine1}, {workshopConfig.contact.cityRegion}
                </span>
              </li>
              <li className="flex items-center gap-2.5">
                <Phone className="h-4 w-4 shrink-0 text-orange-500" />
                <span>{workshopConfig.contact.phone}</span>
              </li>
              <li className="flex items-center gap-2.5">
                <Mail className="h-4 w-4 shrink-0 text-orange-500" />
                <span>{workshopConfig.contact.email}</span>
              </li>
            </ul>
            {workshopConfig.isPlaceholderDetails && (
              <p className="mt-3 text-xs text-slate-500">
                * Configurable placeholder workshop details.
              </p>
            )}
          </div>
        </div>

        <div className="mt-12 flex flex-col items-center justify-between gap-4 border-t border-white/10 pt-8 text-xs text-slate-500 sm:flex-row">
          <p>
            &copy; {CURRENT_YEAR} {workshopConfig.legalTitle}. All rights reserved.
          </p>
          <div className="flex gap-5">
            <Link to="/contact" className="hover:text-slate-300">
              Contact Us
            </Link>
            <Link to="/login" className="hover:text-slate-300">
              Customer Login
            </Link>
          </div>
        </div>
      </div>
    </footer>
  );
}
