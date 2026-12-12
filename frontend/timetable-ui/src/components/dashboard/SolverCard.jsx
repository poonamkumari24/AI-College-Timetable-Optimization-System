import Icon from "../common/Icon";

export default function SolverCard({ scheduling, timetable, onOpenScheduling }) {
  const running = ["QUEUED", "RUNNING"].includes(scheduling.latestRunStatus);
  const status = scheduling.latestRunStatus ?? "NO RUNS";
  const placed = scheduling.placedRequirements;
  const unplaced = scheduling.unplacedRequirements;
  const scheduledValue = placed == null || unplaced == null
    ? "—"
    : `${placed} / ${placed + unplaced}`;

  return (
    <section className="overflow-hidden rounded-xl border border-outline-variant bg-surface-container-lowest shadow-sm">
      <div className="flex flex-col justify-between gap-4 border-b border-outline-variant p-6 lg:flex-row lg:items-center">
        <div className="flex items-center gap-3">
          <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-surface-container-high text-primary">
            <Icon>memory</Icon>
          </div>
          <div>
            <div className="flex flex-wrap items-center gap-2">
              <h2 className="text-headline-sm text-on-surface">AI Constraint Solver Status</h2>
              <span className={`rounded-full border px-2.5 py-0.5 text-label-sm font-bold ${running ? "border-tertiary-fixed bg-tertiary-fixed text-tertiary" : "border-surface-variant bg-surface-container-high text-primary"}`}>
                {scheduling.latestRunId ? `${status} · Run #${scheduling.latestRunId}` : status}
              </span>
            </div>
            <p className="mt-1 text-body-sm text-on-surface-variant">
              {scheduling.algorithm ?? "No optimization run has been recorded."}
            </p>
          </div>
        </div>
        <div className="flex items-center gap-3">
          <button onClick={onOpenScheduling} className="rounded-lg border border-outline-variant px-3 py-1.5 text-label-md text-on-surface transition-colors hover:bg-surface-container">
            View Optimization Details
          </button>
          <button onClick={onOpenScheduling} className="flex items-center gap-2 rounded-lg bg-primary-container px-3.5 py-1.5 text-label-md text-on-primary shadow-sm transition hover:opacity-95">
            <Icon className="text-base">open_in_new</Icon>
            <span>Open Scheduling</span>
          </button>
        </div>
      </div>

      <div className="grid grid-cols-2 gap-6 border-b border-outline-variant bg-surface-container-low p-6 md:grid-cols-4">
        <Stat
          label="Solver Runtime"
          value={scheduling.elapsedSeconds == null ? "—" : `${scheduling.elapsedSeconds.toFixed(2)}s`}
          helper={scheduling.startedAt ? `Started ${formatDate(scheduling.startedAt)}` : "No run timing recorded"}
        />
        <Stat
          label="Published Hard Conflicts"
          value={timetable.latestValidationPassed == null ? "—" : timetable.hardConflictCount}
          helper={timetable.latestValidationPassed == null
            ? "No published timetable to validate"
            : timetable.latestValidationPassed ? "Latest published schedule validated" : "Review published schedule"}
          primary={timetable.hardConflictCount > 0}
        />
        <Stat
          label="Solver Objective"
          value={scheduling.objectiveValue == null ? "—" : scheduling.objectiveValue}
          helper={scheduling.solverStatus ?? "No solver status recorded"}
        />
        <Stat
          label="Requirements Placed"
          value={scheduledValue}
          helper={unplaced == null ? "No placement metrics recorded" : `${unplaced} unplaced in latest run`}
        />
      </div>

      <div className="bg-surface-container-lowest p-6">
        <span className="mb-3 block text-label-md font-semibold text-on-surface">Latest Run Details</span>
        {scheduling.latestRunId ? (
          <div className="grid grid-cols-2 gap-3 md:grid-cols-4">
            <Detail label="Run status" value={status} />
            <Detail label="Completed" value={scheduling.endedAt ? formatDate(scheduling.endedAt) : "Not completed"} />
            <Detail label="Evaluations" value={scheduling.evaluations ?? "—"} />
            <Detail label="Branches" value={scheduling.branches ?? "—"} />
            <Detail label="Solver conflicts" value={scheduling.solverConflicts ?? "—"} />
            <Detail label="Published timetables" value={timetable.publishedTimetables} />
            <Detail label="Editable drafts" value={scheduling.editableDrafts} />
            <Detail label="Classes today" value={timetable.classesToday} />
          </div>
        ) : (
          <p className="rounded-lg bg-surface-container-low p-4 text-body-sm text-on-surface-variant">
            There are no optimization run records to display.
          </p>
        )}
      </div>
    </section>
  );
}

function Stat({ label, value, helper, primary = false }) {
  return (
    <div>
      <span className="text-label-sm uppercase tracking-wider text-on-surface-variant">{label}</span>
      <div className={`mt-1 text-headline-md font-bold ${primary ? "text-error" : "text-on-surface"}`}>{value}</div>
      <span className="text-body-sm font-medium text-on-surface-variant">{helper}</span>
    </div>
  );
}

function Detail({ label, value }) {
  return (
    <div className="rounded-lg border border-outline-variant bg-surface-container-low p-3">
      <div className="text-label-sm text-on-surface-variant">{label}</div>
      <div className="mt-1 break-words text-label-md font-semibold text-on-surface">{value}</div>
    </div>
  );
}

function formatDate(value) {
  return new Date(value).toLocaleString();
}
