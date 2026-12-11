package org.example.dto;

import java.util.Optional;

public record DropResult(Status status, Optional<String> promotedLearnerId) {
    public DropResult {
        if (status == null || promotedLearnerId == null) {
            throw new IllegalArgumentException("Drop result fields must not be null");
        }
    }

    public enum Status {
        DROPPED,
        NOT_ENROLLED,
        INVALID_REQUEST
    }
}
