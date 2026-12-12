import { useCallback, useEffect, useMemo, useState } from 'react';
import { timetableApi } from '../../services/timetableApi';

const days = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];
const workloadOptions = ['All Workload Status', 'Normal Load (80-95%)', 'Near Max Load (>95%)', 'Low Load (<70%)'];

function Icon({ children, className = '', filled = false }) {
  return <span className={`material-symbols-outlined ${className}`} style={filled ? {fontVariationSettings: "'FILL' 1"} : undefined}>{children}</span>;
}

function apiErrorMessage(error) {
  const data = error.response?.data;
  if (typeof data?.message === 'string') return data.message;
  if (typeof data?.error === 'string') return data.error;
  if (data && typeof data === 'object') {
    const messages = Object.values(data).filter((value) => typeof value === 'string');
    if (messages.length) return messages.join(' ');
  }
  return error.message || 'The request failed. Please try again.';
}

function initials(name = '') {
  return name.split(/\s+/).filter(Boolean).slice(0, 2).map((part) => part[0]).join('').toUpperCase();
}

function statusFor(faculty) {
  if (faculty.status !== 'ACTIVE') return 'Inactive';
  return faculty.weeklyScheduledHours >= faculty.maxWeeklyHours ? 'Max Load' : 'Active';
}

function workloadPercent(faculty) {
  return faculty.maxWeeklyHours
    ? Math.min(100, Math.round((faculty.weeklyScheduledHours / faculty.maxWeeklyHours) * 100))
    : 0;
}

function Status({ value }) {
  const styles = {
    Active: 'border-emerald-300 bg-emerald-100 text-emerald-800',
    'Max Load': 'border-amber-300 bg-amber-100 text-amber-900',
    Inactive: 'border-slate-300 bg-slate-100 text-slate-700',
  };
  const dots = { Active: 'bg-emerald-600', 'Max Load': 'bg-amber-600', Inactive: 'bg-slate-400' };
  return <span className={`inline-flex items-center gap-1 rounded-full border px-2 py-0.5 text-[11px] font-semibold ${styles[value]}`}><span className={`h-1.5 w-1.5 rounded-full ${dots[value]}`}/>{value}</span>;
}

function StatCard({ label, value, suffix, icon, children }) {
  return <div className="flex items-center justify-between rounded-xl border border-outline-variant bg-surface-container-lowest p-3.5 shadow-sm">
    <div className="flex flex-col">
      <span className="text-label-sm uppercase tracking-wider text-secondary">{label}</span>
      <span className="mt-0.5 text-headline-md font-bold text-on-surface">{value} <span className="text-body-sm font-normal text-secondary">{suffix}</span></span>
      {children}
    </div>
    <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-surface-container text-primary"><Icon className="text-[22px]">{icon}</Icon></div>
  </div>;
}

function Field({ label, name, value, onChange, type = 'text', required = false, min, max, options }) {
  return <label className="grid gap-1 text-sm font-medium text-secondary">
    <span>{label}</span>
    {options ? (
      <select name={name} value={value ?? ''} onChange={onChange} required={required} className="h-10 rounded-lg border border-outline-variant bg-surface-container-lowest px-3 text-on-surface">
        <option value="">Select {label.toLowerCase()}</option>
        {options.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
      </select>
    ) : (
      <input name={name} value={value ?? ''} onChange={onChange} type={type} required={required} min={min} max={max} className="h-10 rounded-lg border border-outline-variant bg-surface-container-lowest px-3 text-on-surface"/>
    )}
  </label>;
}

function Dialog({ title, children, onClose, wide = false }) {
  return <div className="fixed inset-0 z-[80] flex items-center justify-center bg-slate-950/40 p-4" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose(); }}>
    <section role="dialog" aria-modal="true" aria-label={title} className={`max-h-[90vh] w-full overflow-y-auto rounded-xl border border-outline-variant bg-surface-container-lowest p-5 shadow-2xl ${wide ? 'max-w-2xl' : 'max-w-lg'}`}>
      <div className="mb-4 flex items-center justify-between gap-3"><h2 className="text-headline-md font-bold">{title}</h2><button type="button" onClick={onClose} className="rounded p-1 hover:bg-surface-container" aria-label="Close"><Icon>close</Icon></button></div>
      {children}
    </section>
  </div>;
}

