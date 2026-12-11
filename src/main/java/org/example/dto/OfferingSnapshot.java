package org.example.dto;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public record OfferingSnapshot(
        String offeringId,
        int capacity,
        Set<String> enrolledLearnerIds,
        List<String> waitlistedLearnerIds) {
    public OfferingSnapshot {
        if (offeringId == null || enrolledLearnerIds == null || waitlistedLearnerIds == null) {
            throw new IllegalArgumentException("Snapshot fields must not be null");
        }
        enrolledLearnerIds = Collections.unmodifiableSet(new LinkedHashSet<>(enrolledLearnerIds));
        waitlistedLearnerIds = List.copyOf(waitlistedLearnerIds);
    }

    public int availableSeats() {
        return capacity - enrolledLearnerIds.size();
    }
}
