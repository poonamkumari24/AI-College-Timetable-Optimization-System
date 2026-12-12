import Icon from "../common/Icon";

const colors = [
  "bg-primary-container",
  "bg-primary",
  "bg-secondary-fixed-dim",
  "bg-secondary",
  "bg-tertiary",
  "bg-error",
];

export default function Analytics({ summary, onAction }) {
  const maximumFaculty = Math.max(1, ...summary.facultyByDepartment.map((item) => item.faculty));
  const maximumSessions = Math.max(1, ...summary.sessionsByDay.map((item) => item.sessions));
  const availabilityRate = summary.availability.eligibleFaculty
    ? (summary.availability.submittedFaculty / summary.availability.eligibleFaculty) * 100
    : null;

  return (
    <section className="grid grid-cols-1 gap-6 lg:grid-cols-2 xl:grid-cols-3 2xl:grid-cols-4">
      <CardShell
        icon="equalizer"
        title="Faculty by Department"
        subtitle="Faculty records grouped by department"
        footer={
          <div className="mt-6 flex items-center justify-between border-t border-outline-variant pt-4 text-body-sm text-on-surface-variant">
            <span>Total faculty: <strong className="text-on-surface">{summary.faculty.total}</strong></span>
            <button onClick={() => onAction("faculty")} className="font-semibold text-primary hover:underline">
              View Faculty →
            </button>
          </div>
        }
      >
        {summary.facultyByDepartment.length ? (
          <div className="mt-6 max-h-64 space-y-4 overflow-y-auto pr-1">
            {summary.facultyByDepartment.map((row, index) => (
              <div key={row.department}>
                <div className="mb-1.5 flex justify-between gap-3 text-body-sm">
                  <span className="truncate font-medium text-on-surface">{row.department}</span>
                  <span className="font-bold text-on-surface">{row.faculty}</span>
                </div>
                <div className="h-2.5 w-full overflow-hidden rounded-full bg-surface-container">
                  <div
                    className={`h-full rounded-full ${colors[index % colors.length]}`}
                    style={{ width: `${(row.faculty / maximumFaculty) * 100}%` }}
                  />
                </div>
              </div>
            ))}
          </div>
        ) : <EmptyChart>No faculty records are available.</EmptyChart>}
      </CardShell>

      <CardShell
        icon="event_available"
        title="Faculty Availability"
        subtitle={summary.availability.eligibleFaculty
          ? "Submission status for the selected academic scope"
          : "No active faculty are eligible for this scope"}
        footer={
          <div className="mt-6 border-t border-outline-variant pt-4 text-right text-body-sm">
            <button onClick={() => onAction("availability")} className="font-semibold text-primary hover:underline">
              Open Availability →
            </button>
          </div>
        }
      >
        <div className="mt-6">
          <div className="flex items-baseline justify-between gap-2">
            <span className="text-headline-md font-bold text-on-surface">
              {summary.availability.submittedFaculty} / {summary.availability.eligibleFaculty}
            </span>
            <span className="text-label-sm text-on-surface-variant">
              {availabilityRate == null ? "No eligible faculty" : `${availabilityRate.toFixed(1)}% submitted`}
            </span>
          </div>
          {availabilityRate != null && (
            <div
              className="mt-2 h-2.5 w-full overflow-hidden rounded-full bg-surface-container"
              role="progressbar"
              aria-label="Faculty availability submissions"
              aria-valuemin={0}
              aria-valuemax={100}
              aria-valuenow={Math.min(100, Math.max(0, availabilityRate))}
            >
              <div
                className="h-full rounded-full bg-primary-container"
                style={{ width: `${Math.min(100, Math.max(0, availabilityRate))}%` }}
              />
            </div>
          )}
          <div className="mt-5 grid grid-cols-2 gap-3">
            <AvailabilityMetric label="Verified" value={summary.availability.verifiedFaculty} />
            <AvailabilityMetric label="Pending verification" value={summary.availability.pendingVerification} />
            <AvailabilityMetric label="Missing submissions" value={summary.availability.missingSubmissions} />
            <AvailabilityMetric label="Protected time slots" value={summary.availability.protectedTimeSlots} />
            <AvailabilityMetric label="Active facility blackouts" value={summary.availability.activeBlackouts} />
            <AvailabilityMetric
              label="Preference satisfaction"
              value={summary.availability.preferenceSatisfactionPercent == null
                ? "—"
                : `${summary.availability.preferenceSatisfactionPercent.toFixed(1)}%`}
            />
          </div>
        </div>
      </CardShell>

      <CardShell
        icon="domain"
        title="Room & Lab Utilization"
        subtitle="Average booked hours against configured weekly slots"
        footer={
          <div className="mt-6 flex items-center justify-between border-t border-outline-variant pt-4 text-body-sm text-on-surface-variant">
            <span>Campus average: <strong className="font-bold text-primary">{summary.facilities.total ? `${summary.facilities.averageWeeklyUtilization.toFixed(1)}%` : "—"}</strong></span>
            <button onClick={() => onAction("rooms")} className="font-semibold text-primary hover:underline">
              View Facilities →
            </button>
          </div>
        }
      >
        {summary.facilityUtilizationByCategory.length ? (
          <div className="mt-6 space-y-4">
            {summary.facilityUtilizationByCategory.map((row, index) => (
              <div key={row.category}>
                <div className="mb-1.5 flex justify-between gap-3 text-body-sm">
                  <span className="truncate font-medium text-on-surface">
                    {row.category.replaceAll("_", " ")} ({row.facilities})
                  </span>
                  <span className="font-bold text-on-surface">{row.averageWeeklyUtilization.toFixed(1)}%</span>
                </div>
                <div className="h-2 w-full overflow-hidden rounded-full bg-surface-container">
                  <div
                    className={`h-full rounded-full ${colors[index % colors.length]}`}
                    style={{ width: `${Math.min(100, Math.max(0, row.averageWeeklyUtilization))}%` }}
                  />
                </div>
              </div>
            ))}
          </div>
        ) : <EmptyChart>No facilities are available.</EmptyChart>}
      </CardShell>

      <CardShell
        icon="calendar_view_week"
        title="Classes by Day"
        subtitle="Published sessions in the selected academic scope"
      >
        {summary.sessionsByDay.length ? (
          <>
            <div className="mt-6 flex h-36 items-end justify-between border-b border-outline-variant px-2 pt-4">
              {summary.sessionsByDay.map((row) => (
                <div key={row.day} className="flex h-full flex-1 flex-col items-center justify-end gap-1.5">
                  <span className="text-label-sm font-medium text-on-surface">{row.sessions}</span>
                  <div
                    className="w-7 rounded-t bg-primary-container"
                    style={{ height: `${Math.max(4, (row.sessions / maximumSessions) * 75)}%` }}
                    title={`${row.sessions} published sessions`}
                  />
                  <span className="text-label-sm text-on-surface-variant">{row.day.slice(0, 3)}</span>
                </div>
              ))}
            </div>
            <div className="mt-6 flex items-center justify-between text-body-sm text-on-surface-variant">
              <span>Weekly published sessions: <strong className="text-on-surface">
                {summary.sessionsByDay.reduce((total, row) => total + row.sessions, 0)}
              </strong></span>
              <button onClick={() => onAction("timetable")} className="font-semibold text-primary hover:underline">
                View Timetable →
              </button>
            </div>
          </>
        ) : <EmptyChart>No published sessions are available for this term.</EmptyChart>}
      </CardShell>
    </section>
  );
}

function CardShell({ icon, title, subtitle, children, footer }) {
  return (
    <div className="flex flex-col justify-between rounded-xl border border-outline-variant bg-surface-container-lowest p-6 shadow-sm">
      <div>
        <div className="flex items-center justify-between border-b border-outline-variant pb-3">
          <div>
            <h3 className="text-headline-sm text-on-surface">{title}</h3>
            <p className="text-body-sm text-on-surface-variant">{subtitle}</p>
          </div>
          <Icon className="text-outline">{icon}</Icon>
        </div>
        {children}
      </div>
      {footer}
    </div>
  );
}

function EmptyChart({ children }) {
  return <p className="mt-6 rounded-lg bg-surface-container-low p-4 text-body-sm text-on-surface-variant">{children}</p>;
}

function AvailabilityMetric({ label, value }) {
  return (
    <div className="rounded-lg bg-surface-container-low p-2.5">
      <div className="text-label-sm text-on-surface-variant">{label}</div>
      <div className="mt-1 text-label-md font-semibold text-on-surface">{value}</div>
    </div>
  );
}
