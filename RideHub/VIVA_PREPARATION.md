# RideHub – Viva Preparation

## What is RideHub?
RideHub is a console-based Java ride-sharing management prototype. It connects drivers who have empty seats with passengers travelling on the same route and date.

## Explain the architecture
- `RideHubApp`: accepts console input and displays menus.
- `RideHubService`: validates input and applies ride/booking business rules.
- Model classes: represent users, rides and bookings.
- `AppData`: keeps the current in-memory application state.
- `DataStore`: loads/saves state to a local serialized file.
- `RideHubReportService`: uses Java Streams to calculate summary statistics.

## Explain the booking data flow
1. Passenger searches for a ride.
2. Service filters active rides by source, destination, date and available seats.
3. Passenger creates a booking in PENDING state.
4. Driver reviews the request.
5. If accepted, service reserves one seat and marks the booking ACCEPTED.
6. The updated application state is saved to disk.

## Common viva questions
**Q1. Why is User abstract?**  
Driver and Passenger share identity/login information, but each has a distinct role. An abstract parent avoids creating a generic user directly and requires subclasses to define their role.

**Q2. Why inheritance?**  
Driver and Passenger reuse common User fields and behavior instead of duplicating them.

**Q3. Why ArrayList?**  
This prototype frequently iterates over records and has a relatively small in-memory dataset. ArrayList is simple and appropriate at this scale. For larger data, maps or a database would improve lookup.

**Q4. Why file handling instead of JDBC?**  
The prototype uses serialization to keep setup simple and demonstrate persistence without an external database server. JDBC/MySQL is a planned extension.

**Q5. What is a Stream used for?**  
Streams process collections declaratively. RideHub uses them to filter/count booking statuses, sum estimated accepted fare values, sort rides by available seats and group bookings by status.

**Q6. Where is exception handling used?**  
The service rejects invalid registration, ride and booking operations. The console catches malformed dates/times and numeric input so users can retry.

**Q7. Why synchronized booking methods?**  
Seat availability and booking status must be checked and updated as one critical operation if multiple threads call the service. Synchronization protects those operations within one JVM. A real multi-user server would also need database transactions.

**Q8. Is RideHub a real cab service?**  
No. It is an academic prototype. It does not process real payments, track GPS locations or verify identities.

**Q9. What is the difference between a Ride and a Booking?**  
A Ride is an offered journey. A Booking is one passenger's request to reserve a seat on that journey.

**Q10. What is the booking lifecycle?**  
PENDING → ACCEPTED or PENDING → REJECTED.
