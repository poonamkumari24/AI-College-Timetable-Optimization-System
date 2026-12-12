import { useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import FilterToolbar from './FilterToolbar'
import Inspector from './Inspector'
import StatusBanner from './StatusBanner'
import TimetableMatrix from './TimeTableMatrix'
import { timetableApi } from '../../services/timetableApi'

function messageFrom(error) {
  return error?.response?.data?.message || error?.message || 'The timetable request failed.'
}

function downloadBlob(blob, filename) {
  const url = window.URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  link.remove()
  window.setTimeout(() => window.URL.revokeObjectURL(url), 1000)
}

export default function TimetablePage({ search = '', onNotify = () => {} }) {
  const navigate = useNavigate()
  const [departments, setDepartments] = useState([])
  const [allPrograms, setAllPrograms] = useState([])
  const [allSemesters, setAllSemesters] = useState([])
  const [allSections, setAllSections] = useState([])
  const [faculty, setFaculty] = useState([])
  const [rooms, setRooms] = useState([])
  const [timeSlots, setTimeSlots] = useState([])
  const [years, setYears] = useState([])
  const [timetables, setTimetables] = useState([])
  const [versions, setVersions] = useState([])
  const [entries, setEntries] = useState([])
  const [summary, setSummary] = useState(null)
  const [validation, setValidation] = useState(null)
  const [currentTimetable, setCurrentTimetable] = useState(null)
  const [selectedTimetableId, setSelectedTimetableId] = useState('')
  const [selectedEntry, setSelectedEntry] = useState(null)
  const [selectedDepartmentId, setSelectedDepartmentId] = useState('')
  const [selectedProgramId, setSelectedProgramId] = useState('')
  const [selectedSemesterId, setSelectedSemesterId] = useState('')
  const [selectedSectionId, setSelectedSectionId] = useState('')
  const [academicYear, setAcademicYear] = useState('')
  const [view, setView] = useState('Weekly Section View')
  const [selectedResourceId, setSelectedResourceId] = useState('')
  const [sessionType, setSessionType] = useState('all')
  const [showInspector, setShowInspector] = useState(false)
  const [loadingReferences, setLoadingReferences] = useState(true)
  const [loadingTimetables, setLoadingTimetables] = useState(false)
  const [loadingSchedule, setLoadingSchedule] = useState(false)
  const [busy, setBusy] = useState(false)
  const [refreshKey, setRefreshKey] = useState(0)
  const [error, setError] = useState('')

  const programs = useMemo(
    () => allPrograms.filter((program) => !selectedDepartmentId
      || String(program.departmentId) === String(selectedDepartmentId)),
    [allPrograms, selectedDepartmentId],
  )
  const semesters = useMemo(
    () => allSemesters.filter((semester) => !selectedProgramId
      || String(semester.programId) === String(selectedProgramId)),
    [allSemesters, selectedProgramId],
  )
  const sections = useMemo(
    () => allSections.filter((section) => !selectedSemesterId
      || String(section.semesterId) === String(selectedSemesterId)),
    [allSections, selectedSemesterId],
  )

  useEffect(() => {
    let active = true
    async function loadReferenceData() {
      setLoadingReferences(true)
      setError('')
      try {
        const [
          departmentResponse,
          programResponse,
          semesterResponse,
          sectionResponse,
          facultyResponse,
          roomResponse,
          timeSlotResponse,
          publishedResponse,
        ] = await Promise.all([
          timetableApi.getDepartments(),
          timetableApi.getPrograms(),
          timetableApi.getSemesters(),
          timetableApi.getSections(),
          timetableApi.getFaculty(),
          timetableApi.getRooms(),
          timetableApi.getTimeSlots(),
          timetableApi.getPublishedTimetables(),
        ])
        if (!active) return
        setDepartments(departmentResponse.data)
        setAllPrograms(programResponse.data)
        setAllSemesters(semesterResponse.data)
        setAllSections(sectionResponse.data)
        setFaculty(facultyResponse.data)
        setRooms(roomResponse.data)
        setTimeSlots(timeSlotResponse.data)
        setYears([...new Set(publishedResponse.data
          .map((timetable) => timetable.academicYear)
          .filter(Boolean))].sort().reverse())
      } catch (requestError) {
        if (active) setError(messageFrom(requestError))
      } finally {
        if (active) setLoadingReferences(false)
      }
    }
    loadReferenceData()
    return () => { active = false }
  }, [])

  useEffect(() => {
    if (loadingReferences) return undefined
    let active = true
    async function loadPublishedTimetables() {
      setLoadingTimetables(true)
      setError('')
      const params = Object.fromEntries(Object.entries({
        departmentId: selectedDepartmentId,
        programId: selectedProgramId,
        semesterId: selectedSemesterId,
        sectionId: selectedSectionId,
        academicYear,
      }).filter(([, value]) => value))
      try {
        const response = await timetableApi.getPublishedTimetables(params)
        if (!active) return
        setTimetables(response.data)
        setSelectedTimetableId((current) => response.data.some(
          (timetable) => String(timetable.id) === String(current),
        ) ? current : response.data[0]?.id ? String(response.data[0].id) : '')
      } catch (requestError) {
        if (active) setError(messageFrom(requestError))
      } finally {
        if (active) setLoadingTimetables(false)
      }
    }
    loadPublishedTimetables()
    return () => { active = false }
  }, [
    loadingReferences,
    selectedDepartmentId,
    selectedProgramId,
    selectedSemesterId,
    selectedSectionId,
    academicYear,
    refreshKey,
  ])

  useEffect(() => {
    if (!selectedTimetableId) {
      setCurrentTimetable(null)
      setVersions([])
      setEntries([])
      setSummary(null)
      setValidation(null)
      setSelectedEntry(null)
      return undefined
    }
    let active = true
    async function loadSchedule() {
      setLoadingSchedule(true)
      setError('')
      const params = {}
      if (view === 'Weekly Section View' && selectedSectionId) params.sectionId = selectedSectionId
      if (view === 'Faculty View' && selectedResourceId) params.facultyId = selectedResourceId
      if (view === 'Room Utilization' && selectedResourceId) params.roomId = selectedResourceId
      try {
        const [
          timetableResponse,
          entriesResponse,
          versionsResponse,
          summaryResponse,
          validationResponse,
        ] = await Promise.all([
          timetableApi.getTimetable(selectedTimetableId),
          timetableApi.getTimetableEntries(selectedTimetableId, params),
          timetableApi.getTimetableVersions(selectedTimetableId),
          timetableApi.getTimetableSummary(selectedTimetableId),
          timetableApi.getTimetableValidation(selectedTimetableId),
        ])
        if (!active) return
        setCurrentTimetable(timetableResponse.data)
        setEntries(entriesResponse.data)
        setVersions(versionsResponse.data)
        setSummary(summaryResponse.data)
        setValidation(validationResponse.data)
        setSelectedEntry((current) => entriesResponse.data.find(
          (entry) => String(entry.id) === String(current?.id),
        ) || null)
      } catch (requestError) {
        if (active) setError(messageFrom(requestError))
      } finally {
        if (active) setLoadingSchedule(false)
      }
    }
    loadSchedule()
    return () => { active = false }
  }, [selectedTimetableId, selectedSectionId, selectedResourceId, view, refreshKey])

  const visibleEntries = useMemo(() => entries.filter((entry) => {
    const lab = /LAB|PRACTICAL/i.test(String(entry.sessionType || ''))
    return sessionType === 'all' || (sessionType === 'lab' ? lab : !lab)
  }), [entries, sessionType])

  const reviseInScheduling = async () => {
    if (!currentTimetable || busy) return
    setBusy(true)
    setError('')
    try {
      const response = await timetableApi.createTimetableRevision(currentTimetable.id)
      onNotify(`Revision draft created from timetable version ${currentTimetable.versionNumber}.`)
      navigate(`/scheduling?draftId=${response.data.id}`)
    } catch (requestError) {
      setError(messageFrom(requestError))
    } finally {
      setBusy(false)
    }
  }

  const exportCsv = async () => {
    if (!currentTimetable || busy) return
    setBusy(true)
    setError('')
    try {
      const response = await timetableApi.exportTimetable(currentTimetable.id)
      downloadBlob(response.data, `timetable-${currentTimetable.id}-v${currentTimetable.versionNumber}.csv`)
    } catch (requestError) {
      setError(messageFrom(requestError))
    } finally {
      setBusy(false)
    }
  }

  const filteredTimetables = timetables
  const activeFaculty = faculty.filter((item) => !item.status || item.status === 'ACTIVE')
  const activeRooms = rooms.filter((item) => !item.status || item.status === 'ACTIVE')
  const selectedTimetable = currentTimetable || timetables.find(
    (timetable) => String(timetable.id) === String(selectedTimetableId),
  )
  const loading = loadingReferences || loadingTimetables || loadingSchedule

  return (
    <>
      <FilterToolbar
        view={view}
        setView={(nextView) => { setView(nextView); setSelectedResourceId('') }}
        departments={departments}
        programs={programs}
        semesters={semesters}
        sections={sections}
        years={years}
        selectedDepartmentId={selectedDepartmentId}
        setSelectedDepartmentId={(id) => {
          setSelectedDepartmentId(id)
          setSelectedProgramId('')
          setSelectedSemesterId('')
          setSelectedSectionId('')
        }}
        selectedProgramId={selectedProgramId}
        setSelectedProgramId={(id) => {
          setSelectedProgramId(id)
          setSelectedSemesterId('')
          setSelectedSectionId('')
        }}
        selectedSemesterId={selectedSemesterId}
        setSelectedSemesterId={(id) => {
          setSelectedSemesterId(id)
          setSelectedSectionId('')
        }}
        selectedSectionId={selectedSectionId}
        setSelectedSectionId={setSelectedSectionId}
        academicYear={academicYear}
        setAcademicYear={setAcademicYear}
        faculty={activeFaculty}
        rooms={activeRooms}
        selectedResourceId={selectedResourceId}
        setSelectedResourceId={setSelectedResourceId}
        sessionType={sessionType}
        setSessionType={setSessionType}
        onRefresh={() => setRefreshKey((key) => key + 1)}
        onExport={exportCsv}
        onPrint={() => window.print()}
        onRevise={reviseInScheduling}
        hasTimetable={Boolean(currentTimetable)}
        busy={busy || loading}
      />

      <StatusBanner
        timetable={selectedTimetable}
        summary={summary}
        validation={validation}
        onWarnings={() => onNotify(validation?.conflicts?.map((conflict) => conflict.message).join(' ') || 'No validation details are available.')}
      />

      {error && (
        <div role="alert" className="mx-4 mt-3 rounded-lg border border-error/30 bg-error-container/40 px-4 py-3 text-sm text-error sm:mx-6">
          {error}
        </div>
      )}

      {filteredTimetables.length > 0 && (
        <div className="flex flex-wrap items-center gap-3 border-b border-outline-variant bg-surface-container-lowest px-4 py-2 sm:px-6">
          <label className="flex items-center gap-2 text-sm text-on-surface-variant">
            Published timetable
            <select
              value={selectedTimetableId}
              onChange={(event) => {
                setSelectedTimetableId(event.target.value)
                setSelectedEntry(null)
              }}
              className="max-w-72 rounded border border-outline-variant bg-surface-container-lowest px-2 py-1 font-semibold text-on-surface"
            >
              {filteredTimetables.map((timetable) => (
                <option key={timetable.id} value={timetable.id}>
                  {timetable.name || timetable.semester} · {timetable.academicYear} · v{timetable.versionNumber}
                </option>
              ))}
            </select>
          </label>
          {versions.length > 1 && (
            <label className="flex items-center gap-2 text-sm text-on-surface-variant">
              Version history
              <select
                value={selectedTimetableId}
                onChange={(event) => {
                  setSelectedTimetableId(event.target.value)
                  setSelectedEntry(null)
                }}
                className="rounded border border-outline-variant bg-surface-container-lowest px-2 py-1 font-semibold text-on-surface"
              >
                {versions.map((version) => (
                  <option key={version.id} value={version.id}>
                    v{version.versionNumber} · {version.status} · {version.publishedAt
                      ? new Date(version.publishedAt).toLocaleDateString()
                      : 'Legacy'}
                  </option>
                ))}
              </select>
            </label>
          )}
          {loading && <span className="text-xs text-on-surface-variant">Loading timetable…</span>}
        </div>
      )}

      <div className="flex min-h-0 flex-1 overflow-hidden">
        <main className="flex min-w-0 flex-1 flex-col gap-3 overflow-auto bg-background p-4 sm:p-5">
          {!loadingReferences && !loadingTimetables && !filteredTimetables.length ? (
            <div className="m-auto max-w-lg rounded-xl border border-outline-variant bg-surface-container-lowest p-6 text-center shadow-sm">
              <h1 className="text-lg font-bold text-on-surface">No published timetable matches these filters</h1>
              <p className="mt-2 text-sm text-on-surface-variant">
                Timetable views contain published schedules only. Create or revise a draft in Scheduling, validate it, then publish it here.
              </p>
              <button
                onClick={() => navigate('/scheduling')}
                className="mt-4 rounded bg-primary px-4 py-2 text-sm font-semibold text-on-primary"
              >
                Open Scheduling
              </button>
            </div>
          ) : currentTimetable ? (
            <>
              <div className="text-xs text-on-surface-variant">
                Current view: <span className="font-semibold text-primary">{view}</span>
                <span> · Published schedules are read-only</span>
              </div>
              <TimetableMatrix
                entries={visibleEntries}
                timeSlots={timeSlots}
                search={search}
                onSelect={(entry) => {
                  setSelectedEntry(entry)
                  setShowInspector(true)
                }}
                selectedEntryId={selectedEntry?.id}
              />
            </>
          ) : loading ? (
            <div className="m-auto text-sm text-on-surface-variant">Loading published timetable…</div>
          ) : null}
        </main>
        {showInspector && (
          <Inspector
            entry={selectedEntry}
            timetable={currentTimetable}
            onClose={() => setShowInspector(false)}
            onRevise={reviseInScheduling}
          />
        )}
      </div>
    </>
  )
}
