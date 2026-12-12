import Icon from '../common/Icon'

export default function StatusBanner({ timetable, summary, validation, onWarnings }) {
  const conflictCount = validation?.hardConflictCount ?? summary?.hardConflictCount ?? 0
  const status = timetable?.status || 'PUBLISHED'
  return (
    <div className="flex flex-shrink-0 flex-wrap items-center justify-between gap-3 border-b border-outline-variant bg-surface-container-low px-4 py-2 sm:px-6">
      <div className="flex flex-wrap items-center gap-3">
        <span className={`inline-flex items-center gap-1 rounded-full border px-2 py-0.5 text-label-sm font-bold ${
          conflictCount ? 'border-amber-300 bg-amber-100 text-amber-900' : 'border-emerald-300 bg-emerald-100 text-emerald-800'
        }`}>
          <span className={`h-2 w-2 rounded-full ${conflictCount ? 'bg-amber-600' : 'bg-emerald-600'}`} />
          {status} {timetable ? `· v${timetable.versionNumber}` : ''}
        </span>
        <span className="text-sm text-on-surface-variant">
          {summary ? `${summary.totalSessions} sessions · ${summary.sectionCount} sections` : 'Published schedule'}
        </span>
        <span className={`text-sm font-semibold ${conflictCount ? 'text-amber-800' : 'text-emerald-700'}`}>
          {conflictCount} hard conflicts
        </span>
      </div>
      {conflictCount > 0 && (
        <button
          onClick={onWarnings}
          className="flex items-center gap-1 rounded border border-amber-200 bg-amber-50 px-2 py-1 text-label-sm font-medium text-amber-800 hover:bg-amber-100"
        >
          <Icon name="warning" className="text-xs" />
          View validation issues
        </button>
      )}
    </div>
  )
}
