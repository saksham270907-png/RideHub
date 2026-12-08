package com.ridehub;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalTime;

public class Ride implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int id;
    private final int driverId;
    private final String driverName;
    private final String source;
    private final String destination;
    private final LocalDate date;
    private final LocalTime departureTime;
    private final String vehicle;
    private final int totalSeats;
    private final double farePerSeat;
    private int availableSeats;
    private boolean active = true;

    public Ride(int id, Driver driver, String source, String destination,
                LocalDate date, LocalTime departureTime, String vehicle,
                int totalSeats, double farePerSeat) {

        this(id, driver, source, destination, date, departureTime,
             vehicle, totalSeats, totalSeats, farePerSeat, true);
    }

    public Ride(int id, Driver driver, String source, String destination,
                LocalDate date, LocalTime departureTime, String vehicle,
                int totalSeats, int availableSeats, double farePerSeat,
                boolean active) {

        this.id = id;
        this.driverId = driver.getId();
        this.driverName = driver.getName();
        this.source = source;
        this.destination = destination;
        this.date = date;
        this.departureTime = departureTime;
        this.vehicle = vehicle;
        this.totalSeats = totalSeats;
        this.availableSeats = availableSeats;
        this.farePerSeat = farePerSeat;
        this.active = active;
    }

    public int getId() { return id; }
    public int getDriverId() { return driverId; }
    public String getDriverName() { return driverName; }
    public String getSource() { return source; }
    public String getDestination() { return destination; }
    public LocalDate getDate() { return date; }
    public LocalTime getDepartureTime() { return departureTime; }
    public String getVehicle() { return vehicle; }
    public int getTotalSeats() { return totalSeats; }
    public int getAvailableSeats() { return availableSeats; }
    public double getFarePerSeat() { return farePerSeat; }
    public boolean isActive() { return active; }

    public void reserveSeat() {
        if (availableSeats <= 0)
            throw new IllegalStateException("No seats are available.");

        availableSeats--;
    }

    public void releaseSeat() {
        if (availableSeats < totalSeats)
            availableSeats++;
    }

    public void deactivate() {
        active = false;
    }
    @Override
    public String toString() {
        return String.format(
            "Ride #%d | %s -> %s | %s at %s | Driver: %s | Vehicle: %s | Seats: %d/%d | Fare/seat: Rs. %.2f",
            id, source, destination, date, departureTime, driverName,
            vehicle, availableSeats, totalSeats, farePerSeat
        );
    }
}