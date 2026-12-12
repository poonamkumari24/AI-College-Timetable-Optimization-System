import { useCallback, useEffect, useMemo, useState } from "react";
import { useSearchParams } from "react-router-dom";
import { timetableApi } from "../../services/timetableApi";

const DAY_ORDER = ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"];

function messageFrom(error) {
  return error?.response?.data?.message || error?.message || "The scheduling request failed.";
}

function periodLabel(slot) {
  return `${slot.startTime} – ${slot.endTime}`;
}

function SectionCard({ title, children, className = "" }) {
  return (
    <section className={`rounded-xl border border-outline-variant bg-surface-container-lowest shadow-sm ${className}`}>
      <div className="border-b border-outline-variant px-4 py-3">
        <h2 className="text-sm font-bold text-on-surface">{title}</h2>
      </div>
      {children}
    </section>
  );
}

function PlacementDialog({ value, faculty, rooms, slots, onClose, onSubmit, saving }) {
  const [facultyId, setFacultyId] = useState(value.assignment?.facultyId ?? faculty[0]?.id ?? "");
  const [roomId, setRoomId] = useState(value.assignment?.roomId ?? rooms[0]?.id ?? "");
  const [timeSlotId, setTimeSlotId] = useState(value.timeSlotId ?? value.assignment?.timeSlotId ?? slots[0]?.id ?? "");
  const requirement = value.requirement || value.assignment;

  return (
    <div className="fixed inset-0 z-[120] flex items-center justify-center bg-slate-950/40 p-4 backdrop-blur-sm">
      <form
        className="w-full max-w-lg rounded-xl border border-outline-variant bg-surface-container-lowest p-5 shadow-2xl"
        onSubmit={(event) => {
          event.preventDefault();
          onSubmit({ facultyId: Number(facultyId), roomId: Number(roomId), timeSlotId: Number(timeSlotId) });
        }}
      >
        <div className="mb-4 flex items-start justify-between gap-4">
          <div>
            <h2 className="text-lg font-bold text-on-surface">{value.assignment ? "Move class" : "Place class"}</h2>
            <p className="mt-1 text-sm text-on-surface-variant">
              {requirement?.subjectCode} · {requirement?.subjectName} · Section {requirement?.sectionName}
            </p>
          </div>
          <button type="button" onClick={onClose} className="rounded-md px-2 py-1 text-on-surface-variant hover:bg-surface-container">
            Close
          </button>
        </div>
        <div className="grid gap-3">
          <label className="grid gap-1 text-sm font-semibold">
            Faculty
            <select required value={facultyId} onChange={(event) => setFacultyId(event.target.value)} className="rounded-md border border-outline-variant bg-surface-container-low px-3 py-2 font-normal">
              {faculty.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}
            </select>
          </label>
          {!faculty.length && <p className="text-xs text-amber-800">No active faculty are assigned to teach this subject.</p>}
          <label className="grid gap-1 text-sm font-semibold">
            Room
            <select required value={roomId} onChange={(event) => setRoomId(event.target.value)} className="rounded-md border border-outline-variant bg-surface-container-low px-3 py-2 font-normal">
              {rooms.map((item) => <option key={item.id} value={item.id}>{item.name}{item.capacity ? ` · ${item.capacity} seats` : ""}</option>)}
            </select>
          </label>
          <label className="grid gap-1 text-sm font-semibold">
            Start time
            <select required value={timeSlotId} onChange={(event) => setTimeSlotId(event.target.value)} className="rounded-md border border-outline-variant bg-surface-container-low px-3 py-2 font-normal">
              {slots.map((item) => <option key={item.id} value={item.id}>{item.dayOfWeek} · {periodLabel(item)}</option>)}
            </select>
          </label>
        </div>
        <div className="mt-5 flex justify-end gap-2">
          <button type="button" onClick={onClose} className="rounded-md border border-outline-variant px-3 py-2 text-sm">Cancel</button>
          <button disabled={saving || !faculty.length || !rooms.length || !slots.length} className="rounded-md bg-primary px-4 py-2 text-sm font-semibold text-on-primary disabled:opacity-50">
            {saving ? "Saving…" : "Save placement"}
          </button>
        </div>
      </form>
    </div>
  );
}

