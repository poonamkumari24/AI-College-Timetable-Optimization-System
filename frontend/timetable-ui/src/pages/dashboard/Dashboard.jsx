import { useEffect, useState } from "react";
import Icon from "../../components/common/Icon";
import ActivityHub from "../../components/dashboard/ActivityHub";
import Analytics from "../../components/dashboard/Analytics";
import KpiCards from "../../components/dashboard/KpiCards";
import SolverCard from "../../components/dashboard/SolverCard";
import { timetableApi } from "../../services/timetableApi";

export default function Dashboard({ onOptimize, onAction, search }) {
  const [summary, setSummary] = useState(null);
  const [activities, setActivities] = useState([]);
  const [semesters, setSemesters] = useState([]);
  const [semesterId, setSemesterId] = useState("");
  const [summaryLoading, setSummaryLoading] = useState(true);
  const [activityLoading, setActivityLoading] = useState(true);
  const [summaryError, setSummaryError] = useState("");
  const [activityError, setActivityError] = useState("");
  const [semesterError, setSemesterError] = useState("");
  const [refreshVersion, setRefreshVersion] = useState(0);
  const [activityPage, setActivityPage] = useState(0);
  const [activityTotalPages, setActivityTotalPages] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    timetableApi.getSemesters({ signal: controller.signal })
      .then(({ data }) => setSemesters(data))
      .catch((error) => {
        if (!controller.signal.aborted) {
          setSemesterError(error.response?.data?.message ?? error.message ?? "Could not load academic terms.");
        }
      });
    return () => controller.abort();
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    setSummaryLoading(true);
    setSummaryError("");
    timetableApi.getDashboardSummary(
      semesterId ? { semesterId } : undefined,
      controller.signal,
    )
      .then(({ data }) => setSummary(data))
      .catch((error) => {
        if (!controller.signal.aborted) {
          setSummaryError(error.response?.data?.message ?? error.message ?? "Could not load dashboard summary.");
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) setSummaryLoading(false);
      });
    return () => controller.abort();
  }, [semesterId, refreshVersion]);

  useEffect(() => {
    const controller = new AbortController();
    setActivityLoading(true);
    setActivityError("");
    timetableApi.getDashboardActivities(
      { page: activityPage, size: 8, sort: "createdAt,desc" },
      controller.signal,
    )
      .then(({ data }) => {
        setActivities(data.content ?? []);
        setActivityTotalPages(data.totalPages ?? 0);
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setActivityError(error.response?.data?.message ?? error.message ?? "Could not load recent activity.");
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) setActivityLoading(false);
      });
    return () => controller.abort();
  }, [activityPage, refreshVersion]);

  const refresh = () => setRefreshVersion((version) => version + 1);
  const normalizedSearch = search?.trim().toLowerCase();
  const visibleActivities = normalizedSearch
    ? activities.filter((item) =>
        `${item.description} ${item.module} ${item.actionType}`.toLowerCase().includes(normalizedSearch))
    : activities;

  return (
    <main className="flex-1 overflow-y-auto bg-surface p-6">
      <div className="space-y-6">
        <section className="flex flex-col gap-4 rounded-xl border border-outline-variant bg-surface-container-lowest p-6 shadow-sm md:flex-row md:items-center md:justify-between">
          <div>
            <h1 className="text-headline-lg text-on-surface">Academic Operations Dashboard</h1>
            <p className="mt-1 text-body-md text-on-surface-variant">
              Academic and facility totals are campus-wide; term selection filters availability, scheduling, and timetable metrics.
            </p>
          </div>
          <div className="flex flex-wrap items-end gap-3">
            <label className="flex flex-col gap-1 text-label-sm text-on-surface-variant">
              Academic term
              <select
                value={semesterId}
                onChange={(event) => setSemesterId(event.target.value)}
                disabled={Boolean(semesterError)}
                className="h-10 min-w-48 rounded-lg border border-outline-variant bg-surface-container-lowest px-3 text-body-sm text-on-surface"
              >
                <option value="">All terms / legacy records</option>
                {semesters.map((semester) => (
                  <option key={semester.id} value={semester.id}>
                    {semester.programName} · Semester {semester.semesterNumber}
                  </option>
                ))}
              </select>
            </label>
            <button
              onClick={refresh}
              disabled={summaryLoading || activityLoading}
              className="flex h-10 items-center gap-2 rounded-lg border border-outline-variant px-3 text-label-md text-on-surface hover:bg-surface-container disabled:opacity-60"
            >
              <Icon className={summaryLoading || activityLoading ? "animate-spin" : ""}>refresh</Icon>
              Refresh
            </button>
            <button
              onClick={() => onAction("academic")}
              className="h-10 rounded-lg border border-outline-variant bg-surface-container-lowest px-4 text-label-md text-on-surface"
            >
              Manage Academic Data
            </button>
            <button
              onClick={() => onAction("scheduling")}
              className="h-10 rounded-lg bg-surface-container-high px-4 text-label-md font-semibold text-tertiary"
            >
              Open Scheduling
            </button>
            <button
              onClick={onOptimize}
              className="h-10 rounded-lg bg-primary-container px-4 text-label-md font-semibold text-on-primary"
            >
              Generate Timetable
            </button>
          </div>
        </section>

        {semesterError && <InlineError message={semesterError} />}
        {summaryError && (
          <div className="flex flex-wrap items-center justify-between gap-3 rounded-lg border border-error/30 bg-error-container p-4 text-body-sm text-on-surface">
            <span>Dashboard summary could not be loaded: {summaryError}</span>
            <button onClick={refresh} className="font-semibold underline">Retry</button>
          </div>
        )}
        {summaryLoading && !summary && !summaryError && (
          <div className="rounded-lg border border-outline-variant bg-surface-container-lowest p-6 text-body-sm text-on-surface-variant" role="status">
            Loading current dashboard data…
          </div>
        )}
        {summary && (
          <>
            <KpiCards summary={summary} />
            <SolverCard
              scheduling={summary.scheduling}
              timetable={summary.timetable}
              onOpenScheduling={() => onAction("scheduling")}
            />
            <Analytics summary={summary} onAction={onAction} />
          </>
        )}
        <ActivityHub
          activities={visibleActivities}
          loading={activityLoading}
          error={activityError}
          onAction={onAction}
          onRefresh={refresh}
          page={activityPage}
          totalPages={activityTotalPages}
          onPageChange={setActivityPage}
          emptyMessage={normalizedSearch
            ? "No recent activity on this page matches your search."
            : activityTotalPages > 0
              ? "No activity is available on this page."
              : "No successful changes have been recorded yet."}
        />
      </div>
    </main>
  );
}

function InlineError({ message }) {
  return <p className="text-body-sm text-error" role="alert">{message}</p>;
}
