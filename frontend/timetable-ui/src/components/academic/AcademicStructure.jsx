import { useCallback, useEffect, useMemo, useState } from "react";
import { timetableApi } from "../../services/timetableApi";
import AcademicDataManager from "./AcademicDataManager";
import { courseTypes } from "../../data/AcademicData";

function Icon({ children, className = "", filled = false }) {
  return (
    <span
      className={`material-symbols-outlined ${className}`}
      style={
        filled
          ? { fontVariationSettings: "'FILL' 1, 'wght' 400, 'GRAD' 0, 'opsz' 24" }
          : undefined
      }
      aria-hidden="true"
    >
      {children}
    </span>
  );
}

function MetricCard({ title, value, children, icon, iconClass = "text-primary bg-surface-container" }) {
  return (
    <div className="flex flex-col justify-between rounded-xl border border-outline-variant bg-surface-container-lowest p-4 shadow-sm">
      <div className="flex items-start justify-between">
        <div>
          <p className="text-body-sm text-secondary">{title}</p>
          <h2 className="mt-1 text-headline-md font-bold text-on-surface">{value}</h2>
        </div>
        <div className={`rounded-lg p-2 ${iconClass}`}>
          <Icon className="text-2xl">{icon}</Icon>
        </div>
      </div>

      <div className="mt-3 flex items-center justify-between border-t border-surface-container pt-3 text-body-sm">
        {children}
      </div>
    </div>
  );
}

function CourseTypeBadge({ course }) {
  const isLab = course.type === "Practical Lab";

  return (
    <span
      className={`inline-flex items-center rounded border px-2 py-0.5 text-label-sm font-semibold ${
        isLab
          ? "border-outline-variant bg-tertiary-fixed text-on-tertiary-fixed"
          : "border-outline-variant bg-surface-container-high text-primary"
      }`}
    >
      {course.type} • {course.credits} Credits
    </span>
  );
}

function Modal({ title, onClose, children, wide = false }) {
  return (
    <div className="fixed inset-0 z-[70] flex items-center justify-center bg-on-background/30 p-4 backdrop-blur-sm">
      <div className={`w-full ${wide ? "max-w-6xl" : "max-w-xl"} max-h-[92vh] overflow-hidden rounded-2xl border border-outline-variant bg-surface-container-lowest shadow-2xl`}>
        <div className="flex items-center justify-between border-b border-outline-variant p-5">
          <div className="flex items-center gap-2">
            <Icon className="text-primary">auto_awesome</Icon>
            <h2 className="text-headline-sm font-bold">{title}</h2>
          </div>
          <button
            onClick={onClose}
            className="rounded-lg px-2 py-1 text-xl text-secondary hover:bg-surface-container"
            aria-label="Close"
          >
            ×
          </button>
        </div>
        <div className="max-h-[calc(92vh-5rem)] overflow-y-auto p-5">{children}</div>
      </div>
    </div>
  );
}

