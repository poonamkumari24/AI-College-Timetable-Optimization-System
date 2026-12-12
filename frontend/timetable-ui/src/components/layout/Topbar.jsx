import { useCallback, useEffect, useState } from "react";
import Icon from "../common/Icon";
import { timetableApi } from "../../services/timetableApi";

export default function Topbar({
  onOptimize,
  onAction,
  onSearch,
  onNavigate,
  onSwitchRole,
  onOpenNavigation,
}) {
  const [notificationOpen, setNotificationOpen] = useState(false);
  const [notifications, setNotifications] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [notificationLoading, setNotificationLoading] = useState(false);
  const [notificationError, setNotificationError] = useState("");

  const loadNotifications = useCallback(async (signal) => {
    setNotificationLoading(true);
    setNotificationError("");
    try {
      const { data } = await timetableApi.getDashboardNotifications(
        { page: 0, size: 8, sort: "createdAt,desc" },
        signal,
      );
      setNotifications(data.items ?? []);
      setUnreadCount(data.unreadCount ?? 0);
    } catch (error) {
      if (!signal?.aborted) {
        setNotificationError(error.response?.data?.message ?? error.message ?? "Could not load notifications.");
      }
    } finally {
      if (!signal?.aborted) setNotificationLoading(false);
    }
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    loadNotifications(controller.signal);
    return () => controller.abort();
  }, [loadNotifications]);

  const toggleNotifications = () => {
    const willOpen = !notificationOpen;
    setNotificationOpen(willOpen);
    if (willOpen) loadNotifications();
  };

  const openNotification = async (notification) => {
    if (!notification.read) {
      try {
        const { data } = await timetableApi.markDashboardNotificationRead(notification.id);
        setNotifications((current) => current.map((item) => item.id === data.id ? data : item));
        setUnreadCount((count) => Math.max(0, count - 1));
      } catch (error) {
        setNotificationError(error.response?.data?.message ?? error.message ?? "Could not mark notification as read.");
        return;
      }
    }
    setNotificationOpen(false);
    const destination = moduleNavigation[notification.relatedModule];
    if (destination) onNavigate(destination);
  };

  const markAllRead = async () => {
    try {
      await timetableApi.markAllDashboardNotificationsRead();
      setNotifications((current) => current.map((item) => ({ ...item, read: true })));
      setUnreadCount(0);
    } catch (error) {
      setNotificationError(error.response?.data?.message ?? error.message ?? "Could not mark notifications as read.");
    }
  };

  return (
    <header className="sticky top-0 z-30 flex h-16 w-full flex-shrink-0 items-center justify-between border-b border-outline-variant bg-surface-container-lowest px-6 shadow-sm">
      <div className="flex min-w-0 items-center gap-4">
        <button type="button" onClick={onOpenNavigation} className="mobile-nav-toggle rounded-lg p-2 text-on-surface-variant hover:bg-surface-container" aria-label="Open navigation">
          <Icon>menu</Icon>
        </button>
        <div className="hidden items-center gap-2 text-label-md text-on-surface-variant lg:flex">
          <span>Academic Operations</span>
          <span className="text-outline-variant">/</span>
          <span className="font-semibold text-on-surface">Academic Dashboard</span>
        </div>
        <div className="hidden h-4 w-px bg-outline-variant lg:block" />
        <div className="relative flex items-center">
          <Icon className="pointer-events-none absolute left-3 text-outline text-lg">search</Icon>
          <input
            onChange={(e) => onSearch(e.target.value)}
            className="h-9 w-56 rounded-lg border border-outline-variant bg-surface-container-low pl-9 pr-4 text-body-sm text-on-surface outline-none focus:border-primary-container focus:ring-1 focus:ring-primary-container xl:w-72"
            placeholder="Search courses, instructors, rooms..."
          />
        </div>
      </div>

      <div className="ml-4 flex items-center gap-2">
        <div className="hidden items-center gap-1 rounded border border-outline-variant bg-surface-container-high px-2.5 py-1 text-label-sm text-on-surface-variant md:flex">
          <Icon className="text-primary text-sm">admin_panel_settings</Icon>
          <span>Role unavailable</span>
        </div>

        <div className="hidden items-center gap-1 border-l border-outline-variant pl-2 sm:flex">
          <button onClick={toggleNotifications} className="relative rounded-lg p-2 text-on-surface-variant transition-colors hover:bg-surface-container hover:text-on-surface" title="Notifications" aria-expanded={notificationOpen} aria-label={`Notifications${unreadCount ? `, ${unreadCount} unread` : ""}`}>
            <Icon>notifications</Icon>
            {unreadCount > 0 && (
              <span className="absolute -right-1 -top-1 min-w-4 rounded-full bg-error px-1 text-center text-[10px] font-bold leading-4 text-white">
                {unreadCount > 99 ? "99+" : unreadCount}
              </span>
            )}
          </button>
          <button onClick={() => onAction("Help documentation is not configured.")} className="rounded-lg p-2 text-on-surface-variant transition-colors hover:bg-surface-container hover:text-on-surface" title="Documentation & Help">
            <Icon>help</Icon>
          </button>
          <button onClick={() => onNavigate("Settings")} className="rounded-lg p-2 text-on-surface-variant transition-colors hover:bg-surface-container hover:text-on-surface" title="Preferences">
            <Icon>tune</Icon>
          </button>
        </div>

        {notificationOpen && (
          <div className="absolute right-6 top-14 z-50 w-[min(24rem,calc(100vw-2rem))] rounded-xl border border-outline-variant bg-surface-container-lowest p-4 shadow-xl">
            <div className="flex items-center justify-between border-b border-outline-variant pb-3">
              <div>
                <h2 className="text-headline-sm text-on-surface">Notifications</h2>
                <p className="text-label-sm text-on-surface-variant">{unreadCount} unread</p>
              </div>
              <button
                onClick={markAllRead}
                disabled={!unreadCount || notificationLoading}
                className="text-label-sm font-semibold text-primary disabled:opacity-50"
              >
                Mark all read
              </button>
            </div>
            {notificationError && (
              <div className="mt-3 rounded-lg bg-error-container p-3 text-label-sm text-on-surface" role="alert">
                <p>{notificationError}</p>
                <button onClick={() => loadNotifications()} className="mt-1 font-semibold underline">Retry</button>
              </div>
            )}
            {notificationLoading ? (
              <p className="py-5 text-body-sm text-on-surface-variant" role="status">Loading notifications…</p>
            ) : notifications.length ? (
              <div className="mt-2 max-h-80 divide-y divide-outline-variant overflow-y-auto">
                {notifications.map((notification) => (
                  <button
                    key={notification.id}
                    onClick={() => openNotification(notification)}
                    className={`w-full py-3 text-left ${notification.read ? "opacity-70" : ""}`}
                  >
                    <span className="flex items-start gap-2">
                      {!notification.read && <span className="mt-1.5 h-2 w-2 flex-shrink-0 rounded-full bg-primary" />}
                      <span>
                        <span className="block text-body-sm font-semibold text-on-surface">{notification.title}</span>
                        <span className="mt-0.5 block text-label-sm text-on-surface-variant">{notification.message}</span>
                        <time className="mt-1 block text-label-sm text-outline" dateTime={notification.createdAt}>
                          {new Date(notification.createdAt).toLocaleString()}
                        </time>
                      </span>
                    </span>
                  </button>
                ))}
              </div>
            ) : (
              <p className="py-5 text-body-sm text-on-surface-variant">You’re all caught up.</p>
            )}
          </div>
        )}

        <button
          onClick={onSwitchRole}
          className="hidden rounded-lg border border-outline-variant bg-surface-container-lowest px-3 py-1.5 text-label-md text-on-surface transition-colors hover:bg-surface-container md:block"
        >
          Switch Role (auth required)
        </button>
        <button
          onClick={onOptimize}
          className="flex items-center gap-2 rounded-lg bg-primary-container px-3.5 py-1.5 text-label-md text-on-primary shadow-sm transition hover:opacity-95 active:scale-95"
        >
          <Icon className="text-base">bolt</Icon>
          <span className="hidden sm:inline">Optimize Schedule</span>
        </button>
      </div>
    </header>
  );
}

const moduleNavigation = {
  Academic: "Academic",
  Faculty: "Faculty",
  "Rooms & Labs": "Rooms & Labs",
  Availability: "Availability",
  Scheduling: "Scheduling",
  Timetable: "Timetable",
};
