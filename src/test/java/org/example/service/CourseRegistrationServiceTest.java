package org.example.service;

import org.example.dto.DropResult;
import org.example.dto.EnrollmentResult;
import org.example.dto.OfferingSnapshot;
import org.example.dto.PrerequisiteUpdateResult;
import org.example.model.CourseOffering;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CourseRegistrationServiceTest {
    @Test
    void enrollsEligibleLearnerWhenCapacityIsAvailable() {
        CourseRegistrationService service = service(2);

        EnrollmentResult result = service.enroll("learner-1", true);

        assertEquals(EnrollmentResult.Status.ENROLLED, result.status());
        assertEquals(Set.of("learner-1"), service.snapshot().enrolledLearnerIds());
        assertEquals(1, service.snapshot().availableSeats());
    }

    @Test
    void queuesEligibleLearnerWhenFullAndDoesNotDuplicateWaitlistEntry() {
        CourseRegistrationService service = service(1);
        service.enroll("learner-1", true);

        assertEquals(EnrollmentResult.Status.WAITLISTED,
                service.enroll("learner-2", true).status());
        assertEquals(EnrollmentResult.Status.ALREADY_WAITLISTED,
                service.enroll("learner-2", true).status());
        assertEquals(EnrollmentResult.Status.ALREADY_WAITLISTED,
                service.enroll("learner-2", false).status());
        assertEquals(List.of("learner-2"), service.snapshot().waitlistedLearnerIds());
    }

    @Test
    void duplicateEnrolledRequestDoesNotChangeState() {
        CourseRegistrationService service = service(2);
        service.enroll("learner-1", true);

        assertEquals(EnrollmentResult.Status.ALREADY_ENROLLED,
                service.enroll("learner-1", true).status());
        assertEquals(1, service.snapshot().enrolledLearnerIds().size());
        assertTrue(service.snapshot().waitlistedLearnerIds().isEmpty());
    }

    @Test
    void promotesFifoLearnerAfterDrop() {
        CourseRegistrationService service = service(1);
        service.enroll("learner-1", true);
        service.enroll("learner-2", true);
        service.enroll("learner-3", true);

        DropResult result = service.drop("learner-1");

        assertEquals(DropResult.Status.DROPPED, result.status());
        assertEquals("learner-2", result.promotedLearnerId().orElseThrow());
        assertEquals(Set.of("learner-2"), service.snapshot().enrolledLearnerIds());
        assertEquals(List.of("learner-3"), service.snapshot().waitlistedLearnerIds());
        assertEquals(0, service.snapshot().availableSeats());
    }

    @Test
    void skipsButRetainsIneligibleLearnerWhenPromoting() {
        CourseRegistrationService service = service(1);
        service.enroll("learner-1", true);
        service.enroll("learner-2", true);
        service.enroll("learner-3", true);
        service.updateWaitlistedLearnerPrerequisites("learner-2", false);

        DropResult firstDrop = service.drop("learner-1");

        assertEquals("learner-3", firstDrop.promotedLearnerId().orElseThrow());
        assertEquals(List.of("learner-2"), service.snapshot().waitlistedLearnerIds());
        assertFalse(service.snapshot().enrolledLearnerIds().contains("learner-2"));

        service.drop("learner-3");
        assertEquals(1, service.snapshot().availableSeats());
        assertEquals(List.of("learner-2"), service.snapshot().waitlistedLearnerIds());

        assertEquals(PrerequisiteUpdateResult.Status.UPDATED,
                service.updateWaitlistedLearnerPrerequisites("learner-2", true).status());
        service.enroll("learner-4", true);
        assertEquals(DropResult.Status.DROPPED, service.drop("learner-4").status());
        assertEquals(Set.of("learner-2"), service.snapshot().enrolledLearnerIds());
    }

    @Test
    void prerequisiteUpdatePreservesWaitlistPosition() {
        CourseRegistrationService service = service(1);
        service.enroll("learner-1", true);
        service.enroll("learner-2", true);
        service.enroll("learner-3", true);
        service.enroll("learner-4", true);

        assertEquals(PrerequisiteUpdateResult.Status.UPDATED,
                service.updateWaitlistedLearnerPrerequisites("learner-2", false).status());
        assertEquals(PrerequisiteUpdateResult.Status.UPDATED,
                service.updateWaitlistedLearnerPrerequisites("learner-3", false).status());
        assertEquals(List.of("learner-2", "learner-3", "learner-4"),
                service.snapshot().waitlistedLearnerIds());

        DropResult result = service.drop("learner-1");

        assertEquals("learner-4", result.promotedLearnerId().orElseThrow());
        assertEquals(List.of("learner-2", "learner-3"), service.snapshot().waitlistedLearnerIds());
    }

    @Test
    void rejectsLearnerWithoutPrerequisitesWithoutChangingState() {
        CourseRegistrationService service = service(1);
        service.enroll("learner-1", true);

        assertEquals(EnrollmentResult.Status.PREREQUISITES_NOT_MET,
                service.enroll("learner-2", false).status());
        assertEquals(Set.of("learner-1"), service.snapshot().enrolledLearnerIds());
        assertTrue(service.snapshot().waitlistedLearnerIds().isEmpty());
    }

    @Test
    void runsSixLearnerCapacityDropAndRepeatedDropScenario() {
        CourseRegistrationService service = service(3);

        assertEquals(EnrollmentResult.Status.ENROLLED, service.enroll("learner-1", true).status());
        assertEquals(EnrollmentResult.Status.ENROLLED, service.enroll("learner-2", true).status());
        assertEquals(EnrollmentResult.Status.ENROLLED, service.enroll("learner-3", true).status());
        assertEquals(EnrollmentResult.Status.WAITLISTED, service.enroll("learner-4", true).status());
        assertEquals(EnrollmentResult.Status.WAITLISTED, service.enroll("learner-5", true).status());
        assertEquals(EnrollmentResult.Status.PREREQUISITES_NOT_MET, service.enroll("learner-6", false).status());
        assertEquals(EnrollmentResult.Status.ALREADY_ENROLLED, service.enroll("learner-1", true).status());

        OfferingSnapshot beforeDrop = service.snapshot();
        assertEquals(Set.of("learner-1", "learner-2", "learner-3"), beforeDrop.enrolledLearnerIds());
        assertEquals(List.of("learner-4", "learner-5"), beforeDrop.waitlistedLearnerIds());
        assertEquals(0, beforeDrop.availableSeats());

        DropResult dropResult = service.drop("learner-2");
        assertEquals(DropResult.Status.DROPPED, dropResult.status());
        assertEquals("learner-4", dropResult.promotedLearnerId().orElseThrow());

        OfferingSnapshot afterDrop = service.snapshot();
        assertEquals(Set.of("learner-1", "learner-3", "learner-4"), afterDrop.enrolledLearnerIds());
        assertEquals(List.of("learner-5"), afterDrop.waitlistedLearnerIds());
        assertEquals(0, afterDrop.availableSeats());

        assertEquals(DropResult.Status.NOT_ENROLLED, service.drop("learner-2").status());
        assertEquals(afterDrop, service.snapshot());
    }

    @Test
    void invalidRequestsAndRepeatedDropsLeaveStateUnchanged() {
        CourseRegistrationService service = service(1);
        service.enroll("learner-1", true);
        service.enroll("learner-2", true);

        OfferingSnapshot before = service.snapshot();
        assertEquals(EnrollmentResult.Status.INVALID_REQUEST,
                service.enroll(" ", true).status());
        assertEquals(DropResult.Status.INVALID_REQUEST, service.drop(null).status());
        assertEquals(DropResult.Status.NOT_ENROLLED, service.drop("learner-2").status());
        assertEquals(before, service.snapshot());
        assertEquals(DropResult.Status.DROPPED, service.drop("learner-1").status());
        OfferingSnapshot afterDrop = service.snapshot();
        assertEquals(DropResult.Status.NOT_ENROLLED, service.drop("learner-1").status());
        assertEquals(afterDrop, service.snapshot());
        assertEquals(Set.of("learner-2"), service.snapshot().enrolledLearnerIds());
        assertTrue(service.snapshot().waitlistedLearnerIds().isEmpty());
    }

    @Test
    void rejectsInvalidOfferingConfiguration() {
        assertThrows(IllegalArgumentException.class,
                () -> new CourseOffering("CS101", 0));
        assertThrows(IllegalArgumentException.class,
                () -> new CourseOffering(" ", 1));
    }

    @Test
    void concurrentEnrollmentsNeverExceedCapacity() throws Exception {
        int capacity = 7;
        int learners = 40;
        CourseRegistrationService service = service(capacity);
        ExecutorService executor = Executors.newFixedThreadPool(8);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<EnrollmentResult>> results = new ArrayList<>();

        try {
            for (int i = 0; i < learners; i++) {
                String learnerId = "learner-" + i;
                results.add(executor.submit(() -> {
                    start.await();
                    return service.enroll(learnerId, true);
                }));
            }
            start.countDown();
            for (Future<EnrollmentResult> result : results) {
                result.get();
            }
        } finally {
            executor.shutdownNow();
        }

        OfferingSnapshot snapshot = service.snapshot();
        assertEquals(capacity, snapshot.enrolledLearnerIds().size());
        assertEquals(learners - capacity, snapshot.waitlistedLearnerIds().size());
        assertTrue(snapshot.enrolledLearnerIds().stream()
                .noneMatch(snapshot.waitlistedLearnerIds()::contains));
        assertEquals(0, snapshot.availableSeats());
    }

    private static CourseRegistrationService service(int capacity) {
        return new CourseRegistrationService(new CourseOffering("CS101", capacity));
    }
}