export default function AcademicStructure() {
  const [activeDepartment, setActiveDepartment] = useState("");
  const [semester, setSemester] = useState("");
  const [courseType, setCourseType] = useState(courseTypes[0]);
  const [regulation, setRegulation] = useState("All Regulations");
  const [search, setSearch] = useState("");
  const [selectedCourseCode, setSelectedCourseCode] = useState("");
  const [page, setPage] = useState(1);
  const [modal, setModal] = useState(null);
  const [apiDepartments, setApiDepartments] = useState([]);
  const [apiPrograms, setApiPrograms] = useState([]);
  const [apiSemesters, setApiSemesters] = useState([]);
  const [apiSections, setApiSections] = useState([]);
  const [apiSubjects, setApiSubjects] = useState([]);
  const [curriculumRows, setCurriculumRows] = useState([]);
  const [academicLoading, setAcademicLoading] = useState(true);
  const [academicError, setAcademicError] = useState("");
  const [generating, setGenerating] = useState(false);

  const refreshAcademicData = useCallback(async () => {
    setAcademicLoading(true);
    setAcademicError("");
    try {
      const [departmentResult, programResult, semesterResult, sectionResult, subjectResult, curriculumResult] =
        await Promise.all([
          timetableApi.getDepartments(),
          timetableApi.getPrograms(),
          timetableApi.getSemesters(),
          timetableApi.getSections(),
          timetableApi.getSubjects(),
          timetableApi.getSectionSubjects(),
        ]);
      setApiDepartments(departmentResult.data);
      setApiPrograms(programResult.data);
      setApiSemesters(semesterResult.data);
      setApiSections(sectionResult.data);
      setApiSubjects(subjectResult.data);
      setCurriculumRows(curriculumResult.data);
      setActiveDepartment((current) =>
        departmentResult.data.some((department) => department.code === current)
          ? current
          : departmentResult.data[0]?.code ?? "",
      );
    } catch (error) {
      const data = error.response?.data;
      setAcademicError(
        data?.message || data?.error || error.message || "Unable to load Academic data.",
      );
    } finally {
      setAcademicLoading(false);
    }
  }, []);

  useEffect(() => {
    refreshAcademicData();
  }, [refreshAcademicData]);

  const department = apiDepartments.find((item) => item.code === activeDepartment);
  const semesterOptions = useMemo(
    () => apiSemesters.filter((item) =>
      apiPrograms.some((program) => program.departmentId === department?.id && program.id === item.programId),
    ),
    [apiSemesters, apiPrograms, department?.id],
  );
  const semesterLabel = (item) => `Semester ${item.semesterNumber} - ${item.programName}`;
  const regulationOptions = useMemo(() => {
    const programRegulations = apiPrograms
      .filter((program) => program.departmentId === department?.id)
      .map((program) => program.regulation || "Not configured");
    return ["All Regulations", ...new Set(programRegulations)];
  }, [apiPrograms, department?.id]);

  useEffect(() => {
    setSemester((current) =>
      semesterOptions.some((item) => String(item.id) === String(current))
        ? current
        : String(semesterOptions[0]?.id ?? ""),
    );
  }, [semesterOptions]);

  useEffect(() => {
    setRegulation((current) => regulationOptions.includes(current) ? current : "All Regulations");
  }, [regulationOptions]);

  const apiCourses = useMemo(() => {
    if (!department || !semester) return [];
    const mappedSections = curriculumRows.filter(
      (row) => String(row.semesterId) === String(semester),
    );
    const mappedSubjectIds = new Set(mappedSections.map((row) => row.subjectId));
    return apiSubjects
      .filter((subject) => subject.departmentId === department.id && mappedSubjectIds.has(subject.id))
      .map((subject) => {
        const assignments = mappedSections.filter((row) => row.subjectId === subject.id);
        const subjectType = subject.subjectType || "THEORY";
        const program = apiPrograms.find((item) => item.id === apiSemesters.find(
          (semesterItem) => String(semesterItem.id) === String(semester),
        )?.programId);
        const type = subjectType === "PRACTICAL_LAB"
          ? "Practical Lab"
          : subjectType === "TUTORIAL" ? "Tutorial" : "Theory";
        const sectionNames = assignments.map((row) => row.sectionName);
        const hours = assignments[0]?.weeklyPeriods ?? subject.weeklyHours;
        return {
          id: subject.id,
          code: subject.code,
          name: subject.name,
          type,
          credits: subject.credits ?? "—",
          weekly: `${hours} Hours / ${hours} Periods`,
          slotNote: `${subject.sessionDurationPeriods ?? 1} period(s) per session`,
          lead: "Faculty assignment not shown",
          leadRole: subject.departmentName,
          sections: sectionNames.length ? sectionNames.join(", ") : "No section assignment",
          department: department.code,
          semesterId: String(semester),
          semester: semesterLabel(apiSemesters.find((item) => String(item.id) === String(semester)) || {}),
          regulation: program?.regulation || "Not configured",
          mandatory: null,
          color: type === "Practical Lab" ? "lab" : "primary",
          rules: {
            slots: `${hours} required periods per week`,
            spread: "Curriculum periods are assigned per section.",
            window: "No preferred time window configured.",
            windowNote: "Scheduling uses configured time slots.",
            room: type === "Practical Lab" ? "Laboratory required." : "Room selected by scheduler.",
          },
          faculty: [],
          students: assignments.map((assignment) => {
            const section = apiSections.find((item) => item.id === assignment.sectionId);
            return [`Section ${assignment.sectionName}`, `${section?.studentCount ?? 0} Students enrolled`];
          }),
          linkedLab: null,
        };
      });
  }, [apiSubjects, curriculumRows, apiSections, department, semester, apiSemesters, apiPrograms]);

  const generateTimetable = async () => {
    const selectedSections = apiSections.filter(
      (section) => String(section.semesterId) === String(semester),
    );
    if (!semester || !selectedSections.length) {
      setModal({
        title: "No Sections for This Semester",
        content: <p>Add sections to the selected semester before generating its timetable.</p>,
      });
      return;
    }

    setGenerating(true);
    try {
      const result = await timetableApi.generate({
        academicYear: "2026-2027",
        semesterId: Number(semester),
        sectionIds: selectedSections.map((section) => section.id),
      });
      const entries = result.data.entries ?? [];
      setModal({
        title: "Timetable Generated",
        content: (
          <div className="space-y-3 text-body-md">
            <p>{result.data.objective}</p>
            <p>Status: <strong>{result.data.status}</strong></p>
            <p>{entries.length} timetable entries created.</p>
            {entries.length > 0 && (
              <div className="max-h-72 overflow-auto rounded-lg border border-outline-variant">
                <table className="w-full text-left text-xs">
                  <thead className="sticky top-0 bg-surface-container text-on-surface">
                    <tr>
                      <th className="p-2">Section</th>
                      <th className="p-2">Subject</th>
                      <th className="p-2">Faculty</th>
                      <th className="p-2">Room</th>
                      <th className="p-2">Time</th>
                    </tr>
                  </thead>
                  <tbody>
                    {entries.map((entry) => (
                      <tr key={entry.id} className="border-t border-outline-variant">
                        <td className="p-2">{entry.sectionName}</td>
                        <td className="p-2">{entry.subjectName}</td>
                        <td className="p-2">{entry.facultyName}</td>
                        <td className="p-2">{entry.roomName}</td>
                        <td className="p-2">{entry.dayOfWeek} P{entry.periodNumber}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        ),
      });
    } catch (error) {
      const message = error.response?.data?.message
        || error.response?.data?.error
        || Object.values(error.response?.data || {}).find((value) => typeof value === "string")
        || error.message
        || "The timetable could not be generated.";
      setModal({
        title: "Generation Failed",
        content: <p>{message}</p>,
      });
    } finally {
      setGenerating(false);
    }
  };

  const filteredCourses = useMemo(() => {
    const query = search.trim().toLowerCase();

    return apiCourses.filter((course) => {
      const departmentMatch = course.department === activeDepartment;
      const semesterMatch = course.semesterId === String(semester);
      const regulationMatch = regulation === "All Regulations" || course.regulation === regulation;

      let typeMatch = true;
      if (courseType === "Theory (1 hr slots)") {
        typeMatch = course.type === "Theory";
      } else if (courseType === "Lab Block (2 hrs continuous)") {
        typeMatch = course.type === "Practical Lab";
      } else if (courseType === "Tutorial") {
        typeMatch = course.type === "Tutorial";
      }

      const queryMatch =
        !query ||
        course.code.toLowerCase().includes(query) ||
        course.name.toLowerCase().includes(query) ||
        course.lead.toLowerCase().includes(query) ||
        course.department.toLowerCase().includes(query);

      return departmentMatch && semesterMatch && regulationMatch && typeMatch && queryMatch;
    });
  }, [apiCourses, activeDepartment, semester, courseType, regulation, search]);

  const pageSize = 8;
  const pageCount = Math.max(1, Math.ceil(filteredCourses.length / pageSize));
  const pagedCourses = filteredCourses.slice((page - 1) * pageSize, page * pageSize);

  useEffect(() => {
    setPage(1);
  }, [activeDepartment, semester, courseType, regulation, search]);

  useEffect(() => {
    setPage((current) => Math.min(current, pageCount));
  }, [pageCount]);

  useEffect(() => {
    if (!filteredCourses.some((course) => course.code === selectedCourseCode)) {
      setSelectedCourseCode(filteredCourses[0]?.code ?? "");
    }
  }, [filteredCourses, selectedCourseCode]);

  const selectedCourse =
    filteredCourses.find((course) => course.code === selectedCourseCode) ??
    filteredCourses[0];

  const action = (message) => {
    setModal({
      title: "Academic Operations",
      content: (
        <div className="space-y-3 text-body-md text-on-surface-variant">
          <p>{message}</p>
          <p className="rounded-lg bg-surface-container-low p-3">
            Academic records are managed through the connected Spring Boot API.
          </p>
        </div>
      ),
    });
  };

  const openManager = (initialModule = "departments") => {
    setModal({
      title: "Manage Academic Records",
      wide: true,
      content: (
        <AcademicDataManager
          initialModule={initialModule}
          onChanged={refreshAcademicData}
        />
      ),
    });
  };

  const exportScheme = () => {
    const rows = [
      ["Code", "Subject", "Type", "Credits", "Weekly periods", "Sections"],
      ...filteredCourses.map((course) => [
        course.code,
        course.name,
        course.type,
        course.credits,
        course.weekly,
        course.sections,
      ]),
    ];
    const csv = rows.map((row) =>
      row.map((value) => `"${String(value ?? "").replaceAll('"', '""')}"`).join(","),
    ).join("\r\n");
    const url = URL.createObjectURL(new Blob([csv], { type: "text/csv;charset=utf-8" }));
    const link = document.createElement("a");
    link.href = url;
    link.download = `curriculum-${department?.code || "academic"}-${semester || "all"}.csv`;
    link.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="flex h-full min-h-screen flex-col bg-background font-body-md text-on-surface">
      {/* ===================== TOP NAVIGATION ===================== */}
      <header className="sticky top-0 z-30 flex min-h-16 flex-shrink-0 items-center justify-between gap-4 border-b border-outline-variant bg-surface-container-lowest px-6 py-3 shadow-sm">
        <div className="flex min-w-0 items-center gap-6">
          <h1 className="truncate text-headline-sm font-bold tracking-tight text-on-surface">
            Academic Structure &amp; Curriculum
          </h1>

          <button
            onClick={() => {
              if (!semesterOptions.length) {
                action("Create a program and semester to select an academic term.");
                return;
              }
              setModal({
                title: "Select Academic Term",
                content: (
                  <div className="space-y-2">
                    {semesterOptions.map((item) => (
                      <button
                        key={item.id}
                        type="button"
                        onClick={() => {
                          setSemester(String(item.id));
                          setModal(null);
                        }}
                        className="block w-full rounded-lg border border-outline-variant p-3 text-left hover:bg-surface-container"
                      >
                        {semesterLabel(item)}
                      </button>
                    ))}
                    <button type="button" onClick={() => openManager("semesters")} className="mt-2 text-sm font-semibold text-primary">
                      Manage semesters
                    </button>
                  </div>
                ),
              });
            }}
            className="hidden items-center gap-2 rounded-lg border border-outline-variant bg-surface-container px-3 py-1.5 text-label-md font-semibold text-primary transition hover:bg-surface-container-high md:flex"
          >
            <Icon className="text-base">calendar_month</Icon>
            <span>{semesterOptions.find((item) => String(item.id) === String(semester)) ? semesterLabel(semesterOptions.find((item) => String(item.id) === String(semester))) : "Select term"}</span>
            <Icon className="text-sm">expand_more</Icon>
          </button>
        </div>

        <div className="flex items-center gap-2">
          <button
            onClick={() => openManager("programs")}
            className="hidden items-center gap-2 rounded-lg border border-outline-variant bg-surface-container-lowest px-3 py-2 text-label-md font-semibold text-on-surface shadow-sm transition hover:bg-surface-container md:inline-flex"
          >
            <Icon className="text-lg text-secondary">domain_add</Icon>
            <span>+ New Branch/Semester</span>
          </button>

          <button
            onClick={() => openManager("subjects")}
            className="inline-flex items-center gap-2 rounded-lg bg-primary-container px-3.5 py-2 text-label-md font-semibold text-on-primary shadow-sm transition hover:bg-primary active:scale-95"
          >
            <Icon className="text-lg">add_circle</Icon>
            <span>+ Add Course / Subject</span>
          </button>

          <button
            onClick={generateTimetable}
            disabled={generating}
            className="inline-flex items-center gap-2 rounded-lg bg-primary px-3.5 py-2 text-label-md font-semibold text-on-primary shadow-sm transition hover:bg-primary-container disabled:cursor-not-allowed disabled:opacity-60"
          >
            <Icon className="text-lg">psychology</Icon>
            <span>{generating ? "Generating..." : "Generate Timetable"}</span>
          </button>

          <div className="mx-1 hidden h-6 w-px bg-outline-variant sm:block" />

          <button
            onClick={() => action(`${apiDepartments.length} departments, ${apiPrograms.length} programs, ${apiSemesters.length} semesters, ${apiSections.length} sections and ${apiSubjects.length} subjects loaded from the backend.`)}
            className="rounded-lg p-2 text-on-surface-variant transition hover:bg-surface-container hover:text-on-surface"
            title="Notifications"
          >
            <Icon className="text-xl">notifications</Icon>
          </button>

          <button
            onClick={() => action("Use Manage Academic Records to add, edit, search, or delete database records. Curriculum links map subjects to sections and weekly periods.")}
            className="hidden rounded-lg p-2 text-on-surface-variant transition hover:bg-surface-container hover:text-on-surface sm:block"
            title="Help & Guides"
          >
            <Icon className="text-xl">help</Icon>
          </button>

          <button
            onClick={() => openManager("curriculum")}
            className="hidden rounded-lg p-2 text-on-surface-variant transition hover:bg-surface-container hover:text-on-surface sm:block"
            title="Configuration Matrix"
          >
            <Icon className="text-xl">tune</Icon>
          </button>

          <div className="flex items-center gap-2.5 pl-2">
            <div className="flex h-8 w-8 items-center justify-center rounded-full border border-outline-variant bg-surface-container-highest text-label-md font-bold text-primary">
              AS
            </div>
            <div className="hidden text-left xl:block">
              <p className="text-label-md leading-none">Dean&apos;s Office</p>
              <p className="mt-0.5 text-body-sm leading-tight text-secondary">Admin Ops</p>
            </div>
          </div>
        </div>
      </header>

      {/* ===================== WORKSPACE ===================== */}
      <main className="flex flex-1 flex-col gap-6 overflow-y-auto bg-background p-6">
        {academicError && (
          <div role="alert" className="flex items-center justify-between gap-3 rounded-xl border border-red-300 bg-red-50 p-4 text-sm text-red-800">
            <span>Could not load Academic data: {academicError}</span>
            <button type="button" onClick={refreshAcademicData} className="font-bold underline">Retry</button>
          </div>
        )}
        {academicLoading && (
          <p role="status" className="rounded-lg bg-surface-container p-3 text-sm text-secondary">Loading academic records from the backend…</p>
        )}
        {/* Metrics */}
        <section className="grid grid-cols-1 gap-4 md:grid-cols-2 lg:grid-cols-4">
          <MetricCard title="Total Departments & Branches" value={`${apiDepartments.length} Departments`} icon="corporate_fare">
            <span className="font-medium text-secondary">{apiDepartments.map((item) => item.code).join(", ") || "No departments yet"}</span>
            <span className="rounded bg-surface-container-high px-2 py-0.5 text-label-sm font-semibold text-primary">
              {apiPrograms.length} Programs
            </span>
          </MetricCard>

          <MetricCard
            title="Active Semesters & Sections"
            value={`${apiSections.length} Sections`}
            icon="groups"
            iconClass="bg-secondary-container text-on-secondary-fixed"
          >
            <span className="text-secondary">{apiSemesters.length} semesters in database</span>
            <span className="rounded bg-surface-container px-2 py-0.5 text-label-sm font-semibold text-secondary">
              {apiSections.reduce((sum, item) => sum + (item.studentCount || 0), 0)} Students
            </span>
          </MetricCard>

          <MetricCard
            title="Total Curriculum Courses"
            value={`${apiSubjects.length} Subjects`}
            icon="menu_book"
            iconClass="bg-surface-container-high text-primary"
          >
            <div className="flex items-center gap-2 text-secondary">
              <span className="h-2 w-2 rounded-full bg-primary-container" />
              <span>{apiSubjects.filter((item) => item.subjectType === "THEORY" || !item.subjectType).length} Theory</span>
            </div>
            <div className="flex items-center gap-2 text-secondary">
              <span className="h-2 w-2 rounded-full bg-tertiary-container" />
              <span>{apiSubjects.filter((item) => item.subjectType === "PRACTICAL_LAB").length} Labs</span>
            </div>
          </MetricCard>

          <MetricCard
            title="Weekly Curriculum Periods"
            value={`${curriculumRows.reduce((sum, item) => sum + (item.weeklyPeriods || 0), 0)} Weekly Periods`}
            icon="timelapse"
            iconClass="bg-surface-container-highest text-primary"
          >
            <span className="text-secondary">Subject/section assignments</span>
            <span className="inline-flex items-center gap-1 rounded bg-surface-container-high px-2 py-0.5 text-label-sm font-semibold text-primary">
              <Icon className="text-xs">link</Icon>
              {curriculumRows.length} Curriculum Mappings
            </span>
          </MetricCard>
        </section>

        {/* Department Tabs + Filters */}
        <section className="flex flex-col gap-4 rounded-xl border border-outline-variant bg-surface-container-lowest p-4 shadow-sm">
          <div className="flex items-center gap-2 overflow-x-auto border-b border-outline-variant pb-3">
            {apiDepartments.map((department) => {
              const active = activeDepartment === department.code;
              const courseCount = apiSubjects.filter((subject) => subject.departmentId === department.id).length;

              return (
                <button
                  key={department.id}
                  onClick={() => {
                    setActiveDepartment(department.code);
                    setSearch("");
                  }}
                  className={`flex items-center gap-2 whitespace-nowrap rounded-lg px-4 py-2 text-label-md transition ${
                    active
                      ? "bg-primary-container font-semibold text-on-primary shadow-sm"
                      : "text-secondary hover:bg-surface-container"
                  }`}
                >
                  <Icon className="text-base">corporate_fare</Icon>
                  <span>{department.name} ({department.code})</span>
                  <span
                    className={`ml-1 rounded px-1.5 py-0.5 text-label-sm ${
                      active
                        ? "bg-primary text-on-primary"
                        : "bg-surface-container-high text-primary"
                    }`}
                  >
                    {courseCount} Courses
                  </span>
                </button>
              );
            })}
          </div>

          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex flex-wrap items-center gap-2.5">
              <Filter
                label="Semester:"
                value={semesterOptions.find((item) => String(item.id) === String(semester)) ? semesterLabel(semesterOptions.find((item) => String(item.id) === String(semester))) : ""}
                options={semesterOptions.map(semesterLabel)}
                onChange={(label) => {
                  const selected = semesterOptions.find((item) => semesterLabel(item) === label);
                  setSemester(selected ? String(selected.id) : "");
                }}
              />

              <Filter
                label="Course Type:"
                value={courseType}
                options={courseTypes}
                onChange={setCourseType}
              />

              <Filter
                label="Regulation:"
                value={regulation}
                options={regulationOptions}
                onChange={setRegulation}
              />
            </div>

            <div className="relative w-full min-w-0 md:w-80 xl:w-96">
              <Icon className="absolute left-3 top-2.5 text-lg text-secondary">
                search
              </Icon>
              <input
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                className="h-9 w-full rounded-lg border border-outline-variant bg-surface-container pl-9 pr-4 text-body-sm text-on-surface outline-none placeholder:text-secondary focus:border-primary-container focus:bg-surface-container-lowest focus:ring-1 focus:ring-primary-container"
                placeholder="Search subject name, course code, or department..."
              />
            </div>
          </div>
        </section>

        {/* Main split */}
        <section className="grid grid-cols-1 items-start gap-6 xl:grid-cols-12">
          {/* Course directory */}
          <div className="overflow-hidden rounded-xl border border-outline-variant bg-surface-container-lowest shadow-sm xl:col-span-8">
            <div className="flex items-center justify-between border-b border-outline-variant px-5 py-4">
              <div>
                <h3 className="text-headline-sm font-bold text-on-surface">
                  Curriculum Directory: {semesterOptions.find((item) => String(item.id) === String(semester))
                    ? `${semesterLabel(semesterOptions.find((item) => String(item.id) === String(semester)))} ${department?.code ?? ""}`
                    : "Select a semester"}
                </h3>
                <p className="text-body-sm text-secondary">
                  Database-backed curriculum offerings • {filteredCourses.length} Subjects mapped
                </p>
              </div>

              <div className="hidden items-center gap-2 sm:flex">
                <button
                  onClick={() => openManager("sections")}
                  className="flex items-center gap-1.5 rounded-lg border border-outline-variant px-2.5 py-1.5 text-body-sm text-secondary transition hover:bg-surface-container hover:text-on-surface"
                >
                  <Icon className="text-base">filter_list</Icon>
                  Batch View
                </button>

                <button
                  onClick={exportScheme}
                  className="flex items-center gap-1.5 rounded-lg border border-outline-variant px-2.5 py-1.5 text-body-sm text-secondary transition hover:bg-surface-container hover:text-on-surface"
                >
                  <Icon className="text-base">file_download</Icon>
                  Export Scheme
                </button>
              </div>
            </div>

            <div className="overflow-x-auto">
              <table className="w-full min-w-[1000px] border-collapse text-left">
                <thead>
                  <tr className="border-b border-outline-variant bg-surface-container text-label-md text-secondary">
                    <th className="px-4 py-3">Course Code & Name</th>
                    <th className="px-4 py-3">Type & Credits</th>
                    <th className="px-4 py-3">Weekly Slots</th>
                    <th className="px-4 py-3">Lead Faculty / Assigned</th>
                    <th className="px-4 py-3">Sections Enrolled</th>
                    <th className="px-4 py-3 text-right">Actions</th>
                  </tr>
                </thead>

                <tbody className="divide-y divide-surface-container text-body-sm">
                  {filteredCourses.length === 0 ? (
                    <tr>
                      <td colSpan="6" className="px-4 py-12 text-center text-secondary">
                        <Icon className="mb-2 text-3xl">search_off</Icon>
                        <p>{academicLoading ? "Loading subjects…" : "No subjects are mapped to this semester yet. Use Configuration Matrix to assign subjects to sections."}</p>
                      </td>
                    </tr>
                  ) : (
                    pagedCourses.map((course) => {
                      const selected = course.code === selectedCourseCode;

                      return (
                        <tr
                          key={course.code}
                          onClick={() => setSelectedCourseCode(course.code)}
                          className={`cursor-pointer transition-colors ${
                            selected
                              ? "border-l-4 border-primary bg-surface-container-high/60"
                              : "hover:bg-surface-container-low"
                          }`}
                        >
                          <td className="px-4 py-3.5">
                            <div className="flex items-center gap-2.5">
                              <div
                                className={`h-2 w-2 rounded-full ${
                                  course.color === "lab"
                                    ? "bg-tertiary-container"
                                    : "bg-primary-container"
                                }`}
                              />

                              <div>
                                <div
                                  className={`text-label-md font-bold ${
                                    course.color === "lab"
                                      ? "text-tertiary"
                                      : "text-primary"
                                  }`}
                                >
                                  {course.code}
                                </div>
                                <div className="text-body-md font-semibold text-on-surface">
                                  {course.name}
                                </div>
                              </div>
                            </div>
                          </td>

                          <td className="whitespace-nowrap px-4 py-3.5">
                            <CourseTypeBadge course={course} />
                          </td>

                          <td className="whitespace-nowrap px-4 py-3.5">
                            <div className="font-medium text-on-surface">
                              {course.weekly}
                            </div>
                            <div className="text-xs text-secondary">
                              {course.slotNote}
                            </div>
                          </td>

                          <td className="px-4 py-3.5">
                            <div className="text-on-surface">
                              {course.lead}
                            </div>
                            <div className="text-xs text-secondary">
                              {course.leadRole}
                            </div>
                          </td>

                          <td className="px-4 py-3.5">
                            <span className="inline-block rounded bg-surface-container px-2 py-0.5 text-xs font-medium text-on-surface">
                              {course.sections}
                            </span>
                          </td>

                          <td className="whitespace-nowrap px-4 py-3.5 text-right">
                            <button
                              onClick={(e) => {
                                e.stopPropagation();
                                setSelectedCourseCode(course.code);
                                openManager("curriculum");
                              }}
                              className="rounded px-2 py-1 text-label-md text-primary transition hover:bg-surface-container"
                            >
                              Rules
                            </button>

                            <button
                              onClick={(e) => {
                                e.stopPropagation();
                                setSelectedCourseCode(course.code);
                                openManager("subjects");
                              }}
                              className="rounded px-2 py-1 text-label-md text-secondary transition hover:bg-surface-container hover:text-on-surface"
                            >
                              Edit
                            </button>
                          </td>
                        </tr>
                      );
                    })
                  )}
                </tbody>
              </table>
            </div>

            <div className="flex items-center justify-between border-t border-outline-variant bg-surface-container px-4 py-3 text-body-sm text-secondary">
              <span>
                Showing {filteredCourses.length === 0 ? 0 : (page - 1) * pageSize + 1}–{Math.min(page * pageSize, filteredCourses.length)} of {filteredCourses.length} mapped subjects
              </span>

              <div className="flex items-center gap-2">
                <button
                  disabled={page <= 1}
                  onClick={() => setPage((current) => Math.max(1, current - 1))}
                  className="rounded border border-outline-variant bg-surface-container-lowest px-3 py-1 text-on-surface opacity-50"
                >
                  Previous
                </button>
                {Array.from({ length: pageCount }, (_, index) => index + 1).map((pageNumber) => (
                  <button
                    key={pageNumber}
                    type="button"
                    onClick={() => setPage(pageNumber)}
                    aria-current={pageNumber === page ? "page" : undefined}
                    className={`rounded px-3 py-1 font-semibold ${pageNumber === page ? "bg-primary text-on-primary" : "border border-outline-variant bg-surface-container-lowest text-on-surface"}`}
                  >
                    {pageNumber}
                  </button>
                ))}
                <button
                  disabled={page >= pageCount}
                  onClick={() => setPage((current) => Math.min(pageCount, current + 1))}
                  className="rounded border border-outline-variant bg-surface-container-lowest px-3 py-1 text-on-surface opacity-50"
                >
                  Next
                </button>
              </div>
            </div>
          </div>

          {/* Course details */}
          {selectedCourse ? (
            <CourseDetails
              course={selectedCourse}
            onAction={(message) => message.includes("Constraint") ? openManager("curriculum") : openManager("subjects")}
            />
          ) : (
            <div className="rounded-xl border border-outline-variant bg-surface-container-lowest p-6 text-sm text-secondary shadow-sm">
              Select a curriculum subject to inspect its details.
            </div>
          )}
        </section>
      </main>

      {modal && (
        <Modal title={modal.title} onClose={() => setModal(null)} wide={modal.wide}>
          {modal.content}
        </Modal>
      )}
    </div>
  );
}

function Filter({ label, value, options, onChange }) {
  return (
    <div className="relative inline-flex items-center">
      <span className="mr-2 text-body-sm text-secondary">{label}</span>
      <select
        value={value}
        onChange={(e) => onChange(e.target.value)}
        className="h-9 rounded-lg border border-outline-variant bg-surface-container-lowest px-3 pr-8 text-label-md text-on-surface focus:border-primary-container focus:ring-1 focus:ring-primary-container"
      >
        {options.map((option) => (
          <option key={option}>{option}</option>
        ))}
      </select>
    </div>
  );
}

function CourseDetails({ course, onAction }) {
  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-col gap-5 rounded-xl border border-outline-variant bg-surface-container-lowest p-5 shadow-sm">
        <div className="border-b border-outline-variant pb-4">
          <div className="flex items-center justify-between gap-3">
            <span className="inline-flex items-center gap-1.5 rounded-md border border-outline-variant bg-surface-container-high px-2.5 py-1 text-label-sm font-bold text-primary">
              <Icon className="text-xs">auto_stories</Icon>
              Selected Course
            </span>
            <span className="text-label-sm font-medium text-secondary">
              {course.semester}
            </span>
          </div>

          <h3 className="mt-2 text-headline-sm font-bold text-on-surface">
            {course.code}: {course.name}
          </h3>
          <p className="mt-0.5 text-body-sm text-secondary">
            {course.type} • {course.credits} Credits •{" "}
            {course.mandatory == null ? "Requirement not configured" : course.mandatory ? "Mandatory" : "Elective"}
          </p>
        </div>

        {/* Constraints */}
        <div className="flex flex-col gap-3 rounded-lg border border-outline-variant bg-surface-container-low p-4">
          <div className="flex items-center justify-between">
            <h4 className="flex items-center gap-2 text-label-md font-bold text-on-surface">
              <Icon className="text-base text-primary">tune</Icon>
              AI Scheduling Constraints
            </h4>
            <span className="rounded bg-surface-container px-2 py-0.5 text-xs font-semibold text-primary">
              Scheduling Rules
            </span>
          </div>

          <Rule icon="event_repeat" title="Required Slots:" main={course.rules?.slots ?? "Course-specific weekly slot rule"} note={course.rules?.spread ?? "Configured according to curriculum policy."} />
          <Rule icon="wb_sunny" title="Preferred Time Window:" main={course.rules?.window ?? "Morning / department-defined slots"} note={course.rules?.windowNote ?? "Soft constraint based on faculty and room availability."} />
          <Rule icon="meeting_room" title="Room Requirements:" main={course.rules?.room ?? "Room requirements are defined for this course."} note={course.rules?.targetRoom ? `Assigned Target: ${course.rules.targetRoom}` : "Target room is assigned by the solver."} primaryNote={Boolean(course.rules?.targetRoom)} />
        </div>

        {/* Lab */}
        <div className="rounded-lg border border-outline-variant bg-surface-container-lowest p-3.5">
          <div className="flex items-center justify-between">
            <span className="flex items-center gap-1.5 text-label-md font-bold text-tertiary">
              <Icon className="text-base">biotech</Icon>
              Linked Practical Component
            </span>
            <span className="rounded bg-tertiary-fixed px-2 py-0.5 text-xs font-semibold text-on-tertiary-fixed">
              {course.linkedLab?.code ?? "N/A"}
            </span>
          </div>

          <p className="mt-2 text-body-sm font-medium text-on-surface">
            {course.linkedLab?.description ??
              "No linked practical component is specified for this course."}
          </p>

          <div className="mt-2 flex flex-wrap items-center gap-3 text-xs text-secondary">
            <span>{course.linkedLab?.ratio ?? "Lab Ratio: —"}</span>
            <span>{course.linkedLab?.faculty ?? "Faculty supervision as configured"}</span>
          </div>
        </div>

        {/* Faculty */}
        <div className="flex flex-col gap-2 rounded-lg border border-outline-variant bg-surface-container-lowest p-3.5">
          <span className="flex items-center gap-1.5 text-label-md font-bold text-on-surface">
            <Icon className="text-base text-primary">person_outline</Icon>
            Faculty &amp; Teaching Assistant
          </span>

          {course.faculty?.length ? (
            course.faculty.map((person) => (
              <div
                key={person.name}
                className="flex items-center justify-between gap-3 border-t border-surface-container pt-2 first:border-0 first:pt-1"
              >
                <div>
                  <p className="font-semibold text-on-surface">{person.name}</p>
                  <p className="text-xs text-secondary">{person.role}</p>
                </div>
                <span
                  className={`rounded px-2 py-0.5 text-label-sm font-semibold ${
                    person.badge === "Primary"
                      ? "bg-surface-container text-primary"
                      : "bg-surface-container text-secondary"
                  }`}
                >
                  {person.badge}
                </span>
              </div>
            ))
          ) : (
            <p className="text-body-sm text-secondary">
              Faculty assignments will appear after curriculum mapping.
            </p>
          )}
        </div>

        {/* Students */}
        <div className="flex flex-col gap-2 rounded-lg border border-outline-variant bg-surface-container-lowest p-3.5">
          <span className="flex items-center gap-1.5 text-label-md font-bold text-on-surface">
            <Icon className="text-base text-primary">school</Icon>
            Enrolled Student Groups
          </span>

          <div className="grid grid-cols-2 gap-2 text-body-sm">
            {course.students?.length ? (
              course.students.map(([section, count]) => (
                <div
                  key={section}
                  className="rounded border border-outline-variant bg-surface-container p-2"
                >
                  <div className="text-label-md font-semibold">{section}</div>
                  <div className="text-xs text-secondary">{count}</div>
                </div>
              ))
            ) : (
              <div className="col-span-2 rounded bg-surface-container p-3 text-secondary">
                Student groups are managed at the section/batch level.
              </div>
            )}
          </div>
        </div>

        {/* Quick actions */}
        <div className="flex items-center gap-3 pt-2">
          <button
            onClick={() => onAction(`Constraint editor opened for ${course.code}.`)}
            className="flex flex-1 items-center justify-center gap-1.5 rounded-lg bg-primary-container px-3 py-2.5 text-label-md font-semibold text-on-primary shadow-sm transition hover:bg-primary active:scale-95"
          >
            <Icon className="text-base">tune</Icon>
            Configure Constraints
          </button>

          <button
            onClick={() => onAction(`Course editor opened for ${course.code}.`)}
            className="rounded-lg border border-outline-variant bg-surface-container-lowest px-4 py-2.5 text-label-md text-on-surface shadow-sm transition hover:bg-surface-container active:scale-95"
          >
            Edit Details
          </button>
        </div>
      </div>

      {/* Solver health */}
      <div className="flex items-center justify-between rounded-xl border border-outline-variant bg-surface-container-lowest p-4 shadow-sm">
        <div className="flex items-center gap-3">
          <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-surface-container-high text-primary">
            <Icon className="text-xl">psychology</Icon>
          </div>
          <div>
            <p className="text-label-md font-bold text-on-surface">
              Curriculum Feasibility Index
            </p>
            <p className="text-body-sm text-secondary">
              Generate a timetable to see solver status and conflicts.
            </p>
          </div>
        </div>

        <span className="rounded bg-surface-container-highest px-2.5 py-1 text-label-md font-bold text-primary">
          Not run
        </span>
      </div>
    </div>
  );
}

function Rule({ icon, title, main, note, primaryNote = false }) {
  return (
    <div className="flex items-start gap-2.5 text-body-sm">
      <Icon className="mt-0.5 text-lg text-secondary">{icon}</Icon>
      <div>
        <strong className="font-semibold text-on-surface">{title}</strong>{" "}
        <span>{main}</span>
        <p className={`mt-0.5 text-xs ${primaryNote ? "font-semibold text-primary" : "text-secondary"}`}>
          {note}
        </p>
      </div>
    </div>
  );
}