export default function SchedulingPage({ onNotify = () => {} }) {
  const [searchParams] = useSearchParams();
  const requestedDraftId = searchParams.get("draftId");
  const [departments, setDepartments] = useState([]);
  const [programs, setPrograms] = useState([]);
  const [semesters, setSemesters] = useState([]);
  const [sections, setSections] = useState([]);
  const [faculty, setFaculty] = useState([]);
  const [facultySubjects, setFacultySubjects] = useState([]);
  const [facultyTeachingAssignments, setFacultyTeachingAssignments] = useState([]);
  const [rooms, setRooms] = useState([]);
  const [timeSlots, setTimeSlots] = useState([]);
  const [workingDays, setWorkingDays] = useState([]);
  const [slotForm, setSlotForm] = useState({
    periodNumber: "1",
    startTime: "",
    endTime: "",
    days: [],
  });
  const [drafts, setDrafts] = useState([]);
  const [selectedDepartmentId, setSelectedDepartmentId] = useState("");
  const [selectedProgramId, setSelectedProgramId] = useState("");
  const [selectedSemesterId, setSelectedSemesterId] = useState("");
  const [selectedSectionIds, setSelectedSectionIds] = useState([]);
  const [selectedDraftId, setSelectedDraftId] = useState("");
  const [draftName, setDraftName] = useState("");
  const [academicYear, setAcademicYear] = useState(String(new Date().getFullYear()));
  const [showCreateDraft, setShowCreateDraft] = useState(false);
  const [assignments, setAssignments] = useState([]);
  const [unassigned, setUnassigned] = useState([]);
  const [summary, setSummary] = useState(null);
  const [runs, setRuns] = useState([]);
  const [logs, setLogs] = useState([]);
  const [selectedSectionFilter, setSelectedSectionFilter] = useState("all");
  const [search, setSearch] = useState("");
  const [dialog, setDialog] = useState(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState("");
  const [error, setError] = useState("");
  const [readiness, setReadiness] = useState(null);
  const [generationStage, setGenerationStage] = useState("");
  const [softPreferenceWeight, setSoftPreferenceWeight] = useState(null);
  const [draggedAssignmentId, setDraggedAssignmentId] = useState("");

  const filteredSections = useMemo(
    () => sections.filter((section) => String(section.semesterId) === String(selectedSemesterId)),
    [sections, selectedSemesterId],
  );
  const filteredPrograms = useMemo(
    () => programs.filter((program) => String(program.departmentId) === String(selectedDepartmentId)),
    [programs, selectedDepartmentId],
  );
  const filteredSemesters = useMemo(
    () => semesters.filter((semester) => String(semester.programId) === String(selectedProgramId)),
    [semesters, selectedProgramId],
  );
  const selectedDraft = drafts.find((draft) => String(draft.id) === String(selectedDraftId));
  const activeFaculty = useMemo(
    () => faculty.filter((item) => !item.status || item.status === "ACTIVE"),
    [faculty],
  );
  const activeRooms = useMemo(
    () => rooms.filter((item) => !item.status || item.status === "ACTIVE"),
    [rooms],
  );
  const eligibleDialogFaculty = useMemo(() => {
    if (!dialog?.requirement?.subjectId) return activeFaculty;
    const scoped = facultyTeachingAssignments.filter((item) =>
      item.sectionSubjectId === dialog.requirement.requirementId);
    const eligibleIds = new Set(scoped.length
      ? scoped.map((item) => item.facultyId)
      : facultySubjects
        .filter((item) => item.subjectId === dialog.requirement.subjectId)
        .map((item) => item.facultyId));
    return activeFaculty.filter((item) => eligibleIds.has(item.id));
  }, [activeFaculty, dialog, facultySubjects, facultyTeachingAssignments]);
  const orderedSlots = useMemo(
    () => [...timeSlots].sort((a, b) => DAY_ORDER.indexOf(a.dayOfWeek?.toUpperCase()) - DAY_ORDER.indexOf(b.dayOfWeek?.toUpperCase())
      || a.periodNumber - b.periodNumber),
    [timeSlots],
  );
  const days = useMemo(() => {
    const configuredDays = workingDays.length ? workingDays : orderedSlots.map((slot) => slot.dayOfWeek);
    return [...new Set(configuredDays.map((day) => day.toUpperCase()))]
      .sort((a, b) => DAY_ORDER.indexOf(a) - DAY_ORDER.indexOf(b));
  }, [orderedSlots, workingDays]);
  const visibleAssignments = useMemo(() => assignments.filter((item) => {
    const sectionMatches = selectedSectionFilter === "all" || String(item.sectionId) === selectedSectionFilter;
    const query = search.trim().toLowerCase();
    const searchMatches = !query || [item.subjectName, item.subjectCode, item.sectionName, item.facultyName, item.roomName]
      .some((value) => value?.toLowerCase().includes(query));
    return sectionMatches && searchMatches;
  }), [assignments, selectedSectionFilter, search]);

  const loadWorkspace = useCallback(async (draftId) => {
    if (!draftId) {
      setAssignments([]);
      setUnassigned([]);
      setSummary(null);
      setRuns([]);
      setLogs([]);
      return;
    }
    const [assignmentResponse, unassignedResponse, summaryResponse, runResponse] = await Promise.all([
      timetableApi.getDraftAssignments(draftId),
      timetableApi.getUnassignedRequirements(draftId),
      timetableApi.getScheduleSummary(draftId),
      timetableApi.getScheduleRuns(draftId),
    ]);
    setAssignments(assignmentResponse.data);
    setUnassigned(unassignedResponse.data);
    setSummary(summaryResponse.data);
    setRuns(runResponse.data);
    if (runResponse.data.length) {
      const logResponse = await timetableApi.getScheduleRunLogs(runResponse.data[0].id);
      setLogs(logResponse.data);
    } else {
      setLogs([]);
    }
  }, []);

  const loadDrafts = useCallback(async (semesterId, preferredDraftId = "") => {
    if (!semesterId) {
      setDrafts([]);
      setSelectedDraftId("");
      return;
    }
    const response = await timetableApi.getScheduleDrafts({ semesterId });
    setDrafts(response.data);
    setSelectedDraftId((current) => {
      if (preferredDraftId
          && response.data.some((draft) => String(draft.id) === String(preferredDraftId))) {
        return String(preferredDraftId);
      }
      if (requestedDraftId && response.data.some((draft) => String(draft.id) === requestedDraftId)) {
        return requestedDraftId;
      }
      return response.data.some((draft) => String(draft.id) === String(current))
        ? current
        : response.data[0]?.id ? String(response.data[0].id) : "";
    });
  }, [requestedDraftId]);

  useEffect(() => {
    let active = true;
    const load = async () => {
      setLoading(true);
      setError("");
      try {
        const [departmentResponse, programResponse, semesterResponse, sectionResponse, facultyResponse, roomResponse, slotResponse, constraintsResponse, facultySubjectResponse, facultyTeachingResponse] = await Promise.all([
          timetableApi.getDepartments(),
          timetableApi.getPrograms(),
          timetableApi.getSemesters(),
          timetableApi.getSections(),
          timetableApi.getFaculty(),
          timetableApi.getRooms(),
          timetableApi.getTimeSlots(),
          timetableApi.getSchedulingConstraints(),
          timetableApi.getFacultySubjectAssignments(),
          timetableApi.getFacultyTeachingAssignments(),
        ]);
        if (!active) return;
        setDepartments(departmentResponse.data);
        setPrograms(programResponse.data);
        setSemesters(semesterResponse.data);
        setSections(sectionResponse.data);
        setFaculty(facultyResponse.data);
        setFacultySubjects(facultySubjectResponse.data);
        setFacultyTeachingAssignments(facultyTeachingResponse.data);
        setRooms(roomResponse.data);
        setTimeSlots(slotResponse.data);
        const configuredDays = (constraintsResponse.data.workingDays || [])
          .map((day) => String(day).toUpperCase())
          .sort((a, b) => DAY_ORDER.indexOf(a) - DAY_ORDER.indexOf(b));
        const latestPeriod = Math.max(0, ...slotResponse.data.map((slot) => Number(slot.periodNumber) || 0));
        const latestSlot = slotResponse.data.find((slot) => Number(slot.periodNumber) === latestPeriod);
        setWorkingDays(configuredDays);
        setSlotForm((current) => ({
          ...current,
          periodNumber: String(latestPeriod + 1),
          startTime: (latestSlot?.endTime || constraintsResponse.data.workingStart || "").slice(0, 5),
          endTime: "",
          days: configuredDays,
        }));
        setSoftPreferenceWeight(constraintsResponse.data.softPreferenceWeight);
        const requestedDraftResponse = requestedDraftId
          ? await timetableApi.getScheduleDraft(requestedDraftId)
          : null;
        const initialSemesterId = String(
          requestedDraftResponse?.data.semesterId || semesterResponse.data[0]?.id || "",
        );
        const initialSemester = semesterResponse.data.find(
          (item) => String(item.id) === initialSemesterId,
        );
        const initialProgram = programResponse.data.find(
          (item) => String(item.id) === String(initialSemester?.programId),
        );
        setSelectedDepartmentId((current) => current || String(initialProgram?.departmentId || ""));
        setSelectedProgramId((current) => current || String(initialSemester?.programId || ""));
        setSelectedSemesterId((current) => current || initialSemesterId);
      } catch (requestError) {
        if (active) setError(messageFrom(requestError));
      } finally {
        if (active) setLoading(false);
      }
    };
    load();
    return () => { active = false; };
  }, [requestedDraftId]);

  useEffect(() => {
    if (!selectedSemesterId) return;
    const availableIds = filteredSections.map((section) => String(section.id));
    setSelectedSectionIds((current) => current.filter((id) => availableIds.includes(String(id))).length
      ? current.filter((id) => availableIds.includes(String(id)))
      : availableIds);
    setError("");
    loadDrafts(selectedSemesterId).catch((requestError) => setError(messageFrom(requestError)));
  }, [selectedSemesterId, filteredSections, loadDrafts]);

  useEffect(() => {
    setSelectedSectionFilter("all");
  }, [selectedDraftId]);

  useEffect(() => {
    let active = true;
    if (!selectedDraftId) {
      loadWorkspace("");
      return () => { active = false; };
    }
    setLoading(true);
    loadWorkspace(selectedDraftId)
      .catch((requestError) => { if (active) setError(messageFrom(requestError)); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [selectedDraftId, loadWorkspace]);

  const reload = async (draftId = selectedDraftId) => {
    setError("");
    try {
      await loadDrafts(selectedSemesterId, String(draftId || ""));
      if (draftId) await loadWorkspace(draftId);
    } catch (requestError) {
      setError(messageFrom(requestError));
      throw requestError;
    }
  };

  const createDraft = async (event) => {
    event.preventDefault();
    setBusy("create");
    setError("");
    try {
      const response = await timetableApi.createScheduleDraft({
        semesterId: Number(selectedSemesterId),
        academicYear: academicYear.trim(),
        sectionIds: selectedSectionIds.map(Number),
        name: draftName.trim() || `${academicYear} schedule`,
      });
      setSelectedDraftId(String(response.data.id));
      setShowCreateDraft(false);
      setDraftName("");
      await loadDrafts(selectedSemesterId, String(response.data.id));
      onNotify("Draft created. It is separate from published timetables.");
    } catch (requestError) {
      setError(messageFrom(requestError));
    } finally {
      setBusy("");
    }
  };

  const generateTimetable = async () => {
    if (!selectedSemesterId || !selectedSectionIds.length) {
      setError("Select an academic term and at least one section before generating.");
      return;
    }
    setBusy("generate");
    setError("");
    setReadiness(null);
    try {
      setGenerationStage("Checking readiness and preparing the draft");
      const generationResponse = await timetableApi.generateSchedule({
        semesterId: Number(selectedSemesterId),
        academicYear: academicYear.trim(),
        sectionIds: selectedSectionIds.map(Number),
        name: draftName.trim() || `${academicYear} schedule`,
      });
      const { readiness: readinessResult, draft, run: initialRun } = generationResponse.data;
      setReadiness(readinessResult);
      if (!readinessResult.ready) {
        onNotify("Generation blocked: resolve the readiness issues shown before running the solver.");
        return;
      }

      const draftId = String(draft.id);
      setSelectedDraftId(draftId);
      setShowCreateDraft(false);
      setDraftName("");

      setGenerationStage("Running OR-Tools CP-SAT optimization");
      let run = initialRun;
      const statusDeadline = Date.now() + 150000;
      while (run.status === "RUNNING") {
        if (Date.now() >= statusDeadline) {
          throw new Error("Generation is still running after 150 seconds. Check the saved run status before retrying.");
        }
        await new Promise((resolve) => window.setTimeout(resolve, 1200));
        const runResponse = await timetableApi.getScheduleRuns(draftId);
        const latestRun = runResponse.data.find((item) => String(item.id) === String(run.id));
        if (!latestRun) throw new Error("The generation run could not be found while polling its status.");
        run = latestRun;
        setRuns(runResponse.data);
      }

      setGenerationStage("Loading saved assignments and diagnostics");
      await Promise.all([loadDrafts(selectedSemesterId, draftId), loadWorkspace(draftId)]);
      if (run.status !== "COMPLETED") {
        onNotify(run.failureDetails || "Timetable generation failed; inspect the saved run diagnostics.");
      } else if (run.unplacedRequirements > 0) {
        onNotify(
          `Partial timetable generated: ${run.placedRequirements} placed and ${run.unplacedRequirements} unassigned. Review the diagnostics.`,
        );
      } else {
        onNotify(
          `${run.solverStatus === "OPTIMAL" ? "Optimal" : "Feasible"} timetable generated with ${run.placedRequirements} sessions.`,
        );
      }
    } catch (requestError) {
      setError(messageFrom(requestError));
    } finally {
      setBusy("");
      setGenerationStage("");
    }
  };

  const showPlacementDialog = (item, timeSlotId = null, assignment = null) => {
    const requirement = assignment
      ? {
        requirementId: assignment.requirementId,
        unitIndex: assignment.unitIndex,
        sectionName: assignment.sectionName,
        subjectCode: assignment.subjectCode,
        subjectName: assignment.subjectName,
        subjectId: assignment.subjectId,
      }
      : item;
    setDialog({ requirement, assignment, timeSlotId });
  };

  const savePlacement = async ({ facultyId, roomId, timeSlotId }) => {
    if (!dialog || !selectedDraftId) return;
    const payload = {
      requirementId: dialog.requirement.requirementId,
      unitIndex: dialog.requirement.unitIndex,
      facultyId,
      roomId,
      timeSlotId,
      locked: false,
    };
    setBusy("placement");
    setError("");
    try {
      if (dialog.assignment) {
        await timetableApi.updateDraftAssignment(selectedDraftId, dialog.assignment.id, payload);
      } else {
        await timetableApi.createDraftAssignment(selectedDraftId, payload);
      }
      setDialog(null);
      await reload();
    } catch (requestError) {
      setError(messageFrom(requestError));
    } finally {
      setBusy("");
    }
  };

  const runOptimization = async () => {
    if (!selectedDraftId) return;
    if (assignments.length && !window.confirm(
      "Optimization replaces the current unlocked placements. The change is recorded and can be undone. Continue?",
    )) return;
    setBusy("optimize");
    setError("");
    try {
      const response = await timetableApi.optimizeScheduleDraft(selectedDraftId);
      await reload();
      onNotify(response.data.status === "COMPLETED"
        ? `Optimization finished with ${response.data.placedRequirements} placements.`
        : response.data.failureDetails || "Optimization could not produce a feasible schedule.");
    } catch (requestError) {
      setError(messageFrom(requestError));
    } finally {
      setBusy("");
    }
  };

  const validate = async () => {
    setBusy("validate");
    setError("");
    try {
      const response = await timetableApi.validateScheduleDraft(selectedDraftId);
      await reload();
      onNotify(response.data.valid
        ? "Draft is complete and has no hard conflicts."
        : `Validation found ${response.data.unassignedRequirements} unassigned units and ${response.data.hardConflictCount} hard conflicts.`);
    } catch (requestError) {
      setError(messageFrom(requestError));
    } finally {
      setBusy("");
    }
  };

  const publish = async () => {
    setBusy("publish");
    setError("");
    try {
      const response = await timetableApi.publishScheduleDraft(selectedDraftId);
      await reload();
      onNotify(`Published timetable ${response.data.committedTimetableId}.`);
    } catch (requestError) {
      setError(messageFrom(requestError));
    } finally {
      setBusy("");
    }
  };

  const undo = async () => {
    setBusy("undo");
    setError("");
    try {
      await timetableApi.undoScheduleDraft(selectedDraftId);
      await reload();
    } catch (requestError) {
      setError(messageFrom(requestError));
    } finally {
      setBusy("");
    }
  };

  const reset = async () => {
    if (!window.confirm("Remove every placement from this draft? You can undo this reset.")) return;
    setBusy("reset");
    setError("");
    try {
      await timetableApi.resetScheduleDraft(selectedDraftId);
      await reload();
    } catch (requestError) {
      setError(messageFrom(requestError));
    } finally {
      setBusy("");
    }
  };

  const exportCsv = async () => {
    setBusy("export");
    try {
      const response = await timetableApi.exportScheduleDraft(selectedDraftId);
      const url = URL.createObjectURL(response.data);
      const anchor = document.createElement("a");
      anchor.href = url;
      anchor.download = `schedule-draft-${selectedDraftId}.csv`;
      anchor.click();
      URL.revokeObjectURL(url);
    } catch (requestError) {
      setError(messageFrom(requestError));
    } finally {
      setBusy("");
    }
  };

  const toggleSection = (sectionId) => {
    setReadiness(null);
    setSelectedSectionIds((current) => current.includes(String(sectionId))
      ? current.filter((id) => id !== String(sectionId))
      : [...current, String(sectionId)]);
  };

  const toggleAllSections = () => {
    setReadiness(null);
    setSelectedSectionIds((current) => (
      filteredSections.length > 0
      && filteredSections.every((section) => current.includes(String(section.id)))
        ? []
        : filteredSections.map((section) => String(section.id))
    ));
  };

  const selectDepartment = (departmentId) => {
    const nextProgram = programs.find(
      (program) => String(program.departmentId) === String(departmentId),
    );
    const nextSemester = semesters.find(
      (semester) => String(semester.programId) === String(nextProgram?.id),
    );
    setSelectedDepartmentId(departmentId);
    setSelectedProgramId(String(nextProgram?.id || ""));
    setSelectedSemesterId(String(nextSemester?.id || ""));
    setSelectedSectionIds([]);
    setReadiness(null);
  };

  const selectProgram = (programId) => {
    const nextSemester = semesters.find(
      (semester) => String(semester.programId) === String(programId),
    );
    setSelectedProgramId(programId);
    setSelectedSemesterId(String(nextSemester?.id || ""));
    setSelectedSectionIds([]);
    setReadiness(null);
  };

  const handleDrop = (event, slot) => {
    event.preventDefault();
    const assignmentId = event.dataTransfer.getData("assignmentId") || draggedAssignmentId;
    if (assignmentId) {
      const assignment = assignments.find((item) => String(item.id) === String(assignmentId));
      if (assignment) showPlacementDialog(assignment, slot.id, assignment);
      return;
    }
    const queueIndex = event.dataTransfer.getData("queueIndex");
    if (queueIndex !== "") {
      const item = unassigned[Number(queueIndex)];
      if (item) showPlacementDialog({
        ...item,
        requirementId: item.requirementId,
      }, slot.id);
    }
  };

  const addWeeklyPeriod = async (event) => {
    event.preventDefault();
    const periodNumber = Number(slotForm.periodNumber);
    const startTime = slotForm.startTime;
    const endTime = slotForm.endTime;
    if (!Number.isInteger(periodNumber) || periodNumber < 1) {
      setError("Period number must be a positive whole number.");
      return;
    }
    if (!startTime || !endTime || startTime >= endTime) {
      setError("The period end time must be later than its start time.");
      return;
    }
    if (!slotForm.days.length) {
      setError("Choose at least one working day for this period.");
      return;
    }
    const daysToCreate = slotForm.days.filter((day) => !timeSlots.some((slot) =>
      slot.dayOfWeek?.toUpperCase() === day && Number(slot.periodNumber) === periodNumber));
    if (!daysToCreate.length) {
      setError(`Period ${periodNumber} is already configured for every selected day.`);
      return;
    }

    setBusy("slots");
    setError("");
    const createdDays = [];
    let creatingDay = "";
    try {
      try {
        for (const day of daysToCreate) {
          creatingDay = day;
          await timetableApi.createTimeSlot({ dayOfWeek: day, periodNumber, startTime, endTime });
          createdDays.push(day);
        }
      } catch (requestError) {
        const refreshErrors = [];
        try {
          const response = await timetableApi.getTimeSlots();
          setTimeSlots(response.data);
        } catch (reloadError) {
          refreshErrors.push(`Time slot refresh failed: ${messageFrom(reloadError)}`);
        }
        if (selectedDraftId) {
          try {
            await loadWorkspace(selectedDraftId);
          } catch (reloadError) {
            refreshErrors.push(`Draft refresh failed: ${messageFrom(reloadError)}`);
          }
        }
        const partialProgress = createdDays.length
          ? `Created for ${createdDays.join(", ")}. Could not create it for ${creatingDay}. `
          : "";
        setError([`${partialProgress}${messageFrom(requestError)}`, ...refreshErrors].filter(Boolean).join(" "));
        return;
      }
      const response = await timetableApi.getTimeSlots();
      setTimeSlots(response.data);
      const latestPeriodSlot = response.data.find((slot) =>
        Number(slot.periodNumber) === Math.max(...response.data.map((item) => Number(item.periodNumber) || 0)));
      setSlotForm((current) => ({
        ...current,
        periodNumber: String(Math.max(periodNumber, ...response.data.map((slot) => Number(slot.periodNumber) || 0)) + 1),
        startTime: (latestPeriodSlot?.endTime || current.endTime).slice(0, 5),
        endTime: "",
      }));
      if (selectedDraftId) await loadWorkspace(selectedDraftId);
      onNotify(`Added period ${periodNumber} for ${createdDays.length} working day(s).`);
    } catch (refreshError) {
      setError(`Period ${periodNumber} was created for ${createdDays.join(", ")}, but refreshing the schedule failed: ${messageFrom(refreshError)}`);
    } finally {
      setBusy("");
    }
  };

  const hasDraft = Boolean(selectedDraftId && selectedDraft);
  const canEdit = hasDraft && !["COMMITTED", "DISCARDED"].includes(selectedDraft.status);

  return (
    <main className="flex-1 overflow-y-auto bg-background p-4 text-on-surface sm:p-6">
      <div className="mx-auto flex max-w-[1600px] flex-col gap-4">
        <header className="flex flex-col justify-between gap-4 xl:flex-row xl:items-end">
          <div>
            <p className="text-xs font-bold uppercase tracking-[0.16em] text-primary">Scheduling workspace</p>
            <h1 className="mt-1 text-2xl font-bold text-on-surface sm:text-3xl">Scheduling & Optimization Engine</h1>
            <p className="mt-1 max-w-3xl text-sm text-on-surface-variant">
              Build and validate an unpublished draft. Only an explicit publish creates a timetable.
            </p>
          </div>
          <div className="flex flex-wrap items-end gap-2">
            <label className="grid gap-1 text-xs font-semibold text-on-surface-variant">
              Department
              <select value={selectedDepartmentId} onChange={(event) => selectDepartment(event.target.value)} className="min-w-40 rounded-md border border-outline-variant bg-surface-container-lowest px-3 py-2 text-sm text-on-surface">
                <option value="">Select department</option>
                {departments.map((department) => (
                  <option key={department.id} value={department.id}>{department.name}</option>
                ))}
              </select>
            </label>
            <label className="grid gap-1 text-xs font-semibold text-on-surface-variant">
              Program
              <select value={selectedProgramId} onChange={(event) => selectProgram(event.target.value)} disabled={!filteredPrograms.length} className="min-w-40 rounded-md border border-outline-variant bg-surface-container-lowest px-3 py-2 text-sm text-on-surface disabled:opacity-50">
                <option value="">Select program</option>
                {filteredPrograms.map((program) => (
                  <option key={program.id} value={program.id}>{program.name}</option>
                ))}
              </select>
            </label>
            <label className="grid gap-1 text-xs font-semibold text-on-surface-variant">
              Academic term
              <select value={selectedSemesterId} onChange={(event) => {
                setSelectedSemesterId(event.target.value);
                setSelectedSectionIds([]);
                setReadiness(null);
              }} disabled={!filteredSemesters.length} className="min-w-44 rounded-md border border-outline-variant bg-surface-container-lowest px-3 py-2 text-sm text-on-surface disabled:opacity-50">
                <option value="">Select term</option>
                {filteredSemesters.map((semester) => (
                  <option key={semester.id} value={semester.id}>
                    Semester {semester.semesterNumber}
                  </option>
                ))}
              </select>
            </label>
            <label className="grid gap-1 text-xs font-semibold text-on-surface-variant">
              Draft
              <select value={selectedDraftId} onChange={(event) => setSelectedDraftId(event.target.value)} className="min-w-52 rounded-md border border-outline-variant bg-surface-container-lowest px-3 py-2 text-sm text-on-surface">
                <option value="">Select a saved draft</option>
                {drafts.map((draft) => <option key={draft.id} value={draft.id}>{draft.name} · {draft.status}</option>)}
              </select>
            </label>
            <button onClick={() => setShowCreateDraft((show) => !show)} disabled={!selectedSemesterId || Boolean(busy)} className="rounded-md bg-primary px-3 py-2 text-sm font-semibold text-on-primary disabled:opacity-50">
              {showCreateDraft ? "Close scope" : "Generate timetable"}
            </button>
          </div>
        </header>

        {showCreateDraft && (
          <form onSubmit={createDraft} className="grid gap-4 rounded-xl border border-primary/30 bg-surface-container-lowest p-4 shadow-sm">
            <div className="grid gap-4 sm:grid-cols-2">
              <label className="grid gap-1 text-sm font-semibold">
                Draft name
                <input value={draftName} onChange={(event) => setDraftName(event.target.value)} placeholder={`${academicYear} schedule`} className="rounded-md border border-outline-variant bg-surface-container-low px-3 py-2 font-normal" />
              </label>
              <label className="grid gap-1 text-sm font-semibold">
                Academic year
                <input required value={academicYear} onChange={(event) => {
                  setAcademicYear(event.target.value);
                  setReadiness(null);
                }} className="rounded-md border border-outline-variant bg-surface-container-low px-3 py-2 font-normal" />
              </label>
            </div>
            <fieldset className="flex flex-wrap gap-x-4 gap-y-2">
              <legend className="mb-2 text-xs font-semibold text-on-surface-variant">Sections to schedule together</legend>
              <label className="flex items-center gap-2 text-sm font-semibold">
                <input
                  type="checkbox"
                  checked={filteredSections.length > 0
                    && filteredSections.every((section) => selectedSectionIds.includes(String(section.id)))}
                  onChange={toggleAllSections}
                />
                All sections in Semester {filteredSemesters.find(
                  (semester) => String(semester.id) === String(selectedSemesterId),
                )?.semesterNumber || ""}
              </label>
              {filteredSections.length ? filteredSections.map((section) => (
                <label key={section.id} className="flex items-center gap-2 text-sm">
                  <input type="checkbox" checked={selectedSectionIds.includes(String(section.id))} onChange={() => toggleSection(section.id)} />
                  {section.name} ({section.studentCount || 0} students)
                </label>
              )) : <span className="text-sm text-on-surface-variant">No sections exist for this term.</span>}
            </fieldset>
            <div className="flex flex-wrap gap-2">
              <button type="submit" disabled={busy === "create" || busy === "generate" || !selectedSectionIds.length} className="rounded-md border border-outline-variant px-4 py-2 text-sm font-semibold disabled:opacity-50">
                {busy === "create" ? "Saving…" : "Save draft only"}
              </button>
              <button type="button" onClick={generateTimetable} disabled={Boolean(busy) || !selectedSectionIds.length || !academicYear.trim()} className="rounded-md bg-primary px-4 py-2 text-sm font-semibold text-on-primary disabled:opacity-50">
                {busy === "generate" ? "Generating…" : "Generate Timetable (AI Solver)"}
              </button>
            </div>
            {readiness && (
              <div className={`rounded-lg border p-3 text-sm ${readiness.ready ? "border-emerald-300 bg-emerald-50 text-emerald-900" : "border-amber-300 bg-amber-50 text-amber-950"}`}>
                <p className="font-semibold">
                  {readiness.ready
                    ? `Ready: ${readiness.requiredSessions} sessions (${readiness.requiredPeriods} periods) across ${readiness.sectionIds.length} section(s).`
                    : `Generation blocked by ${readiness.blockingIssues.length} readiness issue(s).`}
                </p>
                {readiness.blockingIssues.length > 0 && (
                  <ul className="mt-2 list-disc space-y-1 pl-5">
                    {readiness.blockingIssues.map((issue, index) => (
                      <li key={`${issue.code}-${issue.sectionId || "scope"}-${issue.subjectId || index}`}>
                        {issue.message}
                      </li>
                    ))}
                  </ul>
                )}
                {readiness.warnings.length > 0 && (
                  <ul className="mt-2 list-disc space-y-1 pl-5 text-amber-900">
                    {readiness.warnings.map((warning) => <li key={warning}>{warning}</li>)}
                  </ul>
                )}
              </div>
            )}
          </form>
        )}

        {error && <div role="alert" className="rounded-lg border border-red-300 bg-red-50 px-4 py-3 text-sm text-red-800">{error}</div>}
        {busy === "generate" && generationStage && (
          <div role="status" aria-live="polite" className="rounded-lg border border-primary/30 bg-primary/5 px-4 py-3 text-sm font-medium text-primary">
            {generationStage}…
          </div>
        )}
        {loading && <div className="rounded-lg border border-outline-variant bg-surface-container-lowest px-4 py-3 text-sm text-on-surface-variant">Loading scheduling data…</div>}
        {!loading && !error && !semesters.length && (
          <div className="rounded-lg border border-outline-variant bg-surface-container-lowest px-4 py-3 text-sm text-on-surface-variant">
            Create a semester in Academic before starting a scheduling draft.
          </div>
        )}

        {hasDraft ? (
          <>
            <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-outline-variant bg-surface-container-lowest px-4 py-3">
              <div>
                <div className="flex flex-wrap items-center gap-2">
                  <h2 className="font-bold">{selectedDraft.name}</h2>
                  <span className="rounded-full bg-surface-container px-2.5 py-1 text-xs font-semibold">{selectedDraft.status.replaceAll("_", " ")}</span>
                  <span className="text-xs text-on-surface-variant">{selectedDraft.semesterLabel} · AY {selectedDraft.academicYear}</span>
                </div>
                <p className="mt-1 text-xs text-on-surface-variant">
                  {selectedDraft.sectionIds.length} section(s) · Version {selectedDraft.version}
                  {selectedDraft.committedTimetableId ? ` · Published timetable #${selectedDraft.committedTimetableId}` : " · Unpublished draft"}
                </p>
              </div>
              <div className="flex flex-wrap gap-2">
                <button onClick={undo} disabled={!canEdit || Boolean(busy)} className="rounded-md border border-outline-variant px-3 py-2 text-sm disabled:opacity-50">Undo</button>
                <button onClick={reset} disabled={!canEdit || Boolean(busy)} className="rounded-md border border-outline-variant px-3 py-2 text-sm disabled:opacity-50">Reset</button>
                <button onClick={exportCsv} disabled={!hasDraft || Boolean(busy)} className="rounded-md border border-outline-variant px-3 py-2 text-sm disabled:opacity-50">Export CSV</button>
                <button onClick={validate} disabled={!canEdit || Boolean(busy)} className="rounded-md border border-primary px-3 py-2 text-sm font-semibold text-primary disabled:opacity-50">{busy === "validate" ? "Checking…" : "Validate"}</button>
                <button onClick={runOptimization} disabled={!canEdit || Boolean(busy)} className="rounded-md bg-primary px-3 py-2 text-sm font-semibold text-on-primary disabled:opacity-50">
                  {busy === "optimize" ? "Optimizing (up to 30s)…" : "Run Batch Optimization"}
                </button>
                <button onClick={publish} disabled={!canEdit || Boolean(busy) || !summary?.totalRequirements} className="rounded-md bg-emerald-700 px-3 py-2 text-sm font-semibold text-white disabled:opacity-50">
                  {busy === "publish" ? "Publishing…" : "Publish timetable"}
                </button>
              </div>
            </div>

            <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
              {[
                ["Requirements", summary?.totalRequirements ?? 0, "configured weekly lesson units"],
                ["Placed", summary?.assignedRequirements ?? 0, `${summary?.unassignedRequirements ?? 0} remain unassigned`],
                ["Hard conflicts", summary?.hardConflictCount ?? 0, "detected in this draft"],
                ["Resources", `${summary?.activeFacultyCount ?? 0} / ${summary?.activeRoomCount ?? 0}`, `${summary?.availableTimeSlotCount ?? 0} configured time slots`],
              ].map(([label, value, note]) => (
                <div key={label} className="rounded-xl border border-outline-variant bg-surface-container-lowest p-4">
                  <p className="text-xs font-semibold uppercase tracking-wide text-on-surface-variant">{label}</p>
                  <p className="mt-1 text-2xl font-bold">{value}</p>
                  <p className="text-xs text-on-surface-variant">{note}</p>
                </div>
              ))}
            </div>

            <div className="grid min-w-0 gap-4 xl:grid-cols-[300px_minmax(0,1fr)]">
              <div className="flex flex-col gap-4">
                <SectionCard title={`Unassigned queue · ${unassigned.length}`}>
                  <div className="max-h-[560px] overflow-y-auto p-3">
                    {unassigned.length ? (
                      <div className="flex flex-col gap-2">
                        {unassigned.map((item, index) => (
                          <button
                            key={`${item.requirementId}-${item.unitIndex}`}
                            draggable
                            onDragStart={(event) => {
                              event.dataTransfer.setData("queueIndex", String(index));
                              event.dataTransfer.effectAllowed = "copy";
                            }}
                            onClick={() => showPlacementDialog(item)}
                            className="rounded-lg border border-outline-variant bg-surface-container-low p-3 text-left transition hover:border-primary hover:bg-primary/5"
                          >
                            <div className="flex items-start justify-between gap-2">
                              <span className="font-bold text-sm">{item.subjectCode}</span>
                              <span className="rounded bg-amber-100 px-2 py-0.5 text-[10px] font-semibold text-amber-900">UNPLACED</span>
                            </div>
                            <p className="mt-1 text-sm">{item.subjectName}</p>
                            <p className="mt-1 text-xs text-on-surface-variant">Section {item.sectionName} · Unit {item.unitIndex + 1} · {item.durationPeriods} period(s)</p>
                            <p className="mt-2 text-xs text-on-surface-variant">{item.reason}</p>
                            <span className="mt-2 inline-block text-xs font-semibold text-primary">Click or drag to place →</span>
                          </button>
                        ))}
                      </div>
                    ) : (
                      <p className="rounded-lg bg-emerald-50 p-3 text-sm text-emerald-800">
                        {summary?.totalRequirements ? "Every configured requirement has a placement." : "No section-subject requirements are configured for this draft."}
                      </p>
                    )}
                  </div>
                </SectionCard>
                <SectionCard title="Optimization activity">
                  <div className="max-h-64 overflow-y-auto p-3">
                    {runs.length ? (
                      <div className="mb-3 rounded-lg bg-surface-container-low p-3 text-xs">
                        <div className="flex justify-between gap-2 font-semibold">
                          <span>Run #{runs[0].id} · {runs[0].status}</span>
                          <span>{runs[0].elapsedSeconds?.toFixed(2) ?? "—"}s</span>
                        </div>
                        <p className="mt-1 text-on-surface-variant">
                          {runs[0].algorithmName} · {runs[0].placedRequirements ?? 0} placed / {runs[0].unplacedRequirements ?? 0} unplaced
                        </p>
                        <dl className="mt-2 grid grid-cols-2 gap-x-3 gap-y-1 text-on-surface-variant">
                          <dt>Termination</dt>
                          <dd className="font-medium text-on-surface">{runs[0].solverStatus || "Not reported"}</dd>
                          <dt>Branches / conflicts</dt>
                          <dd className="font-medium text-on-surface">{runs[0].branches ?? "—"} / {runs[0].solverConflicts ?? "—"}</dd>
                          <dt>Objective cost</dt>
                          <dd className="font-medium text-on-surface">{runs[0].objectiveValue?.toFixed(2) ?? "—"}</dd>
                          <dt>Result</dt>
                          <dd className="font-medium text-on-surface">
                            {runs[0].status !== "COMPLETED"
                              ? "Failed"
                              : runs[0].unplacedRequirements > 0
                                ? "Partial"
                                : runs[0].solverStatus === "OPTIMAL" ? "Optimal" : "Feasible"}
                          </dd>
                        </dl>
                        <p className="mt-2 text-[10px] text-on-surface-variant">
                          Lower objective cost is better. It combines faculty preference, repeated-subject/day, and section-gap penalties; hard rules remain mandatory.
                        </p>
                        {runs[0].failureDetails && <p className="mt-2 text-red-700">{runs[0].failureDetails}</p>}
                      </div>
                    ) : <p className="mb-2 text-xs text-on-surface-variant">No optimization runs have been recorded.</p>}
                    <ol className="flex flex-col gap-2">
                      {logs.map((log) => (
                        <li key={log.id} className="border-l-2 border-primary/40 pl-2">
                          <p className="text-[10px] text-on-surface-variant">{new Date(log.createdAt).toLocaleString()} · {log.eventType}</p>
                          <p className="text-xs">{log.message}</p>
                        </li>
                      ))}
                    </ol>
                  </div>
                </SectionCard>
              </div>

              <div className="flex min-w-0 flex-col gap-4">
                <SectionCard title="Configure weekly periods">
                  <form onSubmit={addWeeklyPeriod} className="grid gap-3 p-4 lg:grid-cols-[1fr_1fr_1fr_auto]">
                    <label className="grid gap-1 text-xs font-semibold text-on-surface-variant">
                      Period number
                      <input type="number" min="1" step="1" required value={slotForm.periodNumber} onChange={(event) => setSlotForm((current) => ({ ...current, periodNumber: event.target.value }))} className="rounded-md border border-outline-variant bg-surface-container-lowest px-3 py-2 text-sm text-on-surface" />
                    </label>
                    <label className="grid gap-1 text-xs font-semibold text-on-surface-variant">
                      Start time
                      <input type="time" required value={slotForm.startTime} onChange={(event) => setSlotForm((current) => ({ ...current, startTime: event.target.value }))} className="rounded-md border border-outline-variant bg-surface-container-lowest px-3 py-2 text-sm text-on-surface" />
                    </label>
                    <label className="grid gap-1 text-xs font-semibold text-on-surface-variant">
                      End time
                      <input type="time" required value={slotForm.endTime} onChange={(event) => setSlotForm((current) => ({ ...current, endTime: event.target.value }))} className="rounded-md border border-outline-variant bg-surface-container-lowest px-3 py-2 text-sm text-on-surface" />
                    </label>
                    <button disabled={busy === "slots" || !workingDays.length} className="self-end rounded-md bg-primary px-4 py-2 text-sm font-semibold text-on-primary disabled:opacity-50">
                      {busy === "slots" ? "Saving…" : "Add period"}
                    </button>
                    <fieldset className="grid gap-2 sm:col-span-3 lg:col-span-4">
                      <legend className="mb-1 text-xs font-semibold text-on-surface-variant">Working days for this period</legend>
                      <div className="flex flex-wrap gap-3">
                        {workingDays.map((day) => (
                          <label key={day} className="flex items-center gap-1.5 text-sm">
                            <input
                              type="checkbox"
                              checked={slotForm.days.includes(day)}
                              onChange={(event) => setSlotForm((current) => ({
                                ...current,
                                days: event.target.checked
                                  ? [...current.days, day]
                                  : current.days.filter((item) => item !== day),
                              }))}
                            />
                            {day[0]}{day.slice(1).toLowerCase()}
                          </label>
                        ))}
                        {!workingDays.length && <p className="text-sm text-amber-800">Set working days in Availability → Scheduling Constraints first.</p>}
                      </div>
                    </fieldset>
                    <p className="text-xs text-on-surface-variant sm:col-span-3 lg:col-span-4">
                      Periods are created only for the selected days and times. Configure enough actual periods for each section’s weekly requirements before optimizing.
                    </p>
                  </form>
                </SectionCard>
                <SectionCard title="Weekly schedule matrix">
                  <div className="flex flex-wrap items-end justify-between gap-3 border-b border-outline-variant px-4 py-3">
                    <p className="max-w-2xl text-xs text-on-surface-variant">
                      Drag an unassigned unit onto a slot to place it; drag a placed class to another slot to move it. Every placement is checked against faculty availability, room blackouts, and overlap rules.
                    </p>
                    <label className="grid gap-1 text-xs font-semibold text-on-surface-variant">
                      Section filter
                      <select value={selectedSectionFilter} onChange={(event) => setSelectedSectionFilter(event.target.value)} className="rounded-md border border-outline-variant bg-surface-container-lowest px-2 py-1.5 text-sm text-on-surface">
                        <option value="all">All sections</option>
                        {filteredSections.filter((section) => selectedDraft.sectionIds.includes(section.id)).map((section) => (
                          <option key={section.id} value={section.id}>{section.name}</option>
                        ))}
                      </select>
                    </label>
                    <input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search subject, faculty…" className="rounded-md border border-outline-variant bg-surface-container-lowest px-3 py-1.5 text-sm" />
                  </div>
                  <div className="max-w-full overflow-auto p-3">
                    {orderedSlots.length && days.length ? (
                      <table className="min-w-[760px] w-full border-separate border-spacing-1 text-left text-xs">
                        <thead>
                          <tr>
                            <th className="w-32 p-2 text-on-surface-variant">Period</th>
                            {days.map((day) => <th key={day} className="min-w-36 rounded-md bg-surface-container px-2 py-2 font-bold">{day}</th>)}
                          </tr>
                        </thead>
                        <tbody>
                          {orderedSlots.filter((slot, index, list) => list.findIndex((item) => item.periodNumber === slot.periodNumber) === index)
                            .map((rowSlot) => (
                              <tr key={rowSlot.periodNumber}>
                                <th className="whitespace-nowrap px-2 py-2 align-top font-medium text-on-surface-variant">
                                  P{rowSlot.periodNumber}
                                </th>
                                {days.map((day) => {
                                  const slot = timeSlots.find((item) => item.dayOfWeek?.toUpperCase() === day && Number(item.periodNumber) === Number(rowSlot.periodNumber));
                                  const cellItems = slot
                                    ? visibleAssignments.filter((item) =>
                                      item.dayOfWeek?.toUpperCase() === day
                                      && Number(item.periodNumber) === Number(slot.periodNumber))
                                    : [];
                                  return (
                                    <td
                                      key={`${day}-${rowSlot.periodNumber}`}
                                      onDragOver={(event) => { if (canEdit) event.preventDefault(); }}
                                      onDrop={(event) => slot && canEdit && handleDrop(event, slot)}
                                      className={`h-24 min-w-36 rounded-md border border-dashed border-outline-variant bg-surface-container-low p-1 align-top ${slot && canEdit ? "hover:border-primary hover:bg-primary/5" : ""}`}
                                    >
                                      {!slot ? <span className="text-on-surface-variant/60">Not configured</span> : (
                                        <>
                                          <span className="mb-1 block px-1 text-[10px] font-medium text-on-surface-variant">{periodLabel(slot)}</span>
                                          {cellItems.map((item) => (
                                        <button
                                          key={item.id}
                                          draggable={canEdit}
                                          onDragStart={(event) => {
                                            setDraggedAssignmentId(String(item.id));
                                            event.dataTransfer.setData("assignmentId", String(item.id));
                                            event.dataTransfer.effectAllowed = "move";
                                          }}
                                          onDragEnd={() => setDraggedAssignmentId("")}
                                          onClick={() => showPlacementDialog(item, item.timeSlotId, item)}
                                          className="mb-1 block w-full rounded border border-primary/20 bg-primary/10 p-2 text-left text-[11px] leading-snug hover:bg-primary/15"
                                        >
                                          <span className="font-bold">{item.subjectCode} · {item.sectionName}</span>
                                          <span className="mt-0.5 block">{item.facultyName}</span>
                                          <span className="block text-on-surface-variant">{item.roomName}</span>
                                        </button>
                                          ))}
                                        </>
                                      )}
                                    </td>
                                  );
                                })}
                              </tr>
                            ))}
                        </tbody>
                      </table>
                    ) : days.length ? (
                      <p className="rounded-lg bg-surface-container-low p-8 text-center text-sm text-on-surface-variant">No periods are configured yet. Add actual institution periods above to complete the weekly timetable grid.</p>
                    ) : (
                      <div className="rounded-lg bg-surface-container-low p-8 text-center text-sm text-on-surface-variant">
                        No time slots are configured. Add them before building a schedule.
                      </div>
                    )}
                  </div>
                </SectionCard>

                <SectionCard title="Scheduling rules & solver">
                  <div className="grid gap-3 p-4 sm:grid-cols-3">
                    <div className="rounded-lg bg-surface-container-low p-3">
                      <p className="text-xs font-semibold uppercase text-on-surface-variant">Hard rules</p>
                      <p className="mt-1 text-sm">Faculty, section, room, availability, institutional hours, and facility blackout checks.</p>
                    </div>
                    <div className="rounded-lg bg-surface-container-low p-3">
                      <p className="text-xs font-semibold uppercase text-on-surface-variant">Soft preference weight</p>
                      <p className="mt-1 text-sm">{softPreferenceWeight ?? "—"} · read from saved Scheduling Constraints.</p>
                    </div>
                    <div className="rounded-lg bg-surface-container-low p-3">
                      <p className="text-xs font-semibold uppercase text-on-surface-variant">Solver</p>
                      <p className="mt-1 text-sm">OR-Tools CP-SAT · runs in the background with saved status; solver time is capped at 30 seconds. Pause/resume is not available.</p>
                    </div>
                  </div>
                </SectionCard>
              </div>
            </div>
          </>
        ) : !loading && semesters.length ? (
          <div className="rounded-xl border border-outline-variant bg-surface-container-lowest p-8 text-center">
            <h2 className="text-lg font-bold">Start a schedule draft</h2>
            <p className="mx-auto mt-2 max-w-xl text-sm text-on-surface-variant">
              Select a saved draft or create a new one. Draft placements stay separate from the published timetable until you explicitly publish them.
            </p>
            <button onClick={() => setShowCreateDraft(true)} className="mt-4 rounded-md bg-primary px-4 py-2 text-sm font-semibold text-on-primary">Create draft</button>
          </div>
        ) : null}
      </div>
      {dialog && (
        <PlacementDialog
          key={`${dialog.requirement.requirementId}-${dialog.assignment?.id ?? "new"}`}
          value={dialog}
          faculty={eligibleDialogFaculty}
          rooms={activeRooms}
          slots={orderedSlots}
          onClose={() => setDialog(null)}
          onSubmit={savePlacement}
          saving={busy === "placement"}
        />
      )}
    </main>
  );
}
