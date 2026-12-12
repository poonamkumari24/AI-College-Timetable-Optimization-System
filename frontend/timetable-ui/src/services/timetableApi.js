import axios from "axios";

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || "/api",
});

export const timetableApi = {
  getDashboardSummary: (params, signal) =>
    api.get("/dashboard/summary", { params, signal }),
  getDashboardActivities: (params, signal) =>
    api.get("/dashboard/activities", { params, signal }),
  getDashboardNotifications: (params, signal) =>
    api.get("/dashboard/notifications", { params, signal }),
  markDashboardNotificationRead: (id) =>
    api.patch(`/dashboard/notifications/${id}/read`),
  markAllDashboardNotificationsRead: () =>
    api.patch("/dashboard/notifications/read-all"),
  getFaculty: (params) => api.get("/faculty", { params }),
  getFacultyById: (id) => api.get(`/faculty/${id}`),
  createFaculty: (payload) => api.post("/faculty", payload),
  updateFaculty: (id, payload) => api.put(`/faculty/${id}`, payload),
  updateFacultyStatus: (id, status) => api.patch(`/faculty/${id}/status`, { status }),
  deleteFaculty: (id) => api.delete(`/faculty/${id}`),
  getFacultySubjects: (facultyId) => api.get(`/faculty-subjects/faculty/${facultyId}`),
  getFacultySubjectAssignments: () => api.get("/faculty-subjects"),
  assignFacultySubject: (payload) => api.post("/faculty-subjects", payload),
  deleteFacultySubject: (id) => api.delete(`/faculty-subjects/${id}`),
  getFacultyTeachingAssignments: () => api.get("/faculty-teaching-assignments"),
  assignFacultyTeachingRequirement: (payload) => api.post("/faculty-teaching-assignments", payload),
  deleteFacultyTeachingAssignment: (id) => api.delete(`/faculty-teaching-assignments/${id}`),
  getFacultyAvailability: (facultyId) => api.get(`/faculty/${facultyId}/availability`),
  getAllFacultyAvailability: () => api.get("/faculty-availability"),
  createFacultyAvailability: (facultyId, payload) => api.post(`/faculty/${facultyId}/availability`, payload),
  updateFacultyAvailability: (id, payload) => api.put(`/faculty-availability/${id}`, payload),
  deleteFacultyAvailability: (id) => api.delete(`/faculty-availability/${id}`),
  getFacultyTimetable: (facultyId) => api.get("/timetable-entries", { params: { facultyId } }),
  getFacultyAvailabilityWeekly: (facultyId, semesterId) =>
    api.get(`/availability/faculty/${facultyId}/weekly`, { params: { semesterId } }),
  saveFacultyAvailabilityDraft: (facultyId, payload) =>
    api.post(`/availability/faculty/${facultyId}/draft`, payload),
  submitFacultyAvailability: (facultyId, payload) =>
    api.post(`/availability/faculty/${facultyId}/submit`, payload),
  validateFacultyAvailability: (facultyId, payload) =>
    api.post(`/availability/validate/faculty/${facultyId}`, payload),
  getAvailabilitySubmissions: (params) => api.get("/availability/submissions", { params }),
  getAvailabilitySubmission: (facultyId, semesterId) =>
    api.get(`/availability/submissions/${facultyId}`, { params: { semesterId } }),
  verifyAvailabilitySubmission: (facultyId, payload) =>
    api.put(`/availability/submissions/${facultyId}/verify`, payload),
  exemptAvailabilitySubmission: (facultyId, payload) =>
    api.put(`/availability/submissions/${facultyId}/exempt`, payload),
  getAvailabilitySummary: (semesterId) =>
    api.get("/availability/summary", { params: { semesterId } }),
  getSchedulingConstraints: () => api.get("/availability/constraints"),
  updateSchedulingConstraints: (payload) => api.put("/availability/constraints", payload),
  getFacilityBlackouts: (params) => api.get("/availability/blackouts", { params }),
  getFacilityBlackout: (id) => api.get(`/availability/blackouts/${id}`),
  getFacilityBlackoutsForRoom: (roomId, semesterId) =>
    api.get(`/availability/blackouts/facility/${roomId}`, { params: { semesterId } }),
  checkFacilityBlackout: (params) => api.get("/availability/blackouts/check", { params }),
  createFacilityBlackout: (payload) => api.post("/availability/blackouts", payload),
  updateFacilityBlackout: (id, payload) => api.put(`/availability/blackouts/${id}`, payload),
  deleteFacilityBlackout: (id) => api.delete(`/availability/blackouts/${id}`),
  getTimeSlots: () => api.get("/time-slots"),
  createTimeSlot: (payload) => api.post("/time-slots", payload),
  exportAvailability: (params) => api.get("/availability/export", {
    params,
    responseType: "blob",
  }),
  getRooms: (params) => api.get("/rooms", { params }),
  getRoomById: (id) => api.get(`/rooms/${id}`),
  createRoom: (payload) => api.post("/rooms", payload),
  updateRoom: (id, payload) => api.put(`/rooms/${id}`, payload),
  deleteRoom: (id) => api.delete(`/rooms/${id}`),
  getRoomSummary: () => api.get("/rooms/summary"),
  getRoomEquipment: (roomId) => api.get(`/rooms/${roomId}/equipment`),
  addRoomEquipment: (roomId, payload) => api.post(`/rooms/${roomId}/equipment`, payload),
  updateRoomEquipment: (roomId, equipmentId, payload) =>
    api.put(`/rooms/${roomId}/equipment/${equipmentId}`, payload),
  deleteRoomEquipment: (roomId, equipmentId) =>
    api.delete(`/rooms/${roomId}/equipment/${equipmentId}`),
  getRoomTimetable: (roomId) => api.get(`/rooms/${roomId}/timetable`),
  getRoomSchedule: (roomId, dayOfWeek) =>
    api.get(`/rooms/${roomId}/schedule`, { params: { dayOfWeek } }),
  getRoomUtilization: (roomId) => api.get(`/rooms/${roomId}/utilization`),
  checkRoomConflicts: (roomId) => api.post(`/rooms/${roomId}/conflict-check`),
  getDepartments: () => api.get("/departments"),
  createDepartment: (payload) => api.post("/departments", payload),
  updateDepartment: (id, payload) => api.put(`/departments/${id}`, payload),
  deleteDepartment: (id) => api.delete(`/departments/${id}`),
  getPrograms: () => api.get("/programs"),
  createProgram: (payload) => api.post("/programs", payload),
  updateProgram: (id, payload) => api.put(`/programs/${id}`, payload),
  deleteProgram: (id) => api.delete(`/programs/${id}`),
  getSemesters: (params, signal) => api.get("/semesters", { params, signal }),
  createSemester: (payload) => api.post("/semesters", payload),
  updateSemester: (id, payload) => api.put(`/semesters/${id}`, payload),
  deleteSemester: (id) => api.delete(`/semesters/${id}`),
  getSections: () => api.get("/sections"),
  createSection: (payload) => api.post("/sections", payload),
  updateSection: (id, payload) => api.put(`/sections/${id}`, payload),
  deleteSection: (id) => api.delete(`/sections/${id}`),
  getSubjects: () => api.get("/subjects"),
  createSubject: (payload) => api.post("/subjects", payload),
  updateSubject: (id, payload) => api.put(`/subjects/${id}`, payload),
  deleteSubject: (id) => api.delete(`/subjects/${id}`),
  getSectionSubjects: () => api.get("/section-subjects"),
  createSectionSubject: (payload) => api.post("/section-subjects", payload),
  deleteSectionSubject: (id) => api.delete(`/section-subjects/${id}`),
  generate: (payload) => api.post("/timetables/generate", payload),
  getPublishedTimetables: (params) => api.get("/timetables/published", { params }),
  getLatestPublishedTimetable: (params) => api.get("/timetables/latest", { params }),
  getTimetable: (timetableId) => api.get(`/timetables/${timetableId}`),
  getTimetableEntries: (timetableId, params) =>
    api.get(`/timetables/${timetableId}/entries`, { params }),
  getTimetableVersions: (timetableId) => api.get(`/timetables/${timetableId}/versions`),
  getTimetableSummary: (timetableId) => api.get(`/timetables/${timetableId}/summary`),
  getTimetableValidation: (timetableId) => api.get(`/timetables/${timetableId}/validate`),
  exportTimetable: (timetableId) =>
    api.get(`/timetables/${timetableId}/export.csv`, { responseType: "blob" }),
  getScheduleDrafts: (params) => api.get("/scheduling/drafts", { params }),
  createScheduleDraft: (payload) => api.post("/scheduling/drafts", payload),
  checkScheduleReadiness: (payload) => api.post("/scheduling/readiness", payload),
  generateSchedule: (payload) => api.post("/scheduling/generate", payload),
  createTimetableRevision: (timetableId) =>
    api.post(`/scheduling/drafts/from-timetable/${timetableId}`),
  getScheduleDraft: (draftId) => api.get(`/scheduling/drafts/${draftId}`),
  getScheduleSummary: (draftId) => api.get(`/scheduling/drafts/${draftId}/summary`),
  getDraftAssignments: (draftId) => api.get(`/scheduling/drafts/${draftId}/assignments`),
  getUnassignedRequirements: (draftId) => api.get(`/scheduling/drafts/${draftId}/unassigned`),
  createDraftAssignment: (draftId, payload) =>
    api.post(`/scheduling/drafts/${draftId}/assignments`, payload),
  updateDraftAssignment: (draftId, assignmentId, payload) =>
    api.put(`/scheduling/drafts/${draftId}/assignments/${assignmentId}`, payload),
  deleteDraftAssignment: (draftId, assignmentId) =>
    api.delete(`/scheduling/drafts/${draftId}/assignments/${assignmentId}`),
  optimizeScheduleDraft: (draftId) => api.post(`/scheduling/drafts/${draftId}/optimize`),
  getScheduleRuns: (draftId) => api.get(`/scheduling/drafts/${draftId}/runs`),
  getScheduleRunLogs: (runId) => api.get(`/scheduling/runs/${runId}/logs`),
  validateScheduleDraft: (draftId) => api.post(`/scheduling/drafts/${draftId}/validate`),
  publishScheduleDraft: (draftId) => api.post(`/scheduling/drafts/${draftId}/publish`),
  undoScheduleDraft: (draftId) => api.post(`/scheduling/drafts/${draftId}/undo`),
  resetScheduleDraft: (draftId) => api.post(`/scheduling/drafts/${draftId}/reset`),
  exportScheduleDraft: (draftId) =>
    api.get(`/scheduling/drafts/${draftId}/export.csv`, { responseType: "blob" }),
};
