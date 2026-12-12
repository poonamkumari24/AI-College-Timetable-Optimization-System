import Icon from '../common/Icon'

export default function KpiCards({ summary }) {
  const { academic, faculty, facilities, scheduling, timetable } = summary
  const utilization = facilities.total
    ? `${facilities.averageWeeklyUtilization.toFixed(1)}% average utilization`
    : 'No facilities recorded'
  const timetableValidation = timetable.latestValidationPassed == null
    ? 'No published timetable to validate'
    : timetable.latestValidationPassed
      ? 'Latest published timetable passed validation'
      : 'Latest published timetable needs review'
  const hasPublishedTimetable = timetable.latestValidationPassed != null
  const cards = [
    {
      label: 'Academic Departments',
      value: academic.departments,
      icon: 'business',
      detail: `${academic.programs} programs · ${academic.semesters} semesters`,
    },
    {
      label: 'Total Faculty',
      value: faculty.total,
      icon: 'badge',
      detail: `${faculty.active} active · ${faculty.inactive} inactive`,
    },
    {
      label: 'Rooms & Labs',
      value: facilities.total,
      icon: 'meeting_room',
      detail: utilization,
    },
    {
      label: 'Published Timetables',
      value: timetable.publishedTimetables,
      icon: 'table_chart',
      detail: `${timetable.scheduledSessions} published sessions`,
    },
    {
      label: 'Hard Conflicts',
      value: hasPublishedTimetable ? timetable.hardConflictCount : '—',
      icon: !hasPublishedTimetable ? 'help' : timetable.hardConflictCount ? 'warning' : 'check_circle',
      detail: timetableValidation,
      warning: hasPublishedTimetable && timetable.hardConflictCount > 0,
    },
    {
      label: 'Optimization Runs',
      value: scheduling.optimizationRuns,
      icon: 'auto_awesome',
      detail: scheduling.latestRunStatus
        ? `Latest run: ${scheduling.latestRunStatus.toLowerCase()}`
        : 'No optimization runs recorded',
    },
  ]

  return (
    <section className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-6">
      {cards.map((card) => (
        <div key={card.label} className="flex flex-col justify-between rounded-xl border border-outline-variant bg-surface-container-lowest p-4 shadow-sm">
          <div className="flex items-start justify-between gap-2">
            <span className="text-label-md text-on-surface-variant">{card.label}</span>
            <span className={`rounded-lg bg-surface-container-low p-2 ${card.warning ? 'text-error' : 'text-primary'}`}>
              <Icon filled>{card.icon}</Icon>
            </span>
          </div>
          <div className="mt-3">
            <div className="text-headline-lg text-on-surface">{card.value}</div>
            <div className="mt-1 text-label-sm text-on-surface-variant">{card.detail}</div>
          </div>
        </div>
      ))}
    </section>
  )
}
