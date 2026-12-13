export default function StatusBadge({ status }) {
  const styles = {
    online: 'bg-emerald-100 text-emerald-800 border-emerald-200',
    offline: 'bg-amber-100 text-amber-800 border-amber-200',
    checking: 'bg-slate-100 text-slate-700 border-slate-200',
  };

  const labels = {
    online: 'API Online',
    offline: 'API Offline',
    checking: 'Checking API...',
  };

  return (
    <span
      className={`inline-flex items-center rounded-full border px-3 py-1 text-xs font-medium ${
        styles[status] || styles.checking
      }`}
    >
      {labels[status] || labels.checking}
    </span>
  );
}
