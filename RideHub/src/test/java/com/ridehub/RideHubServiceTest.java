package com.ridehub;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;

public class RideHubServiceTest {
    private static int passed = 0;

    public static void main(String[] args) throws Exception {
        Path tempDir = Files.createTempDirectory("ridehub-tests");
        DataStore store = new DataStore(tempDir.resolve("test-data.ser"));
        AppData data = store.load();
        RideHubService service = new RideHubService(data, store);

        Driver driver = (Driver) service.registerDriver(
                "Test Driver", "driver_test", "pass123", "9999999999");
        Passenger passenger = (Passenger) service.registerPassenger(
                "Test Passenger", "passenger_test", "pass123");

        check("Registration creates two users", data.users.size() == 2);

        boolean duplicateRejected = false;
        try {
            service.registerPassenger("Another User", "passenger_test", "pass123");
        } catch (IllegalArgumentException ex) {
            duplicateRejected = true;
        }
        check("Duplicate username is rejected", duplicateRejected);

        LocalDate futureDate = LocalDate.now().plusDays(7);
        Ride ride = service.publishRide(driver, "Chandigarh", "Delhi", futureDate,
                LocalTime.of(9, 30), "Test Car", 2, 500.0);
        check("Ride is published with two available seats", ride.getAvailableSeats() == 2);
        check("Route/date search returns the ride",
                service.searchRides("chandigarh", "DELHI", futureDate).size() == 1);

        Booking booking = service.requestBooking(passenger, ride.getId());
        check("Booking request starts as PENDING", booking.getStatus() == Booking.Status.PENDING);
        service.decideBooking(driver, booking.getId(), true);
        check("Accepted booking reserves exactly one seat",
                booking.getStatus() == Booking.Status.ACCEPTED && ride.getAvailableSeats() == 1);

        AppData reloaded = store.load();
        check("File persistence reloads users, rides and bookings",
                reloaded.users.size() == 2 && reloaded.rides.size() == 1 && reloaded.bookings.size() == 1);

        System.out.println("\nTests passed: " + passed + "/7");
        if (passed != 7) throw new AssertionError("One or more RideHub tests failed.");
    }

    private static void check(String label, boolean condition) {
        if (!condition) throw new AssertionError("FAILED: " + label);
        passed++;
        System.out.println("PASS: " + label);
    }
}
