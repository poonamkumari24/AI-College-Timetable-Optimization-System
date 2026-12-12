package com.timetable_api.dto.response;

import java.util.List;

public record FacilityBlackoutCheckResponse(boolean blocked, List<AvailabilityConflictResponse> conflicts) {
}