function FacultyFormDialog({ faculty, departments, onClose, onSaved }) {
  const [form, setForm] = useState(() => faculty ? {
    name: faculty.name || '',
    employeeCode: faculty.employeeCode || '',
    email: faculty.email || '',
    departmentId: faculty.departmentId || '',
    phone: faculty.phone || '',
    designation: faculty.designation || '',
    qualification: faculty.qualification || '',
    specialization: faculty.specialization || '',
    employmentType: faculty.employmentType || 'FULL_TIME',
    joiningDate: faculty.joiningDate || '',
    maxWeeklyHours: faculty.maxWeeklyHours || 16,
    status: faculty.status || 'ACTIVE',
  } : {
    name: '', employeeCode: '', email: '', departmentId: '', phone: '',
    designation: '', qualification: '', specialization: '',
    employmentType: 'FULL_TIME', joiningDate: '', maxWeeklyHours: 16, status: 'ACTIVE',
  });
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const update = (event) => setForm((current) => ({ ...current, [event.target.name]: event.target.value }));

  const save = async (event) => {
    event.preventDefault();
    setSaving(true);
    setError('');
    const payload = {
      ...form,
      departmentId: Number(form.departmentId),
      maxWeeklyHours: Number(form.maxWeeklyHours),
      phone: form.phone.trim() || null,
      designation: form.designation.trim() || null,
      qualification: form.qualification.trim() || null,
      specialization: form.specialization.trim() || null,
      employmentType: form.employmentType.trim() || null,
      joiningDate: form.joiningDate || null,
    };
    try {
      if (faculty) await timetableApi.updateFaculty(faculty.id, payload);
      else await timetableApi.createFaculty(payload);
      await onSaved();
    } catch (requestError) {
      setError(apiErrorMessage(requestError));
    } finally {
      setSaving(false);
    }
  };

  return <Dialog title={faculty ? 'Edit Faculty Details' : 'Add Faculty'} onClose={onClose} wide>
    <form onSubmit={save} className="grid grid-cols-1 gap-3 sm:grid-cols-2">
      <Field label="Full name" name="name" value={form.name} onChange={update} required/>
      <Field label="Employee / faculty code" name="employeeCode" value={form.employeeCode} onChange={update} required/>
      <Field label="Email" name="email" type="email" value={form.email} onChange={update} required/>
      <Field label="Department" name="departmentId" value={form.departmentId} onChange={update} required options={departments.map((item) => ({ value: item.id, label: `${item.name} (${item.code})` }))}/>
      <Field label="Phone" name="phone" type="tel" value={form.phone} onChange={update}/>
      <Field label="Designation" name="designation" value={form.designation} onChange={update}/>
      <Field label="Qualification" name="qualification" value={form.qualification} onChange={update}/>
      <Field label="Specialization" name="specialization" value={form.specialization} onChange={update}/>
      <Field label="Employment type" name="employmentType" value={form.employmentType} onChange={update} options={[
        { value: 'FULL_TIME', label: 'Full time' },
        { value: 'PART_TIME', label: 'Part time' },
        { value: 'VISITING', label: 'Visiting' },
        { value: 'CONTRACT', label: 'Contract' },
      ]}/>
      <Field label="Joining date" name="joiningDate" type="date" value={form.joiningDate} onChange={update}/>
      <Field label="Maximum weekly hours" name="maxWeeklyHours" type="number" min="1" max="60" value={form.maxWeeklyHours} onChange={update} required/>
      <Field label="Status" name="status" value={form.status} onChange={update} options={[
        { value: 'ACTIVE', label: 'Active' }, { value: 'INACTIVE', label: 'Inactive' },
      ]}/>
      {error && <p role="alert" className="sm:col-span-2 rounded-lg bg-red-50 p-3 text-sm text-red-800">{error}</p>}
      <div className="sm:col-span-2 mt-2 flex justify-end gap-2">
        <button type="button" onClick={onClose} className="rounded-lg border border-outline-variant px-4 py-2 text-sm">Cancel</button>
        <button disabled={saving || departments.length === 0} className="rounded-lg bg-primary px-4 py-2 text-sm font-semibold text-on-primary disabled:opacity-60">{saving ? 'Saving…' : faculty ? 'Save changes' : 'Create faculty'}</button>
      </div>
    </form>
  </Dialog>;
}

