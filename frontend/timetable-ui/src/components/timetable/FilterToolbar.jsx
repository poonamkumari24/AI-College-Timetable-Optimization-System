import Icon from '../common/Icon'

const views = ['Weekly Section View', 'Faculty View', 'Room Utilization']

function FilterSelect({ label, value, options, onChange, disabled = false, getLabel }) {
  return (
    <label className="flex items-center gap-1.5 rounded border border-outline-variant bg-surface-container-lowest px-2.5 py-1 text-label-sm text-on-surface">
      <span className="text-on-surface-variant">{label}</span>
      <select
        value={value}
        disabled={disabled}
        onChange={(event) => onChange(event.target.value)}
        className="max-w-40 bg-transparent font-semibold outline-none disabled:text-on-surface-variant"
      >
        <option value="">All</option>
        {options.map((option) => (
          <option key={option.id} value={option.id}>{getLabel(option)}</option>
        ))}
      </select>
    </label>
  )
}

export default function FilterToolbar({
  view,
  setView,
  departments,
  programs,
  semesters,
  sections,
  years,
  selectedDepartmentId,
  setSelectedDepartmentId,
  selectedProgramId,
  setSelectedProgramId,
  selectedSemesterId,
  setSelectedSemesterId,
  selectedSectionId,
  setSelectedSectionId,
  academicYear,
  setAcademicYear,
  faculty,
  rooms,
  selectedResourceId,
  setSelectedResourceId,
  sessionType,
  setSessionType,
  onRefresh,
  onExport,
  onPrint,
  onRevise,
  hasTimetable,
  busy,
}) {
  const resourceOptions = view === 'Faculty View' ? faculty : rooms

  return (
    <div className="flex flex-shrink-0 flex-wrap items-center justify-between gap-3 border-b border-outline-variant bg-surface-container-lowest px-4 py-2.5 sm:px-6">
      <div className="flex flex-wrap items-center gap-2">
        <FilterSelect
          label="Dept:"
          value={selectedDepartmentId}
          options={departments}
          onChange={setSelectedDepartmentId}
          getLabel={(item) => item.name}
        />
        <FilterSelect
          label="Program:"
          value={selectedProgramId}
          options={programs}
          onChange={setSelectedProgramId}
          getLabel={(item) => item.name}
        />
        <FilterSelect
          label="Semester:"
          value={selectedSemesterId}
          options={semesters}
          onChange={setSelectedSemesterId}
          getLabel={(item) => `Semester ${item.semesterNumber}`}
        />
        <FilterSelect
          label="Section:"
          value={selectedSectionId}
          options={sections}
          onChange={setSelectedSectionId}
          getLabel={(item) => item.name}
        />
        <FilterSelect
          label="Year:"
          value={academicYear}
          options={years.map((year) => ({ id: year, label: year }))}
          onChange={setAcademicYear}
          getLabel={(item) => item.label}
        />

        <div className="flex items-center rounded border border-outline-variant bg-surface-container p-0.5">
          {views.map((item) => (
            <button
              key={item}
              onClick={() => setView(item)}
              className={`rounded px-2.5 py-1 text-label-sm ${view === item
                ? 'bg-surface-container-lowest font-semibold text-primary shadow-sm'
                : 'text-on-surface-variant hover:text-on-surface'}`}
            >
              {item}
            </button>
          ))}
        </div>
        {view !== 'Weekly Section View' && (
          <FilterSelect
            label={view === 'Faculty View' ? 'Faculty:' : 'Room:'}
            value={selectedResourceId}
            options={resourceOptions}
            onChange={setSelectedResourceId}
            getLabel={(item) => item.name}
          />
        )}
      </div>

      <div className="flex flex-wrap items-center gap-2">
        <label className="flex items-center gap-1.5 rounded border border-outline-variant px-2.5 py-1 text-label-sm text-on-surface">
          <Icon name="filter_list" className="text-sm text-on-surface-variant" />
          <span>Type</span>
          <select
            value={sessionType}
            onChange={(event) => setSessionType(event.target.value)}
            className="bg-transparent font-semibold outline-none"
          >
            <option value="all">All</option>
            <option value="theory">Theory</option>
            <option value="lab">Lab / Practical</option>
          </select>
        </label>
        <button
          onClick={onRefresh}
          disabled={busy}
          className="flex items-center gap-1 rounded border border-outline-variant px-2.5 py-1 text-label-sm text-on-surface hover:bg-surface-container disabled:opacity-50"
        >
          <Icon name="refresh" className="text-sm" />
          <span>Refresh</span>
        </button>
        <button
          onClick={onExport}
          disabled={!hasTimetable || busy}
          className="flex items-center gap-1 rounded border border-outline-variant px-2.5 py-1 text-label-sm text-on-surface hover:bg-surface-container disabled:opacity-50"
        >
          <Icon name="file_download" className="text-sm" />
          <span>Export CSV</span>
        </button>
        <button
          onClick={onPrint}
          disabled={!hasTimetable}
          className="flex items-center gap-1 rounded border border-outline-variant px-2.5 py-1 text-label-sm text-on-surface hover:bg-surface-container disabled:opacity-50"
        >
          <Icon name="print" className="text-sm" />
          <span>Print</span>
        </button>
        <button
          onClick={onRevise}
          disabled={!hasTimetable || busy}
          className="flex items-center gap-1 rounded bg-primary px-2.5 py-1 text-label-sm font-semibold text-on-primary shadow-sm hover:bg-primary-container disabled:opacity-50"
        >
          <Icon name="edit_calendar" className="text-sm" />
          <span>Revise in Scheduling</span>
        </button>
      </div>
    </div>
  )
}
