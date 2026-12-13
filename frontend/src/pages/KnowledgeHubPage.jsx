import { useEffect, useState } from 'react';
import { BookOpen, Search, Send, ThumbsUp } from 'lucide-react';
import { EmptyState, LoadingState } from '../components/StateFeedback';
import { useAuth } from '../hooks/useAuth';
import {
  fetchKnowledgeArticles,
  markArticleHelpful,
  submitKnowledgeArticle,
} from '../services/advancedService';

const CATEGORIES = [
  { value: '', label: 'All Topics' },
  { value: 'MAINTENANCE_ARTICLE', label: 'Maintenance Articles' },
  { value: 'MECHANIC_ADVICE', label: 'Mechanic Advice' },
  { value: 'FAQ', label: 'FAQs' },
  { value: 'COMMON_PROBLEM', label: 'Common Car Problems' },
  { value: 'CAR_CARE_GUIDE', label: 'Car Care Guides' },
  { value: 'COMMUNITY_QUESTION', label: 'Customer Questions' },
];

export default function KnowledgeHubPage() {
  const { isAuthenticated } = useAuth();
  const [articles, setArticles] = useState([]);
  const [category, setCategory] = useState('');
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [feedback, setFeedback] = useState(null);
  const [submitForm, setSubmitForm] = useState({
    title: '',
    category: 'COMMUNITY_QUESTION',
    content: '',
    tags: '',
  });
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    let active = true;
    fetchKnowledgeArticles(category, search)
      .then((res) => {
        if (active) setArticles(Array.isArray(res.data) ? res.data : []);
      })
      .catch(() => {})
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [category, search]);

  const handleHelpful = async (articleId) => {
    try {
      const res = await markArticleHelpful(articleId);
      const updated = res.data;
      if (updated) {
        setArticles((prev) => prev.map((a) => (a.id === articleId ? updated : a)));
      }
    } catch {
      // ignore
    }
  };

  const handleSubmitPost = async (e) => {
    e.preventDefault();
    setFeedback(null);
    setSubmitting(true);
    try {
      await submitKnowledgeArticle({
        title: submitForm.title.trim(),
        category: submitForm.category,
        content: submitForm.content.trim(),
        tags: submitForm.tags
          .split(',')
          .map((t) => t.trim())
          .filter(Boolean),
      });
      setSubmitForm({ title: '', category: 'COMMUNITY_QUESTION', content: '', tags: '' });
      setFeedback({
        type: 'success',
        text: 'Submitted! Customer posts appear publicly once approved by a workshop moderator.',
      });
      const res = await fetchKnowledgeArticles(category, search);
      setArticles(Array.isArray(res.data) ? res.data : []);
    } catch (err) {
      setFeedback({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to submit community post.',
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
            Automotive Community &amp; Knowledge Hub
          </p>
          <h1 className="mt-2 text-3xl font-extrabold sm:text-4xl">
            Car Care Guides, FAQs &amp; Mechanic Advice
          </h1>
          <p className="mt-3 max-w-2xl text-sm text-slate-300 sm:text-base">
            Explore maintenance articles, common diagnostic troubleshooting guides, and moderated
            customer questions curated by AutoCare technicians.
          </p>
        </div>
      </section>

      <section className="mx-auto max-w-6xl space-y-6 px-4 py-10 sm:px-6 lg:px-8">
        <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
          <div className="flex flex-wrap gap-2">
            {CATEGORIES.map((cat) => (
              <button
                key={cat.value || 'all'}
                type="button"
                onClick={() => setCategory(cat.value)}
                className={`rounded-xl px-3 py-1.5 text-xs font-bold transition ${
                  category === cat.value
                    ? 'bg-[#0A1128] text-white'
                    : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
                }`}
              >
                {cat.label}
              </button>
            ))}
          </div>
          <div className="relative min-w-[220px]">
            <Search className="absolute top-2.5 left-3 h-4 w-4 text-slate-400" />
            <input
              type="text"
              placeholder="Search guides or symptoms..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              className="w-full rounded-xl border border-slate-300 py-2 pr-3 pl-9 text-xs"
            />
          </div>
        </div>

        <div className="grid gap-8 lg:grid-cols-3">
          <div className="space-y-4 lg:col-span-2">
            {loading ? (
              <LoadingState message="Loading automotive knowledge hub..." />
            ) : articles.length === 0 ? (
              <EmptyState
                title="No Matching Articles Found"
                description="Try clearing your search or selecting a different topic."
              />
            ) : (
              articles.map((item) => (
                <article
                  key={item.id}
                  className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm"
                >
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="rounded-full bg-orange-100 px-3 py-0.5 text-[11px] font-bold text-orange-800">
                      {item.category.replace(/_/g, ' ')}
                    </span>
                    <span className="text-xs text-slate-500">
                      By {item.authorName} ({item.authorRole})
                    </span>
                  </div>
                  <h2 className="mt-2.5 text-lg font-extrabold text-slate-900">{item.title}</h2>
                  {item.summary && <p className="mt-1 text-xs font-medium text-slate-600">{item.summary}</p>}
                  <p className="mt-3 whitespace-pre-line text-sm leading-relaxed text-slate-700">
                    {item.content}
                  </p>
                  <div className="mt-4 flex flex-wrap items-center justify-between gap-2 border-t border-slate-100 pt-3">
                    <div className="flex flex-wrap gap-1.5">
                      {(item.tags || []).map((tag) => (
                        <span
                          key={tag}
                          className="rounded-md bg-slate-100 px-2 py-0.5 text-[11px] font-medium text-slate-600"
                        >
                          #{tag}
                        </span>
                      ))}
                    </div>
                    <button
                      type="button"
                      onClick={() => handleHelpful(item.id)}
                      className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-2.5 py-1 text-xs font-semibold text-slate-700 hover:border-orange-400 hover:text-orange-600"
                    >
                      <ThumbsUp className="h-3.5 w-3.5" />
                      Helpful ({item.helpfulCount})
                    </button>
                  </div>
                </article>
              ))
            )}
          </div>

          <aside className="space-y-4">
            <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
              <div className="flex items-center gap-2">
                <BookOpen className="h-5 w-5 text-orange-500" />
                <h2 className="text-base font-bold text-slate-900">Submit a Community Question</h2>
              </div>
              <p className="mt-1 text-xs text-slate-500">
                Share a question or car care tip. Customer submissions are reviewed by AutoCare
                moderators before publishing.
              </p>

              {feedback && (
                <p
                  className={`mt-3 rounded-xl px-3 py-2 text-xs font-medium ${
                    feedback.type === 'success'
                      ? 'bg-emerald-50 text-emerald-800'
                      : 'bg-red-50 text-red-700'
                  }`}
                >
                  {feedback.text}
                </p>
              )}

              {!isAuthenticated ? (
                <p className="mt-4 rounded-xl bg-slate-50 p-3 text-xs text-slate-600">
                  Please sign in to submit a community question or guide.
                </p>
              ) : (
                <form onSubmit={handleSubmitPost} className="mt-4 space-y-3">
                  <input
                    required
                    minLength={4}
                    placeholder="Title / Question Headline *"
                    value={submitForm.title}
                    onChange={(e) => setSubmitForm((p) => ({ ...p, title: e.target.value }))}
                    className="w-full rounded-xl border border-slate-300 px-3 py-2 text-xs"
                  />
                  <select
                    value={submitForm.category}
                    onChange={(e) => setSubmitForm((p) => ({ ...p, category: e.target.value }))}
                    className="w-full rounded-xl border border-slate-300 px-3 py-2 text-xs"
                  >
                    <option value="COMMUNITY_QUESTION">Customer Question</option>
                    <option value="CAR_CARE_GUIDE">Car Care Tip</option>
                    <option value="COMMON_PROBLEM">Common Problem Discussion</option>
                  </select>
                  <textarea
                    required
                    minLength={15}
                    rows={4}
                    placeholder="Details, vehicle context, or care advice..."
                    value={submitForm.content}
                    onChange={(e) => setSubmitForm((p) => ({ ...p, content: e.target.value }))}
                    className="w-full rounded-xl border border-slate-300 px-3 py-2 text-xs"
                  />
                  <input
                    placeholder="Tags (comma-separated)"
                    value={submitForm.tags}
                    onChange={(e) => setSubmitForm((p) => ({ ...p, tags: e.target.value }))}
                    className="w-full rounded-xl border border-slate-300 px-3 py-2 text-xs"
                  />
                  <button
                    type="submit"
                    disabled={submitting}
                    className="inline-flex w-full items-center justify-center gap-1.5 rounded-xl bg-orange-500 py-2.5 text-xs font-bold text-white hover:bg-orange-600 disabled:opacity-60"
                  >
                    <Send className="h-3.5 w-3.5" />
                    Submit for Moderation
                  </button>
                </form>
              )}
            </div>
          </aside>
        </div>
      </section>
    </div>
  );
}
