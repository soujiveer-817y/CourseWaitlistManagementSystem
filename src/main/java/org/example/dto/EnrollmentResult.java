package org.example.dto;

public record EnrollmentResult(Status status) {
    public EnrollmentResult {
        if (status == null) {
            throw new IllegalArgumentException("Enrollment status must not be null");
        }
    }

    public enum Status {
        ENROLLED,
        WAITLISTED,
        ALREADY_ENROLLED,
        ALREADY_WAITLISTED,
        PREREQUISITES_NOT_MET,
        INVALID_REQUEST
    }
}
