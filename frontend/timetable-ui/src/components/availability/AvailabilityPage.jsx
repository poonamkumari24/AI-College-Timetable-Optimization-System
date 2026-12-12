import { useCallback, useEffect, useMemo, useState } from "react";
import Icon from "../common/Icon";
import { timetableApi } from "../../services/timetableApi";

const DAYS = ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"];
const TYPES = [
  ["PREFERRED", "Preferred"],
  ["UNAVAILABLE", "Unavailable / Off-Campus"],
  ["PROTECTED_RESEARCH", "Protected Research"],
  ["OFFICE_HOURS", "Office Hours"],
  ["DEPARTMENT_MEETING", "Department Meeting"],
  ["OTHER", "Other"],
];
const TYPE_LABELS = Object.fromEntries(TYPES);

function messageFrom(error) {
  const data = error.response?.data;
  if (typeof data?.message === "string") return data.message;
  if (typeof data?.error === "string") return data.error;
  if (data && typeof data === "object") {
    const messages = Object.values(data).filter((value) => typeof value === "string");
    if (messages.length) return messages.join(" ");
  }
  return error.message || "The request failed. Please try again.";
}

function initials(name = "") {
  return name.split(/\s+/).filter(Boolean).slice(0, 2).map((part) => part[0]).join("").toUpperCase();
}

function toMinutes(value) {
  if (!value) return 0;
  const match = value.trim().match(/^(\d{1,2}):(\d{2})(?::\d{2})?\s*(AM|PM)?$/i);
  if (!match) return 0;
  let hours = Number(match[1]);
  const minutes = Number(match[2]);
  if (match[3]) {
    if (hours === 12) hours = 0;
    if (match[3].toUpperCase() === "PM") hours += 12;
  }
  return hours * 60 + minutes;
}

function timeLabel(value) {
  if (!value) return "—";
  const minutes = toMinutes(value);
  const date = new Date(2000, 0, 1, Math.floor(minutes / 60), minutes % 60);
  return new Intl.DateTimeFormat("en-US", { hour: "numeric", minute: "2-digit" }).format(date);
}

function overlaps(startA, endA, startB, endB) {
  return toMinutes(startA) < toMinutes(endB) && toMinutes(startB) < toMinutes(endA);
}

function isHard(entry) {
  return entry.availabilityType === "UNAVAILABLE"
    || (entry.availabilityType !== "PREFERRED" && entry.availabilityType !== "AVAILABLE" && entry.hardConstraint);
}

function Button({ children, className = "", ...props }) {
  return <button type="button" className={`inline-flex items-center justify-center gap-2 rounded-md px-3 py-2 text-sm font-semibold transition-colors disabled:cursor-not-allowed disabled:opacity-50 ${className}`} {...props}>{children}</button>;
}

function Overlay({ title, children, onClose, wide = false }) {
  return <div className="fixed inset-0 z-[80] flex items-center justify-center bg-on-background/35 p-4 backdrop-blur-sm" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose(); }}>
    <section role="dialog" aria-modal="true" aria-label={title} className={`max-h-[92vh] w-full overflow-y-auto rounded-xl border border-outline-variant bg-surface-container-lowest shadow-2xl ${wide ? "max-w-3xl" : "max-w-xl"}`}>
      <header className="flex items-center justify-between border-b border-outline-variant px-5 py-4">
        <h2 className="text-headline-md font-bold text-on-surface">{title}</h2>
        <button type="button" className="rounded-md p-1 text-on-surface-variant hover:bg-surface-container" onClick={onClose} aria-label="Close dialog"><Icon>close</Icon></button>
      </header>
      <div className="p-5">{children}</div>
    </section>
  </div>;
}

function SummaryCard({ title, value, detail, icon, tone = "primary" }) {
  const iconClass = tone === "error" ? "bg-error-container text-error" : tone === "tertiary" ? "bg-tertiary-fixed text-tertiary" : "bg-surface-container text-primary";
  return <article className="flex min-h-[112px] flex-col justify-between rounded-xl border border-outline-variant bg-surface-container-lowest p-4 shadow-sm">
    <div className="flex items-center justify-between gap-2">
      <span className="text-body-sm font-medium text-on-surface-variant">{title}</span>
      <span className={`rounded-lg p-1.5 ${iconClass}`}><Icon className="text-[18px]">{icon}</Icon></span>
    </div>
    <div className="mt-2 text-headline-lg font-bold tabular-nums text-on-surface">{value}</div>
    <div className="mt-1 truncate text-body-sm text-on-surface-variant">{detail}</div>
  </article>;
}

function Field({ label, children, className = "" }) {
  return <label className={`grid gap-1.5 text-xs font-semibold text-on-surface-variant ${className}`}><span>{label}</span>{children}</label>;
}

const inputClass = "h-9 w-full rounded-md border border-outline-variant bg-surface px-3 text-sm text-on-surface outline-none focus:border-primary focus:ring-1 focus:ring-primary";

