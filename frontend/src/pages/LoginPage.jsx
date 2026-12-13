import { useState } from 'react';
import {
  AlertCircle,
  CheckCircle2,
  KeyRound,
  Loader2,
  LogIn,
  Mail,
  ShieldCheck,
  Wrench,
} from 'lucide-react';
import { Link, useLocation, useNavigate, useSearchParams } from 'react-router-dom';
import { workshopConfig } from '../config/workshopConfig';
import { getDashboardPathForRole } from '../context/authContext';
import { useAuth } from '../hooks/useAuth';
import {
  forgotPassword,
  loginAdmin,
  loginMechanic,
  loginUser,
  resetPassword,
} from '../services/authService';

const PORTAL_MODES = {
  general: {
    label: 'Customer',
    heading: 'Sign In',
    eyebrow: `${workshopConfig.name} Account`,
    description:
      'Access your service bookings, repair tracker, spare parts orders, and used-car listings.',
    loginFn: loginUser,
  },
  mechanic: {
    label: 'Mechanic',
    heading: 'Mechanic Portal Login',
    eyebrow: 'Specialist Technician Access',
    description: 'Sign in to view your assigned workshop jobs, tasks, and work history.',
    loginFn: loginMechanic,
  },
  admin: {
    label: 'Admin',
    heading: 'Workshop Admin Login',
    eyebrow: 'Administrator Access',
    description: 'Sign in with workshop owner credentials to manage mechanics, customers, and operations.',
    loginFn: loginAdmin,
  },
};

