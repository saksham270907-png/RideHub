# RideHub – Lecture 55–60 / Evaluation Mapping

| Lecture / requirement | What the project contains | Status |
|---|---|---|
| 55–56: Problem definition | Problem statement, intended users, objectives and scope in README | Included |
| 55–56: Use cases | Driver and passenger use-case table | Included |
| 55–56: Class/package structure | `com.ridehub` package and class responsibility table | Included |
| 55–56: Data model | User, Ride and Booking entities plus relationships and conceptual relational schema | Included |
| 55–56: Collection/persistence choice | ArrayList and serialization choice explained with trade-offs | Included |
| 55–56: Initial module | Registration/login, ride publishing/search and booking prototype | Included |
| 57–58: Core modules | User, ride, booking and reporting services | Included |
| 57–58: Collection-based logic | ArrayList for users, rides and bookings | Included |
| 57–58: File/JDBC persistence | File persistence with object serialization | Included (file option) |
| 57–58: Stream-based reporting | Summary counts, accepted fare estimate, status grouping and most-available ride query | Included |
| 57–58: Concurrency where appropriate | Synchronized booking request/decision critical sections; console itself remains sequential | Basic protection included |
| 59–60: Input validation | Required fields, duplicate username, ride date, route, seats, fare and date/time parsing | Included |
| 59–60: Exception handling | Business validation errors and malformed input handled | Included |
| 59–60: Debugging/refinement | Improved persistence errors, numeric validation and date/time prompts | Included; team should execute and capture evidence |
| 59–60: Code review/refactoring | UI/service/model/persistence/report separation; reusable validation and reporting responsibilities | Basic separation included |
| 59–60: Documentation | README, data model, architecture, setup, demo and test plan | Included |
| 59–60: Test evidence | Self-contained test harness supplied | Run it and capture your own screenshot |
| 59–60: Viva preparation | Architecture, data-flow, database-design and walkthrough sections | Included |

## Important distinction
The lecture wording says `file/JDBC persistence`, so this build uses file persistence and does not currently require JDBC/MySQL. It also says concurrency "where appropriate"; this is a single-user console prototype, so synchronized booking methods demonstrate protection of critical operations, but full concurrent multi-user booking would require a server/database transaction design.

## Before final submission
- Run the application and test harness on your own machine.
- Capture screenshots of actual successful runs.
- Add actual team member names and each member's contribution.
- Push regular commits to the required GitHub repository.
- Be prepared to explain every class and feature; do not claim JDBC, online payments, GPS or GUI unless you implement them.
