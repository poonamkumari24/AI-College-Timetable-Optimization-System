package com.timetable_api.service;

import com.timetable_api.dto.response.DashboardActivityResponse;
import com.timetable_api.dto.response.DashboardNotificationInboxResponse;
import com.timetable_api.dto.response.DashboardNotificationResponse;
import com.timetable_api.entity.DashboardActivity;
import com.timetable_api.entity.DashboardNotification;
import com.timetable_api.entity.DashboardNotificationType;
import com.timetable_api.exception.ResourceNotFoundException;
import com.timetable_api.repository.DashboardActivityRepository;
import com.timetable_api.repository.DashboardNotificationRepository;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardActivityService {
    private final DashboardActivityRepository activityRepository;
    private final DashboardNotificationRepository notificationRepository;

    public DashboardActivityService(
            DashboardActivityRepository activityRepository,
            DashboardNotificationRepository notificationRepository) {
        this.activityRepository = activityRepository;
        this.notificationRepository = notificationRepository;
    }

    @Transactional(readOnly = true)
    public Page<DashboardActivityResponse> getActivities(
            String module, LocalDateTime fromTime, LocalDateTime toTime, Pageable pageable) {
        if (fromTime != null && toTime != null && fromTime.isAfter(toTime)) {
            throw new IllegalArgumentException("Activity start time must not be after end time.");
        }
        String selectedModule = module == null || module.isBlank() ? null : module.trim();
        return activityRepository.search(selectedModule, fromTime, toTime, pageable)
                .map(DashboardActivityService::toActivityResponse);
    }

    @Transactional(readOnly = true)
    public DashboardNotificationInboxResponse getNotifications(boolean unreadOnly, Pageable pageable) {
        Page<DashboardNotification> page = unreadOnly
                ? notificationRepository.findByReadFalseOrderByCreatedAtDesc(pageable)
                : notificationRepository.findAllByOrderByCreatedAtDesc(pageable);
        return new DashboardNotificationInboxResponse(
                page.getContent().stream().map(DashboardActivityService::toNotificationResponse).toList(),
                notificationRepository.countByReadFalse(),
                page.getTotalElements(),
                page.getNumber(),
                page.getTotalPages());
    }

    @Transactional
    public DashboardNotificationResponse markNotificationRead(Long notificationId) {
        DashboardNotification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Dashboard notification not found with id: " + notificationId));
        notification.markRead();
        return toNotificationResponse(notificationRepository.save(notification));
    }

    @Transactional
    public long markAllNotificationsRead() {
        return notificationRepository.markAllUnreadAsRead(LocalDateTime.now());
    }

    @Transactional
    public void recordSuccessfulMutation(String method, String requestUri) {
        String[] segments = Arrays.stream(requestUri.split("/"))
                .filter(segment -> !segment.isBlank())
                .toArray(String[]::new);
        if (segments.length < 2 || !"api".equals(segments[0]) || "dashboard".equals(segments[1])) return;

        String methodName = method.toUpperCase(Locale.ROOT);
        if (!methodName.equals("POST") && !methodName.equals("PUT")
                && !methodName.equals("PATCH") && !methodName.equals("DELETE")) return;

        String module = moduleName(segments[1], segments);
        Long relatedId = firstNumericSegment(segments);
        String operation = segments[segments.length - 1].toLowerCase(Locale.ROOT);
        String action = actionFor(methodName, operation);
        String entityType = entityType(segments[1], segments);
        DashboardActivity activity = new DashboardActivity();
        activity.setActionType(action);
        activity.setModule(module);
        activity.setRelatedEntityType(entityType);
        activity.setRelatedEntityId(relatedId);
        activity.setDescription(description(action, module, entityType, relatedId, operation));
        activityRepository.save(activity);

        notificationFor(methodName, segments, relatedId).ifPresent(notificationRepository::save);
    }

    private static Optional<DashboardNotification> notificationFor(
            String method, String[] segments, Long relatedId) {
        String path = "/" + String.join("/", segments);
        if ("POST".equals(method) && path.matches("/api/scheduling/drafts/\\d+/publish")) {
            return Optional.of(notification(
                    "Timetable published",
                    "A new timetable version was successfully published.",
                    DashboardNotificationType.TIMETABLE_UPDATE,
                    "SUCCESS",
                    "Timetable",
                    relatedId));
        }
        if ("POST".equals(method) && path.matches("/api/availability/faculty/\\d+/submit")) {
            return Optional.of(notification(
                    "Availability submitted",
                    "A faculty availability submission was received.",
                    DashboardNotificationType.INFORMATION,
                    "INFO",
                    "Availability",
                    relatedId));
        }
        if ("POST".equals(method) && "/api/availability/blackouts".equals(path)) {
            return Optional.of(notification(
                    "Facility blackout added",
                    "A facility blackout was added to the scheduling calendar.",
                    DashboardNotificationType.WARNING,
                    "WARNING",
                    "Rooms & Labs",
                    relatedId));
        }
        return Optional.empty();
    }

    private static DashboardNotification notification(
            String title,
            String message,
            DashboardNotificationType type,
            String severity,
            String module,
            Long relatedId) {
        DashboardNotification notification = new DashboardNotification();
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType(type);
        notification.setSeverity(severity);
        notification.setRelatedModule(module);
        notification.setRelatedEntityId(relatedId);
        return notification;
    }

    private static String actionFor(String method, String operation) {
        return switch (operation) {
            case "publish" -> "PUBLISHED";
            case "optimize" -> "OPTIMIZATION_STARTED";
            case "submit" -> "SUBMITTED";
            case "verify" -> "VERIFIED";
            case "exempt" -> "EXEMPTED";
            case "undo" -> "UNDONE";
            case "reset" -> "RESET";
            default -> switch (method) {
                case "POST" -> "CREATED";
                case "PUT", "PATCH" -> "UPDATED";
                case "DELETE" -> "DELETED";
                default -> "CHANGED";
            };
        };
    }

    private static String description(
            String action, String module, String entityType, Long relatedId, String operation) {
        if ("PUBLISHED".equals(action)) return "Published timetable from scheduling draft #" + relatedId + ".";
        if ("OPTIMIZATION_STARTED".equals(action)) return "Started schedule optimization for draft #" + relatedId + ".";
        if ("SUBMITTED".equals(action)) return "Submitted faculty availability for faculty #" + relatedId + ".";
        String entity = entityType == null ? module.toLowerCase(Locale.ROOT) + " record" : entityType;
        String subject = relatedId == null ? entity : entity + " #" + relatedId;
        return action.charAt(0) + action.substring(1).toLowerCase(Locale.ROOT) + " " + subject + ".";
    }

    private static String moduleName(String apiModule, String[] segments) {
        if ("faculty".equals(apiModule)
                && Arrays.stream(segments).anyMatch("availability"::equals)) return "Availability";
        return switch (apiModule) {
            case "departments", "programs", "semesters", "sections", "subjects", "section-subjects" -> "Academic";
            case "faculty", "faculty-subjects" -> "Faculty";
            case "rooms", "facilities" -> "Rooms & Labs";
            case "availability", "faculty-availability" -> "Availability";
            case "scheduling", "schedule" -> "Scheduling";
            case "timetables", "timetable-entries" -> "Timetable";
            default -> "System";
        };
    }

    private static String entityType(String apiModule, String[] segments) {
        if ("faculty".equals(apiModule)
                && Arrays.stream(segments).anyMatch("availability"::equals)) return "faculty availability";
        return switch (apiModule) {
            case "departments" -> "department";
            case "programs" -> "program";
            case "semesters" -> "semester";
            case "sections" -> "section";
            case "subjects" -> "subject";
            case "faculty" -> "faculty";
            case "faculty-availability" -> "faculty availability";
            case "rooms", "facilities" -> "facility";
            case "scheduling" -> "schedule draft";
            case "timetables", "timetable-entries" -> "timetable";
            default -> null;
        };
    }

    private static Long firstNumericSegment(String[] segments) {
        for (String segment : segments) {
            try {
                return Long.parseLong(segment);
            } catch (NumberFormatException ignored) {
                // Route segments are expected to include non-numeric resource names.
            }
        }
        return null;
    }

    private static DashboardActivityResponse toActivityResponse(DashboardActivity activity) {
        return new DashboardActivityResponse(
                activity.getId(),
                activity.getActionType(),
                activity.getDescription(),
                activity.getModule(),
                activity.getRelatedEntityType(),
                activity.getRelatedEntityId(),
                activity.getCreatedAt());
    }

    private static DashboardNotificationResponse toNotificationResponse(DashboardNotification notification) {
        return new DashboardNotificationResponse(
                notification.getId(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getType(),
                notification.getSeverity(),
                notification.isRead(),
                notification.getRelatedModule(),
                notification.getRelatedEntityId(),
                notification.getCreatedAt(),
                notification.getReadAt());
    }
}
