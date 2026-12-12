import Icon from '../common/Icon'

function Detail({ label, value }) {
  return (
    <div className="flex items-start justify-between gap-3 border-b border-outline-variant/70 py-2 last:border-0">
      <span className="text-sm text-on-surface-variant">{label}</span>
      <span className="text-right text-sm font-semibold text-on-surface">{value || '—'}</span>
    </div>
  )
}

export default function Inspector({ entry, timetable, onClose, onRevise }) {
  return (
    <aside className="inspector flex w-96 flex-shrink-0 flex-col overflow-y-auto border-l border-outline-variant bg-surface-container-lowest shadow-lg">
      <div className="flex items-center justify-between border-b border-outline-variant bg-surface-container-low p-4">
        <div className="flex items-center gap-2">
          <Icon name="info" className="text-xl text-primary" />
          <h2 className="text-headline-sm font-bold text-on-surface">Session Details</h2>
        </div>
        <button onClick={onClose} className="rounded p-1 text-on-surface-variant hover:bg-surface-container hover:text-on-surface" aria-label="Close details">
          <Icon name="close" className="text-lg" />
        </button>
      </div>

      {entry ? (
        <div className="flex flex-1 flex-col gap-4 p-4">
          <div className="rounded-lg border border-primary/20 bg-primary-fixed/40 p-3">
            <div className="flex items-center gap-2 text-sm font-bold text-on-surface">
              <Icon name="schedule" className="text-base text-primary" />
              {entry.dayOfWeek} · {entry.startTime} – {entry.endTime}
            </div>
            <p className="mt-1 text-xs text-on-surface-variant">
              Period {entry.periodNumber}{entry.durationPeriods > 1 ? ` · ${entry.durationPeriods} consecutive periods` : ''}
            </p>
          </div>

          <section className="rounded-lg border border-outline-variant bg-surface-bright p-3">
            <p className="text-xs font-bold uppercase tracking-wide text-primary">{entry.subjectCode}</p>
            <h3 className="mt-1 text-lg font-bold text-on-surface">{entry.subjectName}</h3>
            <div className="mt-3">
              <Detail label="Session type" value={entry.sessionType?.replaceAll('_', ' ')} />
              <Detail label="Section" value={entry.sectionName} />
              <Detail label="Enrollment" value={entry.studentCount} />
              <Detail label="Faculty" value={entry.facultyName} />
              <Detail label="Room" value={entry.roomName} />
              <Detail label="Assignment source" value={entry.assignmentSource} />
              <Detail label="Pinned placement" value={entry.locked ? 'Yes' : 'No'} />
            </div>
          </section>

          <section className="rounded-lg border border-outline-variant bg-surface-bright p-3">
            <h3 className="mb-1 text-xs font-bold uppercase text-on-surface-variant">Published version</h3>
            <Detail label="Timetable" value={timetable?.name || timetable?.semester} />
            <Detail label="Academic year" value={timetable?.academicYear} />
            <Detail label="Version" value={timetable?.versionNumber} />
            <Detail label="Published" value={timetable?.publishedAt ? new Date(timetable.publishedAt).toLocaleString() : 'Legacy record'} />
          </section>

          <div className="rounded-lg border border-amber-200 bg-amber-50 p-3 text-sm text-amber-950">
            Published timetable sessions are read-only. Create a Scheduling revision to move or remove this session.
          </div>
        </div>
      ) : (
        <div className="flex flex-1 items-center justify-center p-8 text-center text-sm text-on-surface-variant">
          Select a session in the timetable to inspect its details.
        </div>
      )}

      <div className="border-t border-outline-variant bg-surface-container-lowest p-4">
        <button
          onClick={onRevise}
          disabled={!timetable}
          className="flex w-full items-center justify-center gap-2 rounded bg-primary px-3 py-2 text-sm font-semibold text-on-primary shadow-sm hover:bg-primary-container disabled:opacity-50"
        >
          <Icon name="edit_calendar" className="text-base" />
          Revise in Scheduling
        </button>
      </div>
    </aside>
  )
}
