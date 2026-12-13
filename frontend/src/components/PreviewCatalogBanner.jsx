import { Info } from 'lucide-react';

export default function PreviewCatalogBanner({ source, label = 'catalog items' }) {
  if (source !== 'preview') {
    return null;
  }

  return (
    <div className="flex items-start gap-3 rounded-xl border border-orange-200 bg-orange-50/90 px-4 py-3 text-xs text-slate-700 sm:text-sm">
      <Info className="mt-0.5 h-4 w-4 shrink-0 text-orange-600" />
      <p>
        <span className="font-semibold text-slate-900">Development Preview Mode:</span>{' '}
        Displaying temporary sample {label} because the backend catalog endpoint is not
        connected yet. Live records from MongoDB Atlas will replace this automatically once
        Phase 3+ APIs are active.
      </p>
    </div>
  );
}
