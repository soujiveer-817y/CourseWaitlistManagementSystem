package org.example.model;

public record CourseOffering(String offeringId, int capacity) {
    public CourseOffering {
        if (offeringId == null || offeringId.isBlank()) {
            throw new IllegalArgumentException("Offering ID must not be blank");
        }
        if (capacity < 1) {
            throw new IllegalArgumentException("Capacity must be at least one");
        }
    }
}