export default function LoginPage({ initialPortal = 'general' }) {
  const navigate = useNavigate();
  const location = useLocation();
  const [searchParams] = useSearchParams();
  const initialToken = searchParams.get('resetToken') || '';
  const { setUser } = useAuth();

  const [portal, setPortal] = useState(initialPortal);
  const [viewMode, setViewMode] = useState(initialToken ? 'reset' : 'login');
  const [form, setForm] = useState({ email: '', password: '' });
  const [resetForm, setResetForm] = useState({ token: initialToken, newPassword: '' });
  const [errors, setErrors] = useState({});
  const [submitting, setSubmitting] = useState(false);
  const [apiError, setApiError] = useState(null);
  const [successMsg, setSuccessMsg] = useState(null);

  const activePortal = PORTAL_MODES[portal] || PORTAL_MODES.general;

  const validateLogin = () => {
    const next = {};
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim())) {
      next.email = 'Enter a valid email address.';
    }
    if (!form.password) {
      next.password = 'Password is required.';
    }
    setErrors(next);
    return Object.keys(next).length === 0;
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setApiError(null);
    setSuccessMsg(null);
    if (!validateLogin()) return;

    setSubmitting(true);
    try {
      const response = await activePortal.loginFn({
        email: form.email.trim(),
        password: form.password,
      });
      const loggedInUser = response?.data?.user;
      setUser(loggedInUser || null);

      const destination =
        location.state?.from?.pathname || getDashboardPathForRole(loggedInUser?.role);
      navigate(destination, { replace: true });
    } catch (err) {
      setApiError(
        err?.response?.data?.message ||
          'Sign in failed. Please verify your email, password, and selected portal.',
      );
    } finally {
      setSubmitting(false);
    }
  };

  const handleForgotSubmit = async (event) => {
    event.preventDefault();
    setApiError(null);
    setSuccessMsg(null);
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim())) {
      setErrors({ email: 'Enter a valid email address.' });
      return;
    }
    setSubmitting(true);
    try {
      const res = await forgotPassword(form.email.trim());
      setSuccessMsg(
        res?.message ||
          'If an account exists for that email, a password reset link has been sent.',
      );
      setViewMode('reset');
    } catch (err) {
      setApiError(err?.response?.data?.message || 'Unable to process password reset request.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleResetSubmit = async (event) => {
    event.preventDefault();
    setApiError(null);
    setSuccessMsg(null);
    if (!resetForm.token.trim() || resetForm.newPassword.length < 8) {
      setApiError('Enter the reset token and a new password of at least 8 characters.');
      return;
    }
    setSubmitting(true);
    try {
      const res = await resetPassword(resetForm.token.trim(), resetForm.newPassword);
      setSuccessMsg(res?.message || 'Password reset complete. You may now sign in.');
      setResetForm({ token: '', newPassword: '' });
      setViewMode('login');
    } catch (err) {
      setApiError(err?.response?.data?.message || 'Invalid or expired reset token.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="flex min-h-[78vh] items-center justify-center bg-slate-50 px-4 py-12">
      <div className="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-8 shadow-lg">
        <div className="flex items-center gap-2.5">
          <span className="flex h-9 w-9 items-center justify-center rounded-lg bg-[#0A1128] text-orange-500">
            {viewMode !== 'login' ? (
              <KeyRound className="h-5 w-5" />
            ) : portal === 'admin' ? (
              <ShieldCheck className="h-5 w-5" />
            ) : (
              <Wrench className="h-5 w-5" />
            )}
          </span>
          <div>
            <p className="text-xs font-bold tracking-wider text-orange-600 uppercase">
              {viewMode === 'login' ? activePortal.eyebrow : 'Account Recovery'}
            </p>
            <h1 className="text-xl font-extrabold text-slate-900">
              {viewMode === 'login'
                ? activePortal.heading
                : viewMode === 'forgot'
                  ? 'Forgot Password'
                  : 'Reset Password'}
            </h1>
          </div>
        </div>

        {viewMode === 'login' ? (
          <>
            {/* Portal Switcher */}
            <div className="mt-5 grid grid-cols-3 gap-1.5 rounded-xl bg-slate-100 p-1">
              {Object.entries(PORTAL_MODES).map(([key, cfg]) => (
                <button
                  key={key}
                  type="button"
                  onClick={() => {
                    setPortal(key);
                    setApiError(null);
                  }}
                  className={`rounded-lg py-2 text-xs font-bold transition ${
                    portal === key
                      ? 'bg-[#0A1128] text-white shadow-sm'
                      : 'text-slate-600 hover:text-slate-900'
                  }`}
                >
                  {cfg.label}
                </button>
              ))}
            </div>

            <p className="mt-4 text-sm text-slate-600">{activePortal.description}</p>

            <form onSubmit={handleSubmit} noValidate className="mt-6 space-y-4">
              {successMsg && (
                <div className="flex items-start gap-2.5 rounded-xl border border-emerald-200 bg-emerald-50 p-3.5 text-xs text-emerald-900">
                  <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600" />
                  <span>{successMsg}</span>
                </div>
              )}

              {apiError && (
                <div className="flex items-start gap-2.5 rounded-xl border border-red-200 bg-red-50 p-3.5 text-xs text-red-900">
                  <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-red-600" />
                  <span>{apiError}</span>
                </div>
              )}

              <div>
                <label className="text-xs font-semibold text-slate-700">Email Address</label>
                <input
                  type="email"
                  value={form.email}
                  onChange={(e) => {
                    setForm((p) => ({ ...p, email: e.target.value }));
                    if (errors.email) setErrors((p) => ({ ...p, email: undefined }));
                  }}
                  placeholder="you@example.com"
                  className="mt-1.5 w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:border-orange-500 focus:ring-2 focus:ring-orange-500/20 focus:outline-none"
                />
                {errors.email && <p className="mt-1 text-xs text-red-600">{errors.email}</p>}
              </div>

              <div>
                <div className="flex items-center justify-between">
                  <label className="text-xs font-semibold text-slate-700">Password</label>
                  <button
                    type="button"
                    onClick={() => {
                      setApiError(null);
                      setSuccessMsg(null);
                      setViewMode('forgot');
                    }}
                    className="text-xs font-semibold text-orange-600 hover:underline"
                  >
                    Forgot password?
                  </button>
                </div>
                <input
                  type="password"
                  value={form.password}
                  onChange={(e) => {
                    setForm((p) => ({ ...p, password: e.target.value }));
                    if (errors.password) setErrors((p) => ({ ...p, password: undefined }));
                  }}
                  placeholder="••••••••"
                  className="mt-1.5 w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:border-orange-500 focus:ring-2 focus:ring-orange-500/20 focus:outline-none"
                />
                {errors.password && <p className="mt-1 text-xs text-red-600">{errors.password}</p>}
              </div>

              <button
                type="submit"
                disabled={submitting}
                className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#0A1128] py-3 text-sm font-bold text-white transition hover:bg-orange-500 disabled:opacity-60"
              >
                {submitting ? (
                  <Loader2 className="h-4 w-4 animate-spin" />
                ) : (
                  <LogIn className="h-4 w-4" />
                )}
                {submitting ? 'Signing In...' : `Sign In as ${activePortal.label}`}
              </button>
            </form>
          </>
        ) : viewMode === 'forgot' ? (
          <form onSubmit={handleForgotSubmit} noValidate className="mt-6 space-y-4">
            <p className="text-sm text-slate-600">
              Enter your account email and we will dispatch a 15-minute password reset link if
              registered.
            </p>
            {apiError && (
              <div className="flex items-start gap-2.5 rounded-xl border border-red-200 bg-red-50 p-3.5 text-xs text-red-900">
                <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-red-600" />
                <span>{apiError}</span>
              </div>
            )}
            <div>
              <label className="text-xs font-semibold text-slate-700">Registered Email</label>
              <input
                type="email"
                value={form.email}
                onChange={(e) => setForm((p) => ({ ...p, email: e.target.value }))}
                placeholder="you@example.com"
                className="mt-1.5 w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:border-orange-500 focus:outline-none"
              />
            </div>
            <button
              type="submit"
              disabled={submitting}
              className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-orange-500 py-3 text-sm font-bold text-white hover:bg-orange-600 disabled:opacity-60"
            >
              {submitting ? <Loader2 className="h-4 w-4 animate-spin" /> : <Mail className="h-4 w-4" />}
              Send Reset Instructions
            </button>
            <button
              type="button"
              onClick={() => setViewMode('login')}
              className="w-full text-center text-xs font-semibold text-slate-600 hover:text-slate-900"
            >
              &larr; Back to Sign In
            </button>
          </form>
        ) : (
          <form onSubmit={handleResetSubmit} noValidate className="mt-6 space-y-4">
            {successMsg && (
              <div className="flex items-start gap-2.5 rounded-xl border border-emerald-200 bg-emerald-50 p-3.5 text-xs text-emerald-900">
                <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600" />
                <span>{successMsg}</span>
              </div>
            )}
            {apiError && (
              <div className="flex items-start gap-2.5 rounded-xl border border-red-200 bg-red-50 p-3.5 text-xs text-red-900">
                <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-red-600" />
                <span>{apiError}</span>
              </div>
            )}
            <div>
              <label className="text-xs font-semibold text-slate-700">Reset Token</label>
              <input
                type="text"
                value={resetForm.token}
                onChange={(e) => setResetForm((p) => ({ ...p, token: e.target.value }))}
                placeholder="Paste reset token from email"
                className="mt-1.5 w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:border-orange-500 focus:outline-none"
              />
            </div>
            <div>
              <label className="text-xs font-semibold text-slate-700">New Password</label>
              <input
                type="password"
                value={resetForm.newPassword}
                onChange={(e) => setResetForm((p) => ({ ...p, newPassword: e.target.value }))}
                placeholder="At least 8 characters"
                className="mt-1.5 w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:border-orange-500 focus:outline-none"
              />
            </div>
            <button
              type="submit"
              disabled={submitting}
              className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#0A1128] py-3 text-sm font-bold text-white hover:bg-orange-500 disabled:opacity-60"
            >
              {submitting ? (
                <Loader2 className="h-4 w-4 animate-spin" />
              ) : (
                <KeyRound className="h-4 w-4" />
              )}
              Confirm New Password
            </button>
            <button
              type="button"
              onClick={() => setViewMode('login')}
              className="w-full text-center text-xs font-semibold text-slate-600 hover:text-slate-900"
            >
              &larr; Back to Sign In
            </button>
          </form>
        )}

        <p className="mt-6 text-center text-sm text-slate-600">
          New customer at {workshopConfig.name}?{' '}
          <Link to="/register" className="font-bold text-orange-600 hover:underline">
            Create an account
          </Link>
        </p>
      </div>
    </div>
  );
}
