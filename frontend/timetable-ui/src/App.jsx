import { useEffect, useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import Sidebar from './components/layout/Sidebar'
import Topbar from './components/layout/Topbar'
import TimetablePage from './components/timetable/TimetablePage'
import Dashboard from './pages/dashboard/Dashboard'
import FacultyManagement from './components/faculty/FacultyManagement'
import RoomsLabs from './components/rooms/RoomsLabs'
import AcademicStructure from './components/academic/AcademicStructure'
import AvailabilityPage from './components/availability/AvailabilityPage'
import SchedulingPage from './components/scheduling/SchedulingPage'

const navPaths = {
  Dashboard: '/dashboard',
  Academic: '/academic',
  Faculty: '/faculty',
  'Rooms & Labs': '/rooms-labs',
  Availability: '/availability',
  Scheduling: '/scheduling',
  Timetable: '/',
  'AI Assistant': '/ai-assistant',
  Conflicts: '/conflicts',
  Analytics: '/analytics',
  Reports: '/reports',
  Settings: '/settings',
}

const navLabels = Object.fromEntries(
  Object.entries(navPaths).map(([label, path]) => [path, label]),
)

function SectionPage({ title }) {
  return (
    <main className="flex-1 overflow-y-auto bg-background p-6">
      <h1 className="text-headline-lg font-bold text-on-surface">{title}</h1>
      <p className="mt-2 text-body-md text-on-surface-variant">
        The {title} page is not available yet.
      </p>
    </main>
  )
}


function Toast({ message, onClose }) {
  if (!message) return null
  return (
    <div className="fixed bottom-5 left-1/2 z-[100] -translate-x-1/2 rounded-lg border border-outline-variant bg-on-surface px-4 py-3 text-sm text-white shadow-xl">
      <div className="flex items-center gap-3">
        <span>{message}</span>
        <button onClick={onClose} className="text-xs text-white/70 hover:text-white">Dismiss</button>
      </div>
    </div>
  )
}

export default function App() {
  const location = useLocation()
  const navigate = useNavigate()
  const activeNav = navLabels[location.pathname] ?? 'Timetable'
  const [search, setSearch] = useState('')
  const [toast, setToast] = useState('')
  const [showMobileNav, setShowMobileNav] = useState(false)

  useEffect(() => {
    const handleKeyDown = (event) => {
      if (event.key === 'Escape') {
        setShowMobileNav(false)
      }
    }

    window.addEventListener('keydown', handleKeyDown)
    return () => window.removeEventListener('keydown', handleKeyDown)
  }, [])

  const showToast = (message) => {
    setToast(message)
    window.clearTimeout(window.__timetableToast)
    window.__timetableToast = window.setTimeout(() => setToast(''), 2600)
  }

  const navigateTo = (item) => {
    const path = navPaths[item]
    if (!path) return
    navigate(path)
    setShowMobileNav(false)
    showToast(`${item} selected`)
  }

  const handleDashboardAction = (action) => {
    const destinations = {
      generate: 'Scheduling',
      import: 'Academic',
      conflicts: 'Timetable',
      assistant: 'Scheduling',
      rebalance: 'Scheduling',
      rooms: 'Rooms & Labs',
      timetable: 'Timetable',
      faculty: 'Faculty',
      academic: 'Academic',
      scheduling: 'Scheduling',
      'rooms & labs': 'Rooms & Labs',
      availability: 'Availability',
      'ai assistant': 'AI Assistant',
    }
    const destination = destinations[action.toLowerCase()] ?? action
    navigateTo(destination)
    if (action === 'assistant') {
      showToast('The AI Assistant service is not configured; use Scheduling for the available optimizer.')
    } else if (action === 'import') {
      showToast('Bulk import is not available; Academic opens the existing record-management tools.')
    } else if (action === 'generate') {
      showToast('Select or create a schedule draft in Scheduling to run the optimizer.')
    }
  }

  const handleShellOptimize = () => {
    if (activeNav === 'Scheduling') {
      showToast('Run the CP-SAT optimizer from the active schedule draft.')
      return
    }
    navigateTo('Scheduling')
    showToast(activeNav === 'Timetable'
      ? 'Published timetables are read-only. Create or optimize a draft in Scheduling.'
      : 'Open Scheduling to create a draft and run the optimizer.')
  }

  return (
    <div className="flex min-h-screen overflow-hidden bg-background text-on-surface">
      {showMobileNav && <button type="button" aria-label="Close navigation" onClick={() => setShowMobileNav(false)} className="mobile-nav-backdrop fixed inset-0 z-[35] bg-slate-950/30" />}
      <Sidebar activeNav={activeNav} onNavChange={navigateTo} onOptimize={handleShellOptimize} onAction={showToast} mobileOpen={showMobileNav} onClose={() => setShowMobileNav(false)} />

      <div className="desktop-main-offset flex h-screen min-w-0 flex-1 flex-col overflow-hidden">
        <Topbar onSearch={setSearch} onAction={showToast} onNavigate={navigateTo} onOptimize={handleShellOptimize} onOpenNavigation={() => setShowMobileNav(true)} onSwitchRole={() => showToast('Role switching requires an authentication provider, which is not configured.')} />
        {activeNav === 'Dashboard' ? (
            <Dashboard onOptimize={handleShellOptimize} onAction={handleDashboardAction} search={search} />
        ) : activeNav === 'Faculty' ? (
          <FacultyManagement onNavigate={navigateTo} />
        ) : activeNav === 'Academic' ? (
          <AcademicStructure onNavigate={navigateTo} />
        ) : activeNav === 'Rooms & Labs' ? (
            <RoomsLabs onOptimize={handleShellOptimize} />
        ) : activeNav === 'Availability' ? (
            <AvailabilityPage onOptimize={handleShellOptimize} onNotify={showToast} />
        ) : activeNav === 'Scheduling' ? (
          <SchedulingPage onNotify={showToast} />
        ) : activeNav === 'Timetable' ? (
          <TimetablePage search={search} onNotify={showToast} />
        ) : <SectionPage title={activeNav} />}
      </div>

      <Toast message={toast} onClose={() => setToast('')} />
    </div>
  )
}