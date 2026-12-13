import { Suspense, lazy, useEffect } from 'react';
import { BrowserRouter, Route, Routes, useLocation } from 'react-router-dom';
import { LoadingState } from '../components/StateFeedback';
import MainLayout from '../layouts/MainLayout';
import HomePage from '../pages/HomePage';
import LoginPage from '../pages/LoginPage';
import NotFoundPage from '../pages/NotFoundPage';
import ProtectedRoute from './ProtectedRoute';

const AdminDashboardPage = lazy(() => import('../admin/AdminDashboardPage'));
const CustomerDashboardPage = lazy(() => import('../customer/CustomerDashboardPage'));
const MechanicDashboardPage = lazy(() => import('../mechanic/MechanicDashboardPage'));
const AboutPage = lazy(() => import('../pages/AboutPage'));
const BookServicePage = lazy(() => import('../pages/BookServicePage'));
const CartPage = lazy(() => import('../pages/CartPage'));
const ContactPage = lazy(() => import('../pages/ContactPage'));
const KnowledgeHubPage = lazy(() => import('../pages/KnowledgeHubPage'));
const ProductDetailsPage = lazy(() => import('../pages/ProductDetailsPage'));
const ProfilePage = lazy(() => import('../pages/ProfilePage'));
const RegisterPage = lazy(() => import('../pages/RegisterPage'));
const ReviewsPage = lazy(() => import('../pages/ReviewsPage'));
const SellCarPage = lazy(() => import('../pages/SellCarPage'));
const ServiceDetailsPage = lazy(() => import('../pages/ServiceDetailsPage'));
const ServicesPage = lazy(() => import('../pages/ServicesPage'));
const SparePartsPage = lazy(() => import('../pages/SparePartsPage'));
const UsedCarDetailsPage = lazy(() => import('../pages/UsedCarDetailsPage'));
const UsedCarsPage = lazy(() => import('../pages/UsedCarsPage'));

function ScrollToTop() {
  const { pathname } = useLocation();
  useEffect(() => {
    window.scrollTo(0, 0);
  }, [pathname]);
  return null;
}

export default function AppRoutes() {
  return (
    <BrowserRouter>
      <ScrollToTop />
      <Suspense
        fallback={
          <div className="mx-auto max-w-5xl px-4 py-16">
            <LoadingState message="Loading AutoCare page..." />
          </div>
        }
      >
        <Routes>
          <Route element={<MainLayout />}>
            {/* Public Website Pages */}
            <Route path="/" element={<HomePage />} />
            <Route path="/about" element={<AboutPage />} />
            <Route path="/services" element={<ServicesPage />} />
            <Route path="/services/:slug" element={<ServiceDetailsPage />} />
            <Route path="/book-service" element={<BookServicePage />} />
            <Route path="/spare-parts" element={<SparePartsPage />} />
            <Route path="/spare-parts/:id" element={<ProductDetailsPage />} />
            <Route path="/cart" element={<CartPage />} />
            <Route path="/used-cars" element={<UsedCarsPage />} />
            <Route path="/used-cars/:id" element={<UsedCarDetailsPage />} />
            <Route path="/contact" element={<ContactPage />} />
            <Route path="/reviews" element={<ReviewsPage />} />
            <Route path="/knowledge-hub" element={<KnowledgeHubPage />} />

            {/* Authentication Pages */}
            <Route path="/login" element={<LoginPage initialPortal="general" />} />
            <Route path="/mechanic/login" element={<LoginPage initialPortal="mechanic" />} />
            <Route path="/admin/login" element={<LoginPage initialPortal="admin" />} />
            <Route path="/register" element={<RegisterPage />} />

            {/* Protected Customer Action & Shared Profile */}
            <Route
              path="/sell-car"
              element={
                <ProtectedRoute allowedRoles={['CUSTOMER']}>
                  <SellCarPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/profile"
              element={
                <ProtectedRoute>
                  <ProfilePage />
                </ProtectedRoute>
              }
            />

            {/* Role-Protected Dashboards */}
            <Route
              path="/customer"
              element={
                <ProtectedRoute allowedRoles={['CUSTOMER']}>
                  <CustomerDashboardPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/mechanic"
              element={
                <ProtectedRoute allowedRoles={['MECHANIC']}>
                  <MechanicDashboardPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/admin"
              element={
                <ProtectedRoute allowedRoles={['ADMIN']}>
                  <AdminDashboardPage />
                </ProtectedRoute>
              }
            />

            <Route path="*" element={<NotFoundPage />} />
          </Route>
        </Routes>
      </Suspense>
    </BrowserRouter>
  );
}
