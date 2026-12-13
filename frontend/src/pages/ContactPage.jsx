import { useState } from 'react';
import { AlertCircle, CheckCircle2, Clock, Loader2, Mail, MapPin, Phone, Send } from 'lucide-react';
import WorkshopMapPanel from '../components/WorkshopMapPanel';
import { workshopConfig } from '../config/workshopConfig';
import { sendContactInquiry } from '../services/bookingService';

const initialForm = {
  fullName: '',
  email: '',
  phone: '',
  subject: '',
  message: '',
};

export default function ContactPage() {
  const [form, setForm] = useState(initialForm);
  const [errors, setErrors] = useState({});
  const [submitting, setSubmitting] = useState(false);
  const [feedback, setFeedback] = useState(null);

  const validate = () => {
    const next = {};
    if (!form.fullName.trim()) next.fullName = 'Your name is required.';
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim())) {
      next.email = 'Please enter a valid email address.';
    }
    if (!form.subject.trim()) next.subject = 'Subject is required.';
    if (form.message.trim().length < 10) {
      next.message = 'Please enter at least 10 characters in your message.';
    }
    setErrors(next);
    return Object.keys(next).length === 0;
  };

  const handleChange = (field) => (event) => {
    setForm((prev) => ({ ...prev, [field]: event.target.value }));
    if (errors[field]) setErrors((prev) => ({ ...prev, [field]: undefined }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setFeedback(null);
    if (!validate()) return;

    setSubmitting(true);
    try {
      const response = await sendContactInquiry(form);
      setFeedback({
        type: 'success',
        message: response?.message || 'Your inquiry has been sent to our workshop desk.',
      });
      setForm(initialForm);
    } catch (err) {
      setFeedback({
        type: 'error',
        message:
          err?.response?.data?.message ||
          'Unable to send inquiry right now. The backend contact endpoint (`POST /api/v1/contact`) is not connected yet.',
      });
    } finally {
      setSubmitting(false);
    }
  };

  const inputClass = (field) =>
    `mt-1.5 w-full rounded-xl border px-3.5 py-2.5 text-sm text-slate-900 focus:outline-none focus:ring-2 ${
      errors[field]
        ? 'border-red-400 bg-red-50/40 focus:border-red-500 focus:ring-red-200'
        : 'border-slate-300 bg-white focus:border-orange-500 focus:ring-orange-500/20'
    }`;

  return (
    <div className="bg-slate-50">
      <section className="bg-[#0A1128] py-14 text-white">
        <div className="mx-auto max-w-6xl px-4 sm:px-6 lg:px-8">
          <p className="text-xs font-bold tracking-[0.18em] text-orange-400 uppercase">
            Get In Touch
          </p>
          <h1 className="mt-2 text-3xl font-extrabold sm:text-4xl">Contact Us</h1>
          <p className="mt-3 max-w-2xl text-sm text-slate-300 sm:text-base">
            Reach our workshop service desk for diagnostic questions, spare parts inquiries,
            or used-car inspection scheduling.
          </p>
        </div>
      </section>

      <section className="mx-auto grid max-w-6xl gap-8 px-4 py-12 sm:px-6 lg:grid-cols-5 lg:px-8">
        <div className="space-y-6 lg:col-span-2">
          <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
            <h2 className="text-lg font-bold text-slate-900">{workshopConfig.legalTitle}</h2>
            {workshopConfig.isPlaceholderDetails && (
              <p className="mt-2 rounded-lg bg-orange-50 px-3 py-2 text-xs text-orange-800">
                {workshopConfig.placeholderNotice}
              </p>
            )}

            <dl className="mt-5 space-y-4 text-sm text-slate-700">
              <div className="flex items-start gap-3">
                <MapPin className="mt-0.5 h-5 w-5 shrink-0 text-orange-500" />
                <div>
                  <dt className="font-semibold text-slate-900">Address</dt>
                  <dd>
                    {workshopConfig.contact.addressLine1}, {workshopConfig.contact.addressLine2}
                    <br />
                    {workshopConfig.contact.cityRegion}
                  </dd>
                </div>
              </div>
              <div className="flex items-start gap-3">
                <Phone className="mt-0.5 h-5 w-5 shrink-0 text-orange-500" />
                <div>
                  <dt className="font-semibold text-slate-900">Phone</dt>
                  <dd>{workshopConfig.contact.phone}</dd>
                </div>
              </div>
              <div className="flex items-start gap-3">
                <Mail className="mt-0.5 h-5 w-5 shrink-0 text-orange-500" />
                <div>
                  <dt className="font-semibold text-slate-900">Email</dt>
                  <dd>{workshopConfig.contact.email}</dd>
                </div>
              </div>
              <div className="flex items-start gap-3">
                <Clock className="mt-0.5 h-5 w-5 shrink-0 text-orange-500" />
                <div>
                  <dt className="font-semibold text-slate-900">Hours</dt>
                  <dd>{workshopConfig.contact.hoursWeekday}</dd>
                  <dd className="text-slate-500">{workshopConfig.contact.hoursWeekend}</dd>
                </div>
              </div>
            </dl>
          </div>

          <WorkshopMapPanel showServiceLocations={false} />
        </div>

        <form
          onSubmit={handleSubmit}
          noValidate
          className="space-y-5 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8 lg:col-span-3"
        >
          <h2 className="text-xl font-bold text-slate-900">Send a Message</h2>

          {feedback && (
            <div
              className={`flex items-start gap-3 rounded-xl border p-4 text-sm ${
                feedback.type === 'success'
                  ? 'border-emerald-200 bg-emerald-50 text-emerald-900'
                  : 'border-red-200 bg-red-50 text-red-900'
              }`}
            >
              {feedback.type === 'success' ? (
                <CheckCircle2 className="mt-0.5 h-5 w-5 shrink-0" />
              ) : (
                <AlertCircle className="mt-0.5 h-5 w-5 shrink-0" />
              )}
              <p className="font-medium">{feedback.message}</p>
            </div>
          )}

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="text-xs font-semibold text-slate-700">Full Name *</label>
              <input
                type="text"
                value={form.fullName}
                onChange={handleChange('fullName')}
                placeholder="Jordan Taylor"
                className={inputClass('fullName')}
              />
              {errors.fullName && (
                <p className="mt-1 text-xs text-red-600">{errors.fullName}</p>
              )}
            </div>
            <div>
              <label className="text-xs font-semibold text-slate-700">Email *</label>
              <input
                type="email"
                value={form.email}
                onChange={handleChange('email')}
                placeholder="jordan@example.com"
                className={inputClass('email')}
              />
              {errors.email && <p className="mt-1 text-xs text-red-600">{errors.email}</p>}
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="text-xs font-semibold text-slate-700">Phone</label>
              <input
                type="tel"
                value={form.phone}
                onChange={handleChange('phone')}
                placeholder="+1 555 010 4421"
                className={inputClass('phone')}
              />
            </div>
            <div>
              <label className="text-xs font-semibold text-slate-700">Subject *</label>
              <input
                type="text"
                value={form.subject}
                onChange={handleChange('subject')}
                placeholder="Wheel alignment quote or part inquiry"
                className={inputClass('subject')}
              />
              {errors.subject && <p className="mt-1 text-xs text-red-600">{errors.subject}</p>}
            </div>
          </div>

          <div>
            <label className="text-xs font-semibold text-slate-700">Message *</label>
            <textarea
              rows={5}
              value={form.message}
              onChange={handleChange('message')}
              placeholder="How can our workshop team help?"
              className={inputClass('message')}
            />
            {errors.message && <p className="mt-1 text-xs text-red-600">{errors.message}</p>}
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="inline-flex items-center gap-2 rounded-xl bg-orange-500 px-6 py-3 text-sm font-bold text-white shadow-md transition hover:bg-orange-600 disabled:opacity-60"
          >
            {submitting ? <Loader2 className="h-4 w-4 animate-spin" /> : <Send className="h-4 w-4" />}
            {submitting ? 'Sending...' : 'Send Message'}
          </button>
        </form>
      </section>
    </div>
  );
}
