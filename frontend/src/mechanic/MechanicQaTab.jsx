import { useEffect, useState } from 'react';
import { AlertTriangle, HelpCircle, ImagePlus, Send } from 'lucide-react';
import { EmptyState, LoadingState } from '../components/StateFeedback';
import { resolveMediaUrl } from '../services/apiClient';
import { fetchQaQuestions, replyToQaQuestion } from '../services/advancedService';
import { uploadWorkshopImage } from '../services/workshopService';

export default function MechanicQaTab({ onMessage }) {
  const [questions, setQuestions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [replyTextById, setReplyTextById] = useState({});
  const [inspectReqById, setInspectReqById] = useState({});
  const [photosById, setPhotosById] = useState({});
  const [busyId, setBusyId] = useState('');

  useEffect(() => {
    let active = true;
    fetchQaQuestions()
      .then((res) => {
        if (active) setQuestions(Array.isArray(res.data) ? res.data : []);
      })
      .catch(() => {})
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleAttachPhoto = async (questionId, file) => {
    if (!file) return;
    try {
      const res = await uploadWorkshopImage(file, 'ask-mechanic');
      const url = res.data?.url;
      if (url) {
        setPhotosById((p) => ({
          ...p,
          [questionId]: [...(p[questionId] || []), url],
        }));
      }
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to upload attachment.',
      });
    }
  };

  const handleReply = async (e, qId) => {
    e.preventDefault();
    const replyText = (replyTextById[qId] || '').trim();
    if (replyText.length < 5) {
      onMessage?.({ type: 'error', text: 'Enter a diagnostic reply of at least 5 characters.' });
      return;
    }
    setBusyId(qId);
    try {
      const res = await replyToQaQuestion(qId, {
        replyText,
        attachmentUrls: photosById[qId] || [],
        inspectionRequired: Boolean(inspectReqById[qId]),
      });
      const updated = res.data;
      if (updated) {
        setQuestions((prev) => prev.map((q) => (q.id === qId ? updated : q)));
      }
      setReplyTextById((p) => ({ ...p, [qId]: '' }));
      setPhotosById((p) => ({ ...p, [qId]: [] }));
      onMessage?.({ type: 'success', text: 'Response posted to customer.' });
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to post reply.',
      });
    } finally {
      setBusyId('');
    }
  };

  if (loading) return <LoadingState message="Loading Ask-a-Mechanic customer queue..." />;

  return (
    <div className="space-y-4">
      <div className="flex items-center gap-2">
        <HelpCircle className="h-5 w-5 text-orange-500" />
        <div>
          <h2 className="text-lg font-bold text-slate-900">
            Customer Vehicle Questions ({questions.length})
          </h2>
          <p className="text-xs text-slate-500">
            Provide expert preliminary guidance and flag in-person inspection when hands-on checks
            are needed.
          </p>
        </div>
      </div>

      {questions.length === 0 ? (
        <EmptyState
          title="No Customer Questions Yet"
          description="Questions submitted from customer dashboards appear here for technician responses."
        />
      ) : (
        <div className="space-y-4">
          {questions.map((q) => (
            <div
              key={q.id}
              className="space-y-3 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
            >
              <div className="flex flex-wrap items-start justify-between gap-2">
                <div>
                  <span className="font-mono text-xs font-bold text-slate-700">
                    {q.questionNumber}
                  </span>
                  <span className="ml-2 rounded-full bg-orange-100 px-2.5 py-0.5 text-[10px] font-bold text-orange-800">
                    {q.status.replace(/_/g, ' ')}
                  </span>
                  <h3 className="mt-1 text-sm font-bold text-slate-900">{q.subject}</h3>
                  <p className="text-xs text-slate-500">
                    Asked by {q.customerName}
                    {q.vehicleSummary ? ` • ${q.vehicleSummary}` : ''}
                  </p>
                </div>
              </div>

              <p className="text-xs text-slate-700">{q.questionText}</p>

              {(q.attachmentUrls || []).length > 0 && (
                <div className="flex flex-wrap gap-2">
                  {q.attachmentUrls.map((u) => (
                    <img
                      key={u}
                      src={resolveMediaUrl(u)}
                      alt="Customer upload"
                      className="h-16 w-16 rounded-lg border border-slate-200 object-cover"
                    />
                  ))}
                </div>
              )}

              {(q.replies || []).map((rep) => (
                <div key={rep.replyId} className="rounded-xl bg-slate-50 p-3 text-xs">
                  <p className="font-bold text-slate-900">
                    {rep.responderName} ({rep.responderRole})
                    {rep.inspectionRequired && (
                      <span className="ml-2 rounded bg-red-100 px-1.5 py-0.5 text-[10px] text-red-800">
                        Inspection Required
                      </span>
                    )}
                  </p>
                  <p className="mt-1 text-slate-700">{rep.replyText}</p>
                </div>
              ))}

              <form
                onSubmit={(e) => handleReply(e, q.id)}
                className="space-y-2 border-t border-slate-100 pt-3"
              >
                <textarea
                  rows={2}
                  value={replyTextById[q.id] || ''}
                  onChange={(e) => setReplyTextById((p) => ({ ...p, [q.id]: e.target.value }))}
                  placeholder="Write technician advice..."
                  className="w-full rounded-xl border border-slate-300 px-3 py-2 text-xs"
                />
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex flex-wrap items-center gap-3">
                    <label className="flex cursor-pointer items-center gap-1.5 text-xs font-semibold text-slate-700">
                      <input
                        type="checkbox"
                        checked={Boolean(inspectReqById[q.id])}
                        onChange={(e) =>
                          setInspectReqById((p) => ({ ...p, [q.id]: e.target.checked }))
                        }
                        className="accent-red-600"
                      />
                      <AlertTriangle className="h-3.5 w-3.5 text-red-600" />
                      In-person workshop inspection required
                    </label>
                    <label className="inline-flex cursor-pointer items-center gap-1 rounded-lg border border-slate-300 px-2.5 py-1 text-xs font-semibold text-slate-700 hover:bg-slate-50">
                      <ImagePlus className="h-3.5 w-3.5 text-orange-500" />
                      Attach Image ({(photosById[q.id] || []).length})
                      <input
                        type="file"
                        accept="image/jpeg,image/png,image/webp"
                        onChange={(e) => handleAttachPhoto(q.id, e.target.files?.[0])}
                        className="hidden"
                      />
                    </label>
                  </div>
                  <button
                    type="submit"
                    disabled={busyId === q.id}
                    className="inline-flex items-center gap-1 rounded-xl bg-[#0A1128] px-4 py-1.5 text-xs font-bold text-white hover:bg-orange-500 disabled:opacity-60"
                  >
                    <Send className="h-3.5 w-3.5" /> Post Reply
                  </button>
                </div>
              </form>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
