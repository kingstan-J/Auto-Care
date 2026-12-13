import { ShieldAlert } from 'lucide-react';
import { Link, Navigate, useLocation } from 'react-router-dom';
import { LoadingState } from '../components/StateFeedback';
import { getDashboardPathForRole } from '../context/authContext';
import { useAuth } from '../hooks/useAuth';

export default function ProtectedRoute({ allowedRoles = null, children }) {
  const { user, isAuthenticated, loadingAuth } = useAuth();
  const location = useLocation();

  if (loadingAuth) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-16">
        <LoadingState message="Verifying your session..." />
      </div>
    );
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" state={{ from: location }} replace />;
  }

  if (allowedRoles && !allowedRoles.includes(user?.role)) {
    const homeDashboard = getDashboardPathForRole(user?.role);
    return (
      <div className="mx-auto max-w-xl px-4 py-16">
        <div className="rounded-2xl border border-red-200 bg-white p-8 text-center shadow-sm">
          <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-red-50 text-red-600">
            <ShieldAlert className="h-6 w-6" />
          </div>
          <h1 className="mt-4 text-xl font-bold text-slate-900">Access Restricted</h1>
          <p className="mt-2 text-sm text-slate-600">
            Your account role ({user?.role}) does not have permission to view this dashboard.
          </p>
          <Link
            to={homeDashboard}
            className="mt-6 inline-block rounded-xl bg-[#0A1128] px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-orange-500"
          >
            Go to Your Dashboard
          </Link>
        </div>
      </div>
    );
  }

  return children;
}