function SubjectDialog({ faculty, subjects, assignments, sectionSubjects, teachingAssignments, onClose, onChanged }) {
  const facultyAssignments = assignments.filter((item) => item.facultyId === faculty.id);
  const facultyTeachingAssignments = teachingAssignments.filter((item) => item.facultyId === faculty.id);
  const assignedIds = new Set(facultyAssignments.map((item) => item.subjectId));
  const [subjectId, setSubjectId] = useState('');
  const [semesterId, setSemesterId] = useState('');
  const [sectionId, setSectionId] = useState('');
  const [sectionSubjectId, setSectionSubjectId] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const scopedSemesters = [...new Map(sectionSubjects.map((item) => [
    String(item.semesterId),
    { id: item.semesterId, number: item.semesterNumber },
  ])).values()];
  const scopedSections = [...new Map(sectionSubjects
    .filter((item) => String(item.semesterId) === semesterId)
    .map((item) => [String(item.sectionId), { id: item.sectionId, name: item.sectionName }])).values()];
  const scopedRequirements = sectionSubjects.filter((item) =>
    String(item.semesterId) === semesterId && String(item.sectionId) === sectionId);
  const assignedRequirementIds = new Set(facultyTeachingAssignments.map((item) => item.sectionSubjectId));

  useEffect(() => {
    if (!semesterId && scopedSemesters.length) setSemesterId(String(scopedSemesters[0].id));
  }, [semesterId, scopedSemesters]);

  useEffect(() => {
    if (!scopedSections.some((item) => String(item.id) === sectionId)) {
      setSectionId(String(scopedSections[0]?.id ?? ''));
    }
  }, [sectionId, scopedSections]);

  useEffect(() => {
    if (!scopedRequirements.some((item) => String(item.id) === sectionSubjectId)) {
      setSectionSubjectId('');
    }
  }, [sectionSubjectId, scopedRequirements]);

  const add = async (event) => {
    event.preventDefault();
    if (!subjectId) return;
    setBusy(true);
    setError('');
    try {
      await timetableApi.assignFacultySubject({ facultyId: faculty.id, subjectId: Number(subjectId) });
      setSubjectId('');
      await onChanged();
    } catch (requestError) {
      setError(apiErrorMessage(requestError));
    } finally {
      setBusy(false);
    }
  };

  const remove = async (assignment) => {
    if (!window.confirm(`Remove ${assignment.subjectCode} from ${faculty.name}'s subject expertise?`)) return;
    setBusy(true);
    setError('');
    try {
      await timetableApi.deleteFacultySubject(assignment.id);
      await onChanged();
    } catch (requestError) {
      setError(apiErrorMessage(requestError));
    } finally {
      setBusy(false);
    }
  };

  const addTeachingAssignment = async (event) => {
    event.preventDefault();
    if (!sectionSubjectId) return;
    setBusy(true);
    setError('');
    try {
      await timetableApi.assignFacultyTeachingRequirement({
        facultyId: faculty.id,
        sectionSubjectId: Number(sectionSubjectId),
      });
      setSectionSubjectId('');
      await onChanged();
    } catch (requestError) {
      setError(apiErrorMessage(requestError));
    } finally {
      setBusy(false);
    }
  };

  const removeTeachingAssignment = async (assignment) => {
    if (!window.confirm(`Remove ${assignment.subjectCode} from Semester ${assignment.semesterNumber}, Section ${assignment.sectionName}?`)) return;
    setBusy(true);
    setError('');
    try {
      await timetableApi.deleteFacultyTeachingAssignment(assignment.id);
      await onChanged();
    } catch (requestError) {
      setError(apiErrorMessage(requestError));
    } finally {
      setBusy(false);
    }
  };

  return <Dialog title={`Subject Expertise — ${faculty.name}`} onClose={onClose}>
    <p className="mb-3 text-sm text-secondary">Specific teaching assignments take precedence for a section-subject requirement. Global subject expertise remains the fallback when no scoped assignment exists.</p>
    <h3 className="mb-2 text-sm font-bold">Semester and section teaching assignments</h3>
    <div className="mb-3 space-y-2">
      {facultyTeachingAssignments.map((assignment) => <div key={assignment.id} className="flex items-center justify-between gap-3 rounded-lg border border-outline-variant p-3">
        <span className="text-sm font-medium">Semester {assignment.semesterNumber} · Section {assignment.sectionName} · {assignment.subjectCode} — {assignment.subjectName}</span>
        <button type="button" disabled={busy} onClick={() => removeTeachingAssignment(assignment)} className="text-sm font-semibold text-red-700 hover:underline">Remove</button>
      </div>)}
      {facultyTeachingAssignments.length === 0 && <p className="rounded-lg border border-dashed border-outline-variant p-3 text-sm text-secondary">No section-specific teaching assignments yet.</p>}
    </div>
    <form onSubmit={addTeachingAssignment} className="mb-5 grid gap-2 sm:grid-cols-3">
      <select value={semesterId} onChange={(event) => { setSemesterId(event.target.value); setSectionId(''); }} className="h-10 min-w-0 rounded-lg border border-outline-variant bg-surface-container-lowest px-3 text-sm" required>
        <option value="">Choose semester</option>
        {scopedSemesters.map((item) => <option key={item.id} value={item.id}>Semester {item.number}</option>)}
      </select>
      <select value={sectionId} onChange={(event) => { setSectionId(event.target.value); setSectionSubjectId(''); }} className="h-10 min-w-0 rounded-lg border border-outline-variant bg-surface-container-lowest px-3 text-sm" required>
        <option value="">Choose section</option>
        {scopedSections.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}
      </select>
      <select value={sectionSubjectId} onChange={(event) => setSectionSubjectId(event.target.value)} className="h-10 min-w-0 rounded-lg border border-outline-variant bg-surface-container-lowest px-3 text-sm sm:col-span-2" required>
        <option value="">Choose a section subject</option>
        {scopedRequirements.filter((item) => !assignedRequirementIds.has(item.id)).map((item) => (
          <option key={item.id} value={item.id}>{item.subjectCode} — {item.subjectName} · {item.weeklyPeriods} periods/week</option>
        ))}
      </select>
      <button disabled={busy || !sectionSubjectId} className="rounded-lg bg-primary px-4 py-2 text-sm font-semibold text-on-primary disabled:opacity-60 sm:col-span-1">{busy ? 'Saving…' : 'Assign to section'}</button>
    </form>
    <h3 className="mb-2 text-sm font-bold">Global subject expertise (fallback)</h3>
    <div className="mb-4 space-y-2">
      {facultyAssignments.map((assignment) => <div key={assignment.id} className="flex items-center justify-between gap-3 rounded-lg border border-outline-variant p-3">
        <span className="text-sm font-medium">{assignment.subjectCode} — {assignment.subjectName}</span>
        <button type="button" disabled={busy} onClick={() => remove(assignment)} className="text-sm font-semibold text-red-700 hover:underline">Remove</button>
      </div>)}
      {facultyAssignments.length === 0 && <p className="rounded-lg border border-dashed border-outline-variant p-4 text-sm text-secondary">No subject expertise is assigned yet.</p>}
    </div>
    <form onSubmit={add} className="flex flex-col gap-2 sm:flex-row">
      <select value={subjectId} onChange={(event) => setSubjectId(event.target.value)} className="h-10 min-w-0 flex-1 rounded-lg border border-outline-variant bg-surface-container-lowest px-3 text-sm" required>
        <option value="">Choose a subject to assign</option>
        {subjects.filter((subject) => !assignedIds.has(subject.id)).map((subject) => <option key={subject.id} value={subject.id}>{subject.code} — {subject.name}</option>)}
      </select>
      <button disabled={busy || !subjectId} className="rounded-lg bg-primary px-4 py-2 text-sm font-semibold text-on-primary disabled:opacity-60">{busy ? 'Saving…' : 'Assign subject'}</button>
    </form>
    {error && <p role="alert" className="mt-3 text-sm text-red-700">{error}</p>}
  </Dialog>;
}

