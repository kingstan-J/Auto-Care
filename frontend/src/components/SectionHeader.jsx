export default function SectionHeader({ eyebrow, title, description, align = 'left', action = null }) {
  const alignment = align === 'center' ? 'text-center mx-auto' : 'text-left';

  return (
    <div className={`flex flex-col gap-4 md:flex-row md:items-end md:justify-between ${align === 'center' ? 'md:flex-col md:items-center' : ''}`}>
      <div className={`max-w-2xl ${alignment}`}>
        {eyebrow && (
          <p className="text-xs font-bold tracking-[0.18em] text-orange-500 uppercase">
            {eyebrow}
          </p>
        )}
        <h2 className="mt-2 text-2xl font-bold tracking-tight text-slate-900 sm:text-3xl">
          {title}
        </h2>
        {description && (
          <p className="mt-3 text-sm leading-relaxed text-slate-600 sm:text-base">
            {description}
          </p>
        )}
      </div>
      {action && <div className="shrink-0">{action}</div>}
    </div>
  );
}
