package org.example.service;

import org.example.dto.DropResult;
import org.example.dto.EnrollmentResult;
import org.example.dto.OfferingSnapshot;
import org.example.dto.PrerequisiteUpdateResult;
import org.example.model.CourseOffering;
import org.example.model.WaitlistEntry;

import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class CourseRegistrationService {
    private final CourseOffering offering;
    private final Set<String> enrolledLearners = new LinkedHashSet<>();
    private final Map<String, WaitlistEntry> waitlist = new LinkedHashMap<>();

    public CourseRegistrationService(CourseOffering offering) {
        if (offering == null) {
            throw new IllegalArgumentException("Course offering must not be null");
        }
        this.offering = offering;
    }

    public synchronized EnrollmentResult enroll(String learnerId, boolean prerequisitesSatisfied) {
        if (!isValidIdentifier(learnerId)) {
            return new EnrollmentResult(EnrollmentResult.Status.INVALID_REQUEST);
        }
        if (enrolledLearners.contains(learnerId)) {
            return new EnrollmentResult(EnrollmentResult.Status.ALREADY_ENROLLED);
        }
        if (isWaitlisted(learnerId)) {
            return new EnrollmentResult(EnrollmentResult.Status.ALREADY_WAITLISTED);
        }
        if (!prerequisitesSatisfied) {
            return new EnrollmentResult(EnrollmentResult.Status.PREREQUISITES_NOT_MET);
        }
        if (enrolledLearners.size() < offering.capacity()) {
            enrolledLearners.add(learnerId);
            return new EnrollmentResult(EnrollmentResult.Status.ENROLLED);
        }

        waitlist.put(learnerId, new WaitlistEntry(learnerId, prerequisitesSatisfied));
        return new EnrollmentResult(EnrollmentResult.Status.WAITLISTED);
    }

    public synchronized DropResult drop(String learnerId) {
        if (!isValidIdentifier(learnerId)) {
            return new DropResult(DropResult.Status.INVALID_REQUEST, Optional.empty());
        }
        if (!enrolledLearners.remove(learnerId)) {
            return new DropResult(DropResult.Status.NOT_ENROLLED, Optional.empty());
        }

        String promotedLearnerId = promoteEarliestEligible();
        return new DropResult(DropResult.Status.DROPPED, Optional.ofNullable(promotedLearnerId));
    }

    public synchronized PrerequisiteUpdateResult updateWaitlistedLearnerPrerequisites(
            String learnerId, boolean prerequisitesSatisfied) {
        if (!isValidIdentifier(learnerId)) {
            return new PrerequisiteUpdateResult(PrerequisiteUpdateResult.Status.INVALID_REQUEST);
        }

        if (!waitlist.containsKey(learnerId)) {
            return new PrerequisiteUpdateResult(PrerequisiteUpdateResult.Status.NOT_WAITLISTED);
        }

        waitlist.put(learnerId, new WaitlistEntry(learnerId, prerequisitesSatisfied));
        return new PrerequisiteUpdateResult(PrerequisiteUpdateResult.Status.UPDATED);
    }

    public synchronized OfferingSnapshot snapshot() {
        List<String> waitlistedLearnerIds = List.copyOf(waitlist.keySet());
        return new OfferingSnapshot(offering.offeringId(), offering.capacity(),
                enrolledLearners, waitlistedLearnerIds);
    }

    private String promoteEarliestEligible() {
        Iterator<Map.Entry<String, WaitlistEntry>> iterator = waitlist.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, WaitlistEntry> entry = iterator.next();
            WaitlistEntry candidate = entry.getValue();
            if (candidate.prerequisitesSatisfied()) {
                iterator.remove();
                enrolledLearners.add(candidate.learnerId());
                return candidate.learnerId();
            }
        }
        return null;
    }

    private boolean isWaitlisted(String learnerId) {
        return waitlist.containsKey(learnerId);
    }

    private static boolean isValidIdentifier(String identifier) {
        return identifier != null && !identifier.isBlank();
    }
}
