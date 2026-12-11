package org.example;

import org.example.dto.DropResult;
import org.example.dto.EnrollmentResult;
import org.example.model.CourseOffering;
import org.example.service.CourseRegistrationService;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        final int capacity = 3;
        final int learnerCount = 6;
        CourseOffering offering = new CourseOffering("CS101-FALL", capacity);
        CourseRegistrationService registrationService = new CourseRegistrationService(offering);

        try (Scanner scanner = new Scanner(System.in)) {
            System.out.printf("Course capacity: %d seats%n", capacity);
            for (int learnerNumber = 1; learnerNumber <= learnerCount; learnerNumber++) {
                boolean prerequisitesSatisfied = readPrerequisiteStatus(scanner, learnerNumber);
                String learnerId = learnerId(learnerNumber);
                EnrollmentResult result = registrationService.enroll(learnerId, prerequisitesSatisfied);
                System.out.printf("Enroll %s (prerequisites=%s): %s%n",
                        learnerId, prerequisitesSatisfied, result.status());
            }

            EnrollmentResult duplicateResult = registrationService.enroll("learner-1", true);
            System.out.printf("Enroll learner-1 again: %s%n", duplicateResult.status());

            printSnapshot("Before dropping learner-2", registrationService);
            DropResult dropResult = registrationService.drop("learner-2");
            System.out.printf("Drop learner-2: %s%n", dropResult.status());
            printSnapshot("After dropping learner-2", registrationService);

            DropResult repeatedDropResult = registrationService.drop("learner-2");
            System.out.printf("Drop learner-2 again: %s%n", repeatedDropResult.status());
        }
    }

    private static boolean readPrerequisiteStatus(Scanner scanner, int learnerNumber) {
        while (true) {
            System.out.printf("Learner %d prerequisites satisfied? (true/false): ", learnerNumber);
            String input = scanner.nextLine().trim();
            if ("true".equalsIgnoreCase(input)) {
                return true;
            }
            if ("false".equalsIgnoreCase(input)) {
                return false;
            }
            System.out.println("Enter true or false.");
        }
    }

    private static String learnerId(int learnerNumber) {
        return "learner-" + learnerNumber;
    }

    private static void printSnapshot(String heading, CourseRegistrationService registrationService) {
        var snapshot = registrationService.snapshot();
        System.out.println(heading + ":");
        System.out.println("Enrolled: " + snapshot.enrolledLearnerIds());
        System.out.println("Waitlist: " + snapshot.waitlistedLearnerIds());
        System.out.println("Available seats: " + snapshot.availableSeats());
    }
}
