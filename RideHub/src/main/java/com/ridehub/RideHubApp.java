package com.ridehub;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

public class RideHubApp
{
    private static final Scanner SC = new Scanner(System.in);
    private static RideHubService service;
    private static RideHubReportService reports;

    public static void main(String[] args) {
        DataStore store = new DataStore();
        AppData appData = store.load();
        service = new RideHubService(appData,store);
        reports = new RideHubReportService(appData);
        System.out.println("==================================");
        System.out.println("   RIDEHUB - SHARE THE JOURNEY");
        System.out.println("==================================");

        while (true) {
            System.out.println("\n1. Register as Driver\n2. Register as Passenger\n3. Login if already registered\n0. Exit");
            int choice = readInt("Choose: ");
            try {
                switch (choice) {
                    case 1 -> registerDriver();
                    case 2 -> registerPassenger();
                    case 3 -> login();
                    case 0 -> { System.out.println("Thank you for using RideHub!"); return; }
                    default -> System.out.println("Please choose a valid option.");
                }
            } catch (IllegalArgumentException ex) {
                System.out.println("Error: " + ex.getMessage());
            }
        }
    }

    private static void registerDriver() {
        String name = readText("Full name: ");
        String username = readText("Choose username: ");
        String password = readText("Choose password (min 4 characters): ");
        String phone = readText("Phone number: ");
        User user = service.registerDriver(name, username, password, phone);
        System.out.println("Driver account created. Your user ID is " + user.getId());
    }

    private static void registerPassenger() {
        String name = readText("Full name: ");
        String username = readText("Choose username: ");
        String password = readText("Choose password (min 4 characters): ");
        User user = service.registerPassenger(name, username, password);
        System.out.println("Passenger account created. Your user ID is " + user.getId());
    }

    private static void login() {
        String username = readText("Username: ");
        String password = readText("Password: ");
        User user = service.login(username, password);
        if (user == null) {
            System.out.println("Invalid username or password.");
            return;
        }
        System.out.println("Welcome, " + user.getName() + " (" + user.getRole() + ")!");
        if (user instanceof Driver driver) driverMenu(driver);
        else if (user instanceof Passenger passenger) passengerMenu(passenger);
    }

    private static void driverMenu(Driver driver) {
        while (true) {
            System.out.println("\n--- DRIVER MENU ---");
            System.out.println("1. Publish a ride\n2. View my rides\n3. View booking requests\n4. Accept/reject a request\n0. Logout");
            int choice = readInt("Choose: ");
            try {
                switch (choice) {
                    case 1 -> publishRide(driver);
                    case 2 -> printRides(service.getRidesForDriver(driver));
                    case 3 -> printBookings(service.getBookingsForDriver(driver));
                    case 4 -> decideBooking(driver);
                    case 0 -> { return; }
                    default -> System.out.println("Invalid option.");
                }
            } catch (IllegalArgumentException | IllegalStateException ex) {
                System.out.println("Error: " + ex.getMessage());
            }
        }
    }

    private static void passengerMenu(Passenger passenger) {
        while (true) {
            System.out.println("\n--- PASSENGER MENU ---");
            System.out.println("1. Search rides\n2. Request a seat\n3. View my bookings\n0. Logout");
            int choice = readInt("Choose: ");
            try {
                switch (choice) {
                    case 1 -> searchRides();
                    case 2 -> requestBooking(passenger);
                    case 3 -> printBookings(service.getBookingsForPassenger(passenger));
                    case 0 -> { return; }
                    default -> System.out.println("Invalid option.");
                }
            } catch (IllegalArgumentException | IllegalStateException ex) {
                System.out.println("Error: " + ex.getMessage());
            }
        }
    }

    private static void publishRide(Driver driver) {
        String source = readText("From: ");
        String destination = readText("To: ");
        LocalDate date = readDate("Date (YYYY-MM-DD): ");
        LocalTime time = readTime("Departure time (HH:MM): ");
        String vehicle = readText("Vehicle (e.g. Swift, PB10AB1234): ");
        int seats = readInt("Available seats (1-8): ");
        double fare = readDouble("Fare per seat (Rs.): ");
        Ride ride = service.publishRide(driver, source, destination, date, time, vehicle, seats, fare);
        System.out.println("Ride published successfully. Ride ID: " + ride.getId());
    }

    private static void searchRides() {
        String source = readText("From: ");
        String destination = readText("To: ");
        LocalDate date = readDate("Travel date (YYYY-MM-DD): ");
        printRides(service.searchRides(source, destination, date));
    }

    private static void requestBooking(Passenger passenger) {
        int rideId = readInt("Enter Ride ID: ");
        Booking booking = service.requestBooking(passenger, rideId);
        System.out.println("Request submitted. Booking ID: " + booking.getId() + ". Wait for driver approval.");
    }

    private static void decideBooking(Driver driver) {
        int id = readInt("Booking ID: ");
        String decision = readText("Type A to accept or R to reject: ");
        if (!decision.equalsIgnoreCase("A") && !decision.equalsIgnoreCase("R"))
            throw new IllegalArgumentException("Enter A or R.");
        service.decideBooking(driver, id, decision.equalsIgnoreCase("A"));
        System.out.println("Booking updated successfully.");
    }

    private static void printRides(List<Ride> rides) {
        if (rides.isEmpty()) { System.out.println("No rides found."); return; }
        rides.forEach(System.out::println);
    }

    private static void printBookings(List<Booking> bookings) {
        if (bookings.isEmpty()) { System.out.println("No booking records found."); return; }
        bookings.forEach(System.out::println);
    }


    private static LocalDate readDate(String prompt) {
        while (true) {
            try { return LocalDate.parse(readText(prompt)); }
            catch (DateTimeParseException ex) {
                System.out.println("Invalid date. Use YYYY-MM-DD, for example 2026-12-15.");
            }
        }
    }

    private static LocalTime readTime(String prompt) {
        while (true) {
            try { return LocalTime.parse(readText(prompt)); }
            catch (DateTimeParseException ex) {
                System.out.println("Invalid time. Use 24-hour HH:MM format, for example 09:30.");
            }
        }
    }

    private static String readText(String prompt) {
        System.out.print(prompt);
        return SC.nextLine().trim();
    }

    private static int readInt(String prompt) {
        while (true) {
            try { return Integer.parseInt(readText(prompt)); }
            catch (NumberFormatException ex) { System.out.println("Please enter a whole number."); }
        }
    }

    private static double readDouble(String prompt) {
        while (true) {
            try { return Double.parseDouble(readText(prompt)); }
            catch (NumberFormatException ex) { System.out.println("Please enter a valid amount."); }
        }
    }
}