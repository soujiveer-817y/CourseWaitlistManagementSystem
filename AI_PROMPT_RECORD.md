# AI prompt and engineering-use record

The prompt text below is a technical restatement of the engineering requests made during this work, not a verbatim transcript. It records the actual activities performed; it does not claim that these polished versions were the exact original wording.

## Prompts and outcomes

### 1. Assessment analysis and implementation plan

**Technical restatement of the request**

> Review `assessment.md` and the supplied starter project. Extract the scoped course-registration requirements, acceptance criteria, constraints, assumptions to resolve, and required deliverables. Propose a focused implementation plan that fits the existing project rather than designing a full registration platform.

**AI contribution:** Summarized the requirements and proposed an in-memory Java service, explicit prerequisite and ineligible-waitlist policies, focused automated tests, and design/setup/AI-use documentation.

**Disposition:** Used as the basis for the approved plan. The policy was made explicit: a learner must satisfy all stated prerequisites; an ineligible learner who becomes ineligible while waiting stays in queue and is skipped during promotion.

### 2. Enrollment workflow implementation

**Technical restatement of the request**

> Implement the approved single-offering workflow in the existing Java 17/Maven starter. Support prerequisite-checked enrollment, duplicate-safe waitlisting when full, dropping, and FIFO promotion of the earliest currently eligible learner. Keep state transitions atomic for concurrent calls, return explicit outcomes for invalid and duplicate operations, and add focused tests for the assessment's acceptance criteria. Keep the implementation and deliverables within the stated scope.

**AI contribution:** Drafted the service behavior, result types, tests, runnable example, and design/setup/AI-use documentation.

**Disposition:** Reviewed and retained the core behavior. Added a way to update a waitlisted learner's prerequisite snapshot without changing their queue position, enabling the documented skip-and-retain policy to be represented and tested. Added tests for capacity, duplicates, FIFO promotion, prerequisite rejection, invalid/repeated drops, and concurrent enrollment.

### 3. Separation into project responsibilities

**Technical restatement of the request**

> Refactor the initial single-class implementation into a conventional layered package structure. Separate immutable offering and waitlist domain models, service-level enrollment/drop/promotion orchestration, and immutable operation-result/snapshot DTOs. Update the runnable example, tests, and architecture documentation to use the new boundaries without changing the established workflow behavior.

**AI contribution:** Moved service logic into `CourseRegistrationService`, offering and waitlist data into `model`, and response/snapshot types into `dto`; updated the example and tests.

**Disposition:** Accepted the separation and reviewed behavior after refactoring. Added regression coverage confirming that prerequisite updates preserve waitlist order and that all earlier workflow cases remain valid.

### 4. Boolean prerequisite input

**Technical restatement of the request**

> Simplify prerequisite input to a boolean: accept `true` when the learner satisfies prerequisites and `false` otherwise. Apply this consistently to enrollment, waitlist entries, prerequisite updates, the demo, tests, and documentation.

**AI contribution:** Replaced prerequisite-course sets with a boolean eligibility value across the service and its callers.

**Disposition:** Accepted. Updated tests and documentation; the clean Maven build passed with 10 tests at that point.

### 5. Six-learner console scenario

**Technical restatement of the request**

> Provide a capacity-three example for six learners: enroll the first three eligible learners, waitlist the fourth and fifth, reject the sixth when ineligible, report a repeat enrollment for learner one, then show state before dropping learner two, promote learner four, show the resulting state, and report a repeated drop as not enrolled. Add automated coverage for the scenario.

**AI contribution:** Updated the console entry point to prompt for six prerequisite booleans and display enrollment/drop results and snapshots; added a service-level end-to-end test.

**Disposition:** Accepted. Ran the example with five `true` values and one `false`; all expected statuses and state transitions were observed. The Maven build passed with 11 tests.

### 6. Waitlist uniqueness and collection choice

**Technical restatement of the request**

> Review whether the FIFO waitlist collection prevents duplicate learners and recommend a suitable data structure that preserves insertion order and supports updating a learner's eligibility without changing queue position.

**AI contribution:** Recommended a `LinkedHashMap<String, WaitlistEntry>` keyed by learner ID instead of a `Deque` or a set whose equality might include eligibility data.

**Disposition:** Applied the map-based waitlist and added a regression assertion that a repeated waitlist request remains a duplicate even when its eligibility value differs. This latest collection change has not yet been re-verified by Maven.

## Verification evidence

- Before the latest waitlist collection change, `mvn -B clean package` completed successfully: 11 tests, 0 failures, 0 errors, 0 skipped.
- Ran `org.example.Main` with five `true` inputs followed by one `false`; it demonstrated the requested six-learner enrollment, duplicate attempt, before/after drop snapshots, promotion, and repeated-drop result.
- Tests cover available and full capacity, duplicate enrollment and waitlisting, FIFO promotion, ineligible waitlist retention and eligibility updates, prerequisite failure, invalid configuration, invalid/repeated drops, and concurrent enrollment. Re-run `mvn test` to verify the latest map-based waitlist change.

AI-generated code and documentation were treated as drafts. The service boundaries, invariants, synchronization, queue behavior, and test assertions were reviewed against the assessment rather than accepted without verification. No credentials or sensitive information were included.