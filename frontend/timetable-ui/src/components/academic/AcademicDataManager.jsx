import { useCallback, useEffect, useMemo, useState } from "react";
import { timetableApi } from "../../services/timetableApi";
import { regulations } from "../../data/AcademicData";

const modules = {
  departments: {
    label: "Departments",
    load: timetableApi.getDepartments,
    create: timetableApi.createDepartment,
    update: timetableApi.updateDepartment,
    remove: timetableApi.deleteDepartment,
    fields: [
      { name: "name", label: "Department name", required: true },
      { name: "code", label: "Department code", required: true },
    ],
    columns: [
      ["name", "Name"],
      ["code", "Code"],
    ],
    payload: (form) => ({ name: form.name.trim(), code: form.code.trim().toUpperCase() }),
    search: (item) => `${item.name} ${item.code}`,
  },
  programs: {
    label: "Programs",
    load: timetableApi.getPrograms,
    create: timetableApi.createProgram,
    update: timetableApi.updateProgram,
    remove: timetableApi.deleteProgram,
    fields: [
      { name: "name", label: "Program name", required: true },
      { name: "code", label: "Program code", required: true },
      { name: "departmentId", label: "Department", required: true, options: "departments" },
      { name: "regulation", label: "Regulation", values: ["Not configured", ...regulations] },
    ],
    columns: [
      ["name", "Program"],
      ["code", "Code"],
      ["departmentName", "Department"],
      ["regulation", "Regulation"],
    ],
    payload: (form) => ({
      name: form.name.trim(),
      code: form.code.trim().toUpperCase(),
      departmentId: Number(form.departmentId),
      regulation: form.regulation === "Not configured" ? "" : form.regulation,
    }),
    search: (item) => `${item.name} ${item.code} ${item.departmentName} ${item.regulation || ""}`,
  },
  semesters: {
    label: "Semesters",
    load: timetableApi.getSemesters,
    create: timetableApi.createSemester,
    update: timetableApi.updateSemester,
    remove: timetableApi.deleteSemester,
    fields: [
      { name: "semesterNumber", label: "Semester number", required: true, type: "number", min: 1 },
      { name: "programId", label: "Program", required: true, options: "programs" },
    ],
    columns: [
      ["semesterNumber", "Semester"],
      ["programName", "Program"],
    ],
    payload: (form) => ({
      semesterNumber: Number(form.semesterNumber),
      programId: Number(form.programId),
    }),
    search: (item) => `semester ${item.semesterNumber} ${item.programName}`,
  },
  sections: {
    label: "Sections",
    load: timetableApi.getSections,
    create: timetableApi.createSection,
    update: timetableApi.updateSection,
    remove: timetableApi.deleteSection,
    fields: [
      { name: "name", label: "Section name", required: true },
      { name: "semesterId", label: "Semester", required: true, options: "semesters" },
      { name: "studentCount", label: "Student count", type: "number", min: 0 },
    ],
    columns: [
      ["name", "Section"],
      ["semesterNumber", "Semester"],
      ["studentCount", "Students"],
    ],
    payload: (form) => ({
      name: form.name.trim(),
      semesterId: Number(form.semesterId),
      studentCount: Number(form.studentCount || 0),
    }),
    search: (item) => `${item.name} semester ${item.semesterNumber} ${item.studentCount}`,
  },
  subjects: {
    label: "Subjects",
    load: timetableApi.getSubjects,
    create: timetableApi.createSubject,
    update: timetableApi.updateSubject,
    remove: timetableApi.deleteSubject,
    fields: [
      { name: "name", label: "Subject name", required: true },
      { name: "code", label: "Subject code", required: true },
      { name: "departmentId", label: "Department", required: true, options: "departments" },
      { name: "weeklyHours", label: "Weekly hours", type: "number", min: 1, required: true },
      {
        name: "subjectType",
        label: "Subject type",
        required: true,
        values: ["THEORY", "PRACTICAL_LAB", "TUTORIAL"],
      },
      { name: "sessionDurationPeriods", label: "Session duration (periods)", type: "number", min: 1, required: true },
      { name: "requiredEquipment", label: "Required room equipment (comma-separated)" },
      { name: "credits", label: "Credits", type: "number", min: 1 },
    ],
    columns: [
      ["code", "Code"],
      ["name", "Subject"],
      ["subjectType", "Type"],
      ["weeklyHours", "Hours/week"],
    ],
    payload: (form) => ({
      name: form.name.trim(),
      code: form.code.trim().toUpperCase(),
      departmentId: Number(form.departmentId),
      weeklyHours: Number(form.weeklyHours),
      subjectType: form.subjectType || "THEORY",
      sessionDurationPeriods: Number(form.sessionDurationPeriods || 1),
      requiredEquipment: String(form.requiredEquipment || "")
        .split(",")
        .map((item) => item.trim())
        .filter(Boolean),
      credits: form.credits ? Number(form.credits) : null,
    }),
    search: (item) => `${item.name} ${item.code} ${item.subjectType} ${item.departmentName}`,
  },
  curriculum: {
    label: "Curriculum",
    load: timetableApi.getSectionSubjects,
    create: timetableApi.createSectionSubject,
    remove: timetableApi.deleteSectionSubject,
    fields: [
      { name: "sectionId", label: "Section", required: true, options: "sections" },
      { name: "subjectId", label: "Subject", required: true, options: "subjects" },
      { name: "weeklyPeriods", label: "Periods per week", type: "number", min: 1, required: true },
    ],
    columns: [
      ["subjectCode", "Subject"],
      ["subjectName", "Name"],
      ["sectionName", "Section"],
      ["semesterNumber", "Semester"],
      ["weeklyPeriods", "Periods/week"],
    ],
    payload: (form) => ({
      sectionId: Number(form.sectionId),
      subjectId: Number(form.subjectId),
      weeklyPeriods: Number(form.weeklyPeriods),
    }),
    search: (item) => `${item.subjectCode} ${item.subjectName} ${item.sectionName} ${item.semesterNumber}`,
  },
};

