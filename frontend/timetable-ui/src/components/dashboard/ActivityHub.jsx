import Icon from "../common/Icon";
import { quickActions } from "../../data/dashboardData";

const navigableModules = ["Academic", "Faculty", "Rooms & Labs", "Availability", "Scheduling", "Timetable"];

export default function ActivityHub({
  activities,
  loading,
  error,
  onAction,
  onRefresh,
  page,
  totalPages,
  onPageChange,
  emptyMessage,
}) {
  return (
    <section className="grid grid-cols-1 gap-6 lg:grid-cols-3">
      <div className="rounded-xl border border-outline-variant bg-surface-container-lowest p-6 shadow-sm lg:col-span-2">
        <div className="flex items-center justify-between border-b border-outline-variant pb-4">
          <div className="flex items-center gap-2">
            <Icon className="text-primary">history</Icon>
            <h3 className="text-headline-sm text-on-surface">Academic Activity &amp; Audit Log</h3>
          </div>
          <span className="text-label-sm text-on-surface-variant">System-wide successful API changes</span>
        </div>

        {loading ? (
          <p className="py-6 text-body-sm text-on-surface-variant" role="status">Loading recent activity…</p>
        ) : error ? (
          <div className="mt-4 rounded-lg bg-error-container p-4 text-body-sm text-on-surface" role="alert">
            <p>Recent activity could not be loaded: {error}</p>
            <button onClick={onRefresh} className="mt-2 font-semibold underline">Retry</button>
          </div>
        ) : activities.length ? (
          <>
            <div className="divide-y divide-outline-variant">
              {activities.map((item) => {
                const navigable = navigableModules.includes(item.module);
                return (
                  <button
                    key={item.id}
                    onClick={() => onAction(item.module)}
                    disabled={!navigable}
                    className={`flex w-full items-start justify-between gap-4 py-3.5 text-left ${
                      navigable ? "hover:bg-surface-container-low" : "cursor-default opacity-80"
                    }`}
                    title={navigable ? `Open ${item.module}` : "No module view is available"}
                  >
                    <div className="flex min-w-0 items-start gap-3">
                      <div className="mt-0.5 rounded-lg bg-surface-container-high p-2 text-primary">
                        <Icon className="text-base">{iconForModule(item.module)}</Icon>
                      </div>
                      <div className="min-w-0">
                        <p className="text-body-sm font-medium text-on-surface">{item.description}</p>
                        <p className="text-label-sm text-on-surface-variant">{item.module} · {item.actionType}</p>
                      </div>
                    </div>
                    <time className="whitespace-nowrap text-label-sm text-on-surface-variant" dateTime={item.createdAt}>
                      {formatDate(item.createdAt)}
                    </time>
                  </button>
                );
              })}
            </div>
          </>
        ) : (
          <p className="mt-4 rounded-lg bg-surface-container-low p-4 text-body-sm text-on-surface-variant">
            {emptyMessage}
          </p>
        )}
        {!loading && !error && totalPages > 1 && (
          <div className="flex items-center justify-between border-t border-outline-variant pt-3">
            <button
              onClick={() => onPageChange((current) => Math.max(0, current - 1))}
              disabled={page === 0 || loading}
              className="text-label-sm font-semibold text-primary disabled:opacity-50"
            >
              Newer
            </button>
            <span className="text-label-sm text-on-surface-variant">Page {page + 1} of {totalPages}</span>
            <button
              onClick={() => onPageChange((current) => Math.min(totalPages - 1, current + 1))}
              disabled={page + 1 >= totalPages || loading}
              className="text-label-sm font-semibold text-primary disabled:opacity-50"
            >
              Older
            </button>
          </div>
        )}
      </div>

      <div className="flex flex-col justify-between rounded-xl border border-outline-variant bg-surface-container-lowest p-6 shadow-sm">
        <div>
          <div className="mb-4 flex items-center gap-2 border-b border-outline-variant pb-4">
            <Icon className="text-primary">touch_app</Icon>
            <h3 className="text-headline-sm text-on-surface">Quick Action Hub</h3>
          </div>

          <div className="space-y-3">
            {quickActions.map((action) => (
              <button
                key={action.title}
                onClick={() => onAction(action.action)}
                className="group flex w-full items-center justify-between rounded-lg border border-outline-variant bg-surface-container-low p-3.5 text-left transition-all hover:bg-surface-container"
              >
                <div className="flex items-center gap-3">
                  <div className={`rounded-lg p-2 ${action.iconBox}`}>
                    <Icon className="text-base">{action.icon}</Icon>
                  </div>
                  <div>
                    <div className="text-label-md font-semibold text-on-surface group-hover:text-primary">{action.title}</div>
                    <div className="text-label-sm text-on-surface-variant">{action.description}</div>
                  </div>
                </div>
                <Icon className="text-outline transition-transform group-hover:translate-x-1 group-hover:text-primary">chevron_right</Icon>
              </button>
            ))}
          </div>
        </div>

        <div className="mt-4 flex items-center gap-2 border-t border-outline-variant pt-3 text-label-sm text-on-surface-variant">
          <Icon className="text-primary text-sm">database</Icon>
          <span>Dashboard values are read from application records.</span>
        </div>
      </div>
    </section>
  );
}

function iconForModule(module) {
  return {
    Academic: "school",
    Faculty: "badge",
    "Rooms & Labs": "meeting_room",
    Availability: "event_available",
    Scheduling: "auto_awesome",
    Timetable: "table_chart",
  }[module] ?? "edit_note";
}

function formatDate(value) {
  return new Date(value).toLocaleString();
}