function AvailabilityDialog({ faculty, onClose, onChanged }) {
  const [records, setRecords] = useState([]);
  const [form, setForm] = useState({ dayOfWeek: 'MONDAY', startTime: '09:00', endTime: '10:00', availabilityType: 'UNAVAILABLE', note: '' });
  const [editingId, setEditingId] = useState(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const response = await timetableApi.getFacultyAvailability(faculty.id);
      setRecords(response.data);
    } catch (requestError) {
      setError(apiErrorMessage(requestError));
    } finally {
      setLoading(false);
    }
  }, [faculty.id]);
  useEffect(() => { load(); }, [load]);

  const resetForm = () => {
    setEditingId(null);
    setForm({ dayOfWeek: 'MONDAY', startTime: '09:00', endTime: '10:00', availabilityType: 'UNAVAILABLE', note: '' });
  };
  const edit = (record) => {
    setEditingId(record.id);
    setForm({
      dayOfWeek: record.dayOfWeek,
      startTime: record.startTime.slice(0, 5),
      endTime: record.endTime.slice(0, 5),
      availabilityType: record.availabilityType,
      note: record.note || '',
    });
  };
  const save = async (event) => {
    event.preventDefault();
    setBusy(true);
    setError('');
    try {
      const payload = { ...form, note: form.note.trim() || null };
      if (editingId) await timetableApi.updateFacultyAvailability(editingId, payload);
      else await timetableApi.createFacultyAvailability(faculty.id, payload);
      resetForm();
      await load();
      await onChanged();
    } catch (requestError) {
      setError(apiErrorMessage(requestError));
    } finally {
      setBusy(false);
    }
  };
  const remove = async (record) => {
    if (!window.confirm(`Delete the ${record.dayOfWeek} availability window?`)) return;
    setBusy(true);
    setError('');
    try {
      await timetableApi.deleteFacultyAvailability(record.id);
      await load();
      await onChanged();
    } catch (requestError) {
      setError(apiErrorMessage(requestError));
    } finally {
      setBusy(false);
    }
  };

  return <Dialog title={`Manage Availability — ${faculty.name}`} onClose={onClose} wide>
    <p className="mb-3 text-sm text-secondary">Availability windows are respected by timetable generation. If a faculty member has any “Available” windows, lessons must fit within them; “Unavailable” windows are always blocked.</p>
    {error && <p role="alert" className="mb-3 rounded-lg bg-red-50 p-3 text-sm text-red-800">{error}</p>}
    {loading ? <p className="py-5 text-center text-sm text-secondary">Loading availability…</p> : (
      <div className="mb-4 space-y-2">
        {records.map((record) => <div key={record.id} className="flex flex-wrap items-center justify-between gap-2 rounded-lg border border-outline-variant p-3">
          <div className="text-sm"><span className="font-semibold">{record.dayOfWeek}</span> · {record.startTime.slice(0, 5)}–{record.endTime.slice(0, 5)} · {record.availabilityType === 'AVAILABLE' ? 'Available' : 'Unavailable'}{record.note && <span className="text-secondary"> · {record.note}</span>}</div>
          <div className="flex gap-3"><button type="button" disabled={busy} onClick={() => edit(record)} className="text-sm font-semibold text-primary">Edit</button><button type="button" disabled={busy} onClick={() => remove(record)} className="text-sm font-semibold text-red-700">Delete</button></div>
        </div>)}
        {records.length === 0 && <p className="rounded-lg border border-dashed border-outline-variant p-4 text-sm text-secondary">No availability preferences have been saved.</p>}
      </div>
    )}
    <form onSubmit={save} className="grid grid-cols-1 gap-3 rounded-lg bg-surface-container-low p-3 sm:grid-cols-2">
      <Field label="Day" name="dayOfWeek" value={form.dayOfWeek} onChange={(event) => setForm((current) => ({ ...current, dayOfWeek: event.target.value }))} options={days.map((day) => ({ value: day, label: day[0] + day.slice(1).toLowerCase() }))}/>
      <Field label="Type" name="availabilityType" value={form.availabilityType} onChange={(event) => setForm((current) => ({ ...current, availabilityType: event.target.value }))} options={[
        { value: 'AVAILABLE', label: 'Available window' }, { value: 'UNAVAILABLE', label: 'Unavailable window' },
      ]}/>
      <Field label="Start time" name="startTime" type="time" value={form.startTime} onChange={(event) => setForm((current) => ({ ...current, startTime: event.target.value }))} required/>
      <Field label="End time" name="endTime" type="time" value={form.endTime} onChange={(event) => setForm((current) => ({ ...current, endTime: event.target.value }))} required/>
      <label className="grid gap-1 text-sm font-medium text-secondary sm:col-span-2"><span>Note (optional)</span><input value={form.note} onChange={(event) => setForm((current) => ({ ...current, note: event.target.value }))} maxLength="200" className="h-10 rounded-lg border border-outline-variant bg-surface-container-lowest px-3"/></label>
      <div className="sm:col-span-2 flex justify-end gap-2">
        {editingId && <button type="button" onClick={resetForm} className="rounded-lg border border-outline-variant px-3 py-2 text-sm">Cancel edit</button>}
        <button disabled={busy || loading} className="rounded-lg bg-primary px-4 py-2 text-sm font-semibold text-on-primary disabled:opacity-60">{busy ? 'Saving…' : editingId ? 'Update window' : 'Add window'}</button>
      </div>
    </form>
  </Dialog>;
}