const relations = ["departments", "programs", "semesters", "sections", "subjects"];
const emptyRelations = { departments: [], programs: [], semesters: [], sections: [], subjects: [] };

function singularLabel(label) {
  return label === "Curriculum" ? "Curriculum assignment" : label.slice(0, -1);
}

function apiErrorMessage(error) {
  const data = error.response?.data;
  if (typeof data?.message === "string") return data.message;
  if (typeof data?.error === "string") return data.error;
  if (data && typeof data === "object") {
    const messages = Object.values(data).filter((value) => typeof value === "string");
    if (messages.length) return messages.join(" ");
  }
  return error.message || "The request failed. Please try again.";
}

function labelForOption(option, relation) {
  if (relation === "departments") return `${option.name} (${option.code})`;
  if (relation === "programs") return `${option.name} (${option.code})`;
  if (relation === "semesters") return `Semester ${option.semesterNumber} - ${option.programName}`;
  if (relation === "sections") return `${option.name} - Semester ${option.semesterNumber}`;
  return `${option.name} (${option.code})`;
}

export default function AcademicDataManager({ initialModule = "departments", onChanged }) {
  const [activeModule, setActiveModule] = useState(initialModule);
  const [records, setRecords] = useState([]);
  const [relationsData, setRelationsData] = useState(emptyRelations);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [search, setSearch] = useState("");
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState({});
  const [formError, setFormError] = useState("");

  const loadData = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const [current, ...relationResults] = await Promise.all([
        modules[activeModule].load(),
        ...relations.map((relation) => modules[relation].load()),
      ]);
      setRecords(current.data);
      setRelationsData(Object.fromEntries(
        relations.map((relation, index) => [relation, relationResults[index].data]),
      ));
    } catch (requestError) {
      setError(apiErrorMessage(requestError));
    } finally {
      setLoading(false);
    }
  }, [activeModule]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const config = modules[activeModule];
  const visibleRecords = useMemo(() => records.filter((record) =>
    config.search(record).toLowerCase().includes(search.trim().toLowerCase()),
  ), [config, records, search]);

  const beginCreate = () => {
    setEditing(null);
    setForm({ subjectType: "THEORY", sessionDurationPeriods: 1, studentCount: 0 });
    setFormError("");
  };

  const beginEdit = (record) => {
    setEditing(record.id);
    setForm({
      ...record,
      departmentId: record.departmentId ?? "",
      programId: record.programId ?? "",
      semesterId: record.semesterId ?? "",
      subjectType: record.subjectType || "THEORY",
      regulation: record.regulation || "Not configured",
      sessionDurationPeriods: record.sessionDurationPeriods ?? 1,
      requiredEquipment: (record.requiredEquipment || []).join(", "),
      studentCount: record.studentCount ?? 0,
    });
    setFormError("");
  };

  const save = async (event) => {
    event.preventDefault();
    setFormError("");
    setSaving(true);
    try {
      const payload = config.payload(form);
      if (editing) await config.update(editing, payload);
      else await config.create(payload);
      setForm({});
      setEditing(null);
      await loadData();
      onChanged?.();
    } catch (requestError) {
      setFormError(apiErrorMessage(requestError));
    } finally {
      setSaving(false);
    }
  };

  const remove = async (record) => {
    if (!window.confirm(`Delete this ${singularLabel(config.label).toLowerCase()}? Records linked to it cannot be deleted.`)) return;
    setError("");
    try {
      await config.remove(record.id);
      if (editing === record.id) {
        setEditing(null);
        setForm({});
      }
      await loadData();
      onChanged?.();
    } catch (requestError) {
      setError(apiErrorMessage(requestError));
    }
  };

  return (
    <div className="space-y-4">
      <p className="text-sm text-secondary">
        Changes are saved to the project database through the existing Spring Boot APIs.
      </p>

      <div className="flex flex-wrap gap-2 border-b border-outline-variant pb-3">
        {Object.entries(modules).map(([key, item]) => (
          <button
            key={key}
            type="button"
            onClick={() => {
              setActiveModule(key);
              setSearch("");
              setForm({});
              setEditing(null);
            }}
            className={`rounded-lg px-3 py-2 text-sm font-semibold ${
              activeModule === key
                ? "bg-primary text-on-primary"
                : "bg-surface-container text-secondary hover:bg-surface-container-high"
            }`}
          >
            {item.label}
          </button>
        ))}
      </div>

      <div className="flex flex-wrap items-center justify-between gap-3">
        <input
          value={search}
          onChange={(event) => setSearch(event.target.value)}
          placeholder={`Search ${config.label.toLowerCase()}...`}
          className="h-10 min-w-48 flex-1 rounded-lg border border-outline-variant bg-surface-container-lowest px-3 text-sm text-on-surface outline-none focus:border-primary"
        />
        <button
          type="button"
          onClick={beginCreate}
          className="rounded-lg bg-primary px-4 py-2 text-sm font-semibold text-on-primary hover:bg-primary-container"
        >
          Add {singularLabel(config.label)}
        </button>
      </div>

      {error && <p role="alert" className="rounded-lg bg-red-50 p-3 text-sm text-red-800">{error}</p>}

      {form && Object.keys(form).length > 0 && (
        <form onSubmit={save} className="grid grid-cols-1 gap-3 rounded-xl border border-outline-variant bg-surface-container-low p-4 sm:grid-cols-2">
          <h3 className="sm:col-span-2 text-base font-bold text-on-surface">
            {editing ? `Edit ${singularLabel(config.label)}` : `New ${singularLabel(config.label)}`}
          </h3>
          {config.fields.map((field) => (
            <label key={field.name} className="space-y-1 text-sm font-medium text-secondary">
              <span>{field.label}</span>
              {field.options ? (
                <select
                  required={field.required}
                  value={form[field.name] ?? ""}
                  onChange={(event) => setForm((current) => ({ ...current, [field.name]: event.target.value }))}
                  className="h-10 w-full rounded-lg border border-outline-variant bg-surface-container-lowest px-3 text-on-surface"
                >
                  <option value="">Select {field.label.toLowerCase()}</option>
                  {(relationsData[field.options] || []).map((option) => (
                    <option key={option.id} value={option.id}>{labelForOption(option, field.options)}</option>
                  ))}
                </select>
              ) : field.values ? (
                <select
                  required={field.required}
                  value={form[field.name] ?? ""}
                  onChange={(event) => setForm((current) => ({ ...current, [field.name]: event.target.value }))}
                  className="h-10 w-full rounded-lg border border-outline-variant bg-surface-container-lowest px-3 text-on-surface"
                >
                  {field.values.map((value) => <option key={value} value={value}>{value.replaceAll("_", " ")}</option>)}
                </select>
              ) : (
                <input
                  required={field.required}
                  type={field.type || "text"}
                  min={field.min}
                  value={form[field.name] ?? ""}
                  onChange={(event) => setForm((current) => ({ ...current, [field.name]: event.target.value }))}
                  className="h-10 w-full rounded-lg border border-outline-variant bg-surface-container-lowest px-3 text-on-surface"
                />
              )}
            </label>
          ))}
          {formError && <p role="alert" className="sm:col-span-2 text-sm text-red-700">{formError}</p>}
          <div className="sm:col-span-2 flex justify-end gap-2">
            <button type="button" onClick={() => { setForm({}); setEditing(null); }} className="rounded-lg border border-outline-variant px-4 py-2 text-sm">
              Cancel
            </button>
            <button disabled={saving} className="rounded-lg bg-primary px-4 py-2 text-sm font-semibold text-on-primary disabled:opacity-60">
              {saving ? "Saving..." : editing ? "Save changes" : "Create"}
            </button>
          </div>
        </form>
      )}

      <div className="max-h-[42vh] overflow-auto rounded-xl border border-outline-variant">
        {loading ? (
          <p className="p-6 text-center text-sm text-secondary">Loading {config.label.toLowerCase()}…</p>
        ) : (
          <table className="w-full text-left text-sm">
            <thead className="sticky top-0 bg-surface-container text-secondary">
              <tr>
                {config.columns.map(([, title]) => <th key={title} className="px-3 py-2">{title}</th>)}
                <th className="px-3 py-2 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-outline-variant">
              {visibleRecords.map((record) => (
                <tr key={record.id} className="hover:bg-surface-container-low">
                  {config.columns.map(([key]) => <td key={key} className="px-3 py-2">{record[key] ?? "—"}</td>)}
                  <td className="space-x-2 px-3 py-2 text-right">
                        {config.update && (
                          <button type="button" onClick={() => beginEdit(record)} className="font-semibold text-primary hover:underline">Edit</button>
                        )}
                    <button type="button" onClick={() => remove(record)} className="font-semibold text-red-700 hover:underline">Delete</button>
                  </td>
                </tr>
              ))}
              {visibleRecords.length === 0 && (
                <tr><td colSpan={config.columns.length + 1} className="px-3 py-8 text-center text-secondary">
                  {search ? "No records match your search." : `No ${config.label.toLowerCase()} have been added yet.`}
                </td></tr>
              )}
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}
