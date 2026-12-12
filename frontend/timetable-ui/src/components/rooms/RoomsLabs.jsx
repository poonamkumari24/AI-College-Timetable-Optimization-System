import { useCallback, useEffect, useMemo, useState } from "react";
import Icon from "../common/Icon";
import { timetableApi } from "../../services/timetableApi";

const PAGE_SIZE = 6;

const categoryTabs = [
  { label: "All Facilities", value: "", summaryKey: "totalFacilities" },
  { label: "Lecture Classrooms", value: "LECTURE_CLASSROOM", summaryKey: "classrooms" },
  { label: "Computer & Technical Labs", value: "COMPUTER_LAB", summaryKey: "computerLabs" },
  { label: "Core Science & Hardware Labs", value: "SCIENCE_LAB", summaryKey: "scienceLabs" },
  { label: "Auditoriums & Seminar Halls", value: "AUDITORIUM", summaryKey: "auditoriums" },
];

const categoryLabels = {
  LECTURE_CLASSROOM: "Classroom",
  TUTORIAL: "Tutorial",
  COMPUTER_LAB: "Computer lab",
  SCIENCE_LAB: "Science lab",
  AUDITORIUM: "Auditorium",
  OTHER: "Other",
};

const emptySummary = {
  totalFacilities: 0,
  classrooms: 0,
  computerLabs: 0,
  scienceLabs: 0,
  auditoriums: 0,
  otherFacilities: 0,
  averageUtilization: 0,
  activeCapacity: 0,
  underMaintenance: 0,
  equipmentReady: 0,
  totalEquipment: 0,
};

function errorText(error) {
  const data = error?.response?.data;
  if (typeof data?.message === "string") return data.message;
  if (typeof data?.error === "string") return data.error;
  if (data && typeof data === "object") {
    const firstMessage = Object.values(data).find((value) => typeof value === "string");
    if (firstMessage) return firstMessage;
  }
  return error?.message || "The request could not be completed. Check the server connection and try again.";
}

function formatHours(hours) {
  const numeric = Number(hours || 0);
  return Number.isInteger(numeric) ? `${numeric}h` : `${numeric.toFixed(1)}h`;
}

function displayTime(value) {
  if (!value) return "";
  const [hourText, minuteText] = value.split(":");
  const hour = Number(hourText);
  const suffix = hour >= 12 ? "PM" : "AM";
  const displayHour = hour % 12 || 12;
  return `${String(displayHour).padStart(2, "0")}:${minuteText} ${suffix}`;
}

function facilityLocation(room) {
  return [room.building, room.floor, room.wing].filter(Boolean).join(" • ") || "Location not set";
}

function scheduleWithGaps(entries) {
  const sorted = [...entries].sort((a, b) => a.startTime.localeCompare(b.startTime));
  return sorted.flatMap((entry, index) => {
    if (index === 0) return [{ type: "class", entry }];
    const previous = sorted[index - 1];
    const previousEnd = previous.endTime.split(":").map(Number);
    const nextStart = entry.startTime.split(":").map(Number);
    const gapMinutes = (nextStart[0] * 60 + nextStart[1]) - (previousEnd[0] * 60 + previousEnd[1]);
    if (gapMinutes > 0) {
      return [
        { type: "free", startTime: previous.endTime, endTime: entry.startTime },
        { type: "class", entry },
      ];
    }
    return [{ type: "class", entry }];
  });
}

function facilityPayload(form) {
  const lab = form.category === "COMPUTER_LAB" || form.category === "SCIENCE_LAB";
  return {
    name: form.name.trim(),
    code: form.code.trim(),
    category: form.category,
    capacity: Number(form.capacity),
    lab,
    building: form.building.trim(),
    floor: form.floor.trim(),
    wing: form.wing.trim(),
    description: form.description.trim(),
    seatingType: form.seatingType.trim(),
    status: form.status,
    maintenanceNote: form.maintenanceNote.trim(),
    departmentId: form.departmentId ? Number(form.departmentId) : null,
  };
}

function Field({ label, children, required = false }) {
  return (
    <label className="grid gap-1 text-xs font-semibold text-on-surface">
      <span>{label}{required && <span className="text-error"> *</span>}</span>
      {children}
    </label>
  );
}

function inputClass() {
  return "h-9 w-full rounded-md border border-outline-variant bg-surface-container-lowest px-3 text-sm text-on-surface outline-none focus:border-primary focus:ring-2 focus:ring-primary/15";
}