function AvailabilityEditor({ initial, constraints, onClose, onSave, onDelete }) {
  const [form, setForm] = useState(() => ({
    id: initial.id,
    clientId: initial.clientId,
    dayOfWeek: initial.dayOfWeek || "MONDAY",
    startTime: initial.startTime || constraints?.workingStart || "08:00",
    endTime: initial.endTime || "09:00",
    availabilityType: initial.availabilityType || "PREFERRED",
    constraintPriority: initial.constraintPriority || 5,
    hardConstraint: initial.hardConstraint ?? initial.availabilityType !== "PREFERRED",
    note: initial.note || "",
    effectiveStartDate: initial.effectiveStartDate || "",
    effectiveEndDate: initial.effectiveEndDate || "",
  }));
  const [error, setError] = useState("");

  const update = (event) => {
    const { name, value, checked, type } = event.target;
    setForm((current) => ({ ...current, [name]: type === "checkbox" ? checked : value }));
  };

  const save = (event) => {
    event.preventDefault();
    if (toMinutes(form.startTime) >= toMinutes(form.endTime)) {
      setError("Start time must be earlier than end time.");
      return;
    }
    if (form.effectiveStartDate && form.effectiveEndDate && form.effectiveStartDate > form.effectiveEndDate) {
      setError("Effective start date must be on or before the end date.");
      return;
    }
    onSave({
      ...form,
      constraintPriority: Number(form.constraintPriority),
      hardConstraint: form.availabilityType === "PREFERRED" ? false : form.hardConstraint,
      note: form.note.trim() || null,
      effectiveStartDate: form.effectiveStartDate || null,
      effectiveEndDate: form.effectiveEndDate || null,
    });
  };

  return <Overlay title={form.id ? "Edit availability interval" : "Add availability interval"} onClose={onClose}>
    <form className="grid gap-4" onSubmit={save}>
      <div className="grid gap-3 sm:grid-cols-2">
        <Field label="Day of week"><select name="dayOfWeek" value={form.dayOfWeek} onChange={update} className={inputClass}>{DAYS.map((day) => <option key={day} value={day}>{day[0] + day.slice(1).toLowerCase()}</option>)}</select></Field>
        <Field label="Availability type"><select name="availabilityType" value={form.availabilityType} onChange={(event) => {
          update(event);
          if (event.target.value === "PREFERRED") setForm((current) => ({ ...current, availabilityType: event.target.value, hardConstraint: false }));
        }} className={inputClass}>{TYPES.map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select></Field>
        <Field label="Start time"><input name="startTime" type="time" value={form.startTime} onChange={update} required className={inputClass} /></Field>
        <Field label="End time"><input name="endTime" type="time" value={form.endTime} onChange={update} required className={inputClass} /></Field>
        <Field label="Priority (1–10)"><input name="constraintPriority" type="number" min="1" max="10" value={form.constraintPriority} onChange={update} className={inputClass} /></Field>
        <Field label="Reason / description"><input name="note" value={form.note} onChange={update} maxLength="500" className={inputClass} placeholder="Optional reason" /></Field>
        <Field label="Effective from"><input name="effectiveStartDate" type="date" value={form.effectiveStartDate} onChange={update} className={inputClass} /></Field>
        <Field label="Effective through"><input name="effectiveEndDate" type="date" value={form.effectiveEndDate} onChange={update} className={inputClass} /></Field>
      </div>
      <label className="flex items-center gap-2 text-sm text-on-surface">
        <input type="checkbox" name="hardConstraint" checked={form.availabilityType === "PREFERRED" ? false : form.hardConstraint} disabled={form.availabilityType === "PREFERRED"} onChange={update} />
        Treat as a hard scheduling constraint
      </label>
      {form.availabilityType === "PREFERRED" && <p className="text-xs text-on-surface-variant">Preferences remain soft and guide the optimizer without blocking other available slots.</p>}
      {error && <p role="alert" className="rounded-md bg-error-container px-3 py-2 text-sm text-on-error-container">{error}</p>}
      <div className="flex justify-between gap-2 border-t border-outline-variant pt-4">
        {form.id ? <Button className="text-error hover:bg-error-container" onClick={() => onDelete(form)}>Delete interval</Button> : <span />}
        <div className="flex gap-2"><Button className="border border-outline-variant bg-white text-on-surface" onClick={onClose}>Cancel</Button><Button className="bg-primary text-on-primary" type="submit">Add to draft</Button></div>
      </div>
    </form>
  </Overlay>;
}

function BlackoutEditor({ initial, rooms, semesterId, onClose, onSave }) {
  const [form, setForm] = useState(() => ({
    roomId: initial.roomId || rooms[0]?.id || "",
    semesterId: semesterId || "",
    blackoutType: initial.blackoutType || "MAINTENANCE",
    recurringWeekly: initial.recurringWeekly || false,
    dayOfWeek: initial.dayOfWeek || "MONDAY",
    startDate: initial.startDate || "",
    endDate: initial.endDate || "",
    startTime: initial.startTime || "08:00",
    endTime: initial.endTime || "09:00",
    reason: initial.reason || "",
    maintenanceDetails: initial.maintenanceDetails || "",
    active: initial.active ?? true,
  }));
  const [error, setError] = useState("");
  const [saving, setSaving] = useState(false);
  const update = (event) => {
    const { name, value, checked, type } = event.target;
    setForm((current) => ({ ...current, [name]: type === "checkbox" ? checked : value }));
  };

  const save = async (event) => {
    event.preventDefault();
    setError("");
    if (!form.roomId || toMinutes(form.startTime) >= toMinutes(form.endTime)) {
      setError("Choose a facility and a valid time interval.");
      return;
    }
    if (form.recurringWeekly && !form.dayOfWeek) {
      setError("Choose a weekday for a recurring blackout.");
      return;
    }
    if (!form.recurringWeekly && (!form.startDate || !form.endDate || form.startDate > form.endDate)) {
      setError("A one-time blackout requires a valid start and end date.");
      return;
    }
    const payload = {
      ...form,
      roomId: Number(form.roomId),
      semesterId: form.semesterId ? Number(form.semesterId) : null,
      dayOfWeek: form.recurringWeekly ? form.dayOfWeek : null,
      startDate: form.startDate || null,
      endDate: form.endDate || null,
      reason: form.reason.trim() || null,
      maintenanceDetails: form.maintenanceDetails.trim() || null,
    };
    const checkDay = payload.dayOfWeek || new Date(`${payload.startDate}T12:00:00`).toLocaleDateString("en-US", { weekday: "long" }).toUpperCase();
    setSaving(true);
    try {
      if (payload.active && payload.recurringWeekly) {
        const { data } = await timetableApi.checkFacilityBlackout({
          roomId: payload.roomId,
          semesterId: payload.semesterId,
          dayOfWeek: checkDay,
          startTime: payload.startTime,
          endTime: payload.endTime,
          excludeId: initial.id,
        });
        if (data.blocked) {
          setError(data.conflicts.map((item) => item.explanation).join(" "));
          setSaving(false);
          return;
        }
      }
      await onSave(payload);
    } catch (requestError) {
      setError(messageFrom(requestError));
      setSaving(false);
    }
  };

  return <Overlay title={initial.id ? "Edit facility blackout" : "Add facility blackout"} onClose={onClose} wide>
    <form className="grid gap-4" onSubmit={save}>
      <div className="grid gap-3 sm:grid-cols-2">
        <Field label="Facility"><select name="roomId" value={form.roomId} onChange={update} required className={inputClass}>{rooms.map((room) => <option key={room.id} value={room.id}>{room.code || room.name} — {room.building || "Building not set"}</option>)}</select></Field>
        <Field label="Blackout type"><select name="blackoutType" value={form.blackoutType} onChange={update} className={inputClass}>{["MAINTENANCE", "EXAM_RESERVATION", "FACILITY_EVENT", "EQUIPMENT_ISSUE", "OTHER"].map((type) => <option key={type} value={type}>{type.replaceAll("_", " ")}</option>)}</select></Field>
        <Field label="Start time"><input type="time" name="startTime" value={form.startTime} onChange={update} required className={inputClass} /></Field>
        <Field label="End time"><input type="time" name="endTime" value={form.endTime} onChange={update} required className={inputClass} /></Field>
        <Field label="Start date"><input type="date" name="startDate" value={form.startDate} onChange={update} required={!form.recurringWeekly} className={inputClass} /></Field>
        <Field label="End date"><input type="date" name="endDate" value={form.endDate} onChange={update} required={!form.recurringWeekly} className={inputClass} /></Field>
        {form.recurringWeekly && <Field label="Repeats on"><select name="dayOfWeek" value={form.dayOfWeek} onChange={update} className={inputClass}>{DAYS.map((day) => <option key={day} value={day}>{day[0] + day.slice(1).toLowerCase()}</option>)}</select></Field>}
        <Field label="Reason"><input name="reason" value={form.reason} onChange={update} maxLength="500" className={inputClass} placeholder="Maintenance, exam, event..." /></Field>
        <Field label="Maintenance / reservation details" className="sm:col-span-2"><textarea name="maintenanceDetails" value={form.maintenanceDetails} onChange={update} maxLength="500" rows="2" className="w-full rounded-md border border-outline-variant bg-surface px-3 py-2 text-sm text-on-surface outline-none focus:border-primary" /></Field>
      </div>
      <div className="flex flex-wrap gap-5 text-sm text-on-surface">
        <label className="flex items-center gap-2"><input type="checkbox" name="recurringWeekly" checked={form.recurringWeekly} onChange={update} />Recurring weekly</label>
        <label className="flex items-center gap-2"><input type="checkbox" name="active" checked={form.active} onChange={update} />Active</label>
      </div>
      {error && <p role="alert" className="rounded-md bg-error-container px-3 py-2 text-sm text-on-error-container">{error}</p>}
      <div className="flex justify-end gap-2 border-t border-outline-variant pt-4"><Button className="border border-outline-variant bg-white text-on-surface" onClick={onClose}>Cancel</Button><Button type="submit" className="bg-primary text-on-primary" disabled={saving}>{saving ? "Checking…" : "Save blackout"}</Button></div>
    </form>
  </Overlay>;
}

function ConstraintEditor({ value, onClose, onSave }) {
  const [form, setForm] = useState(() => ({
    ...value,
    workingDays: value?.workingDays || ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"],
  }));
  const [error, setError] = useState("");
  const update = (event) => {
    const { name, value: fieldValue, checked, type } = event.target;
    setForm((current) => ({ ...current, [name]: type === "checkbox" ? checked : fieldValue }));
  };
  const toggleDay = (day) => setForm((current) => ({
    ...current,
    workingDays: current.workingDays.includes(day)
      ? current.workingDays.filter((item) => item !== day)
      : [...current.workingDays, day],
  }));
  const save = async (event) => {
    event.preventDefault();
    if (!form.workingDays.length) {
      setError("Select at least one working day.");
      return;
    }
    try {
      await onSave({
        ...form,
        maxConsecutiveTeachingHours: Number(form.maxConsecutiveTeachingHours),
        minimumTravelMinutes: Number(form.minimumTravelMinutes),
        softPreferenceWeight: Number(form.softPreferenceWeight),
      });
    } catch (saveError) {
      setError(messageFrom(saveError));
    }
  };
  return <Overlay title="Adjust scheduling parameters" onClose={onClose} wide>
    <form className="grid gap-4" onSubmit={save}>
      <div className="grid gap-3 sm:grid-cols-3">
        <Field label="Maximum consecutive teaching periods"><input type="number" min="1" max="12" name="maxConsecutiveTeachingHours" value={form.maxConsecutiveTeachingHours} onChange={update} className={inputClass} /></Field>
        <Field label="Working day starts"><input type="time" name="workingStart" value={form.workingStart} onChange={update} className={inputClass} /></Field>
        <Field label="Working day ends"><input type="time" name="workingEnd" value={form.workingEnd} onChange={update} className={inputClass} /></Field>
        <Field label="Break starts"><input type="time" name="breakStart" value={form.breakStart} onChange={update} className={inputClass} /></Field>
        <Field label="Break ends"><input type="time" name="breakEnd" value={form.breakEnd} onChange={update} className={inputClass} /></Field>
        <Field label="Friday latest class end"><input type="time" name="fridayLatestEnd" value={form.fridayLatestEnd} onChange={update} className={inputClass} /></Field>
        <Field label="Cross-wing travel minutes"><input type="number" min="0" max="240" name="minimumTravelMinutes" value={form.minimumTravelMinutes} onChange={update} className={inputClass} /></Field>
        <Field label="Soft preference weight"><input type="number" min="0" max="10000" name="softPreferenceWeight" value={form.softPreferenceWeight} onChange={update} className={inputClass} /></Field>
      </div>
      <div className="flex flex-wrap gap-3 text-sm text-on-surface">{DAYS.map((day) => <label key={day} className="flex items-center gap-1.5"><input type="checkbox" checked={form.workingDays.includes(day)} onChange={() => toggleDay(day)} />{day.slice(0, 3)}</label>)}</div>
      <div className="grid gap-2 sm:grid-cols-2 text-sm text-on-surface">
        {[["mandatoryBreakEnabled", "Enforce mandatory break"], ["hardBreakConstraint", "Break is a hard constraint"], ["fridayBlackoutEnabled", "Apply Friday cutoff"], ["hardFridayConstraint", "Friday cutoff is a hard constraint"]].map(([name, label]) => <label key={name} className="flex items-center gap-2"><input type="checkbox" name={name} checked={Boolean(form[name])} onChange={update} />{label}</label>)}
      </div>
      {error && <p role="alert" className="rounded-md bg-error-container px-3 py-2 text-sm text-on-error-container">{error}</p>}
      <div className="flex justify-end gap-2 border-t border-outline-variant pt-4"><Button className="border border-outline-variant bg-white text-on-surface" onClick={onClose}>Cancel</Button><Button type="submit" className="bg-primary text-on-primary">Save parameters</Button></div>
    </form>
  </Overlay>;
}

export default function AvailabilityPage({ onOptimize, onNotify }) {
  const [mode, setMode] = useState("FACULTY");
  const [departments, setDepartments] = useState([]);
  const [semesters, setSemesters] = useState([]);
  const [rooms, setRooms] = useState([]);
  const [faculty, setFaculty] = useState([]);
  const [roster, setRoster] = useState([]);
  const [selectedDepartment, setSelectedDepartment] = useState("");
  const [search, setSearch] = useState("");
  const [debouncedSearch, setDebouncedSearch] = useState("");
  const [semesterId, setSemesterId] = useState("");
  const [selectedFacultyId, setSelectedFacultyId] = useState(null);
  const [selectedRoomId, setSelectedRoomId] = useState("");
  const [summary, setSummary] = useState(null);
  const [constraints, setConstraints] = useState(null);
  const [entries, setEntries] = useState([]);
  const [savedEntries, setSavedEntries] = useState([]);
  const [assignments, setAssignments] = useState([]);
  const [timeSlots, setTimeSlots] = useState([]);
  const [conflicts, setConflicts] = useState([]);
  const [blackouts, setBlackouts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [workspaceLoading, setWorkspaceLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [pageError, setPageError] = useState("");
  const [toast, setToast] = useState("");
  const [availabilityEditor, setAvailabilityEditor] = useState(null);
  const [blackoutEditor, setBlackoutEditor] = useState(null);
  const [showConstraintEditor, setShowConstraintEditor] = useState(false);

  const selectedTermId = semesterId ? Number(semesterId) : undefined;
  const selectedFaculty = faculty.find((item) => item.id === Number(selectedFacultyId));
  const selectedTerm = semesters.find((item) => item.id === selectedTermId);
  const isDirty = useMemo(() => JSON.stringify(entries) !== JSON.stringify(savedEntries), [entries, savedEntries]);

  const loadBase = useCallback(async () => {
    setLoading(true);
    setPageError("");
    try {
      const [departmentResponse, semesterResponse, roomResponse, constraintResponse] = await Promise.all([
        timetableApi.getDepartments(),
        timetableApi.getSemesters(),
        timetableApi.getRooms(),
        timetableApi.getSchedulingConstraints(),
      ]);
      setDepartments(departmentResponse.data);
      setSemesters(semesterResponse.data);
      setRooms(roomResponse.data);
      setConstraints(constraintResponse.data);
      if (!selectedRoomId && roomResponse.data.length) setSelectedRoomId(String(roomResponse.data[0].id));
      if (!semesterId && semesterResponse.data.length) setSemesterId(String(semesterResponse.data[0].id));
    } catch (error) {
      setPageError(messageFrom(error));
    } finally {
      setLoading(false);
    }
  }, [selectedRoomId, semesterId]);

  useEffect(() => { loadBase(); }, [loadBase]);

  useEffect(() => {
    const timer = window.setTimeout(() => setDebouncedSearch(search.trim()), 250);
    return () => window.clearTimeout(timer);
  }, [search]);

  const loadFaculty = useCallback(async () => {
    try {
      const [facultyResponse, rosterResponse] = await Promise.all([
        timetableApi.getFaculty({
          departmentId: selectedDepartment || undefined,
          search: debouncedSearch || undefined,
        }),
        timetableApi.getAvailabilitySubmissions({
          semesterId: selectedTermId,
          departmentId: selectedDepartment || undefined,
          search: debouncedSearch || undefined,
        }),
      ]);
      setFaculty(facultyResponse.data);
      setRoster(rosterResponse.data);
      setSelectedFacultyId((current) => {
        if (facultyResponse.data.some((item) => item.id === Number(current))) return current;
        return facultyResponse.data[0]?.id || null;
      });
    } catch (error) {
      setPageError(messageFrom(error));
    }
  }, [selectedDepartment, debouncedSearch, selectedTermId]);

  useEffect(() => { loadFaculty(); }, [loadFaculty]);

  const loadWorkspace = useCallback(async () => {
    setWorkspaceLoading(true);
    setPageError("");
    try {
      const [summaryResponse, blackoutResponse] = await Promise.all([
        timetableApi.getAvailabilitySummary(selectedTermId),
        timetableApi.getFacilityBlackouts({ semesterId: selectedTermId }),
      ]);
      setSummary(summaryResponse.data);
      setBlackouts(blackoutResponse.data);
    } catch (error) {
      setPageError(messageFrom(error));
    } finally {
      setWorkspaceLoading(false);
    }
  }, [selectedTermId]);

  useEffect(() => { loadWorkspace(); }, [loadWorkspace]);

  const loadWeekly = useCallback(async () => {
    if (!selectedFacultyId) {
      setEntries([]);
      setSavedEntries([]);
      setAssignments([]);
      setTimeSlots([]);
      setConflicts([]);
      return;
    }
    setWorkspaceLoading(true);
    setPageError("");
    try {
      const { data } = await timetableApi.getFacultyAvailabilityWeekly(selectedFacultyId, selectedTermId);
      setEntries(data.availability || []);
      setSavedEntries(data.availability || []);
      setAssignments(data.assignments || []);
      setTimeSlots(data.timeSlots || []);
      setConflicts(data.conflicts || []);
      setConstraints(data.constraints || null);
    } catch (error) {
      setPageError(messageFrom(error));
    } finally {
      setWorkspaceLoading(false);
    }
  }, [selectedFacultyId, selectedTermId]);

  useEffect(() => { loadWeekly(); }, [loadWeekly]);

  const updateEntry = (draft) => {
    const key = draft.id ?? draft.clientId;
    setEntries((current) => {
      const exists = current.some((item) => (item.id ?? item.clientId) === key);
      return exists
        ? current.map((item) => (item.id ?? item.clientId) === key ? draft : item)
        : [...current, { ...draft, clientId: draft.clientId || `draft-${Date.now()}` }];
    });
    setAvailabilityEditor(null);
  };

  const deleteEntry = (draft) => {
    setEntries((current) => current.filter((item) => (item.id ?? item.clientId) !== (draft.id ?? draft.clientId)));
    setAvailabilityEditor(null);
  };

  const saveChanges = async () => {
    if (!selectedFacultyId || saving) return;
    setSaving(true);
    setPageError("");
    try {
      const payload = {
        semesterId: selectedTermId || null,
        entries: entries.map((entry) => ({
          id: entry.id || undefined,
          semesterId: entry.semesterId ?? selectedTermId ?? null,
          dayOfWeek: entry.dayOfWeek,
          startTime: entry.startTime,
          endTime: entry.endTime,
          availabilityType: entry.availabilityType,
          constraintPriority: Number(entry.constraintPriority || 5),
          hardConstraint: entry.availabilityType === "PREFERRED" ? false : Boolean(entry.hardConstraint),
          note: entry.note || null,
          effectiveStartDate: entry.effectiveStartDate || null,
          effectiveEndDate: entry.effectiveEndDate || null,
        })),
      };
      const { data } = await timetableApi.saveFacultyAvailabilityDraft(selectedFacultyId, payload);
      setEntries(data);
      setSavedEntries(data);
      setToast("Availability draft saved. It has not been submitted.");
      onNotify?.("Availability draft saved. It has not been submitted.");
      await Promise.all([loadWorkspace(), loadFaculty()]);
      return true;
    } catch (error) {
      setPageError(messageFrom(error));
      return false;
    } finally {
      setSaving(false);
    }
  };

  const submitAvailability = async () => {
    if (!selectedFacultyId || submitting) return;
    setSubmitting(true);
    setPageError("");
    try {
      if (isDirty && !(await saveChanges())) return;
      const { data } = await timetableApi.submitFacultyAvailability(selectedFacultyId, {
        semesterId: selectedTermId || null,
      });
      setToast(`${data.facultyName} availability submitted for review.`);
      onNotify?.(`${data.facultyName} availability submitted for review.`);
      await Promise.all([loadFaculty(), loadWorkspace(), loadWeekly()]);
    } catch (error) {
      setPageError(messageFrom(error));
    } finally {
      setSubmitting(false);
    }
  };

  const discardChanges = async () => {
    if (isDirty && !window.confirm("Discard your unsaved changes and reload the saved availability?")) return;
    await loadWeekly();
    setToast("Unsaved edits discarded.");
  };

  const applyMorningTemplate = () => {
    if (!selectedFaculty || !constraints) return;
    const start = constraints.workingStart;
    const endMinutes = Math.min(toMinutes(constraints.breakStart), toMinutes(start) + 180);
    const end = `${String(Math.floor(endMinutes / 60)).padStart(2, "0")}:${String(endMinutes % 60).padStart(2, "0")}`;
    const days = constraints.workingDays || [];
    const additions = [];
    for (const day of days) {
      if (toMinutes(start) >= toMinutes(end)) continue;
      const overlapsLocked = entries.some((entry) => entry.dayOfWeek === day && isHard(entry)
        && overlaps(start, end, entry.startTime, entry.endTime));
      const exists = entries.some((entry) => entry.dayOfWeek === day
        && entry.availabilityType === "PREFERRED"
        && entry.startTime === start && entry.endTime === end);
      if (!overlapsLocked && !exists) additions.push({
        dayOfWeek: day, startTime: start, endTime: end,
        availabilityType: "PREFERRED", constraintPriority: 5, hardConstraint: false,
        note: "Morning preference template",
      });
    }
    if (!additions.length) {
      setToast("No template intervals were added; existing preferences or hard constraints already cover them.");
      return;
    }
    if (!window.confirm(`Add ${additions.length} soft morning preference interval(s) to the draft? They will not be saved until you choose Save Changes.`)) return;
    setEntries((current) => [...current, ...additions.map((item, index) => ({ ...item, clientId: `template-${Date.now()}-${index}` }))]);
  };

  const clearSoftPreferences = () => {
    const count = entries.filter((entry) => entry.availabilityType === "PREFERRED").length;
    if (!count || !window.confirm(`Remove ${count} soft preference interval(s) from this draft? Hard constraints and assignments will remain unchanged.`)) return;
    setEntries((current) => current.filter((entry) => entry.availabilityType !== "PREFERRED"));
  };

  const saveBlackout = async (payload) => {
    if (blackoutEditor?.id) await timetableApi.updateFacilityBlackout(blackoutEditor.id, payload);
    else await timetableApi.createFacilityBlackout(payload);
    setBlackoutEditor(null);
    setToast("Facility blackout saved.");
    await loadWorkspace();
  };

  const deleteBlackout = async (blackout) => {
    if (!window.confirm(`Delete the ${blackout.blackoutType.replaceAll("_", " ").toLowerCase()} blackout for ${blackout.roomName}?`)) return;
    try {
      await timetableApi.deleteFacilityBlackout(blackout.id);
      setToast("Facility blackout deleted.");
      await loadWorkspace();
    } catch (error) {
      setPageError(messageFrom(error));
    }
  };

  const exportMatrix = async () => {
    try {
      const { data } = await timetableApi.exportAvailability({
        semesterId: selectedTermId,
        departmentId: mode === "FACULTY" ? selectedDepartment || undefined : undefined,
        search: mode === "FACULTY" ? debouncedSearch || undefined : undefined,
        mode: mode === "BLACKOUTS" ? "BLACKOUTS" : "FACULTY",
      });
      const url = URL.createObjectURL(data);
      const anchor = document.createElement("a");
      anchor.href = url;
      anchor.download = mode === "BLACKOUTS" ? "facility-blackouts.csv" : "faculty-availability.csv";
      anchor.click();
      URL.revokeObjectURL(url);
    } catch (error) {
      setPageError(messageFrom(error));
    }
  };

  const updateConstraints = async (payload) => {
    const { data } = await timetableApi.updateSchedulingConstraints(payload);
    setConstraints(data);
    setShowConstraintEditor(false);
    setToast("Scheduling constraints updated.");
    await Promise.all([loadWorkspace(), loadWeekly()]);
  };

  const verifyFaculty = async (item) => {
    try {
      await timetableApi.verifyAvailabilitySubmission(item.facultyId, { semesterId: selectedTermId || null });
      setToast(`${item.facultyName} availability verified.`);
      await Promise.all([loadFaculty(), loadWorkspace()]);
    } catch (error) {
      setPageError(messageFrom(error));
    }
  };

  const exemptFaculty = async (item) => {
    if (!window.confirm(`Mark ${item.facultyName} as exempt for the selected term?`)) return;
    try {
      await timetableApi.exemptAvailabilitySubmission(item.facultyId, {
        semesterId: selectedTermId || null,
        remarks: "Exempted by administrator",
      });
      setToast(`${item.facultyName} marked exempt.`);
      await Promise.all([loadFaculty(), loadWorkspace()]);
    } catch (error) {
      setPageError(messageFrom(error));
    }
  };

  const filteredBlackouts = useMemo(() => {
    const term = search.trim().toLowerCase();
    return blackouts.filter((item) => !selectedRoomId || item.roomId === Number(selectedRoomId))
      .filter((item) => !term || [item.roomName, item.roomCode, item.building, item.reason, item.blackoutType]
        .some((value) => value?.toLowerCase().includes(term)));
  }, [blackouts, selectedRoomId, search]);

  const workingDays = (constraints?.workingDays?.length ? constraints.workingDays : DAYS.slice(0, 5))
    .slice()
    .sort((first, second) => DAYS.indexOf(first) - DAYS.indexOf(second));
  const rows = useMemo(() => {
    const values = new Map();
    timeSlots.forEach((slot) => values.set(`${slot.startTime}-${slot.endTime}`, slot));
    return [...values.values()].sort((first, second) => toMinutes(first.startTime) - toMinutes(second.startTime));
  }, [timeSlots]);
  const selectedRosterItem = roster.find((item) => item.facultyId === Number(selectedFacultyId));
  const submittedCount = summary?.submittedFaculty ?? 0;
  const eligibleCount = summary?.eligibleFaculty ?? 0;

  const cellContent = (day, slot) => {
    const assignment = assignments.find((item) => item.dayOfWeek?.toUpperCase() === day
      && overlaps(slot.startTime, slot.endTime, item.startTime, item.endTime));
    if (assignment) return { type: "assigned", title: assignment.subjectCode, detail: `${assignment.roomName} • ${assignment.subjectName}` };
    if (constraints?.mandatoryBreakEnabled
      && overlaps(slot.startTime, slot.endTime, constraints.breakStart, constraints.breakEnd)) {
      return { type: "lunch", title: "Fixed Lunch", detail: "Institutional break" };
    }
    const window = entries.find((item) => item.dayOfWeek === day
      && overlaps(slot.startTime, slot.endTime, item.startTime, item.endTime));
    if (window) return { type: window.availabilityType.toLowerCase(), title: TYPE_LABELS[window.availabilityType] || "Availability", detail: window.note || (window.hardConstraint ? "Hard constraint" : "Soft preference"), entry: window };
    return { type: "available", title: "Available", detail: "Open slot" };
  };

  const statusClass = (status) => ({
    VERIFIED: "border-emerald-300 bg-emerald-50 text-emerald-800",
    SUBMITTED: "border-primary/20 bg-surface-container text-primary",
    EXEMPT: "border-secondary-container bg-secondary-container text-on-secondary-container",
    PENDING: "border-error/20 bg-error-container text-on-error-container",
  }[status] || "border-outline-variant bg-surface text-on-surface-variant");

  if (loading) return <main className="flex-1 overflow-y-auto bg-background p-6"><p className="text-sm text-on-surface-variant">Loading Availability &amp; Preferences…</p></main>;

  return <div className="availability-page flex min-h-0 flex-1 flex-col overflow-hidden bg-background">
    <main className="min-h-0 flex-1 overflow-y-auto p-4 sm:p-6">
      <div className="mb-5 flex flex-wrap items-center justify-between gap-3">
        <div>
          <div className="flex items-center gap-2 text-xs text-on-surface-variant"><span>Academic Schedule Matrix</span><span>/</span><span className="font-semibold text-primary">Availability &amp; Preferences</span></div>
          <h1 className="mt-1 text-headline-lg font-bold text-on-surface">Availability &amp; Preferences</h1>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <label className="sr-only" htmlFor="availability-term">Academic semester</label>
          <select id="availability-term" aria-label="Academic semester" value={semesterId} onChange={(event) => setSemesterId(event.target.value)} className={`${inputClass} w-auto min-w-48`}>
            <option value="">All terms / legacy records</option>
            {semesters.map((item) => <option key={item.id} value={item.id}>Semester {item.semesterNumber} · {item.programName}</option>)}
          </select>
          <Button onClick={exportMatrix} className="border border-outline-variant bg-white text-on-surface hover:bg-surface-container"><Icon className="text-[18px]">file_download</Icon>Export Matrix</Button>
          <Button onClick={submitAvailability} disabled={!selectedFacultyId || submitting} className="bg-primary-container text-on-primary hover:bg-primary"><Icon className="text-[18px]">add</Icon>{submitting ? "Submitting…" : "Submit Availability"}</Button>
        </div>
      </div>

      {pageError && <div role="alert" className="mb-4 flex items-start justify-between gap-3 rounded-lg border border-error/30 bg-error-container px-4 py-3 text-sm text-on-error-container"><span>{pageError}</span><button type="button" onClick={() => setPageError("")} aria-label="Dismiss error"><Icon className="text-base">close</Icon></button></div>}
      {toast && <div role="status" className="mb-4 flex items-center justify-between rounded-lg border border-primary/20 bg-surface-container px-4 py-2 text-sm text-primary">{toast}<button type="button" onClick={() => setToast("")} aria-label="Dismiss notification"><Icon className="text-base">close</Icon></button></div>}
      {!semesters.length && <p className="mb-4 rounded-lg border border-outline-variant bg-surface-container-low px-4 py-3 text-sm text-on-surface-variant">No academic semesters are configured yet. Availability can still use the existing general records; term-specific records become available after a semester is created.</p>}

      <section className="mb-5 grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <SummaryCard title="Faculty Submitted" value={`${submittedCount} / ${eligibleCount}`} detail={`${summary?.pendingVerification ?? 0} pending verification`} icon="how_to_reg" />
        <SummaryCard title="Protected Time Slots" value={`${summary?.protectedTimeSlots ?? 0} Slots`} detail={selectedTerm ? `Semester ${selectedTerm.semesterNumber} · ${selectedTerm.programName}` : "All terms"} icon="verified_user" />
        <SummaryCard title="Room Maintenance / Blackouts" value={`${summary?.activeBlackouts ?? 0} Windows`} detail="Active facility blackout periods" icon="build_circle" tone="tertiary" />
        <SummaryCard title="Preference Satisfaction" value={summary?.preferenceSatisfactionEvaluated ? `${Number(summary.preferenceSatisfactionPercent).toFixed(1)}%` : "Not evaluated"} detail={summary?.preferenceSatisfactionEvaluated ? "Matched soft preferences in the saved timetable" : "No applicable preferences and timetable to evaluate"} icon="thumb_up" />
      </section>

      <section className="mb-5 flex flex-wrap items-center justify-between gap-4 rounded-xl border border-outline-variant bg-surface-container-lowest p-3.5 shadow-sm">
        <div className="flex flex-wrap items-center gap-3">
          <div className="inline-flex rounded-lg border border-outline-variant bg-surface-container p-1">
            <button type="button" onClick={() => setMode("FACULTY")} className={`rounded-md px-3 py-1.5 text-label-md ${mode === "FACULTY" ? "bg-white font-semibold text-primary shadow-sm" : "text-on-surface-variant"}`}>Faculty Availability</button>
            <button type="button" onClick={() => setMode("BLACKOUTS")} className={`rounded-md px-3 py-1.5 text-label-md ${mode === "BLACKOUTS" ? "bg-white font-semibold text-primary shadow-sm" : "text-on-surface-variant"}`}>Room &amp; Facility Blackouts</button>
          </div>
          {mode === "FACULTY" ? <>
            <select aria-label="Department" value={selectedDepartment} onChange={(event) => setSelectedDepartment(event.target.value)} className={`${inputClass} w-auto min-w-48`}>
              <option value="">All departments</option>{departments.map((item) => <option key={item.id} value={item.id}>{item.name} ({item.code})</option>)}
            </select>
            <label className="relative min-w-64 flex-1">
              <Icon className="pointer-events-none absolute left-2.5 top-2 text-[18px] text-outline">search</Icon>
              <input aria-label="Search faculty" value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search faculty by name, ID, or department…" className={`${inputClass} pl-9`} />
            </label>
          </> : <>
            <select aria-label="Facility" value={selectedRoomId} onChange={(event) => setSelectedRoomId(event.target.value)} className={`${inputClass} w-auto min-w-52`}>
              <option value="">All facilities</option>{rooms.map((item) => <option key={item.id} value={item.id}>{item.code || item.name} · {item.building || "Building not set"}</option>)}
            </select>
            <input aria-label="Search blackouts" value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search facility, type, or reason…" className={`${inputClass} w-64`} />
            <Button onClick={() => setBlackoutEditor({})} disabled={!rooms.length} className="bg-primary text-on-primary"><Icon className="text-base">add</Icon>Add blackout</Button>
          </>}
        </div>
        {mode === "FACULTY" && <div className="flex flex-wrap gap-x-3 gap-y-1 text-[11px] text-on-surface-variant">
          {[["bg-primary", "Assigned Class"], ["bg-secondary-container border-secondary", "Preferred"], ["bg-tertiary-fixed border-tertiary", "Protected"], ["bg-error-container border-error", "Unavailable"], ["bg-surface-dim border-outline", "Fixed Lunch"]].map(([style, label]) => <span key={label} className="inline-flex items-center gap-1.5"><span className={`h-3 w-3 rounded-sm border border-outline-variant ${style}`} />{label}</span>)}
        </div>}
      </section>

      {mode === "FACULTY" ? <div className="grid items-start gap-5 xl:grid-cols-12">
        <section className="min-w-0 overflow-hidden rounded-xl border border-outline-variant bg-surface-container-lowest shadow-sm xl:col-span-8">
          <div className="flex flex-wrap items-center justify-between gap-4 border-b border-outline-variant bg-surface-container-low p-4">
            {selectedFaculty ? <>
              <div className="flex min-w-0 items-center gap-3">
                <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-xl border border-outline-variant bg-primary-fixed font-bold text-primary">{initials(selectedFaculty.name)}</div>
                <div className="min-w-0">
                  <div className="flex flex-wrap items-center gap-2"><h2 className="text-headline-sm font-bold text-on-surface">{selectedFaculty.name}</h2><span className="rounded border border-outline-variant bg-surface px-2 py-0.5 text-[11px] text-primary">{selectedFaculty.designation || "Designation not set"}</span><span className="rounded border border-outline-variant bg-surface px-2 py-0.5 text-[11px] text-on-surface-variant">ID: {selectedFaculty.employeeCode}</span></div>
                  <p className="mt-1 text-xs text-on-surface-variant">{selectedFaculty.departmentName || "Department not set"} · Location not configured</p>
                </div>
              </div>
              <div className="min-w-40">
                <div className="flex justify-between gap-2 text-[11px] text-on-surface-variant"><span>Teaching load</span><strong className="text-primary">{Number(selectedRosterItem?.weeklyScheduledHours ?? selectedFaculty.weeklyScheduledHours ?? 0).toFixed(1)} / {selectedFaculty.maxWeeklyHours ?? "—"} hrs</strong></div>
                <div className="mt-1 h-2 overflow-hidden rounded-full bg-surface-container-high"><div className="h-full rounded-full bg-primary" style={{ width: `${Math.min(100, Number(selectedFaculty.maxWeeklyHours ? (selectedRosterItem?.weeklyScheduledHours ?? selectedFaculty.weeklyScheduledHours ?? 0) * 100 / selectedFaculty.maxWeeklyHours : 0))}%` }} /></div>
                <p className="mt-1 text-right text-[10px] text-on-surface-variant">{selectedFaculty.maxWeeklyHours == null ? "Maximum workload not configured" : `${Math.max(0, selectedFaculty.maxWeeklyHours - (selectedRosterItem?.weeklyScheduledHours ?? selectedFaculty.weeklyScheduledHours ?? 0)).toFixed(1)} hrs remaining`}</p>
              </div>
            </> : <p className="text-sm text-on-surface-variant">No active faculty match the selected department and search.</p>}
          </div>

          {workspaceLoading ? <p className="p-6 text-sm text-on-surface-variant">Loading faculty schedule…</p> : selectedFaculty ? <div className="overflow-x-auto">
            <table className="w-full min-w-[720px] table-fixed border-collapse text-left">
              <thead><tr className="border-b border-outline-variant bg-surface-container text-[11px] font-semibold text-on-surface-variant"><th className="w-24 p-2.5 text-center">Time Slot</th>{workingDays.map((day) => <th key={day} className="border-l border-outline-variant p-2.5 text-center">{day.slice(0, 3)}</th>)}</tr></thead>
              <tbody className="divide-y divide-outline-variant">
                {rows.map((slot) => <tr key={`${slot.startTime}-${slot.endTime}`} className="h-16">
                  <td className="bg-surface p-2 text-center text-[10px] font-medium tabular-nums text-on-surface-variant">{timeLabel(slot.startTime)} – {timeLabel(slot.endTime)}</td>
                  {workingDays.map((day) => {
                    const cell = cellContent(day, slot);
                    const style = {
                      assigned: "bg-primary text-on-primary border-primary",
                      preferred: "bg-secondary-container/70 text-primary border-secondary",
                      protected_research: "bg-tertiary-fixed text-on-tertiary-fixed border-tertiary",
                      unavailable: "bg-error-container text-on-error-container border-error",
                      office_hours: "bg-surface-container text-on-surface border-outline",
                      department_meeting: "bg-tertiary-fixed text-on-tertiary-fixed border-tertiary",
                      other: "bg-surface-container-high text-on-surface border-outline",
                      lunch: "bg-surface-dim/70 text-on-surface-variant border-outline",
                      available: "border-dashed border-outline-variant bg-white text-on-surface-variant hover:bg-surface-container-low",
                    }[cell.type] || "border-outline-variant bg-white text-on-surface-variant";
                    const editable = cell.type !== "assigned" && cell.type !== "lunch";
                    return <td key={day} className="border-l border-outline-variant p-1">
                      <button type="button" disabled={!editable} title={editable ? "Edit availability interval" : cell.title} onClick={() => setAvailabilityEditor({
                        ...(cell.entry || {}),
                        dayOfWeek: day,
                        startTime: cell.entry?.startTime || slot.startTime,
                        endTime: cell.entry?.endTime || slot.endTime,
                      })} className={`flex h-[54px] w-full flex-col justify-between rounded border p-1.5 text-left ${style} ${editable ? "cursor-pointer transition-colors" : "cursor-not-allowed"}`}>
                        <span className="flex items-center justify-between gap-1 truncate text-[10px] font-semibold">{cell.title}{cell.type === "assigned" ? <Icon className="text-[13px]">lock</Icon> : cell.type === "lunch" ? <Icon className="text-[13px]">restaurant</Icon> : null}</span>
                        <span className={`truncate text-[9px] ${cell.type === "assigned" ? "text-on-primary-container" : ""}`}>{cell.detail}</span>
                      </button>
                    </td>;
                  })}
                </tr>)}
                {!rows.length && <tr><td colSpan={workingDays.length + 1} className="p-8 text-center text-sm text-on-surface-variant">No timetable periods are configured. Add time slots in Academic settings to display the weekly matrix.</td></tr>}
              </tbody>
            </table>
          </div> : null}

          <div className="flex flex-wrap items-center justify-between gap-3 border-t border-outline-variant p-3.5">
            <div className="flex flex-wrap gap-2">
              <Button onClick={applyMorningTemplate} disabled={!selectedFacultyId || !constraints} className="border border-outline-variant bg-surface text-on-surface hover:bg-surface-container"><Icon className="text-base">view_compact</Icon>Apply Template (Morning Preference)</Button>
              <Button onClick={clearSoftPreferences} disabled={!entries.some((entry) => entry.availabilityType === "PREFERRED")} className="border border-outline-variant bg-surface text-on-surface hover:bg-surface-container"><Icon className="text-base">restart_alt</Icon>Clear All Soft Preferences</Button>
            </div>
            <div className="flex gap-2">
              <Button onClick={discardChanges} disabled={!isDirty || saving} className="bg-surface-container text-on-surface hover:bg-surface-container-high">Discard Changes</Button>
              <Button onClick={saveChanges} disabled={!isDirty || saving || !selectedFacultyId} className="bg-primary text-on-primary hover:bg-primary-container"><Icon className="text-base">save</Icon>{saving ? "Saving…" : "Save Changes"}</Button>
            </div>
          </div>
        </section>

        <aside className="space-y-5 xl:col-span-4">
          <section className="overflow-hidden rounded-xl border border-outline-variant bg-surface-container-lowest shadow-sm">
            <header className="flex items-center justify-between border-b border-outline-variant bg-surface-container-low p-3.5"><h2 className="flex items-center gap-2 text-headline-sm font-bold"><Icon className="text-primary">group</Icon>Faculty Roster</h2><span className="rounded-full bg-surface-container px-2 py-0.5 text-[11px] font-bold text-primary">{roster.length} Faculty</span></header>
            <div className="max-h-[430px] divide-y divide-outline-variant overflow-y-auto">
              {roster.map((item) => <button type="button" key={item.facultyId} onClick={() => setSelectedFacultyId(item.facultyId)} className={`flex w-full items-center justify-between gap-2 p-3 text-left transition-colors ${selectedFacultyId === item.facultyId ? "border-l-4 border-primary bg-surface-container-high/70" : "hover:bg-surface-container-low"}`}>
                <span className="flex min-w-0 items-center gap-2.5">
                  <span className={`flex h-8 w-8 shrink-0 items-center justify-center rounded-lg text-[11px] font-bold ${item.status === "PENDING" ? "bg-error-container text-on-error-container" : "bg-surface-variant text-on-surface"}`}>{initials(item.facultyName)}</span>
                  <span className="min-w-0"><span className="block truncate text-xs font-semibold text-on-surface">{item.facultyName}</span><span className="block truncate text-[10px] text-on-surface-variant">{Number(item.weeklyScheduledHours).toFixed(1)} hrs scheduled · {item.departmentName}</span></span>
                </span>
                <span className={`shrink-0 rounded border px-2 py-0.5 text-[10px] font-semibold ${statusClass(item.status)}`}>{item.status}</span>
              </button>)}
              {!roster.length && <p className="p-5 text-center text-xs text-on-surface-variant">No active faculty match these filters.</p>}
            </div>
            <div className="flex flex-wrap gap-2 border-t border-outline-variant p-3">
              {selectedRosterItem?.status === "SUBMITTED" && <Button onClick={() => verifyFaculty(selectedRosterItem)} className="bg-primary text-on-primary">Verify</Button>}
              {selectedRosterItem && selectedRosterItem.status !== "EXEMPT" && <Button onClick={() => exemptFaculty(selectedRosterItem)} className="border border-outline-variant bg-white text-on-surface">Mark Exempt</Button>}
              <span className="self-center text-[10px] text-on-surface-variant">Administrative actions follow the app’s current open API permissions.</span>
            </div>
          </section>

          <section className="rounded-xl border border-outline-variant bg-surface-container-lowest p-4 shadow-sm">
            <header className="flex items-center justify-between border-b border-outline-variant pb-2"><h2 className="flex items-center gap-2 text-headline-sm font-bold"><Icon className="text-tertiary">tune</Icon>AI Constraint Engine</h2><span className="rounded bg-surface-container px-2 py-0.5 text-[10px] font-semibold text-primary">Active Solver</span></header>
            <p className="py-3 text-xs text-on-surface-variant">Configured scheduling boundaries{selectedFaculty ? ` for ${selectedFaculty.name}` : ""}. {constraints?.defaultsFromSuppliedDesign ? "Values are initial editable defaults from the supplied design." : "Values are persisted institutional settings."}</p>
            <ul className="space-y-2 text-xs">
              <li className="rounded-lg border border-outline-variant bg-surface-container p-2"><strong>Maximum consecutive teaching:</strong> {constraints?.maxConsecutiveTeachingHours ?? "—"} periods.</li>
              <li className="rounded-lg border border-outline-variant bg-surface-container p-2"><strong>Mandatory break:</strong> {constraints?.mandatoryBreakEnabled ? `${timeLabel(constraints.breakStart)}–${timeLabel(constraints.breakEnd)}${constraints.hardBreakConstraint ? " (hard)" : " (soft)"}` : "Disabled"}.</li>
              <li className="rounded-lg border border-outline-variant bg-surface-container p-2"><strong>Friday cutoff:</strong> {constraints?.fridayBlackoutEnabled ? `${timeLabel(constraints.fridayLatestEnd)}${constraints.hardFridayConstraint ? " (hard)" : " (soft)"}` : "Disabled"}.</li>
              <li className="rounded-lg border border-outline-variant bg-surface-container p-2"><strong>Cross-wing travel:</strong> {constraints?.minimumTravelMinutes ?? "—"} minute minimum.</li>
            </ul>
            <div className="mt-3 flex items-center justify-between border-t border-outline-variant pt-3 text-xs">
              <span className="text-on-surface-variant">Constraint validation</span>
              {conflicts.length ? <span className="font-bold text-error">{conflicts.length} issue(s)</span> : assignments.length ? <span className="font-bold text-emerald-700">Validated</span> : <span className="font-semibold text-on-surface-variant">Not evaluated</span>}
            </div>
            {conflicts.length > 0 && <ul className="mt-2 space-y-1">{conflicts.slice(0, 4).map((item, index) => <li key={`${item.conflictType}-${index}`} className="text-[11px] text-error">{item.explanation}</li>)}</ul>}
            <div className="mt-3 flex gap-2">
              <Button onClick={() => setShowConstraintEditor(true)} className="flex-1 border border-outline-variant bg-surface text-on-surface"><Icon className="text-base">tune</Icon>Adjust Parameters</Button>
              <Button onClick={onOptimize} className="flex-1 bg-primary text-on-primary"><Icon className="text-base">auto_awesome</Icon>Run AI Optimizer</Button>
            </div>
          </section>
        </aside>
      </div> : <section className="overflow-hidden rounded-xl border border-outline-variant bg-surface-container-lowest shadow-sm">
        <header className="flex flex-wrap items-center justify-between gap-3 border-b border-outline-variant bg-surface-container-low p-4">
          <div><h2 className="text-headline-sm font-bold">Room &amp; Facility Blackouts</h2><p className="mt-1 text-xs text-on-surface-variant">Saved maintenance, examination, event, and equipment windows block the corresponding facility from timetable assignments.</p></div>
          <Button onClick={() => setBlackoutEditor({ roomId: selectedRoomId })} disabled={!rooms.length} className="bg-primary text-on-primary"><Icon className="text-base">add</Icon>Add blackout</Button>
        </header>
        {workspaceLoading ? <p className="p-6 text-sm text-on-surface-variant">Loading facility blackouts…</p> : <div className="overflow-x-auto">
          <table className="w-full min-w-[850px] text-left text-sm">
            <thead className="bg-surface-container text-xs uppercase text-on-surface-variant"><tr><th className="p-3">Facility</th><th className="p-3">Type</th><th className="p-3">Date / recurrence</th><th className="p-3">Time</th><th className="p-3">Reason</th><th className="p-3">Status</th><th className="p-3">Actions</th></tr></thead>
            <tbody className="divide-y divide-outline-variant">
              {filteredBlackouts.map((item) => <tr key={item.id} className="hover:bg-surface-container-low">
                <td className="p-3"><strong>{item.roomCode || item.roomName}</strong><span className="block text-xs text-on-surface-variant">{item.building || "Building not set"}</span></td>
                <td className="p-3">{item.blackoutType.replaceAll("_", " ")}</td>
                <td className="p-3">{item.recurringWeekly ? `Every ${item.dayOfWeek[0] + item.dayOfWeek.slice(1).toLowerCase()}` : `${item.startDate} – ${item.endDate}`}</td>
                <td className="p-3 tabular-nums">{timeLabel(item.startTime)} – {timeLabel(item.endTime)}</td>
                <td className="max-w-56 truncate p-3">{item.reason || item.maintenanceDetails || "—"}</td>
                <td className="p-3">{item.active ? "Active" : "Inactive"}</td>
                <td className="p-3"><div className="flex gap-1"><button type="button" title="Edit blackout" onClick={() => setBlackoutEditor(item)} className="rounded p-1 hover:bg-surface-container"><Icon className="text-lg">edit</Icon></button><button type="button" title="Delete blackout" onClick={() => deleteBlackout(item)} className="rounded p-1 text-error hover:bg-error-container"><Icon className="text-lg">delete</Icon></button></div></td>
              </tr>)}
              {!filteredBlackouts.length && <tr><td colSpan="7" className="p-10 text-center text-sm text-on-surface-variant">No blackouts match the selected facility and search.</td></tr>}
            </tbody>
          </table>
        </div>}
      </section>}
    </main>
    {availabilityEditor && <AvailabilityEditor initial={availabilityEditor} constraints={constraints} onClose={() => setAvailabilityEditor(null)} onSave={updateEntry} onDelete={deleteEntry} />}
    {blackoutEditor && <BlackoutEditor initial={blackoutEditor} rooms={rooms} semesterId={selectedTermId} onClose={() => setBlackoutEditor(null)} onSave={saveBlackout} />}
    {showConstraintEditor && <ConstraintEditor value={constraints} onClose={() => setShowConstraintEditor(false)} onSave={updateConstraints} />}
  </div>;
}
