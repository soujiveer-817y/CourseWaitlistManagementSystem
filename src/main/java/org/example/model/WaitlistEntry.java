package org.example.model;

public record WaitlistEntry(String learnerId, boolean prerequisitesSatisfied) {
    public WaitlistEntry {
        if (learnerId == null || learnerId.isBlank()) {
            throw new IllegalArgumentException("Learner ID must not be blank");
        }
    }
}