function FacultyScheduleDialog({ faculty, onClose }) {
  const [entries, setEntries] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  useEffect(() => {
    let active = true;
    timetableApi.getFacultyTimetable(faculty.id)
      .then((response) => { if (active) setEntries(response.data); })
      .catch((requestError) => { if (active) setError(apiErrorMessage(requestError)); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [faculty.id]);
  return <Dialog title={`Latest Timetable — ${faculty.name}`} onClose={onClose} wide>
    {error && <p role="alert" className="mb-3 rounded-lg bg-red-50 p-3 text-sm text-red-800">{error}</p>}
    {loading ? <p className="py-6 text-center text-sm text-secondary">Loading timetable entries…</p> : entries.length ? (
      <div className="overflow-x-auto">
        <table className="w-full text-left text-sm"><thead><tr className="border-b border-outline-variant text-secondary"><th className="p-2">Day / Time</th><th className="p-2">Subject</th><th className="p-2">Section</th><th className="p-2">Room</th></tr></thead>
          <tbody>{entries.map((entry) => <tr key={entry.id} className="border-b border-outline-variant"><td className="p-2">{entry.dayOfWeek} · {entry.startTime}–{entry.endTime}</td><td className="p-2">{entry.subjectName}</td><td className="p-2">{entry.sectionName}</td><td className="p-2">{entry.roomName}</td></tr>)}</tbody>
        </table>
      </div>
    ) : <p className="rounded-lg border border-dashed border-outline-variant p-5 text-center text-sm text-secondary">No entries are present in the latest saved timetable for this faculty member.</p>}
  </Dialog>;
}

function exportCsv(records, departments, assignments) {
  const columns = ['employeeCode', 'name', 'email', 'phone', 'designation', 'department', 'qualification', 'specialization', 'employmentType', 'joiningDate', 'maxWeeklyHours', 'weeklyScheduledHours', 'status', 'subjects'];
  const quote = (value) => `"${String(value ?? '').replaceAll('"', '""')}"`;
  const lines = [
    columns.join(','),
    ...records.map((faculty) => {
      const department = departments.find((item) => item.id === faculty.departmentId);
      const subjects = assignments.filter((item) => item.facultyId === faculty.id).map((item) => item.subjectCode).join('; ');
      const row = {
        ...faculty,
        department: department ? `${department.name} (${department.code})` : faculty.departmentName,
        weeklyScheduledHours: faculty.weeklyScheduledHours.toFixed(2),
        subjects,
      };
      return columns.map((column) => quote(row[column])).join(',');
    }),
  ];
  const blob = new Blob([lines.join('\r\n')], { type: 'text/csv;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = 'faculty-directory.csv';
  link.click();
  setTimeout(() => URL.revokeObjectURL(url), 0);
}

export default function FacultyManagement() {
  const [faculty, setFaculty] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [subjects, setSubjects] = useState([]);
  const [assignments, setAssignments] = useState([]);
  const [sectionSubjects, setSectionSubjects] = useState([]);
  const [teachingAssignments, setTeachingAssignments] = useState([]);
  const [availability, setAvailability] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [search, setSearch] = useState('');
  const [departmentId, setDepartmentId] = useState('');
  const [designation, setDesignation] = useState('');
  const [workload, setWorkload] = useState('All Workload Status');
  const [selectedId, setSelectedId] = useState(null);
  const [page, setPage] = useState(1);
  const [editor, setEditor] = useState(undefined);
  const [subjectsFor, setSubjectsFor] = useState(null);
  const [availabilityFor, setAvailabilityFor] = useState(null);
  const [scheduleFor, setScheduleFor] = useState(null);
  const pageSize = 5;

  const loadData = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [facultyResult, departmentResult, subjectResult, assignmentResult, availabilityResult, requirementResult, teachingAssignmentResult] = await Promise.all([
        timetableApi.getFaculty(),
        timetableApi.getDepartments(),
        timetableApi.getSubjects(),
        timetableApi.getFacultySubjectAssignments(),
        timetableApi.getAllFacultyAvailability(),
        timetableApi.getSectionSubjects(),
        timetableApi.getFacultyTeachingAssignments(),
      ]);
      setFaculty(facultyResult.data);
      setDepartments(departmentResult.data);
      setSubjects(subjectResult.data);
      setAssignments(assignmentResult.data);
      setAvailability(availabilityResult.data);
      setSectionSubjects(requirementResult.data);
      setTeachingAssignments(teachingAssignmentResult.data);
    } catch (requestError) {
      setError(apiErrorMessage(requestError));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { loadData(); }, [loadData]);
  useEffect(() => {
    if (faculty.length && !faculty.some((item) => item.id === selectedId)) setSelectedId(faculty[0].id);
  }, [faculty, selectedId]);
  const designations = useMemo(() => [...new Set(faculty.map((item) => item.designation).filter(Boolean))].sort(), [faculty]);
  const filtered = useMemo(() => faculty.filter((item) => {
    const department = departments.find((entry) => entry.id === item.departmentId);
    const query = search.trim().toLowerCase();
    const matchesSearch = !query || [item.name, item.employeeCode, item.email, item.departmentName, department?.code, item.designation]
      .some((value) => value?.toLowerCase().includes(query));
    const matchesDepartment = !departmentId || String(item.departmentId) === departmentId;
    const matchesDesignation = !designation || item.designation === designation;
    const percent = workloadPercent(item);
    const matchesWorkload = workload === 'All Workload Status'
      || (workload === 'Normal Load (80-95%)' && percent >= 80 && percent <= 95)
      || (workload === 'Near Max Load (>95%)' && percent > 95)
      || (workload === 'Low Load (<70%)' && percent < 70);
    return matchesSearch && matchesDepartment && matchesDesignation && matchesWorkload;
  }), [faculty, departments, search, departmentId, designation, workload]);

  const pages = Math.max(1, Math.ceil(filtered.length / pageSize));
  const visible = filtered.slice((page - 1) * pageSize, page * pageSize);
  useEffect(() => {
    if (page > pages) setPage(pages);
  }, [page, pages]);
  const selected = faculty.find((item) => item.id === selectedId) || null;
  const activeCount = faculty.filter((item) => item.status === 'ACTIVE').length;
  const averageHours = faculty.length
    ? (faculty.reduce((total, item) => total + Number(item.weeklyScheduledHours || 0), 0) / faculty.length).toFixed(1)
    : '0.0';
  const facultyWithAvailability = new Set(availability.map((item) => item.facultyId)).size;

  const reset = () => { setSearch(''); setDepartmentId(''); setDesignation(''); setWorkload('All Workload Status'); setPage(1); };
  const changed = async () => { await loadData(); setNotice('Faculty records refreshed from the database.'); };
  const deleteFaculty = async (record) => {
    if (!window.confirm(`Delete ${record.name}? Existing timetable, subject, or availability references must be removed first.`)) return;
    setError('');
    try {
      await timetableApi.deleteFaculty(record.id);
      setNotice(`${record.name} deleted.`);
      await loadData();
    } catch (requestError) {
      setError(apiErrorMessage(requestError));
    }
  };
  const updateStatus = async (record, status) => {
    setError('');
    try {
      await timetableApi.updateFacultyStatus(record.id, status);
      await loadData();
      setNotice(`${record.name} set to ${status.toLowerCase()}.`);
    } catch (requestError) {
      setError(apiErrorMessage(requestError));
    }
  };

  return <div className="flex h-full min-h-screen flex-col bg-background font-body-md text-on-surface">
    <header className="sticky top-0 z-30 flex min-h-16 items-center justify-between gap-4 border-b border-outline-variant bg-surface-container-lowest px-6 py-3 shadow-sm">
      <div className="flex items-center gap-4 xl:gap-6">
        <div className="hidden items-center gap-2 md:flex"><h1 className="text-headline-sm font-bold">Academic Schedule Matrix</h1><span className="text-outline-variant">|</span><span className="text-label-md font-medium text-secondary">Faculty Directory</span></div>
        <span className="hidden items-center gap-1.5 rounded-full border border-outline-variant bg-surface-container px-3 py-1 text-label-md font-semibold text-primary lg:inline-flex"><Icon className="text-[16px]">database</Icon>Live database records</span>
      </div>
      <div className="flex items-center gap-2">
        <button type="button" onClick={() => exportCsv(faculty, departments, assignments)} disabled={!faculty.length} className="hidden items-center gap-1.5 rounded-lg border border-outline-variant bg-surface-container-lowest px-3 py-1.5 text-label-md font-semibold shadow-sm hover:bg-surface-container disabled:opacity-50 md:inline-flex"><Icon className="text-[18px]">file_download</Icon>Export Faculty List</button>
        <button type="button" onClick={() => setEditor(false)} className="inline-flex items-center gap-1.5 rounded-lg bg-primary-container px-3.5 py-1.5 text-label-md font-medium text-on-primary shadow-sm hover:bg-primary"><Icon className="text-[18px]">add</Icon>+ Add Faculty</button>
        <button type="button" onClick={loadData} disabled={loading} className="rounded-lg p-2 text-on-surface-variant hover:bg-surface-container disabled:opacity-50" title="Refresh faculty data"><Icon>refresh</Icon></button>
        <div className="flex h-8 w-8 items-center justify-center rounded-full border border-outline-variant bg-secondary-fixed text-label-md font-bold text-on-secondary-fixed">AD</div>
      </div>
    </header>

    <main className="flex flex-1 flex-col gap-4 overflow-y-auto px-6 py-4">
      {notice && <div role="status" className="flex items-center justify-between rounded-lg border border-emerald-200 bg-emerald-50 px-3 py-2 text-sm text-emerald-800"><span>{notice}</span><button type="button" onClick={() => setNotice('')} aria-label="Dismiss message"><Icon className="text-[18px]">close</Icon></button></div>}
      {error && <div role="alert" className="flex items-center justify-between gap-3 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-800"><span>{error}</span><button type="button" onClick={() => setError('')} aria-label="Dismiss error"><Icon className="text-[18px]">close</Icon></button></div>}

      <section className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard label="Total Faculty" value={faculty.length} suffix="records" icon="groups"><span className="mt-1 flex items-center gap-0.5 text-label-sm text-primary"><Icon className="text-[14px]">apartment</Icon>{departments.length} departments</span></StatCard>
        <StatCard label="Active Faculty" value={activeCount} suffix={`/ ${faculty.length}`} icon="how_to_reg"><span className="mt-1 flex items-center gap-1 text-label-sm text-secondary"><span className="h-2 w-2 rounded-full bg-emerald-500"/>From saved faculty status</span></StatCard>
        <StatCard label="Average Scheduled Load" value={averageHours} suffix="hrs/week" icon="timelapse"><span className="mt-1 flex items-center gap-1 text-label-sm text-primary"><Icon className="text-[14px]">schedule</Icon>Most recently saved timetable</span></StatCard>
        <StatCard label="Availability Records" value={`${facultyWithAvailability}/${faculty.length}`} suffix="faculty" icon="event_note"><div className="mt-2 h-1.5 w-28 overflow-hidden rounded-full bg-surface-container"><div className="h-1.5 rounded-full bg-primary-container" style={{width: faculty.length ? `${Math.round((facultyWithAvailability / faculty.length) * 100)}%` : '0%'}}/></div></StatCard>
      </section>

      <section className="flex flex-col items-center justify-between gap-3 rounded-xl border border-outline-variant bg-surface-container-lowest p-3 shadow-sm md:flex-row">
        <div className="relative w-full md:w-96"><Icon className="absolute left-3 top-2.5 text-[18px] text-on-surface-variant">search</Icon><input value={search} onChange={(event) => {setSearch(event.target.value); setPage(1);}} className="w-full rounded-lg border border-outline-variant bg-surface-bright py-1.5 pl-9 pr-3 text-body-sm outline-none focus:border-primary-container focus:ring-1 focus:ring-primary-container" placeholder="Search name, code, email, or department..."/></div>
        <div className="flex w-full flex-wrap items-center gap-2.5 md:w-auto">
          <select value={departmentId} onChange={(event) => {setDepartmentId(event.target.value);setPage(1);}} className="rounded-lg border border-outline-variant bg-surface-bright px-2.5 py-1.5 text-body-sm"><option value="">All Departments</option>{departments.map((item) => <option key={item.id} value={item.id}>{item.name} ({item.code})</option>)}</select>
          <select value={designation} onChange={(event) => {setDesignation(event.target.value);setPage(1);}} className="rounded-lg border border-outline-variant bg-surface-bright px-2.5 py-1.5 text-body-sm"><option value="">All Designations</option>{designations.map((item) => <option key={item}>{item}</option>)}</select>
          <select value={workload} onChange={(event) => {setWorkload(event.target.value);setPage(1);}} className="rounded-lg border border-outline-variant bg-surface-bright px-2.5 py-1.5 text-body-sm">{workloadOptions.map((item) => <option key={item}>{item}</option>)}</select>
          <button type="button" onClick={reset} className="flex items-center gap-1 rounded-lg px-2.5 py-1.5 text-label-sm text-secondary hover:bg-surface-container"><Icon className="text-[16px]">restart_alt</Icon>Reset</button>
        </div>
      </section>

      <section className="grid flex-1 grid-cols-1 items-start gap-4 lg:grid-cols-12">
        <div className="flex flex-col overflow-hidden rounded-xl border border-outline-variant bg-surface-container-lowest shadow-sm lg:col-span-8">
          <div className="flex items-center justify-between border-b border-outline-variant bg-surface-bright px-4 py-3"><div className="flex items-center gap-2"><span className="text-label-lg font-bold">Faculty Directory</span><span className="rounded-full bg-secondary-container px-2 py-0.5 text-label-sm text-on-secondary-container">{filtered.length} faculty</span></div><span className="hidden items-center gap-1 text-label-sm text-secondary sm:flex"><span className="h-2 w-2 rounded-full bg-primary-container"/>Select a row to view its profile</span></div>
          {loading && faculty.length === 0 ? <p className="px-4 py-12 text-center text-sm text-secondary">Loading faculty records from the database…</p> : (
            <div className="overflow-x-auto">
              <table className="w-full min-w-[900px] border-collapse text-left"><thead><tr className="border-b border-outline-variant bg-surface-container-low text-label-sm uppercase tracking-wider text-secondary"><th className="px-4 py-2.5">Faculty &amp; ID</th><th className="px-3 py-2.5">Designation</th><th className="px-3 py-2.5">Subject Expertise</th><th className="px-3 py-2.5">Scheduled Load</th><th className="px-3 py-2.5">Status</th><th className="px-4 py-2.5 text-right">Actions</th></tr></thead>
                <tbody className="divide-y divide-outline-variant text-body-sm">
                  {visible.map((person) => {
                    const rowSelected = person.id === selectedId;
                    const department = departments.find((item) => item.id === person.departmentId);
                    const expertise = assignments.filter((item) => item.facultyId === person.id);
                    const status = statusFor(person);
                    const percent = workloadPercent(person);
                    return <tr key={person.id} onClick={() => setSelectedId(person.id)} className={`cursor-pointer transition-colors hover:bg-surface-container ${rowSelected ? 'border-l-4 border-primary bg-surface-container-high/60' : ''}`}>
                      <td className="px-4 py-3"><div className="flex items-center gap-3"><div className={`flex h-9 w-9 items-center justify-center rounded-full text-label-md font-bold ${rowSelected ? 'bg-primary-container text-on-primary' : 'bg-surface-container text-primary'}`}>{initials(person.name)}</div><div><span className="flex items-center gap-1 text-label-lg font-semibold">{person.name}</span><span className="text-label-sm text-secondary">{person.employeeCode} · {department?.code || person.departmentName}</span></div></div></td>
                      <td className="px-3 py-3"><span className="font-medium">{person.designation || '—'}</span><div className="text-[11px] text-secondary">{person.employmentType?.replaceAll('_', ' ') || 'Employment type not set'}</div></td>
                      <td className="px-3 py-3">{expertise.length ? <div className="flex max-w-[200px] flex-wrap gap-1">{expertise.map((item) => <span key={item.id} className="rounded border border-indigo-200 bg-indigo-50 px-2 py-0.5 text-[11px] font-medium text-primary-container">{item.subjectCode}</span>)}</div> : <span className="text-[12px] italic text-secondary">No subjects mapped</span>}</td>
                      <td className="px-3 py-3"><div className="flex w-28 flex-col gap-1"><div className="flex justify-between text-label-sm"><span className="font-semibold">{Number(person.weeklyScheduledHours || 0).toFixed(1)} / {person.maxWeeklyHours} hrs</span><span className="font-bold text-primary">{percent}%</span></div><div className="h-1.5 overflow-hidden rounded-full bg-surface-variant"><div className={`h-1.5 rounded-full ${status === 'Max Load' ? 'bg-error' : 'bg-primary-container'}`} style={{width: `${percent}%`}}/></div></div></td>
                      <td className="px-3 py-3"><Status value={status}/></td>
                      <td className="px-4 py-3 text-right"><div className="inline-flex items-center gap-1">
                        <button type="button" onClick={(event) => {event.stopPropagation();setSelectedId(person.id);setScheduleFor(person);}} className="rounded p-1 text-primary hover:bg-surface-container" title="View timetable"><Icon className="text-[18px]">table_chart</Icon></button>
                        <button type="button" onClick={(event) => {event.stopPropagation();setEditor(person);}} className="rounded p-1 text-secondary hover:bg-surface-container" title="Edit faculty"><Icon className="text-[18px]">edit</Icon></button>
                        <button type="button" onClick={(event) => {event.stopPropagation();setAvailabilityFor(person);}} className="rounded p-1 text-secondary hover:bg-surface-container" title="Manage availability"><Icon className="text-[18px]">event_available</Icon></button>
                        <button type="button" onClick={(event) => {event.stopPropagation();deleteFaculty(person);}} className="rounded p-1 text-red-700 hover:bg-red-50" title="Delete faculty"><Icon className="text-[18px]">delete</Icon></button>
                      </div></td>
                    </tr>;
                  })}
                  {!visible.length && <tr><td colSpan="6" className="px-4 py-12 text-center text-secondary">{loading ? 'Refreshing faculty records…' : 'No faculty matched the current filters.'}</td></tr>}
                </tbody></table>
            </div>
          )}
          <div className="flex items-center justify-between border-t border-outline-variant bg-surface-bright px-4 py-2.5 text-body-sm text-secondary"><span>Showing {filtered.length ? (page - 1) * pageSize + 1 : 0} to {Math.min(page * pageSize, filtered.length)} of {filtered.length} faculty</span><div className="flex items-center gap-1"><button type="button" disabled={page === 1} onClick={() => setPage((current) => Math.max(1, current - 1))} className="rounded border border-outline-variant px-2 py-1 disabled:opacity-40">Prev</button>{Array.from({length: pages}, (_, index) => index + 1).map((number) => <button type="button" key={number} onClick={() => setPage(number)} className={`rounded px-2.5 py-1 ${page === number ? 'bg-primary-container font-bold text-on-primary' : 'hover:bg-surface-container'}`}>{number}</button>)}<button type="button" disabled={page === pages} onClick={() => setPage((current) => Math.min(pages, current + 1))} className="rounded border border-outline-variant px-2 py-1 disabled:opacity-40">Next</button></div></div>
        </div>
        <FacultyDetails
          faculty={selected}
          department={departments.find((item) => item.id === selected?.departmentId)}
          assignments={assignments.filter((item) => item.facultyId === selected?.id)}
          availability={availability.filter((item) => item.facultyId === selected?.id)}
          onEdit={() => selected && setEditor(selected)}
          onSchedule={() => selected && setScheduleFor(selected)}
          onSubjects={() => selected && setSubjectsFor(selected)}
          onAvailability={() => selected && setAvailabilityFor(selected)}
          onStatusChange={(status) => selected && updateStatus(selected, status)}
        />
      </section>
    </main>

    {editor !== undefined && <FacultyFormDialog faculty={editor || null} departments={departments} onClose={() => setEditor(undefined)} onSaved={async () => { setEditor(undefined); setNotice(editor ? 'Faculty details updated.' : 'Faculty member created.'); await loadData(); }}/>}
    {subjectsFor && <SubjectDialog faculty={subjectsFor} subjects={subjects} assignments={assignments} sectionSubjects={sectionSubjects} teachingAssignments={teachingAssignments} onClose={() => setSubjectsFor(null)} onChanged={loadData}/>}
    {availabilityFor && <AvailabilityDialog faculty={availabilityFor} onClose={() => setAvailabilityFor(null)} onChanged={loadData}/>}
    {scheduleFor && <FacultyScheduleDialog faculty={scheduleFor} onClose={() => setScheduleFor(null)}/>}
  </div>;
}

function FacultyDetails({ faculty, department, assignments, availability, onEdit, onSchedule, onSubjects, onAvailability, onStatusChange }) {
  if (!faculty) return <div className="rounded-xl border border-outline-variant bg-surface-container-lowest p-6 text-sm text-secondary shadow-sm lg:col-span-4">Select a faculty record to see details.</div>;
  const status = statusFor(faculty);
  const percent = workloadPercent(faculty);
  return <div className="flex flex-col rounded-xl border border-outline-variant bg-surface-container-lowest shadow-sm lg:col-span-4">
    <div className="flex items-center justify-between border-b border-outline-variant bg-surface-bright p-4"><div className="flex items-center gap-2"><Icon className="text-primary text-[20px]">account_box</Icon><h2 className="text-label-lg font-bold">Faculty Profile Details</h2></div><Status value={status}/></div>
    <div className="flex flex-col gap-4 p-4">
      <div className="flex items-start gap-3.5 border-b border-outline-variant pb-3"><div className="flex h-12 w-12 flex-shrink-0 items-center justify-center rounded-xl bg-primary-container text-headline-sm font-bold text-on-primary shadow-sm">{initials(faculty.name)}</div><div><h3 className="text-headline-sm font-bold">{faculty.name}</h3><p className="text-body-sm text-secondary">{faculty.designation || 'Faculty'} · {department?.name || faculty.departmentName}</p><div className="mt-1 flex flex-wrap gap-2"><span className="rounded border border-outline-variant bg-surface-container px-2 py-0.5 text-[11px]">Code: {faculty.employeeCode}</span><span className="text-label-sm text-secondary">{faculty.employmentType?.replaceAll('_', ' ') || 'Employment type not set'}</span></div></div></div>
      <div className="grid grid-cols-1 gap-2 text-sm sm:grid-cols-2">
        <p><span className="text-secondary">Email:</span> {faculty.email}</p>
        <p><span className="text-secondary">Phone:</span> {faculty.phone || '—'}</p>
        <p><span className="text-secondary">Qualification:</span> {faculty.qualification || '—'}</p>
        <p><span className="text-secondary">Specialization:</span> {faculty.specialization || '—'}</p>
        <p><span className="text-secondary">Joining date:</span> {faculty.joiningDate || '—'}</p>
      </div>
      <div><div className="mb-1.5 flex items-center justify-between"><span className="text-label-md font-semibold">Latest Timetable Load</span><span className="text-label-md font-bold text-primary">{Number(faculty.weeklyScheduledHours || 0).toFixed(1)} / {faculty.maxWeeklyHours} hrs</span></div><div className="mb-2 h-2 overflow-hidden rounded-full bg-surface-container-high"><div className={`h-2 rounded-full ${percent >= 100 ? 'bg-error' : 'bg-primary-container'}`} style={{width: `${percent}%`}}/></div></div>
      <div className="flex flex-col gap-2 border-t border-outline-variant pt-2"><span className="flex items-center justify-between text-label-md font-semibold"><span>Subject Expertise</span><span className="text-label-sm text-primary">{assignments.length} subjects</span></span>{assignments.length ? <div className="flex flex-wrap gap-2">{assignments.map((item) => <span key={item.id} className="rounded border border-indigo-200 bg-indigo-50 px-2 py-1 text-xs font-medium text-primary-container">{item.subjectCode}: {item.subjectName}</span>)}</div> : <div className="rounded-lg border border-dashed border-outline-variant bg-surface-container-low p-3 text-body-sm text-secondary">No subject mappings. Add expertise to make this faculty eligible for timetable scheduling.</div>}</div>
      <div className="flex flex-col gap-2 border-t border-outline-variant pt-2"><span className="flex items-center gap-1 text-label-md font-semibold"><Icon className="text-[16px] text-secondary">event_note</Icon>Availability Preferences</span>{availability.length ? availability.map((item) => <div key={item.id} className="flex justify-between gap-2 rounded-lg border border-outline-variant bg-surface-bright p-2 text-label-sm"><span>{item.dayOfWeek} · {item.startTime.slice(0, 5)}–{item.endTime.slice(0, 5)}</span><span className={item.availabilityType === 'AVAILABLE' ? 'font-semibold text-emerald-700' : 'font-semibold text-red-700'}>{item.availabilityType.toLowerCase()}</span></div>) : <div className="rounded-lg border border-dashed border-outline-variant bg-surface-container-low p-3 text-body-sm text-secondary">No availability constraints saved. The scheduler treats the faculty member as available at all configured times.</div>}</div>
      <label className="flex items-center justify-between border-t border-outline-variant pt-3 text-sm"><span className="font-semibold">Faculty status</span><select value={faculty.status || 'ACTIVE'} onChange={(event) => onStatusChange(event.target.value)} className="rounded-lg border border-outline-variant bg-surface-bright px-2 py-1"><option value="ACTIVE">Active</option><option value="INACTIVE">Inactive</option></select></label>
      <div className="mt-1 flex flex-col gap-2 border-t border-outline-variant pt-2"><button type="button" onClick={onSchedule} className="flex w-full items-center justify-center gap-2 rounded-lg bg-primary-container px-3 py-2 text-label-md font-semibold text-on-primary shadow-sm hover:bg-primary"><Icon className="text-[18px]">table_chart</Icon>View Full Schedule</button><div className="grid grid-cols-3 gap-2"><button type="button" onClick={onEdit} className="flex items-center justify-center gap-1 rounded-lg border border-outline-variant px-2 py-1.5 text-label-sm hover:bg-surface-container"><Icon className="text-[16px]">edit</Icon>Edit Profile</button><button type="button" onClick={onSubjects} className="flex items-center justify-center gap-1 rounded-lg border border-outline-variant px-2 py-1.5 text-label-sm hover:bg-surface-container"><Icon className="text-[16px]">edit_calendar</Icon>Subjects</button><button type="button" onClick={onAvailability} className="flex items-center justify-center gap-1 rounded-lg border border-outline-variant px-2 py-1.5 text-label-sm hover:bg-surface-container"><Icon className="text-[16px]">event_available</Icon>Availability</button></div></div>
    </div>
  </div>;
}
