export const navItems = [
  { label: "Dashboard", icon: "dashboard" },
  { label: "Academic", icon: "school" },
  { label: "Faculty", icon: "badge" },
  { label: "Rooms & Labs", icon: "meeting_room" },
  { label: "Availability", icon: "event_available" },
  { label: "Scheduling", icon: "calendar_month" },
  { label: "Timetable", icon: "table_chart" },
  { label: "AI Assistant", icon: "auto_awesome", tertiary: true },
  { label: "Conflicts", icon: "warning" },
  { label: "Analytics", icon: "analytics" },
  { label: "Reports", icon: "description" },
  { label: "Settings", icon: "settings" }
];

export const quickActions = [
  {
    title: "Generate Timetable",
    description: "Open draft setup and the available optimizer",
    icon: "calendar_add_on",
    iconBox: "bg-primary-container text-on-primary",
    action: "generate"
  },
  {
    title: "Manage Academic Data",
    description: "Open existing academic record-management tools",
    icon: "upload_file",
    iconBox: "bg-surface-container-high text-primary",
    action: "import"
  },
  {
    title: "Review Conflicts",
    description: "Open published timetable validation",
    icon: "warning",
    iconBox: "bg-surface-container-high text-on-surface-variant",
    action: "conflicts"
  },
  {
    title: "Scheduling Workbench",
    description: "Create drafts and run the available optimizer",
    icon: "forum",
    iconBox: "bg-tertiary-container text-on-tertiary",
    action: "assistant"
  }
];
