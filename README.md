# Course waitlist service

This Java 17/Maven project implements enrollment, dropping, and FIFO waitlist promotion for one in-memory course offering. The package structure separates the domain configuration and queue entry (`model`), service orchestration (`service`), and immutable response types (`dto`). The service and its assumptions are described in [DESIGN.md](DESIGN.md).

## Requirements and commands

Install a JDK 17 and Maven 3.8 or later. From the project root:

```text
mvn test
mvn package
```

Run the interactive six-learner demonstration after packaging. Enter `true` for learners 1–5 and `false` for learner 6 to see the documented scenario:

```text
java -cp target/classes org.example.Main
```

The demo uses a capacity of three, shows the duplicate enrollment attempt, prints the enrolled and waitlisted learners and available seats before dropping learner 2, then prints the promoted state and the result of dropping learner 2 again.

## Behavior

- An eligible learner is enrolled when a seat is available, or queued once when full.
- Each enrollment request supplies a boolean prerequisite-eligibility value: `true` to satisfy the prerequisite rule, `false` otherwise.
- Learners who become ineligible while waiting are retained; promotion skips them and selects the earliest currently eligible learner.
- Duplicate enrollment, invalid requests, and dropping a learner who is not enrolled return explicit results without unintended state changes.
- Operations are synchronized in memory. There is no persistence across process restarts.

The JUnit tests cover capacity, duplicates, FIFO promotion and ineligible queue behavior, prerequisite failures, the six-learner demonstration scenario, invalid/repeated drops, invalid configuration, and concurrent enrollment.

## Limitations

This is a service slice, not a registration platform. Prerequisite state is caller-supplied; the service has no database, identity integration, frontend, or multi-offering support. See [DESIGN.md](DESIGN.md) for the full assumptions and tradeoffs.
