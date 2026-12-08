package com.ridehub;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class RideHubService {
    private final AppData data;
    private final DataStore store;

    public RideHubService(AppData data, DataStore store) {
        this.data = data;
        this.store = store;
    }

    private void persist() { store.save(data); }

    public User registerDriver(String name, String username, String password, String phone) {
        validateNewAccount(name, username, password);
        if (phone.isBlank()) throw new IllegalArgumentException("Phone number is required.");
        Driver driver = new Driver(data.nextUserId++, name.trim(), username.trim(), password, phone.trim());
        data.users.add(driver);
        persist();
        return driver;
    }

    public User registerPassenger(String name, String username, String password) {
        validateNewAccount(name, username, password);
        Passenger passenger = new Passenger(data.nextUserId++, name.trim(), username.trim(), password);
        data.users.add(passenger);
        persist();
        return passenger;
    }

    private void validateNewAccount(String name, String username, String password) {
        if (name.isBlank() || username.isBlank() || password.isBlank())
            throw new IllegalArgumentException("Name, username and password cannot be empty.");
        if (password.length() < 4) throw new IllegalArgumentException("Password must contain at least 4 characters.");
        if (findUserByUsername(username.trim()) != null)
            throw new IllegalArgumentException("That username is already registered.");
    }

    public User login(String username, String password) {
        for (User user : data.users) {
            if (user.getUsername().equalsIgnoreCase(username.trim()) && user.passwordMatches(password))
                return user;
        }
        return null;
    }

    private User findUserByUsername(String username) {
        for (User user : data.users)
            if (user.getUsername().equalsIgnoreCase(username)) return user;
        return null;
    }

    public Ride publishRide(Driver driver, String source, String destination, LocalDate date,
                            LocalTime time, String vehicle, int seats, double fare) {
        if (source.isBlank() || destination.isBlank() || vehicle.isBlank())
            throw new IllegalArgumentException("Source, destination and vehicle are required.");
        if (source.equalsIgnoreCase(destination))
            throw new IllegalArgumentException("Source and destination must be different.");
        if (date.isBefore(LocalDate.now()))
            throw new IllegalArgumentException("Ride date cannot be in the past.");
        if (seats < 1 || seats > 8)
            throw new IllegalArgumentException("Seats must be between 1 and 8.");
        if (!Double.isFinite(fare) || fare <= 0)
            throw new IllegalArgumentException("Fare per seat must be greater than zero.");

        Ride ride = new Ride(data.nextRideId++, driver, source.trim(), destination.trim(),
                             date, time, vehicle.trim(), seats, fare);
        data.rides.add(ride);
        persist();
        return ride;
    }

    public List<Ride> searchRides(String source, String destination, LocalDate date) {
        List<Ride> results = new ArrayList<>();
        for (Ride ride : data.rides) {
            if (ride.isActive() && ride.getAvailableSeats() > 0
                && ride.getDate().equals(date)
                && ride.getSource().equalsIgnoreCase(source.trim())
                && ride.getDestination().equalsIgnoreCase(destination.trim())) {
                results.add(ride);
            }
        }
        return results;
    }

    public synchronized Booking requestBooking(Passenger passenger, int rideId) {
        Ride ride = findRide(rideId);
        if (ride == null || !ride.isActive()) throw new IllegalArgumentException("Ride not found or inactive.");
        if (ride.getDriverId() == passenger.getId())
            throw new IllegalArgumentException("You cannot book your own ride.");
        if (ride.getAvailableSeats() <= 0) throw new IllegalArgumentException("No seats are available.");

        for (Booking b : data.bookings) {
            if (b.getRideId() == rideId && b.getPassengerId() == passenger.getId()
                && b.getStatus() != Booking.Status.REJECTED) {
                throw new IllegalArgumentException("You already have a pending or accepted request for this ride.");
            }
        }

        Booking booking = new Booking(data.nextBookingId++, ride, passenger);
        data.bookings.add(booking);
        persist();
        return booking;
    }

    public List<Booking> getBookingsForDriver(Driver driver) {
        List<Booking> result = new ArrayList<>();
        for (Booking b : data.bookings) {
            Ride ride = findRide(b.getRideId());
            if (ride != null && ride.getDriverId() == driver.getId()) result.add(b);
        }
        return result;
    }

    public List<Booking> getBookingsForPassenger(Passenger passenger) {
        List<Booking> result = new ArrayList<>();
        for (Booking b : data.bookings)
            if (b.getPassengerId() == passenger.getId()) result.add(b);
        return result;
    }

    public synchronized void decideBooking(Driver driver, int bookingId, boolean accept) {
        Booking booking = findBooking(bookingId);
        if (booking == null) throw new IllegalArgumentException("Booking not found.");
        Ride ride = findRide(booking.getRideId());
        if (ride == null || ride.getDriverId() != driver.getId())
            throw new IllegalArgumentException("You can only manage requests for your own rides.");
        if (booking.getStatus() != Booking.Status.PENDING)
            throw new IllegalArgumentException("This request has already been processed.");

        if (accept) {
            if (ride.getAvailableSeats() <= 0) throw new IllegalArgumentException("No seats remain.");
            ride.reserveSeat();
            booking.setStatus(Booking.Status.ACCEPTED);
        } else {
            booking.setStatus(Booking.Status.REJECTED);
        }
        persist();
    }

    public List<Ride> getRidesForDriver(Driver driver) {
        List<Ride> result = new ArrayList<>();
        for (Ride ride : data.rides)
            if (ride.getDriverId() == driver.getId()) result.add(ride);
        return result;
    }

    private Ride findRide(int id) {
        for (Ride ride : data.rides) if (ride.getId() == id) return ride;
        return null;
    }

    private Booking findBooking(int id) {
        for (Booking booking : data.bookings) if (booking.getId() == id) return booking;
        return null;
    }
}