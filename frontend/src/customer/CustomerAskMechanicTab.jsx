import { useEffect, useState } from 'react';
import { AlertTriangle, HelpCircle, ImagePlus, Send } from 'lucide-react';
import { EmptyState, LoadingState } from '../components/StateFeedback';
import { resolveMediaUrl } from '../services/apiClient';
import { fetchMyMechanicQuestions, submitMechanicQuestion } from '../services/advancedService';
import { uploadWorkshopImage } from '../services/workshopService';

export default function CustomerAskMechanicTab({ vehicles = [], onMessage }) {
  const [questions, setQuestions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [uploadingPhoto, setUploadingPhoto] = useState(false);
  const [form, setForm] = useState({
    vehicleId: '',
    subject: '',
    questionText: '',
    attachmentUrls: [],
  });

  useEffect(() => {
    let active = true;
    fetchMyMechanicQuestions()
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

  const handlePhotoUpload = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploadingPhoto(true);
    try {
      const res = await uploadWorkshopImage(file, 'ask-mechanic');
      const url = res.data?.url;
      if (url) {
        setForm((p) => ({ ...p, attachmentUrls: [...p.attachmentUrls, url] }));
      }
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to upload attachment photo.',
      });
    } finally {
      setUploadingPhoto(false);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      const res = await submitMechanicQuestion({
        vehicleId: form.vehicleId || null,
        subject: form.subject.trim(),
        questionText: form.questionText.trim(),
        attachmentUrls: form.attachmentUrls,
      });
      if (res.data) {
        setQuestions((prev) => [res.data, ...prev]);
      }
      setForm({ vehicleId: '', subject: '', questionText: '', attachmentUrls: [] });
      onMessage?.({ type: 'success', text: 'Question sent to AutoCare specialists.' });
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to submit question.',
      });
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) return <LoadingState message="Loading Ask-a-Mechanic Q&A thread..." />;

  return (
    <div className="grid gap-6 lg:grid-cols-2">
      <form
        onSubmit={handleSubmit}
        className="space-y-4 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm"
      >
        <div className="flex items-center gap-2">
          <HelpCircle className="h-5 w-5 text-orange-500" />
          <h2 className="text-lg font-bold text-slate-900">Ask a Workshop Mechanic</h2>
        </div>

        <select
          value={form.vehicleId}
          onChange={(e) => setForm((p) => ({ ...p, vehicleId: e.target.value }))}
          className="w-full rounded-xl border border-slate-300 px-3 py-2 text-xs"
        >
          <option value="">Select vehicle (optional)</option>
          {vehicles.map((v) => (
            <option key={v.id} value={v.id}>
              {v.manufacturingYear} {v.brand} {v.model} ({v.registrationNumber})
            </option>
          ))}
        </select>

        <input
          required
          minLength={4}
          placeholder="Subject (e.g., Coolant smell after highway drive) *"
          value={form.subject}
          onChange={(e) => setForm((p) => ({ ...p, subject: e.target.value }))}
          className="w-full rounded-xl border border-slate-300 px-3 py-2 text-xs"
        />

        <textarea
          required
          minLength={10}
          rows={4}
          placeholder="Describe symptoms, dashboard warning lights, noises, or questions..."
          value={form.questionText}
          onChange={(e) => setForm((p) => ({ ...p, questionText: e.target.value }))}
          className="w-full rounded-xl border border-slate-300 px-3 py-2 text-xs"
        />

        <div className="space-y-2">
          <label className="inline-flex cursor-pointer items-center gap-1.5 rounded-xl border border-slate-300 px-3 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50">
            <ImagePlus className="h-4 w-4 text-orange-500" />
            {uploadingPhoto ? 'Uploading Photo...' : 'Attach Photo (Optional)'}
            <input
              type="file"
              accept="image/jpeg,image/png,image/webp"
              onChange={handlePhotoUpload}
              className="hidden"
            />
          </label>
          {form.attachmentUrls.length > 0 && (
            <div className="flex flex-wrap gap-2">
              {form.attachmentUrls.map((url) => (
                <img
                  key={url}
                  src={resolveMediaUrl(url)}
                  alt="Attachment"
                  className="h-14 w-14 rounded-lg border border-slate-200 object-cover"
                />
              ))}
            </div>
          )}
        </div>

        <button
          type="submit"
          disabled={submitting}
          className="inline-flex w-full items-center justify-center gap-1.5 rounded-xl bg-orange-500 py-2.5 text-sm font-bold text-white hover:bg-orange-600 disabled:opacity-60"
        >
          <Send className="h-4 w-4" /> Submit Question
        </button>
      </form>

      <div className="space-y-3">
        <h2 className="text-lg font-bold text-slate-900">My Questions ({questions.length})</h2>
        {questions.length === 0 ? (
          <EmptyState
            title="No Questions Asked Yet"
            description="Submit a symptom or maintenance question to receive responses from certified AutoCare mechanics."
          />
        ) : (
          questions.map((q) => (
            <div
              key={q.id}
              className="space-y-3 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
            >
              <div className="flex flex-wrap items-center justify-between gap-2">
                <span className="font-mono text-xs font-bold text-slate-700">
                  {q.questionNumber}
                </span>
                <span
                  className={`rounded-full px-2.5 py-0.5 text-[10px] font-bold ${
                    q.inspectionRequired
                      ? 'bg-red-100 text-red-800'
                      : 'bg-slate-100 text-slate-700'
                  }`}
                >
                  {q.status.replace(/_/g, ' ')}
                </span>
              </div>

              <div>
                <h3 className="text-sm font-bold text-slate-900">{q.subject}</h3>
                {q.vehicleSummary && (
                  <p className="text-xs text-slate-500">{q.vehicleSummary}</p>
                )}
                <p className="mt-1 text-xs text-slate-700">{q.questionText}</p>
              </div>

              {q.inspectionRequired && (
                <div className="flex items-start gap-2 rounded-xl border border-red-200 bg-red-50 p-3 text-xs font-semibold text-red-900">
                  <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-red-600" />
                  <span>{q.inspectionNotice}</span>
                </div>
              )}

              {(q.replies || []).map((rep) => (
                <div key={rep.replyId} className="rounded-xl bg-slate-50 p-3 text-xs">
                  <p className="font-bold text-slate-900">
                    {rep.responderName} ({rep.responderRole})
                  </p>
                  <p className="mt-1 text-slate-700">{rep.replyText}</p>
                  {(rep.attachmentUrls || []).length > 0 && (
                    <div className="mt-2 flex flex-wrap gap-2">
                      {rep.attachmentUrls.map((u) => (
                        <img
                          key={u}
                          src={resolveMediaUrl(u)}
                          alt="Mechanic reply attachment"
                          className="h-14 w-14 rounded-lg border border-slate-200 object-cover"
                        />
                      ))}
                    </div>
                  )}
                </div>
              ))}
            </div>
          ))
        )}
      </div>
    </div>
  );
}