function FacilityModal({ room, departments, onClose, onSave, onDelete, saving }) {
  const [form, setForm] = useState({
    code: "",
    name: "",
    category: "LECTURE_CLASSROOM",
    capacity: "",
    building: "",
    floor: "",
    wing: "",
    description: "",
    seatingType: "",
    status: "ACTIVE",
    maintenanceNote: "",
    departmentId: "",
  });
  const [error, setError] = useState("");

  useEffect(() => {
    setForm({
      code: room?.code || "",
      name: room?.name || "",
      category: room?.category || "LECTURE_CLASSROOM",
      capacity: room?.capacity ?? "",
      building: room?.building || "",
      floor: room?.floor || "",
      wing: room?.wing || "",
      description: room?.description || "",
      seatingType: room?.seatingType || "",
      status: room?.status || "ACTIVE",
      maintenanceNote: room?.maintenanceNote || "",
      departmentId: room?.departmentId || "",
    });
    setError("");
  }, [room]);

  const change = (key) => (event) => {
    setForm((current) => ({ ...current, [key]: event.target.value }));
  };

  const submit = async (event) => {
    event.preventDefault();
    if (!form.name.trim() || !form.building.trim() || !form.category) {
      setError("Name, category, and building are required.");
      return;
    }
    if (!Number.isInteger(Number(form.capacity)) || Number(form.capacity) < 1) {
      setError("Capacity must be a whole number greater than zero.");
      return;
    }
    setError("");
    try {
      await onSave(facilityPayload(form));
    } catch (saveError) {
      setError(errorText(saveError));
    }
  };

  return (
    <div className="fixed inset-0 z-[80] flex items-center justify-center bg-slate-950/35 p-4 backdrop-blur-[2px]">
      <form onSubmit={submit} className="max-h-[92vh] w-full max-w-2xl overflow-y-auto rounded-xl border border-outline-variant bg-surface-container-lowest shadow-2xl">
        <div className="sticky top-0 flex items-center justify-between border-b border-outline-variant bg-surface-container-lowest px-5 py-4">
          <div>
            <h2 className="text-headline-md font-bold text-on-surface">{room ? "Edit Facility Specs" : "Add Room / Lab"}</h2>
            <p className="mt-1 text-xs text-on-surface-variant">Facility information is saved to the configured database.</p>
          </div>
          <button type="button" onClick={onClose} className="rounded-md p-2 text-on-surface-variant hover:bg-surface-container" aria-label="Close dialog">
            <Icon>close</Icon>
          </button>
        </div>
        <div className="grid gap-4 p-5 sm:grid-cols-2">
          <Field label="Facility name" required><input className={inputClass()} value={form.name} onChange={change("name")} required maxLength={100} /></Field>
          <Field label="Facility code"><input className={inputClass()} value={form.code} onChange={change("code")} maxLength={50} placeholder="Defaults to name if empty" /></Field>
          <Field label="Category" required>
            <select className={inputClass()} value={form.category} onChange={change("category")} required>
              {Object.entries(categoryLabels).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
            </select>
          </Field>
          <Field label="Capacity (seats)" required><input className={inputClass()} type="number" min="1" step="1" value={form.capacity} onChange={change("capacity")} required /></Field>
          <Field label="Building / block" required><input className={inputClass()} value={form.building} onChange={change("building")} required maxLength={100} /></Field>
          <Field label="Floor"><input className={inputClass()} value={form.floor} onChange={change("floor")} maxLength={50} placeholder="e.g. 2nd Floor" /></Field>
          <Field label="Wing"><input className={inputClass()} value={form.wing} onChange={change("wing")} maxLength={50} /></Field>
          <Field label="Seating / infrastructure"><input className={inputClass()} value={form.seatingType} onChange={change("seatingType")} maxLength={80} placeholder="e.g. Workstations" /></Field>
          <Field label="Status">
            <select className={inputClass()} value={form.status} onChange={change("status")}>
              <option value="ACTIVE">Active</option><option value="MAINTENANCE">Under maintenance</option><option value="INACTIVE">Inactive</option>
            </select>
          </Field>
          <Field label="Department">
            <select className={inputClass()} value={form.departmentId} onChange={change("departmentId")}>
              <option value="">No department assigned</option>
              {departments.map((department) => <option key={department.id} value={department.id}>{department.name}</option>)}
            </select>
          </Field>
          <div className="sm:col-span-2">
            <Field label="Description"><input className={inputClass()} value={form.description} onChange={change("description")} maxLength={255} /></Field>
          </div>
          <div className="sm:col-span-2">
            <Field label="Maintenance note"><textarea className={`${inputClass()} h-20 py-2`} value={form.maintenanceNote} onChange={change("maintenanceNote")} maxLength={500} /></Field>
          </div>
          {error && <p role="alert" className="sm:col-span-2 rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-800">{error}</p>}
        </div>
        <div className="flex flex-wrap items-center justify-between gap-2 border-t border-outline-variant px-5 py-4">
          <div>{room && <button type="button" onClick={onDelete} className="rounded-md border border-red-200 px-3 py-2 text-sm font-semibold text-red-700 hover:bg-red-50">Delete facility</button>}</div>
          <div className="flex gap-2">
            <button type="button" onClick={onClose} className="rounded-md border border-outline-variant px-4 py-2 text-sm font-semibold text-on-surface hover:bg-surface-container">Cancel</button>
            <button type="submit" disabled={saving} className="rounded-md bg-primary px-4 py-2 text-sm font-semibold text-on-primary disabled:opacity-60">{saving ? "Saving…" : room ? "Save changes" : "Create facility"}</button>
          </div>
        </div>
      </form>
    </div>
  );
}

function EquipmentModal({ equipment, onClose, onSave, saving }) {
  const [form, setForm] = useState({ name: "", equipmentType: "", status: "ONLINE", diagnosticCondition: "", diagnosticNotes: "" });
  const [error, setError] = useState("");

  useEffect(() => {
    setForm({
      name: equipment?.name || "",
      equipmentType: equipment?.equipmentType || "",
      status: equipment?.status || "ONLINE",
      diagnosticCondition: equipment?.diagnosticCondition || "",
      diagnosticNotes: equipment?.diagnosticNotes || "",
    });
    setError("");
  }, [equipment]);

  const change = (key) => (event) => setForm((current) => ({ ...current, [key]: event.target.value }));
  const submit = async (event) => {
    event.preventDefault();
    if (!form.name.trim()) {
      setError("Equipment name is required.");
      return;
    }
    try {
      setError("");
      await onSave({ ...form, name: form.name.trim() });
    } catch (saveError) {
      setError(errorText(saveError));
    }
  };

  return (
    <div className="fixed inset-0 z-[90] flex items-center justify-center bg-slate-950/35 p-4 backdrop-blur-[2px]">
      <form onSubmit={submit} className="w-full max-w-lg rounded-xl border border-outline-variant bg-surface-container-lowest shadow-2xl">
        <div className="flex items-center justify-between border-b border-outline-variant px-5 py-4">
          <h2 className="text-headline-md font-bold text-on-surface">{equipment ? "Update equipment" : "Add equipment"}</h2>
          <button type="button" onClick={onClose} className="rounded-md p-2 text-on-surface-variant hover:bg-surface-container" aria-label="Close dialog"><Icon>close</Icon></button>
        </div>
        <div className="grid gap-4 p-5">
          <Field label="Equipment name" required><input className={inputClass()} value={form.name} onChange={change("name")} required maxLength={120} /></Field>
          <Field label="Type"><input className={inputClass()} value={form.equipmentType} onChange={change("equipmentType")} maxLength={80} placeholder="e.g. Projector" /></Field>
          <Field label="Operational status">
            <select className={inputClass()} value={form.status} onChange={change("status")}>
              <option value="ONLINE">Online</option><option value="OFFLINE">Offline</option><option value="NEEDS_SERVICE">Needs service</option><option value="MAINTENANCE">Maintenance</option>
            </select>
          </Field>
          <Field label="Diagnostic condition"><input className={inputClass()} value={form.diagnosticCondition} onChange={change("diagnosticCondition")} maxLength={120} placeholder="e.g. Calibrated" /></Field>
          <Field label="Diagnostic notes"><textarea className={`${inputClass()} h-20 py-2`} value={form.diagnosticNotes} onChange={change("diagnosticNotes")} maxLength={500} /></Field>
          {error && <p role="alert" className="rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-800">{error}</p>}
        </div>
        <div className="flex justify-end gap-2 border-t border-outline-variant px-5 py-4">
          <button type="button" onClick={onClose} className="rounded-md border border-outline-variant px-4 py-2 text-sm font-semibold hover:bg-surface-container">Cancel</button>
          <button type="submit" disabled={saving} className="rounded-md bg-primary px-4 py-2 text-sm font-semibold text-on-primary disabled:opacity-60">{saving ? "Saving…" : "Save equipment"}</button>
        </div>
      </form>
    </div>
  );
}

function TimetableModal({ room, entries, loading, error, onClose }) {
  return (
    <div className="fixed inset-0 z-[70] flex items-center justify-center bg-slate-950/35 p-4 backdrop-blur-[2px]">
      <section className="max-h-[88vh] w-full max-w-3xl overflow-hidden rounded-xl border border-outline-variant bg-surface-container-lowest shadow-2xl">
        <header className="flex items-center justify-between border-b border-outline-variant px-5 py-4">
          <div><h2 className="text-headline-md font-bold text-on-surface">{room?.name} timetable</h2><p className="mt-1 text-xs text-on-surface-variant">Latest saved timetable assignments</p></div>
          <button onClick={onClose} className="rounded-md p-2 text-on-surface-variant hover:bg-surface-container" aria-label="Close timetable"><Icon>close</Icon></button>
        </header>
        <div className="max-h-[70vh] overflow-y-auto p-5">
          {loading && <p className="py-8 text-center text-sm text-on-surface-variant">Loading timetable…</p>}
          {error && <p role="alert" className="rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-800">{error}</p>}
          {!loading && !error && !entries.length && <p className="py-8 text-center text-sm text-on-surface-variant">No timetable assignments are stored for this facility.</p>}
          {!loading && !error && entries.length > 0 && (
            <div className="overflow-x-auto">
              <table className="w-full min-w-[620px] text-left text-sm">
                <thead className="bg-surface-container-low text-xs uppercase text-on-surface-variant"><tr><th className="p-3">Day & time</th><th className="p-3">Course</th><th className="p-3">Section</th><th className="p-3">Faculty</th><th className="p-3">Enrollment</th></tr></thead>
                <tbody className="divide-y divide-outline-variant">
                  {[...entries].sort((a, b) => a.dayOfWeek.localeCompare(b.dayOfWeek) || a.startTime.localeCompare(b.startTime)).map((entry) => (
                    <tr key={entry.id}><td className="p-3 font-medium">{entry.dayOfWeek}, {displayTime(entry.startTime)}–{displayTime(entry.endTime)}</td><td className="p-3"><strong>{entry.subjectCode}</strong><br /><span className="text-xs text-on-surface-variant">{entry.subjectName}</span></td><td className="p-3">{entry.sectionName}</td><td className="p-3">{entry.facultyName}</td><td className="p-3">{entry.studentCount ?? "—"}</td></tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </section>
    </div>
  );
}

export default function RoomsLabs({ onOptimize }) {
  const [rooms, setRooms] = useState([]);
  const [summary, setSummary] = useState(emptySummary);
  const [departments, setDepartments] = useState([]);
  const [filterOptions, setFilterOptions] = useState([]);
  const [category, setCategory] = useState("");
  const [search, setSearch] = useState("");
  const [debouncedSearch, setDebouncedSearch] = useState("");
  const [building, setBuilding] = useState("");
  const [floor, setFloor] = useState("");
  const [capacity, setCapacity] = useState("");
  const [page, setPage] = useState(1);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [pageError, setPageError] = useState("");
  const [toast, setToast] = useState("");
  const [selectedIds, setSelectedIds] = useState([]);
  const [selectedRoomId, setSelectedRoomId] = useState(null);
  const [inspectorOpen, setInspectorOpen] = useState(true);
  const [inspector, setInspector] = useState(null);
  const [inspectorError, setInspectorError] = useState("");
  const [inspectorLoading, setInspectorLoading] = useState(false);
  const [dailySchedule, setDailySchedule] = useState([]);
  const [utilization, setUtilization] = useState(null);
  const [conflicts, setConflicts] = useState(null);
  const [facilityModal, setFacilityModal] = useState(null);
  const [equipmentModal, setEquipmentModal] = useState(null);
  const [timetableModal, setTimetableModal] = useState(false);
  const [timetableEntries, setTimetableEntries] = useState([]);
  const [timetableLoading, setTimetableLoading] = useState(false);
  const [timetableError, setTimetableError] = useState("");

  const capacityParams = useMemo(() => {
    if (capacity === "30-60") return { minCapacity: 30, maxCapacity: 60 };
    if (capacity === "60-120") return { minCapacity: 61, maxCapacity: 120 };
    if (capacity === "120+") return { minCapacity: 121 };
    return {};
  }, [capacity]);

  const requestParams = useMemo(() => ({
    search: debouncedSearch || undefined,
    category: category || undefined,
    building: building || undefined,
    floor: floor || undefined,
    ...capacityParams,
  }), [debouncedSearch, category, building, floor, capacityParams]);

  const loadFacilities = useCallback(async () => {
    setLoading(true);
    setPageError("");
    try {
      const [roomResponse, summaryResponse] = await Promise.all([
        timetableApi.getRooms(requestParams),
        timetableApi.getRoomSummary(),
      ]);
      const loadedRooms = roomResponse.data;
      setRooms(loadedRooms);
      setSummary(summaryResponse.data);
      setSelectedIds((ids) => ids.filter((id) => loadedRooms.some((room) => room.id === id)));
      setSelectedRoomId((current) => {
        if (loadedRooms.some((room) => room.id === current)) return current;
        return loadedRooms[0]?.id ?? null;
      });
    } catch (error) {
      setPageError(errorText(error));
    } finally {
      setLoading(false);
    }
  }, [requestParams]);

  useEffect(() => {
    const timer = window.setTimeout(() => setDebouncedSearch(search.trim()), 250);
    return () => window.clearTimeout(timer);
  }, [search]);

  useEffect(() => {
    setPage(1);
  }, [category, debouncedSearch, building, floor, capacity]);

  useEffect(() => {
    loadFacilities();
  }, [loadFacilities]);

  useEffect(() => {
    let active = true;
    timetableApi.getRooms().then((response) => {
      if (active) setFilterOptions(response.data);
    }).catch((error) => {
      if (active) setPageError(errorText(error));
    });
    timetableApi.getDepartments().then((response) => {
      if (active) setDepartments(response.data);
    }).catch((error) => {
      if (active) setPageError(errorText(error));
    });
    return () => { active = false; };
  }, []);

  const loadInspector = useCallback(async (id) => {
    if (!id) {
      setInspector(null);
      setDailySchedule([]);
      setUtilization(null);
      return;
    }
    setInspectorLoading(true);
    setInspectorError("");
    setConflicts(null);
    const dayOfWeek = new Intl.DateTimeFormat("en-US", { weekday: "long" }).format(new Date());
    try {
      const [roomResponse, equipmentResponse, scheduleResponse, utilizationResponse] = await Promise.all([
        timetableApi.getRoomById(id),
        timetableApi.getRoomEquipment(id),
        timetableApi.getRoomSchedule(id, dayOfWeek),
        timetableApi.getRoomUtilization(id),
      ]);
      setInspector({ ...roomResponse.data, equipment: equipmentResponse.data });
      setDailySchedule(scheduleResponse.data);
      setUtilization(utilizationResponse.data);
    } catch (error) {
      setInspectorError(errorText(error));
    } finally {
      setInspectorLoading(false);
    }
  }, []);

  useEffect(() => {
    loadInspector(selectedRoomId);
  }, [selectedRoomId, loadInspector, rooms]);

  const pageCount = Math.max(1, Math.ceil(rooms.length / PAGE_SIZE));
  const visibleRooms = rooms.slice((page - 1) * PAGE_SIZE, page * PAGE_SIZE);
  const selectedRoom = rooms.find((room) => room.id === selectedRoomId) || inspector;
  const currentPageSelected = visibleRooms.length > 0 && visibleRooms.every((room) => selectedIds.includes(room.id));
  const buildings = [...new Set(filterOptions.map((room) => room.building).filter(Boolean))].sort();
  const floors = [...new Set(filterOptions.map((room) => room.floor).filter(Boolean))].sort();
  const dailyAgenda = scheduleWithGaps(dailySchedule);

  const notify = (message) => {
    setToast(message);
    window.clearTimeout(window.__roomsToast);
    window.__roomsToast = window.setTimeout(() => setToast(""), 3200);
  };

  const saveFacility = async (payload) => {
    setSaving(true);
    try {
      if (facilityModal?.id) {
        await timetableApi.updateRoom(facilityModal.id, payload);
        notify("Facility details saved.");
        setSelectedRoomId(facilityModal.id);
      } else {
        const response = await timetableApi.createRoom(payload);
        notify("Facility added to the database.");
        setSelectedRoomId(response.data.id);
      }
      setFacilityModal(null);
      await loadFacilities();
    } finally {
      setSaving(false);
    }
  };

  const deleteFacility = async (room) => {
    if (!window.confirm(`Delete ${room.name}? Timetable-referenced facilities cannot be deleted.`)) return;
    setSaving(true);
    try {
      await timetableApi.deleteRoom(room.id);
      setFacilityModal(null);
      setSelectedRoomId(null);
      notify("Facility deleted.");
      await loadFacilities();
    } catch (error) {
      notify(errorText(error));
    } finally {
      setSaving(false);
    }
  };

  const saveEquipment = async (payload) => {
    if (!selectedRoomId) return;
    setSaving(true);
    try {
      if (equipmentModal?.id) {
        await timetableApi.updateRoomEquipment(selectedRoomId, equipmentModal.id, payload);
        notify("Equipment diagnostics updated.");
      } else {
        await timetableApi.addRoomEquipment(selectedRoomId, payload);
        notify("Equipment added.");
      }
      setEquipmentModal(null);
      await Promise.all([loadFacilities(), loadInspector(selectedRoomId)]);
    } finally {
      setSaving(false);
    }
  };

  const deleteEquipment = async (equipment) => {
    if (!selectedRoomId || !window.confirm(`Remove ${equipment.name} from this facility?`)) return;
    try {
      await timetableApi.deleteRoomEquipment(selectedRoomId, equipment.id);
      notify("Equipment removed.");
      await Promise.all([loadFacilities(), loadInspector(selectedRoomId)]);
    } catch (error) {
      notify(errorText(error));
    }
  };

  const runConflictCheck = async () => {
    if (!selectedRoomId) return;
    setInspectorError("");
    try {
      const response = await timetableApi.checkRoomConflicts(selectedRoomId);
      setConflicts(response.data);
      notify(response.data.conflicts.length ? `${response.data.conflicts.length} schedule conflict(s) found.` : "No facility schedule conflicts found.");
    } catch (error) {
      setInspectorError(errorText(error));
    }
  };

  const openTimetable = async (room) => {
    setSelectedRoomId(room.id);
    setTimetableModal(true);
    setTimetableLoading(true);
    setTimetableError("");
    try {
      const response = await timetableApi.getRoomTimetable(room.id);
      setTimetableEntries(response.data);
    } catch (error) {
      setTimetableError(errorText(error));
      setTimetableEntries([]);
    } finally {
      setTimetableLoading(false);
    }
  };

  const exportFacilities = () => {
    const exportRows = selectedIds.length
      ? rooms.filter((room) => selectedIds.includes(room.id))
      : rooms;
    if (!exportRows.length) {
      notify("There are no facility records to export.");
      return;
    }
    const columns = ["Code", "Name", "Category", "Building", "Floor", "Wing", "Capacity", "Status", "Weekly Utilization", "Allocated Courses", "Equipment"];
    const quote = (value) => `"${String(value ?? "").replaceAll('"', '""')}"`;
    const lines = [
      columns.map(quote).join(","),
      ...exportRows.map((room) => [
        room.code,
        room.name,
        categoryLabels[room.category] || room.category,
        room.building,
        room.floor,
        room.wing,
        room.capacity,
        room.status,
        `${room.weeklyUtilization}%`,
        (room.allocatedCourses || []).join("; "),
        (room.equipment || []).map((equipment) => equipment.name).join("; "),
      ].map(quote).join(",")),
    ];
    const blob = new Blob(["\uFEFF", lines.join("\r\n")], { type: "text/csv;charset=utf-8" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = "facility-list.csv";
    link.click();
    URL.revokeObjectURL(url);
    notify(`Exported ${exportRows.length} facility record(s).`);
  };

  const toggleRoom = (id) => setSelectedIds((current) => (
    current.includes(id) ? current.filter((value) => value !== id) : [...current, id]
  ));
  const toggleCurrentPage = () => setSelectedIds((current) => (
    currentPageSelected
      ? current.filter((id) => !visibleRooms.some((room) => room.id === id))
      : [...new Set([...current, ...visibleRooms.map((room) => room.id)])]
  ));

  const openEquipmentEditor = (equipment) => setEquipmentModal(equipment || {});

  return (
    <div className="rooms-labs flex min-h-0 flex-1 overflow-hidden bg-background">
      <main className="flex min-w-0 flex-1 flex-col overflow-y-auto p-4 sm:p-6">
        <div className="mb-5 flex flex-wrap items-center justify-between gap-3">
          <div>
            <div className="flex items-center gap-2 text-xs text-on-surface-variant"><span>Academic Schedule Matrix</span><span>/</span><span className="font-semibold text-primary">Rooms &amp; Labs</span></div>
            <h1 className="mt-1 text-headline-lg font-bold text-on-surface">Facility Directory</h1>
          </div>
          <div className="flex flex-wrap gap-2">
            <button onClick={exportFacilities} className="flex items-center gap-2 rounded-md border border-outline-variant bg-surface-container-lowest px-3 py-2 text-sm font-semibold text-on-surface hover:bg-surface-container"><Icon className="text-lg">file_download</Icon>Export Facility List{selectedIds.length > 0 ? ` (${selectedIds.length})` : ""}</button>
            <button onClick={() => setFacilityModal({})} className="flex items-center gap-2 rounded-md bg-primary px-4 py-2 text-sm font-semibold text-on-primary shadow-sm hover:opacity-90"><Icon className="text-lg">add</Icon>+ Add Room / Lab</button>
          </div>
        </div>

        <section className="mb-5 grid grid-cols-1 gap-3 sm:grid-cols-2 xl:grid-cols-4">
          <MetricCard title="Total Facilities" icon="meeting_room" value={`${summary.totalFacilities} Spaces`} detail={`${summary.classrooms} Classrooms • ${summary.computerLabs + summary.scienceLabs} Labs • ${summary.auditoriums} Auditoriums`} />
          <MetricCard title="Average Utilization" icon="timelapse" value={`${Number(summary.averageUtilization || 0).toFixed(1)}%`} detail="Calculated from latest saved timetable" />
          <MetricCard title="Active Capacity" icon="groups" value={`${Number(summary.activeCapacity || 0).toLocaleString()} Seats`} detail="Across active facilities" />
          <MetricCard title="Maintenance & Equipment" icon="build_circle" value={`${summary.totalEquipment ? Math.round(summary.equipmentReady * 100 / summary.totalEquipment) : 0}% Ready`} detail={`${summary.equipmentReady}/${summary.totalEquipment} equipment online • ${summary.underMaintenance} facility in maintenance`} />
        </section>

        {pageError && <div role="alert" className="mb-4 flex items-start justify-between gap-3 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800"><span>{pageError}</span><button onClick={loadFacilities} className="font-semibold underline">Retry</button></div>}

        <section className="mb-4 rounded-xl border border-outline-variant bg-surface-container-lowest p-3 shadow-sm">
          <div className="flex gap-1 overflow-x-auto border-b border-outline-variant pb-1">
            {categoryTabs.map((tab) => (
              <button key={tab.value || "all"} onClick={() => setCategory(tab.value)} className={`flex shrink-0 items-center gap-2 rounded-t-md border-b-2 px-3 py-2 text-xs font-semibold transition-colors ${category === tab.value ? "border-primary text-primary" : "border-transparent text-on-surface-variant hover:bg-surface-container hover:text-on-surface"}`}>
                {tab.label}<span className="rounded-full bg-surface-container px-1.5 py-0.5 text-[10px]">{summary[tab.summaryKey] || 0}</span>
              </button>
            ))}
          </div>
          <div className="flex flex-wrap items-center gap-2 pt-3">
            <label className="relative min-w-[240px] flex-1">
              <Icon className="absolute left-3 top-2 text-lg text-on-surface-variant">search</Icon>
              <input value={search} onChange={(event) => setSearch(event.target.value)} className="h-9 w-full rounded-md border border-outline-variant bg-surface-container-lowest pl-10 pr-3 text-sm outline-none focus:border-primary focus:ring-1 focus:ring-primary" placeholder="Search room, building, or equipment…" aria-label="Search facilities" />
            </label>
            <select value={building} onChange={(event) => setBuilding(event.target.value)} className="h-9 min-w-[155px] rounded-md border border-outline-variant bg-surface-container-lowest px-3 text-sm text-on-surface">
              <option value="">All buildings / blocks</option>{buildings.map((value) => <option key={value} value={value}>{value}</option>)}
            </select>
            <select value={floor} onChange={(event) => setFloor(event.target.value)} className="h-9 min-w-[130px] rounded-md border border-outline-variant bg-surface-container-lowest px-3 text-sm text-on-surface">
              <option value="">All floors</option>{floors.map((value) => <option key={value} value={value}>{value}</option>)}
            </select>
            <select value={capacity} onChange={(event) => setCapacity(event.target.value)} className="h-9 min-w-[140px] rounded-md border border-outline-variant bg-surface-container-lowest px-3 text-sm text-on-surface">
              <option value="">All capacities</option><option value="30-60">30–60 seats</option><option value="60-120">61–120 seats</option><option value="120+">121+ seats</option>
            </select>
            <button onClick={() => { setSearch(""); setCategory(""); setBuilding(""); setFloor(""); setCapacity(""); }} className="rounded-md p-2 text-on-surface-variant hover:bg-surface-container hover:text-on-surface" title="Reset Filters" aria-label="Reset filters"><Icon>restart_alt</Icon></button>
          </div>
        </section>

        <section className="min-w-0 overflow-hidden rounded-xl border border-outline-variant bg-surface-container-lowest shadow-sm">
          <div className="overflow-x-auto">
            <table className="w-full min-w-[1100px] border-collapse text-left text-sm">
              <thead className="border-b border-outline-variant bg-surface-container-low text-xs font-semibold text-on-surface-variant">
                <tr>
                  <th className="w-10 px-3 py-3 text-center"><input type="checkbox" checked={currentPageSelected} onChange={toggleCurrentPage} aria-label="Select all facilities on this page" /></th>
                  <th className="px-3 py-3">Room &amp; Space Name</th><th className="px-3 py-3">Location / Block</th><th className="px-3 py-3 text-center">Capacity</th><th className="px-3 py-3">Key Equipment &amp; Features</th><th className="px-3 py-3">Weekly Utilization</th><th className="px-3 py-3">Allocated Courses</th><th className="px-3 py-3 text-center">Status</th><th className="px-3 py-3 text-center">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-outline-variant">
                {loading && <tr><td colSpan="9" className="px-4 py-12 text-center text-sm text-on-surface-variant">Loading facilities from the database…</td></tr>}
                {!loading && !rooms.length && <tr><td colSpan="9" className="px-4 py-14 text-center"><span className="material-symbols-outlined text-3xl text-outline">meeting_room</span><p className="mt-2 font-semibold text-on-surface">No facilities found</p><p className="mt-1 text-sm text-on-surface-variant">Add a room or adjust the search and filters.</p></td></tr>}
                {!loading && visibleRooms.map((room) => (
                  <tr key={room.id} onClick={() => { setSelectedRoomId(room.id); setInspectorOpen(true); }} className={`cursor-pointer transition-colors hover:bg-surface-container-low ${selectedRoomId === room.id ? "border-l-4 border-l-primary bg-surface-container-high/40" : ""}`}>
                    <td className="px-3 py-3 text-center" onClick={(event) => event.stopPropagation()}><input type="checkbox" checked={selectedIds.includes(room.id)} onChange={() => toggleRoom(room.id)} aria-label={`Select ${room.name}`} /></td>
                    <td className="px-3 py-3">
                      <div className="flex items-center gap-2.5">
                        <div className="flex h-8 min-w-8 items-center justify-center rounded-md bg-surface-container px-1 text-[10px] font-bold text-primary">{room.code}</div>
                        <div className="min-w-0"><div className="flex flex-wrap items-center gap-1.5 font-semibold text-on-surface">{room.name}<span className="rounded bg-surface-container px-1.5 py-0.5 text-[10px] font-medium text-primary">{categoryLabels[room.category] || "Facility"}</span></div><div className="max-w-[200px] truncate text-xs text-on-surface-variant">{room.description || room.seatingType || room.departmentName || "Academic facility"}</div></div>
                      </div>
                    </td>
                    <td className="px-3 py-3"><div className="font-medium text-on-surface">{room.building || room.departmentName || "—"}</div><div className="text-xs text-on-surface-variant">{[room.floor, room.wing].filter(Boolean).join(" • ") || "Location not set"}</div></td>
                    <td className="px-3 py-3 text-center"><span className="font-semibold tabular-nums">{room.capacity}</span><span className="block text-xs text-on-surface-variant">{room.seatingType || "Seats"}</span></td>
                    <td className="px-3 py-3"><div className="flex max-w-[190px] flex-wrap gap-1">{(room.equipment || []).length ? room.equipment.slice(0, 4).map((item) => <span key={item.id} className="rounded bg-surface-container px-1.5 py-0.5 text-[10px] text-on-surface-variant">{item.name}</span>) : <span className="text-xs text-on-surface-variant">No equipment recorded</span>}</div></td>
                    <td className="px-3 py-3"><div className="w-32"><div className="mb-1 flex justify-between text-xs"><span>{formatHours(room.weeklyBookedHours)} booked</span><span className="font-bold text-primary">{Number(room.weeklyUtilization || 0).toFixed(0)}%</span></div><div className="h-1.5 overflow-hidden rounded-full bg-surface-container"><div className="h-full rounded-full bg-primary" style={{ width: `${Math.min(100, Number(room.weeklyUtilization || 0))}%` }} /></div></div></td>
                    <td className="px-3 py-3"><div className="flex max-w-[130px] flex-col gap-1">{(room.allocatedCourses || []).length ? room.allocatedCourses.slice(0, 3).map((course) => <span key={course} className="truncate text-xs font-semibold text-primary">{course}</span>) : <span className="text-xs text-on-surface-variant">Unallocated</span>}</div></td>
                    <td className="px-3 py-3 text-center"><StatusBadge status={room.status} /></td>
                    <td className="px-3 py-3 text-center"><div className="flex items-center justify-center gap-1"><button onClick={(event) => { event.stopPropagation(); setFacilityModal(room); }} className="rounded p-1 text-on-surface-variant hover:bg-surface-container hover:text-on-surface" title="Edit facility"><Icon className="text-lg">edit</Icon></button><button onClick={(event) => { event.stopPropagation(); openTimetable(room); }} className="rounded p-1 text-on-surface-variant hover:bg-surface-container hover:text-on-surface" title="View timetable"><Icon className="text-lg">calendar_view_week</Icon></button></div></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div className="flex flex-wrap items-center justify-between gap-3 border-t border-outline-variant px-4 py-3 text-xs">
            <span className="text-on-surface-variant">{rooms.length ? `Showing ${(page - 1) * PAGE_SIZE + 1} to ${Math.min(page * PAGE_SIZE, rooms.length)} of ${rooms.length} facilities` : "Showing 0 facilities"}{selectedIds.length ? ` • ${selectedIds.length} selected` : ""}</span>
            <div className="flex items-center gap-1">
              <button disabled={page <= 1} onClick={() => setPage((current) => Math.max(1, current - 1))} className="rounded-md border border-outline-variant px-2.5 py-1.5 disabled:opacity-40">Previous</button>
              {Array.from({ length: pageCount }, (_, index) => index + 1).slice(Math.max(0, page - 2), Math.min(pageCount, page + 1)).map((number) => <button key={number} onClick={() => setPage(number)} className={`rounded-md px-3 py-1.5 ${page === number ? "bg-primary font-semibold text-on-primary" : "border border-outline-variant hover:bg-surface-container"}`}>{number}</button>)}
              <button disabled={page >= pageCount} onClick={() => setPage((current) => Math.min(pageCount, current + 1))} className="rounded-md border border-outline-variant px-2.5 py-1.5 disabled:opacity-40">Next</button>
            </div>
          </div>
        </section>
      </main>

      {inspectorOpen && (
        <aside className="rooms-inspector flex w-96 shrink-0 flex-col overflow-y-auto border-l border-outline-variant bg-surface-container-lowest shadow-sm">
          <div className="flex-1 space-y-5 p-4">
            <div className="flex items-start justify-between border-b border-outline-variant pb-3">
              <div className="min-w-0"><div className="flex flex-wrap items-center gap-2"><h2 className="text-headline-sm font-bold text-on-surface">{inspector?.name || "Facility Inspector"}</h2>{inspector && <StatusBadge status={inspector.status} />}</div><p className="mt-1 text-xs text-on-surface-variant">{inspector ? facilityLocation(inspector) : "Select a facility to inspect its details."}</p></div>
              <button onClick={() => setInspectorOpen(false)} className="rounded p-1 text-on-surface-variant hover:bg-surface-container" title="Close Panel" aria-label="Close inspector"><Icon>close</Icon></button>
            </div>

            {inspectorLoading && <p className="text-sm text-on-surface-variant">Loading facility details…</p>}
            {inspectorError && <p role="alert" className="rounded-md border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-800">{inspectorError}</p>}
            {!inspector && !inspectorLoading && <p className="py-8 text-center text-sm text-on-surface-variant">Select a row to see facility details.</p>}
            {inspector && (
              <>
                <section className="rounded-lg border border-outline-variant bg-surface-container-low p-3">
                  <h3 className="mb-2 text-[10px] font-bold uppercase tracking-wider text-on-surface-variant">Capacity &amp; infrastructure</h3>
                  <div className="grid grid-cols-3 gap-2 text-center">
                    <div className="rounded-md border border-outline-variant bg-surface-container-lowest p-2"><strong className="block text-lg text-on-surface">{inspector.capacity}</strong><span className="text-[10px] text-on-surface-variant">{inspector.seatingType || "Seats"}</span></div>
                    <div className="rounded-md border border-outline-variant bg-surface-container-lowest p-2"><strong className="block text-xs text-on-surface">{categoryLabels[inspector.category] || "Other"}</strong><span className="text-[10px] text-on-surface-variant">Category</span></div>
                    <div className="rounded-md border border-outline-variant bg-surface-container-lowest p-2"><strong className="block text-xs text-on-surface">{inspector.departmentName || "—"}</strong><span className="text-[10px] text-on-surface-variant">Department</span></div>
                  </div>
                  {inspector.maintenanceNote && <p className="mt-2 text-xs text-amber-800">{inspector.maintenanceNote}</p>}
                </section>

                <section>
                  <div className="mb-2 flex items-center justify-between"><h3 className="text-[10px] font-bold uppercase tracking-wider text-on-surface-variant">Hardware diagnostics</h3><span className="text-[10px] font-semibold text-primary">{inspector.equipment.filter((item) => item.status === "ONLINE").length}/{inspector.equipment.length} online</span></div>
                  <div className="space-y-2">
                    {inspector.equipment.map((item) => (
                      <div key={item.id} className="flex items-center justify-between gap-2 rounded-md border border-outline-variant px-2.5 py-2">
                        <div className="min-w-0"><div className="truncate text-xs font-medium text-on-surface">{item.name}</div><div className="text-[10px] text-on-surface-variant">{item.diagnosticCondition || item.equipmentType || "No diagnostic details"}</div></div>
                        <div className="flex shrink-0 items-center gap-1"><span className={`text-[10px] font-semibold ${item.status === "ONLINE" ? "text-emerald-700" : "text-amber-700"}`}>{item.status.replaceAll("_", " ")}</span><button onClick={() => openEquipmentEditor(item)} title={`Edit ${item.name}`} className="rounded p-1 text-on-surface-variant hover:bg-surface-container"><Icon className="text-base">edit</Icon></button><button onClick={() => deleteEquipment(item)} title={`Remove ${item.name}`} className="rounded p-1 text-on-surface-variant hover:bg-red-50 hover:text-red-700"><Icon className="text-base">delete</Icon></button></div>
                      </div>
                    ))}
                    {!inspector.equipment.length && <p className="rounded-md border border-dashed border-outline-variant px-3 py-4 text-center text-xs text-on-surface-variant">No equipment recorded for this facility.</p>}
                    <button onClick={() => openEquipmentEditor(null)} className="flex w-full items-center justify-center gap-1 rounded-md border border-dashed border-outline-variant py-2 text-xs font-semibold text-primary hover:bg-surface-container"><Icon className="text-base">add</Icon>Add equipment</button>
                  </div>
                </section>

                <section>
                  <div className="mb-2 flex items-center justify-between"><h3 className="text-[10px] font-bold uppercase tracking-wider text-on-surface-variant">Today’s schedule ({new Intl.DateTimeFormat("en-US", { weekday: "long" }).format(new Date())})</h3><span className="text-[10px] font-semibold text-on-surface">{formatHours(utilization?.bookedHours)} weekly booked</span></div>
                  <div className="space-y-2 border-l-2 border-outline-variant pl-3">
                    {dailyAgenda.map((item, index) => item.type === "free" ? (
                      <div key={`free-${item.startTime}-${index}`} className="flex justify-between rounded-md border border-dashed border-outline-variant px-2 py-1.5 text-[10px] text-on-surface-variant"><span>{displayTime(item.startTime)} – {displayTime(item.endTime)}</span><span className="font-medium text-primary">Free window</span></div>
                    ) : (
                      <div key={item.entry.id} className="rounded-md border border-outline-variant bg-surface-container-low p-2">
                        <div className="flex justify-between gap-2 text-[10px] font-bold text-primary"><span>{displayTime(item.entry.startTime)} – {displayTime(item.entry.endTime)}</span><span>{item.entry.subjectCode}</span></div>
                        <div className="mt-1 text-xs font-semibold text-on-surface">{item.entry.subjectName}</div>
                        <div className="text-[10px] text-on-surface-variant">{item.entry.facultyName} • {item.entry.sectionName}{item.entry.studentCount != null ? ` • ${item.entry.studentCount} enrolled` : ""}</div>
                      </div>
                    ))}
                    {!dailySchedule.length && <div className="rounded-md border border-dashed border-outline-variant p-3 text-center text-xs text-on-surface-variant">No assignments for today in the latest saved timetable.</div>}
                  </div>
                  <div className="mt-2 flex items-center justify-between rounded-md bg-surface-container-low px-2.5 py-2 text-xs"><span className="text-on-surface-variant">Latest timetable utilization</span><strong className="text-primary">{Number(utilization?.utilizationPercent || 0).toFixed(1)}%</strong></div>
                </section>

                <section className="rounded-lg border border-outline-variant bg-surface-container-low p-3">
                  <h3 className="mb-1 text-xs font-bold text-primary">AI optimizer constraints</h3>
                  <p className="text-xs leading-relaxed text-on-surface-variant">Capacity and lab compatibility are enforced by the timetable scheduler. Facility availability: <strong className="text-on-surface">{inspector.status.replaceAll("_", " ").toLowerCase()}</strong>.</p>
                  <button onClick={onOptimize} className="mt-3 flex w-full items-center justify-center gap-2 rounded-md bg-primary px-3 py-2 text-xs font-semibold text-on-primary hover:opacity-90"><Icon className="text-base">auto_awesome</Icon>Run AI Optimizer</button>
                </section>

                {conflicts && <section className={`rounded-lg border p-3 ${conflicts.conflicts.length ? "border-amber-300 bg-amber-50" : "border-emerald-200 bg-emerald-50"}`}><h3 className={`text-xs font-bold ${conflicts.conflicts.length ? "text-amber-900" : "text-emerald-800"}`}>{conflicts.conflicts.length ? `${conflicts.conflicts.length} conflict(s) detected` : "No schedule conflicts"}</h3>{conflicts.conflicts.map((item, index) => <p key={`${item.type}-${item.timetableEntryId}-${index}`} className="mt-1 text-xs text-on-surface-variant">{item.message}{item.subjectCode ? ` ${item.subjectCode} • ${item.dayOfWeek} ${displayTime(item.startTime)}–${displayTime(item.endTime)}` : ""}</p>)}</section>}
              </>
            )}
          </div>
          {inspector && <div className="sticky bottom-0 flex gap-2 border-t border-outline-variant bg-surface-container-lowest p-3"><button onClick={runConflictCheck} className="flex-1 rounded-md border border-outline-variant px-2 py-2 text-xs font-semibold text-on-surface hover:bg-surface-container">Schedule Conflict Check</button><button onClick={() => setFacilityModal(inspector)} className="flex-1 rounded-md bg-primary px-2 py-2 text-xs font-semibold text-on-primary hover:opacity-90">Edit Facility Specs</button></div>}
        </aside>
      )}

      {toast && <div role="status" className="pointer-events-none fixed bottom-5 left-1/2 z-[100] max-w-[calc(100vw-2rem)] -translate-x-1/2 rounded-lg bg-on-surface px-4 py-3 text-sm text-white shadow-xl">{toast}</div>}
      {facilityModal && <FacilityModal room={facilityModal.id ? facilityModal : null} departments={departments} onClose={() => setFacilityModal(null)} onSave={saveFacility} onDelete={() => deleteFacility(facilityModal)} saving={saving} />}
      {equipmentModal && <EquipmentModal equipment={equipmentModal.id ? equipmentModal : null} onClose={() => setEquipmentModal(null)} onSave={saveEquipment} saving={saving} />}
      {timetableModal && <TimetableModal room={selectedRoom} entries={timetableEntries} loading={timetableLoading} error={timetableError} onClose={() => setTimetableModal(false)} />}
    </div>
  );
}

function MetricCard({ title, icon, value, detail }) {
  return (
    <article className="flex min-h-[112px] flex-col justify-between rounded-lg border border-outline-variant bg-surface-container-lowest p-4 shadow-sm">
      <div className="flex items-center justify-between"><span className="text-xs font-semibold text-on-surface-variant">{title}</span><span className="flex h-8 w-8 items-center justify-center rounded-md bg-surface-container text-primary"><Icon className="text-lg">{icon}</Icon></span></div>
      <div><div className="mt-2 text-2xl font-bold leading-tight text-on-surface tabular-nums">{value}</div><p className="mt-1 text-[10px] text-on-surface-variant">{detail}</p></div>
    </article>
  );
}

function StatusBadge({ status }) {
  const normalized = status || "ACTIVE";
  const active = normalized === "ACTIVE";
  const maintenance = normalized === "MAINTENANCE";
  return <span className={`inline-flex items-center gap-1 rounded-full px-2 py-1 text-[10px] font-semibold ${active ? "bg-emerald-50 text-emerald-800" : maintenance ? "bg-amber-50 text-amber-800" : "bg-surface-container text-on-surface-variant"}`}><span className={`h-1.5 w-1.5 rounded-full ${active ? "bg-emerald-600" : maintenance ? "bg-amber-600" : "bg-outline"}`} />{active ? "Active" : maintenance ? "Maintenance" : "Inactive"}</span>;
}
