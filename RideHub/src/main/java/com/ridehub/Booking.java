package com.ridehub;

import java.io.Serializable;
import java.time.LocalDateTime;

public class Booking implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum Status {
        PENDING, ACCEPTED, REJECTED
    }

    private final int id;
    private final int rideId;
    private final int passengerId;
    private final String passengerName;
    private Status status;
    private final LocalDateTime createdAt;

    // Normal booking creation
    public Booking(int id, Ride ride, Passenger passenger) {
        this(id, ride.getId(), passenger.getId(),
             passenger.getName(), Status.PENDING, LocalDateTime.now());
    }

    // Restore booking from database
    public Booking(int id, int rideId, int passengerId,
                   String passengerName, Status status,
                   LocalDateTime createdAt) {

        this.id = id;
        this.rideId = rideId;
        this.passengerId = passengerId;
        this.passengerName = passengerName;
        this.status = status;
        this.createdAt = createdAt;
    }

    public int getId() { return id; }
    public int getRideId() { return rideId; }
    public int getPassengerId() { return passengerId; }
    public String getPassengerName() { return passengerName; }
    public Status getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setStatus(Status status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return "Booking #" + id + " | Ride #" + rideId +
               " | Passenger: " + passengerName +
               " | Status: " + status +
               " | Requested: " + createdAt;
    }
}