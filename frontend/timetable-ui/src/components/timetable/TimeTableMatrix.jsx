const DAYS = ['monday', 'tuesday', 'wednesday', 'thursday', 'friday', 'saturday', 'sunday']

function dayIndex(day) {
  const index = DAYS.indexOf(String(day).toLowerCase())
  return index < 0 ? DAYS.length : index
}

function typeLabel(value) {
  const normalized = String(value || 'THEORY').toUpperCase()
  return normalized.replaceAll('_', ' ')
}

function isLab(value) {
  return /LAB|PRACTICAL/i.test(String(value || ''))
}

function matchesSearch(entry, search) {
  if (!search) return true
  const text = [
    entry.subjectCode,
    entry.subjectName,
    entry.sectionName,
    entry.facultyName,
    entry.roomName,
    entry.sessionType,
  ].join(' ').toLowerCase()
  return text.includes(search.toLowerCase())
}

function SessionCard({ entry, search, selected, onSelect }) {
  const lab = isLab(entry.sessionType)
  const match = matchesSearch(entry, search)
  return (
    <button
      type="button"
      onClick={() => onSelect(entry)}
      title={`${entry.subjectName} · ${entry.sectionName} · ${entry.facultyName} · ${entry.roomName}`}
      className={`flex min-w-0 flex-col gap-1 rounded-md border border-l-4 p-2 text-left transition-colors ${
        lab ? 'border-purple-200 border-l-purple-600 bg-purple-50/80 text-purple-950'
          : 'border-indigo-200 border-l-indigo-600 bg-indigo-50/80 text-indigo-950'
      } ${selected ? 'ring-2 ring-primary ring-offset-1' : 'hover:bg-white'} ${match ? 'opacity-100' : 'opacity-30'}`}
    >
      <span className="truncate text-xs font-bold">{entry.subjectCode} · {entry.subjectName}</span>
      <span className="truncate text-[11px]">{entry.sectionName} · {entry.facultyName}</span>
      <span className="truncate text-[10px] text-on-surface-variant">{entry.roomName}</span>
      <span className="flex items-center justify-between gap-1 text-[10px] font-semibold">
        <span className="truncate">{typeLabel(entry.sessionType)}</span>
        <span className="shrink-0">{entry.durationPeriods > 1 ? `${entry.durationPeriods} periods` : ''}</span>
      </span>
    </button>
  )
}

export default function TimetableMatrix({
  entries,
  timeSlots,
  search,
  onSelect,
  selectedEntryId,
}) {
  const periods = [...new Map(timeSlots
    .slice()
    .sort((left, right) => left.periodNumber - right.periodNumber)
    .map((slot) => [slot.periodNumber, slot])).values()]
  const days = [...new Set(timeSlots.map((slot) => slot.dayOfWeek))]
    .sort((left, right) => dayIndex(left) - dayIndex(right) || left.localeCompare(right))
  const entriesByDayPeriod = new Map()
  for (const entry of entries) {
    const key = `${String(entry.dayOfWeek).toLowerCase()}-${entry.periodNumber}`
    const group = entriesByDayPeriod.get(key) || []
    group.push(entry)
    entriesByDayPeriod.set(key, group)
  }
  const columns = `minmax(150px, 1fr) repeat(${Math.max(periods.length, 1)}, minmax(150px, 1fr))`

  if (!timeSlots.length) {
    return <div className="rounded-lg border border-outline-variant bg-surface-container-lowest p-8 text-center text-sm text-on-surface-variant">No configured time slots are available.</div>
  }

  return (
    <div className="timetable-scroll min-w-0 max-w-full overflow-auto rounded-lg border border-outline-variant bg-surface-container-lowest shadow-sm">
      <div className="min-w-[1100px]">
        <div
          className="sticky top-0 z-10 grid divide-x divide-outline-variant border-b border-outline-variant bg-surface-container text-center text-label-sm"
          style={{ gridTemplateColumns: columns }}
        >
          <div className="sticky left-0 z-20 flex items-center justify-center bg-surface-container p-2 font-bold">Day / Time</div>
          {periods.map((slot) => (
            <div key={slot.periodNumber} className="p-2">
              <div className="font-bold">Period {slot.periodNumber}</div>
              <div className="text-[10px] text-on-surface-variant">{slot.startTime} – {slot.endTime}</div>
            </div>
          ))}
        </div>

        {days.map((day) => {
          const dayEntries = entries.filter((entry) => entry.dayOfWeek.toLowerCase() === day.toLowerCase())
          const dayCells = []
          for (let index = 0; index < periods.length; index += 1) {
            const slot = periods[index]
            const key = `${day.toLowerCase()}-${slot.periodNumber}`
            const cellEntries = entriesByDayPeriod.get(key) || []
            const maxDuration = Math.max(1, ...cellEntries.map((entry) => entry.durationPeriods || 1))
            const blockedByLaterStart = periods
              .slice(index + 1, index + maxDuration)
              .some((period) => (entriesByDayPeriod.get(`${day.toLowerCase()}-${period.periodNumber}`) || []).length > 0)
            const span = blockedByLaterStart ? 1 : Math.min(maxDuration, periods.length - index)
            dayCells.push(
              <div
                key={`${day}-${slot.periodNumber}`}
                className="flex min-w-0 flex-col gap-1 bg-surface-bright p-1"
                style={{ gridColumn: `${index + 2} / span ${span}` }}
              >
                {cellEntries.map((entry) => (
                  <SessionCard
                    key={entry.id}
                    entry={entry}
                    search={search}
                    selected={String(entry.id) === String(selectedEntryId)}
                    onSelect={onSelect}
                  />
                ))}
                {!cellEntries.length && <span className="m-auto text-[10px] text-outline">Free</span>}
              </div>,
            )
            index += span - 1
          }
          return (
            <div
              key={day}
              className="grid min-h-24 divide-x divide-outline-variant border-b border-outline-variant"
              style={{ gridTemplateColumns: columns }}
            >
              <div className="sticky left-0 z-10 flex flex-col items-center justify-center bg-surface-container-low p-2 text-center">
                <span className="text-label-md font-bold">{day.charAt(0).toUpperCase() + day.slice(1).toLowerCase()}</span>
                <span className="text-[10px] text-on-surface-variant">{dayEntries.length} sessions</span>
              </div>
              {dayCells}
            </div>
          )
        })}
      </div>
    </div>
  )
}
