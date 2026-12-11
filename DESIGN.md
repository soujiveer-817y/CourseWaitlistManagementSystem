# Course waitlist design

## Service boundary and data model

`CourseRegistrationService` is the application-service boundary for one offering. It owns the in-memory enrollment and waitlist state and exposes `enroll`, `drop`, `updateWaitlistedLearnerPrerequisites`, and `snapshot`.

The code is organized by responsibility:

- `model.CourseOffering` is an immutable offering configuration (ID, capacity, required prerequisites).
- `model.WaitlistEntry` is an immutable learner/prerequisite snapshot for one queue entry.
- `service.CourseRegistrationService` validates requests and coordinates atomic enrollment, drops, prerequisite updates, and promotion. Its waitlist is a `LinkedHashMap` keyed by learner ID, which combines FIFO iteration order with uniqueness by learner identity.
- `dto` contains immutable operation results and read-only snapshots, with status enums grouped with their result types.
- `Main` is only a small runnable example; it calls the service rather than implementing domain behavior.

Result types distinguish successful operations, duplicate requests, invalid requests, and prerequisite failures without relying on exceptions for routine outcomes.

An enrollment request includes the learner ID and a boolean indicating whether the learner satisfies the offering's prerequisite rule. `true` means eligible; `false` means ineligible. Prerequisite evaluation is outside this service boundary, which keeps the service focused on applying the eligibility decision consistently.

## Invariants

- Enrollment count never exceeds the fixed capacity.
- A learner is represented at most once and cannot be both enrolled and waitlisted.
- Only eligible learners may enter the waitlist or be enrolled/promoted.
- A duplicate enrollment or waitlist request does not mutate state.
- Dropping a learner who is not enrolled does not alter enrollment or queue state.
- Snapshots expose immutable copies of the service state.

## Waitlist and promotion policy

Waitlist entries retain their arrival order and the latest prerequisite-eligibility boolean supplied by the caller. `updateWaitlistedLearnerPrerequisites` updates that boolean without changing queue position. When a seat opens, promotion scans from the front and enrolls the earliest currently eligible learner (`true`). Ineligible entries (`false`) are skipped for that promotion but remain waiting in their original relative order, so they can be reconsidered after a later update and seat opening.

An ineligible learner cannot join the queue initially. The skip-and-retain rule covers a learner who becomes ineligible after joining.

## Concurrency and persistence

This starter has no database or existing transaction layer. State is held in each `CourseRegistrationService` instance and each operation, including snapshots and prerequisite updates, is synchronized on that service instance. A drop and any resulting promotion happen within the same critical section. This prevents concurrent enrollment calls on that service from exceeding capacity. State is lost when the process exits; durable persistence is intentionally out of scope.

## Tradeoffs and limitations

- Prerequisite eligibility is supplied by the caller as a boolean and is not independently evaluated, authenticated, or persisted.
- Each service instance models one offering and has no separate learner, course catalog, identity, authorization, or API layer.
- Synchronization is coarse-grained per offering, appropriate for this bounded in-memory example but not a substitute for database transactions in a distributed deployment.
- Invalid request data returns explicit statuses; invalid offering configuration throws `IllegalArgumentException` at construction.
