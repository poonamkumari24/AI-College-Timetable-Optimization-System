package com.timetable_api.service;

import com.timetable_api.entity.DashboardActivity;
import com.timetable_api.entity.DashboardNotification;
import com.timetable_api.entity.DashboardNotificationType;
import com.timetable_api.exception.ResourceNotFoundException;
import com.timetable_api.repository.DashboardActivityRepository;
import com.timetable_api.repository.DashboardNotificationRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DashboardActivityServiceTest {
    @Mock private DashboardActivityRepository activityRepository;
    @Mock private DashboardNotificationRepository notificationRepository;

    private AutoCloseable mocks;
    private DashboardActivityService service;

    @BeforeEach
    void setUp() {
        mocks = MockitoAnnotations.openMocks(this);
        service = new DashboardActivityService(activityRepository, notificationRepository);
    }

    @AfterEach
    void tearDown() throws Exception {
        mocks.close();
    }

    @Test
    void recordsSuccessfulTimetablePublicationAndNotification() {
        service.recordSuccessfulMutation("POST", "/api/scheduling/drafts/42/publish");

        ArgumentCaptor<DashboardActivity> activityCaptor = ArgumentCaptor.forClass(DashboardActivity.class);
        ArgumentCaptor<DashboardNotification> notificationCaptor =
                ArgumentCaptor.forClass(DashboardNotification.class);
        verify(activityRepository).save(activityCaptor.capture());
        verify(notificationRepository).save(notificationCaptor.capture());

        assertEquals("PUBLISHED", activityCaptor.getValue().getActionType());
        assertEquals("Scheduling", activityCaptor.getValue().getModule());
        assertTrue(activityCaptor.getValue().getDescription().contains("#42"));
        assertEquals(DashboardNotificationType.TIMETABLE_UPDATE, notificationCaptor.getValue().getType());
        assertEquals("Timetable published", notificationCaptor.getValue().getTitle());
        assertEquals(42L, notificationCaptor.getValue().getRelatedEntityId());
    }

    @Test
    void recordsActualOrdinaryMutationsWithoutInventingNotifications() {
        service.recordSuccessfulMutation("PUT", "/api/faculty/7");

        ArgumentCaptor<DashboardActivity> activityCaptor = ArgumentCaptor.forClass(DashboardActivity.class);
        verify(activityRepository).save(activityCaptor.capture());
        verify(notificationRepository, org.mockito.Mockito.never()).save(any(DashboardNotification.class));
        assertEquals("UPDATED", activityCaptor.getValue().getActionType());
        assertEquals("Faculty", activityCaptor.getValue().getModule());
        assertEquals(7L, activityCaptor.getValue().getRelatedEntityId());
    }

    @Test
    void categorizesFacultyAvailabilityMutationsUnderAvailability() {
        service.recordSuccessfulMutation("PUT", "/api/faculty/7/availability");

        ArgumentCaptor<DashboardActivity> activityCaptor = ArgumentCaptor.forClass(DashboardActivity.class);
        verify(activityRepository).save(activityCaptor.capture());
        assertEquals("Availability", activityCaptor.getValue().getModule());
        assertEquals("faculty availability", activityCaptor.getValue().getRelatedEntityType());
        assertTrue(activityCaptor.getValue().getDescription().contains("faculty availability #7"));
    }

    @Test
    void marksNotificationsAsReadPersistently() {
        DashboardNotification notification = new DashboardNotification();
        notification.setTitle("Timetable published");
        notification.setMessage("A new version is available.");
        notification.setType(DashboardNotificationType.TIMETABLE_UPDATE);
        notification.setSeverity("SUCCESS");
        when(notificationRepository.findById(3L)).thenReturn(Optional.of(notification));
        when(notificationRepository.save(notification)).thenReturn(notification);

        var result = service.markNotificationRead(3L);

        assertTrue(result.read());
        assertNotNull(result.readAt());
        verify(notificationRepository).save(notification);
    }

    @Test
    void reportsMissingNotificationInsteadOfSilentlyIgnoringIt() {
        when(notificationRepository.findById(100L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.markNotificationRead(100L));
    }

    @Test
    void rejectsInvalidActivityDateRange() {
        LocalDateTime from = LocalDateTime.of(2026, 12, 2, 0, 0);
        LocalDateTime to = LocalDateTime.of(2026, 12, 1, 0, 0);

        assertThrows(IllegalArgumentException.class, () -> service.getActivities("Scheduling", from, to, null));
    }
}
