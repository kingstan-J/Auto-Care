import { useEffect, useState } from 'react';
import { BookOpen, Check, Plus, Trash2, X } from 'lucide-react';
import MechanicQaTab from '../mechanic/MechanicQaTab';
import {
  createAdminKnowledge,
  deleteAdminKnowledge,
  fetchAdminKnowledge,
  moderateAdminKnowledge,
} from '../services/advancedService';

export default function AdminKnowledgeQaTab({ onMessage }) {
  const [articles, setArticles] = useState([]);
  const [form, setForm] = useState({
    title: '',
    category: 'MAINTENANCE_ARTICLE',
    summary: '',
    content: '',
    tags: '',
  });
  const [saving, setSaving] = useState(false);

  const reload = async () => {
    const res = await fetchAdminKnowledge();
    setArticles(Array.isArray(res.data) ? res.data : []);
  };

  useEffect(() => {
    let active = true;
    fetchAdminKnowledge()
      .then((res) => {
        if (active) setArticles(Array.isArray(res.data) ? res.data : []);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, []);

  const handlePublish = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      await createAdminKnowledge({
        title: form.title.trim(),
        category: form.category,
        summary: form.summary.trim(),
        content: form.content.trim(),
        tags: form.tags
          .split(',')
          .map((t) => t.trim())
          .filter(Boolean),
        published: true,
      });
      setForm({
        title: '',
        category: 'MAINTENANCE_ARTICLE',
        summary: '',
        content: '',
        tags: '',
      });
      onMessage?.({ type: 'success', text: 'Knowledge Hub article published.' });
      await reload();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to publish article.',
      });
    } finally {
      setSaving(false);
    }
  };

  const handleModerate = async (articleId, moderationStatus) => {
    try {
      await moderateAdminKnowledge(articleId, {
        moderationStatus,
        published: moderationStatus === 'APPROVED',
      });
      onMessage?.({ type: 'success', text: `Article marked ${moderationStatus}.` });
      await reload();
    } catch {
      onMessage?.({ type: 'error', text: 'Unable to update moderation status.' });
    }
  };

  const handleDelete = async (articleId) => {
    try {
      await deleteAdminKnowledge(articleId);
      await reload();
    } catch {
      // ignore
    }
  };

  return (
    <div className="space-y-8">
      <div className="grid gap-6 lg:grid-cols-2">
        <form
          onSubmit={handlePublish}
          className="space-y-3 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm"
        >
          <div className="flex items-center gap-2">
            <BookOpen className="h-5 w-5 text-orange-500" />
            <h2 className="text-lg font-bold text-slate-900">Publish Knowledge Hub Content</h2>
          </div>

          <input
            required
            minLength={4}
            placeholder="Article Title / FAQ Headline *"
            value={form.title}
            onChange={(e) => setForm((p) => ({ ...p, title: e.target.value }))}
            className="w-full rounded-xl border border-slate-300 px-3 py-2 text-xs"
          />
          <select
            value={form.category}
            onChange={(e) => setForm((p) => ({ ...p, category: e.target.value }))}
            className="w-full rounded-xl border border-slate-300 px-3 py-2 text-xs"
          >
            <option value="MAINTENANCE_ARTICLE">Maintenance Article</option>
            <option value="MECHANIC_ADVICE">Mechanic Advice</option>
            <option value="FAQ">FAQ</option>
            <option value="COMMON_PROBLEM">Common Car Problem</option>
            <option value="CAR_CARE_GUIDE">Car Care Guide</option>
          </select>
          <input
            placeholder="Short Summary (optional)"
            value={form.summary}
            onChange={(e) => setForm((p) => ({ ...p, summary: e.target.value }))}
            className="w-full rounded-xl border border-slate-300 px-3 py-2 text-xs"
          />
          <textarea
            required
            minLength={15}
            rows={4}
            placeholder="Full article or FAQ content *"
            value={form.content}
            onChange={(e) => setForm((p) => ({ ...p, content: e.target.value }))}
            className="w-full rounded-xl border border-slate-300 px-3 py-2 text-xs"
          />
          <input
            placeholder="Tags (comma-separated)"
            value={form.tags}
            onChange={(e) => setForm((p) => ({ ...p, tags: e.target.value }))}
            className="w-full rounded-xl border border-slate-300 px-3 py-2 text-xs"
          />
          <button
            type="submit"
            disabled={saving}
            className="inline-flex w-full items-center justify-center gap-1.5 rounded-xl bg-[#0A1128] py-2.5 text-xs font-bold text-white hover:bg-orange-500"
          >
            <Plus className="h-4 w-4" /> Publish Article
          </button>
        </form>

        <div className="space-y-3">
          <h2 className="text-lg font-bold text-slate-900">
            Moderation Queue &amp; Published ({articles.length})
          </h2>
          <div className="max-h-[440px] space-y-3 overflow-y-auto pr-1">
            {articles.map((art) => (
              <div
                key={art.id}
                className="rounded-2xl border border-slate-200 bg-white p-4 text-xs shadow-sm"
              >
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span
                    className={`rounded-full px-2.5 py-0.5 text-[10px] font-bold ${
                      art.moderationStatus === 'APPROVED'
                        ? 'bg-emerald-100 text-emerald-800'
                        : art.moderationStatus === 'PENDING_MODERATION'
                          ? 'bg-amber-100 text-amber-800'
                          : 'bg-red-100 text-red-800'
                    }`}
                  >
                    {art.moderationStatus}
                  </span>
                  <span className="text-slate-500">{art.category.replace(/_/g, ' ')}</span>
                </div>
                <h3 className="mt-1.5 text-sm font-bold text-slate-900">{art.title}</h3>
                <p className="text-slate-600">By {art.authorName}</p>
                <div className="mt-3 flex flex-wrap gap-2">
                  {art.moderationStatus !== 'APPROVED' && (
                    <button
                      type="button"
                      onClick={() => handleModerate(art.id, 'APPROVED')}
                      className="inline-flex items-center gap-1 rounded-lg bg-emerald-600 px-2.5 py-1 font-bold text-white"
                    >
                      <Check className="h-3 w-3" /> Approve
                    </button>
                  )}
                  {art.moderationStatus !== 'REJECTED' && (
                    <button
                      type="button"
                      onClick={() => handleModerate(art.id, 'REJECTED')}
                      className="inline-flex items-center gap-1 rounded-lg bg-amber-600 px-2.5 py-1 font-bold text-white"
                    >
                      <X className="h-3 w-3" /> Reject
                    </button>
                  )}
                  <button
                    type="button"
                    onClick={() => handleDelete(art.id)}
                    className="inline-flex items-center gap-1 rounded-lg border border-slate-300 px-2.5 py-1 font-semibold text-slate-700 hover:bg-red-50 hover:text-red-700"
                  >
                    <Trash2 className="h-3 w-3" /> Delete
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>

      <MechanicQaTab onMessage={onMessage} />
    </div>
  );
}
