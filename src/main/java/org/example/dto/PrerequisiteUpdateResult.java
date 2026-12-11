package org.example.dto;

public record PrerequisiteUpdateResult(Status status) {
    public PrerequisiteUpdateResult {
        if (status == null) {
            throw new IllegalArgumentException("Prerequisite update status must not be null");
        }
    }

    public enum Status {
        UPDATED,
        NOT_WAITLISTED,
        INVALID_REQUEST
    }
}
