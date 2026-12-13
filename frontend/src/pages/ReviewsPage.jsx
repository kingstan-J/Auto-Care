import { useEffect, useState } from 'react';
import { AlertCircle, CheckCircle2, Loader2, MessageSquareQuote, Star } from 'lucide-react';
import { Link } from 'react-router-dom';
import { EmptyState, ErrorState, LoadingState } from '../components/StateFeedback';
import { useAuth } from '../hooks/useAuth';
import {
  fetchEligibleReviewJobCards,
  fetchVerifiedReviews,
  submitServiceReview,
} from '../services/reviewService';

export default function ReviewsPage() {
  const { user, isAuthenticated } = useAuth();
  const [reviewsState, setReviewsState] = useState({
    items: [],
    loading: true,
    error: null,
  });
  const [eligibleJobs, setEligibleJobs] = useState([]);
  const [form, setForm] = useState({ jobCardId: '', rating: '5', title: '', comment: '' });
  const [submitting, setSubmitting] = useState(false);
  const [submitStatus, setSubmitStatus] = useState(null);

  const loadReviews = () => {
    setReviewsState({ items: [], loading: true, error: null });
    fetchVerifiedReviews()
      .then((res) => {
        const items = Array.isArray(res?.data) ? res.data : [];
        setReviewsState({ items, loading: false, error: null });
      })
      .catch((err) => {
        const status = err?.response?.status;
        if (!err?.response || status === 404 || status === 401) {
          setReviewsState({ items: [], loading: false, error: null });
          return;
        }
        setReviewsState({
          items: [],
          loading: false,
          error: err?.response?.data?.message || 'Unable to load customer reviews.',
        });
      });

    if (isAuthenticated && user?.role === 'CUSTOMER') {
      fetchEligibleReviewJobCards()
        .then((res) => {
          const eligible = Array.isArray(res?.data) ? res.data : [];
          setEligibleJobs(eligible);
          setForm((prev) => ({
            ...prev,
            jobCardId: eligible[0]?.jobCardId || '',
          }));
        })
        .catch(() => setEligibleJobs([]));
    }
  };

  useEffect(() => {
    let active = true;
    fetchVerifiedReviews()
      .then((res) => {
        if (!active) return;
        const items = Array.isArray(res?.data) ? res.data : [];
        setReviewsState({ items, loading: false, error: null });
      })
      .catch((err) => {
        if (!active) return;
        const status = err?.response?.status;
        if (!err?.response || status === 404 || status === 401) {
          setReviewsState({ items: [], loading: false, error: null });
          return;
        }
        setReviewsState({
          items: [],
          loading: false,
          error: err?.response?.data?.message || 'Unable to load customer reviews.',
        });
      });
    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    let active = true;
    if (!isAuthenticated || user?.role !== 'CUSTOMER') return undefined;
    fetchEligibleReviewJobCards()
      .then((res) => {
        if (!active) return;
        const eligible = Array.isArray(res?.data) ? res.data : [];
        setEligibleJobs(eligible);
        if (eligible.length > 0) {
          setForm((prev) => ({
            ...prev,
            jobCardId: prev.jobCardId || eligible[0].jobCardId,
          }));
        }
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [isAuthenticated, user?.role]);

  const handleSubmit = async (event) => {
    event.preventDefault();
    setSubmitStatus(null);
    if (!form.jobCardId) {
      setSubmitStatus({
        type: 'error',
        message: 'Select one of your completed service visits to review.',
      });
      return;
    }
    if (form.comment.trim().length < 10) {
      setSubmitStatus({
        type: 'error',
        message: 'Please write at least 10 characters for your review.',
      });
      return;
    }

    setSubmitting(true);
    try {
      const response = await submitServiceReview({
        jobCardId: form.jobCardId,
        rating: Number(form.rating),
        title: form.title.trim(),
        comment: form.comment.trim(),
      });
      setSubmitStatus({
        type: 'success',
        message: response?.message || 'Thank you! Your verified review has been published.',
      });
      setForm({ jobCardId: '', rating: '5', title: '', comment: '' });
      loadReviews();
    } catch (err) {
      setSubmitStatus({
        type: 'error',
        message:
          err?.response?.data?.message ||
          'Unable to submit review. Make sure you selected an eligible completed service.',
      });
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="bg-slate-50">
      <section className="bg-[#0A1128] py-14 text-white">
        <div className="mx-auto max-w-6xl px-4 sm:px-6 lg:px-8">
          <p className="text-xs font-bold tracking-[0.18em] text-orange-400 uppercase">
            Authentic Feedback Only
          </p>
          <h1 className="mt-2 text-3xl font-extrabold sm:text-4xl">Customer Reviews</h1>
          <p className="mt-3 max-w-2xl text-sm text-slate-300 sm:text-base">
            We never publish fabricated testimonials. Only real reviews submitted by verified
            customers after completed workshop services appear here.
          </p>
        </div>
      </section>

      <section className="mx-auto grid max-w-6xl gap-8 px-4 py-12 sm:px-6 lg:grid-cols-3 lg:px-8">
        <div className="lg:col-span-2">
          {reviewsState.loading ? (
            <LoadingState message="Loading verified customer reviews..." />
          ) : reviewsState.error ? (
            <ErrorState message={reviewsState.error} onRetry={loadReviews} />
          ) : reviewsState.items.length === 0 ? (
            <EmptyState
              title="No Verified Customer Reviews Yet"
              description="Once customers complete services through the AutoCare workshop and submit feedback, verified ratings and comments will appear here."
            />
          ) : (
            <div className="space-y-4">
              {reviewsState.items.map((review) => (
                <article
                  key={review.id}
                  className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm"
                >
                  <div className="flex items-center justify-between">
                    <MessageSquareQuote className="h-5 w-5 text-orange-500" />
                    <span className="inline-flex items-center gap-1 rounded-full bg-orange-50 px-3 py-1 text-xs font-bold text-orange-700">
                      <Star className="h-3.5 w-3.5 fill-orange-500 text-orange-500" />
                      {review.rating} / 5
                    </span>
                  </div>
                  {review.title && (
                    <h2 className="mt-3 text-base font-bold text-slate-900">{review.title}</h2>
                  )}
                  <p className="mt-2 text-sm leading-relaxed text-slate-600">{review.comment}</p>
                  <div className="mt-4 flex flex-wrap items-center justify-between gap-2 text-xs text-slate-500">
                    <span className="font-semibold text-slate-700">
                      {review.customerName || 'Verified Customer'}
                      {review.vehicleSummary ? ` • ${review.vehicleSummary}` : ''}
                    </span>
                    <span>
                      {review.servicesSummary ? `${review.servicesSummary} • ` : ''}
                      {review.reviewDate ? new Date(review.reviewDate).toLocaleDateString() : ''}
                    </span>
                  </div>
                </article>
              ))}
            </div>
          )}
        </div>

        <aside className="h-fit rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <h2 className="text-lg font-bold text-slate-900">Leave a Verified Review</h2>
          <p className="mt-1 text-xs text-slate-500">
            Requires a signed-in customer account and a completed workshop service.
          </p>

          {!isAuthenticated || user?.role !== 'CUSTOMER' ? (
            <div className="mt-5 rounded-xl border border-slate-200 bg-slate-50 p-4 text-center text-xs text-slate-600">
              <p>Sign in with your Customer account to rate completed services.</p>
              <Link
                to="/login"
                className="mt-3 inline-block rounded-lg bg-[#0A1128] px-4 py-2 font-bold text-white hover:bg-orange-500"
              >
                Customer Login
              </Link>
            </div>
          ) : eligibleJobs.length === 0 ? (
            <div className="mt-5 rounded-xl border border-slate-200 bg-slate-50 p-4 text-xs text-slate-600">
              <p className="font-semibold text-slate-800">No Pending Services to Review</p>
              <p className="mt-1">
                Reviews become available here once a workshop job card is marked COMPLETED and
                delivered.
              </p>
            </div>
          ) : (
            <form onSubmit={handleSubmit} className="mt-5 space-y-4">
              {submitStatus && (
                <div
                  className={`flex items-start gap-2 rounded-xl border p-3 text-xs ${
                    submitStatus.type === 'success'
                      ? 'border-emerald-200 bg-emerald-50 text-emerald-900'
                      : 'border-red-200 bg-red-50 text-red-900'
                  }`}
                >
                  {submitStatus.type === 'success' ? (
                    <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0" />
                  ) : (
                    <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
                  )}
                  <span>{submitStatus.message}</span>
                </div>
              )}

              <div>
                <label className="text-xs font-semibold text-slate-700">Completed Service *</label>
                <select
                  required
                  value={form.jobCardId}
                  onChange={(e) => setForm((p) => ({ ...p, jobCardId: e.target.value }))}
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-xs focus:border-orange-500 focus:outline-none"
                >
                  {eligibleJobs.map((job) => (
                    <option key={job.jobCardId} value={job.jobCardId}>
                      {job.jobCardNumber} — {job.vehicleSummary} ({job.servicesSummary})
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="text-xs font-semibold text-slate-700">Star Rating *</label>
                <select
                  value={form.rating}
                  onChange={(e) => setForm((p) => ({ ...p, rating: e.target.value }))}
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm focus:border-orange-500 focus:outline-none"
                >
                  <option value="5">5 - Excellent</option>
                  <option value="4">4 - Good</option>
                  <option value="3">3 - Satisfactory</option>
                  <option value="2">2 - Needs Improvement</option>
                  <option value="1">1 - Poor</option>
                </select>
              </div>

              <div>
                <label className="text-xs font-semibold text-slate-700">Headline (Optional)</label>
                <input
                  type="text"
                  value={form.title}
                  onChange={(e) => setForm((p) => ({ ...p, title: e.target.value }))}
                  placeholder="Summary of your service experience"
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm focus:border-orange-500 focus:outline-none"
                />
              </div>

              <div>
                <label className="text-xs font-semibold text-slate-700">Your Feedback *</label>
                <textarea
                  rows={4}
                  value={form.comment}
                  onChange={(e) => setForm((p) => ({ ...p, comment: e.target.value }))}
                  placeholder="Share your feedback about repair quality, timing, and billing..."
                  className="mt-1 w-full rounded-xl border border-slate-300 px-3 py-2 text-sm focus:border-orange-500 focus:outline-none"
                />
              </div>

              <button
                type="submit"
                disabled={submitting}
                className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#0A1128] py-3 text-sm font-bold text-white transition hover:bg-orange-500 disabled:opacity-60"
              >
                {submitting && <Loader2 className="h-4 w-4 animate-spin" />}
                Submit Verified Review
              </button>
            </form>
          )}
        </aside>
      </section>
    </div>
  );
}
