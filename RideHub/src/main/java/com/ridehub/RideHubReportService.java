package com.ridehub;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class RideHubReportService {
    private final AppData data;

    public RideHubReportService(AppData data) {
        this.data = data;
    }

    public String buildSummary() {
        long totalRides = data.rides.stream().count();
        long activeRides = data.rides.stream().filter(Ride::isActive).count();
        long pending = data.bookings.stream()
                .filter(b -> b.getStatus() == Booking.Status.PENDING).count();
        long accepted = data.bookings.stream()
                .filter(b -> b.getStatus() == Booking.Status.ACCEPTED).count();
        long rejected = data.bookings.stream()
                .filter(b -> b.getStatus() == Booking.Status.REJECTED).count();

        double acceptedFareTotal = data.bookings.stream()
                .filter(b -> b.getStatus() == Booking.Status.ACCEPTED)
                .mapToDouble(b -> findRide(b.getRideId()).map(Ride::getFarePerSeat).orElse(0.0))
                .sum();

        return "\n========== RIDEHUB REPORT ==========\n"
                + "Total rides: " + totalRides + "\n"
                + "Active rides: " + activeRides + "\n"
                + "Pending bookings: " + pending + "\n"
                + "Accepted bookings: " + accepted + "\n"
                + "Rejected bookings: " + rejected + "\n"
                + String.format("Total accepted fare value (estimate): Rs. %.2f%n", acceptedFareTotal)
                + "====================================";
    }

    public List<Ride> getMostAvailableRides(int limit) {
        return data.rides.stream()
                .filter(Ride::isActive)
                .sorted(Comparator.comparingInt(Ride::getAvailableSeats).reversed())
                .limit(Math.max(0, limit))
                .collect(Collectors.toList());
    }

    public Map<Booking.Status, Long> getBookingCountsByStatus() {
        return data.bookings.stream()
                .collect(Collectors.groupingBy(Booking::getStatus, Collectors.counting()));
    }

    private java.util.Optional<Ride> findRide(int rideId) {
        return data.rides.stream().filter(r -> r.getId() == rideId).findFirst();
    }
}