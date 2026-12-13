import { useEffect, useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import {
  Bell,
  ChevronDown,
  LayoutDashboard,
  LogOut,
  Menu,
  ShoppingCart,
  User,
  Wrench,
  X,
} from 'lucide-react';
import { workshopConfig } from '../config/workshopConfig';
import { getDashboardPathForRole } from '../context/authContext';
import { useAuth } from '../hooks/useAuth';
import { useCart } from '../hooks/useCart';
import { fetchMyNotifications } from '../services/workshopService';

const primaryNavLinks = [
  { to: '/', label: 'Home' },
  { to: '/services', label: 'Services' },
  { to: '/spare-parts', label: 'Spare Parts' },
  { to: '/used-cars', label: 'Buy Used Cars' },
  { to: '/sell-car', label: 'Sell Your Car' },
  { to: '/knowledge-hub', label: 'Knowledge Hub' },
  { to: '/about', label: 'About' },
  { to: '/contact', label: 'Contact' },
];

const desktopLinkClass = ({ isActive }) =>
  `text-sm font-medium transition-colors whitespace-nowrap ${
    isActive ? 'text-orange-400' : 'text-slate-200 hover:text-white'
  }`;

const mobileLinkClass = ({ isActive }) =>
  `block rounded-lg px-3 py-2.5 text-sm font-medium transition-colors ${
    isActive
      ? 'bg-orange-500/15 text-orange-400'
      : 'text-slate-200 hover:bg-white/5 hover:text-white'
  }`;

export default function Navbar() {
  const navigate = useNavigate();
  const [mobileOpen, setMobileOpen] = useState(false);
  const [accountOpen, setAccountOpen] = useState(false);
  const { itemCount } = useCart();
  const { user, isAuthenticated, logout } = useAuth();
  const [unreadNotifications, setUnreadNotifications] = useState(0);

  useEffect(() => {
    let active = true;
    if (!isAuthenticated || user?.role !== 'CUSTOMER') {
      return undefined;
    }
    fetchMyNotifications()
      .then((res) => {
        if (active) setUnreadNotifications(res?.data?.unreadCount || 0);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [isAuthenticated, user?.role]);

  const dashboardPath = getDashboardPathForRole(user?.role);

  const dashboardLabel =
    user?.role === 'ADMIN'
      ? 'Admin Dashboard'
      : user?.role === 'MECHANIC'
        ? 'Mechanic Dashboard'
        : 'Customer Dashboard';

  const handleSignOut = async () => {
    setAccountOpen(false);
    setMobileOpen(false);
    await logout();
    navigate('/login');
  };

  return (
    <header className="sticky top-0 z-40 border-b border-white/10 bg-[#0A1128]/95 text-white backdrop-blur-md">
      <div className="mx-auto flex max-w-7xl items-center justify-between gap-4 px-4 py-3.5 sm:px-6 lg:px-8">
        {/* Brand */}
        <Link
          to="/"
          className="flex items-center gap-2.5 text-xl font-extrabold tracking-tight"
          onClick={() => setMobileOpen(false)}
        >
          <span className="flex h-9 w-9 items-center justify-center rounded-lg bg-orange-500 text-white shadow-md shadow-orange-500/30">
            <Wrench className="h-5 w-5" />
          </span>
          <span>
            {workshopConfig.name.replace(/Care$/i, '')}
            <span className="text-orange-500">
              {workshopConfig.name.toLowerCase().endsWith('care') ? 'Care' : ''}
            </span>
          </span>
        </Link>

        {/* Desktop Links */}
        <nav className="hidden items-center gap-6 lg:flex" aria-label="Primary Navigation">
          {primaryNavLinks.map((link) => (
            <NavLink key={link.to} to={link.to} className={desktopLinkClass}>
              {link.label}
            </NavLink>
          ))}
        </nav>

        {/* Actions: Notifications + Cart + Account + Auth CTA */}
        <div className="flex items-center gap-2.5">
          {isAuthenticated && user?.role === 'CUSTOMER' && (
            <Link
              to="/customer?tab=notifications"
              aria-label="Customer Notifications"
              className="relative flex h-10 w-10 items-center justify-center rounded-lg border border-white/15 bg-white/5 text-slate-100 transition hover:border-orange-400 hover:text-orange-400"
            >
              <Bell className="h-5 w-5" />
              {unreadNotifications > 0 && (
                <span className="absolute -top-1.5 -right-1.5 flex h-5 min-w-5 items-center justify-center rounded-full bg-orange-500 px-1 text-[11px] font-bold text-white">
                  {unreadNotifications}
                </span>
              )}
            </Link>
          )}
          <Link
            to="/cart"
            aria-label="Shopping Cart"
            className="relative flex h-10 w-10 items-center justify-center rounded-lg border border-white/15 bg-white/5 text-slate-100 transition hover:border-orange-400 hover:text-orange-400"
          >
            <ShoppingCart className="h-5 w-5" />
            {itemCount > 0 && (
              <span className="absolute -top-1.5 -right-1.5 flex h-5 min-w-5 items-center justify-center rounded-full bg-orange-500 px-1 text-[11px] font-bold text-white">
                {itemCount}
              </span>
            )}
          </Link>

          {/* Account Menu Dropdown */}
          <div className="relative">
            <button
              type="button"
              onClick={() => setAccountOpen((prev) => !prev)}
              aria-expanded={accountOpen}
              className="flex items-center gap-1.5 rounded-lg border border-white/15 bg-white/5 px-3 py-2 text-sm font-medium text-slate-100 transition hover:border-orange-400"
            >
              <User className="h-4 w-4 text-orange-400" />
              <span className="hidden max-w-32 truncate sm:inline">
                {isAuthenticated ? user?.fullName || 'Account' : 'Account'}
              </span>
              <ChevronDown className="h-3.5 w-3.5 text-slate-400" />
            </button>

            {accountOpen && (
              <div
                onMouseLeave={() => setAccountOpen(false)}
                className="absolute right-0 mt-2 w-60 rounded-xl border border-slate-200 bg-white py-2 text-slate-800 shadow-xl"
              >
                {isAuthenticated ? (
                  <>
                    <div className="border-b border-slate-100 px-4 py-2.5">
                      <p className="truncate text-sm font-bold text-slate-900">
                        {user?.fullName}
                      </p>
                      <p className="text-xs font-semibold text-orange-600">{user?.role}</p>
                    </div>
                    <Link
                      to={dashboardPath}
                      onClick={() => setAccountOpen(false)}
                      className="flex items-center gap-2 px-4 py-2 text-sm font-medium hover:bg-slate-50 hover:text-orange-600"
                    >
                      <LayoutDashboard className="h-4 w-4" />
                      {dashboardLabel}
                    </Link>
                    <Link
                      to="/profile"
                      onClick={() => setAccountOpen(false)}
                      className="block px-4 py-2 text-sm hover:bg-slate-50 hover:text-orange-600"
                    >
                      Profile &amp; Security
                    </Link>
                    {user?.role === 'CUSTOMER' && (
                      <Link
                        to="/book-service"
                        onClick={() => setAccountOpen(false)}
                        className="block px-4 py-2 text-sm hover:bg-slate-50 hover:text-orange-600"
                      >
                        Book a Service
                      </Link>
                    )}
                    <div className="my-1 border-t border-slate-100" />
                    <button
                      type="button"
                      onClick={handleSignOut}
                      className="flex w-full items-center gap-2 px-4 py-2 text-left text-sm font-medium text-red-600 hover:bg-red-50"
                    >
                      <LogOut className="h-4 w-4" />
                      Sign Out
                    </button>
                  </>
                ) : (
                  <>
                    <div className="border-b border-slate-100 px-4 py-2">
                      <p className="text-xs font-semibold tracking-wider text-slate-400 uppercase">
                        Sign In Portals
                      </p>
                    </div>
                    <Link
                      to="/login"
                      onClick={() => setAccountOpen(false)}
                      className="block px-4 py-2 text-sm font-medium hover:bg-slate-50 hover:text-orange-600"
                    >
                      Customer Login
                    </Link>
                    <Link
                      to="/mechanic/login"
                      onClick={() => setAccountOpen(false)}
                      className="block px-4 py-2 text-sm hover:bg-slate-50 hover:text-orange-600"
                    >
                      Mechanic Login
                    </Link>
                    <Link
                      to="/admin/login"
                      onClick={() => setAccountOpen(false)}
                      className="block px-4 py-2 text-sm hover:bg-slate-50 hover:text-orange-600"
                    >
                      Admin Login
                    </Link>
                    <div className="my-1 border-t border-slate-100" />
                    <Link
                      to="/reviews"
                      onClick={() => setAccountOpen(false)}
                      className="block px-4 py-2 text-sm hover:bg-slate-50 hover:text-orange-600"
                    >
                      Customer Reviews
                    </Link>
                    <Link
                      to="/register"
                      onClick={() => setAccountOpen(false)}
                      className="block px-4 py-2 text-sm font-semibold text-orange-600 hover:bg-orange-50"
                    >
                      Create Customer Account
                    </Link>
                  </>
                )}
              </div>
            )}
          </div>

          {isAuthenticated ? (
            <Link
              to={dashboardPath}
              className="hidden rounded-lg bg-orange-500 px-4 py-2 text-sm font-semibold text-white shadow-sm transition hover:bg-orange-600 sm:inline-flex"
            >
              Dashboard
            </Link>
          ) : (
            <Link
              to="/login"
              className="hidden rounded-lg bg-orange-500 px-4 py-2 text-sm font-semibold text-white shadow-sm transition hover:bg-orange-600 sm:inline-flex"
            >
              Login / Register
            </Link>
          )}

          {/* Mobile Menu Toggle */}
          <button
            type="button"
            onClick={() => setMobileOpen((prev) => !prev)}
            aria-label="Toggle Menu"
            className="flex h-10 w-10 items-center justify-center rounded-lg border border-white/15 bg-white/5 text-white lg:hidden"
          >
            {mobileOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
          </button>
        </div>
      </div>

      {/* Mobile Navigation Drawer */}
      {mobileOpen && (
        <div className="border-t border-white/10 bg-[#0A1128] px-4 py-4 lg:hidden">
          <nav className="space-y-1" aria-label="Mobile Navigation">
            {primaryNavLinks.map((link) => (
              <NavLink
                key={link.to}
                to={link.to}
                className={mobileLinkClass}
                onClick={() => setMobileOpen(false)}
              >
                {link.label}
              </NavLink>
            ))}
            <NavLink
              to="/book-service"
              className={mobileLinkClass}
              onClick={() => setMobileOpen(false)}
            >
              Book a Service
            </NavLink>
            <NavLink
              to="/reviews"
              className={mobileLinkClass}
              onClick={() => setMobileOpen(false)}
            >
              Customer Reviews
            </NavLink>

            {isAuthenticated ? (
              <div className="mt-3 space-y-2 border-t border-white/10 pt-3">
                <Link
                  to={dashboardPath}
                  onClick={() => setMobileOpen(false)}
                  className="block rounded-lg bg-orange-500 py-2.5 text-center text-sm font-semibold text-white"
                >
                  {dashboardLabel}
                </Link>
                <Link
                  to="/profile"
                  onClick={() => setMobileOpen(false)}
                  className="block rounded-lg border border-white/20 py-2 text-center text-sm font-semibold text-white"
                >
                  Profile &amp; Security
                </Link>
                <button
                  type="button"
                  onClick={handleSignOut}
                  className="w-full rounded-lg border border-red-400/40 py-2 text-center text-sm font-semibold text-red-300"
                >
                  Sign Out
                </button>
              </div>
            ) : (
              <div className="mt-3 flex gap-2 border-t border-white/10 pt-3">
                <Link
                  to="/login"
                  onClick={() => setMobileOpen(false)}
                  className="flex-1 rounded-lg border border-white/20 py-2 text-center text-sm font-semibold text-white"
                >
                  Login
                </Link>
                <Link
                  to="/register"
                  onClick={() => setMobileOpen(false)}
                  className="flex-1 rounded-lg bg-orange-500 py-2 text-center text-sm font-semibold text-white"
                >
                  Register
                </Link>
              </div>
            )}
          </nav>
        </div>
      )}
    </header>
  );
}
