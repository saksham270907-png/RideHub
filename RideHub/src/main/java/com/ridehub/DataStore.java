package com.ridehub;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

public class DataStore {

    public DataStore() {
    }
    public AppData load() {

        AppData data = new AppData();

        Map<Integer, Driver> drivers = new HashMap<>();
        Map<Integer, Passenger> passengers = new HashMap<>();

        try (Connection con = DatabaseConnection.getConnection()) {

            // 1. Load Users
            String userQuery = "SELECT * FROM users";

            try (Statement st = con.createStatement();
                 ResultSet rs = st.executeQuery(userQuery)) {

                while (rs.next()) {

                    int id = rs.getInt("id");
                    String name = rs.getString("name");
                    String username = rs.getString("username");
                    String passwordHash = rs.getString("password_hash");
                    String role = rs.getString("role");
                    String phone = rs.getString("phone");

                    if (role.equals("DRIVER")) {

                        Driver driver = new Driver(
                            id, name, username, passwordHash, phone, true
                        );

                        data.users.add(driver);
                        drivers.put(id, driver);

                    } else {

                        Passenger passenger = new Passenger(
                            id, name, username, passwordHash, true
                        );

                        data.users.add(passenger);
                        passengers.put(id, passenger);
                    }

                    data.nextUserId = Math.max(data.nextUserId, id + 1);
                }
            }

            // 2. Load Rides
            String rideQuery = "SELECT * FROM rides";

            try (Statement st = con.createStatement();
                 ResultSet rs = st.executeQuery(rideQuery)) {

                while (rs.next()) {

                    int driverId = rs.getInt("driver_id");
                    Driver driver = drivers.get(driverId);

                    if (driver == null) {
                        continue;
                    }

                    Ride ride = new Ride(
                        rs.getInt("id"),
                        driver,
                        rs.getString("source"),
                        rs.getString("destination"),
                        rs.getDate("ride_date").toLocalDate(),
                        rs.getTime("departure_time").toLocalTime(),
                        rs.getString("vehicle"),
                        rs.getInt("total_seats"),
                        rs.getInt("available_seats"),
                        rs.getDouble("fare_per_seat"),
                        rs.getBoolean("active")
                    );

                    data.rides.add(ride);

                    data.nextRideId = Math.max(
                        data.nextRideId, ride.getId() + 1
                    );
                }
            }

            // 3. Load Bookings
            String bookingQuery = "SELECT * FROM bookings";

            try (Statement st = con.createStatement();
                 ResultSet rs = st.executeQuery(bookingQuery)) {

                while (rs.next()) {

                    int passengerId = rs.getInt("passenger_id");
                    Passenger passenger = passengers.get(passengerId);

                    if (passenger == null) {
                        continue;
                    }

                    Booking booking = new Booking(
                        rs.getInt("id"),
                        rs.getInt("ride_id"),
                        passengerId,
                        passenger.getName(),
                        Booking.Status.valueOf(rs.getString("status")),
                        rs.getTimestamp("created_at").toLocalDateTime()
                    );

                    data.bookings.add(booking);

                    data.nextBookingId = Math.max(
                        data.nextBookingId, booking.getId() + 1
                    );
                }
            }

            System.out.println("RideHub data loaded from MySQL successfully.");

        } catch (SQLException e) {

            throw new IllegalStateException(
                "Unable to load RideHub data: " + e.getMessage(), e
            );
        }

        return data;
    }

    public void save(AppData data) {

        try (Connection con = DatabaseConnection.getConnection()) {

            con.setAutoCommit(false);

            try {

                // Delete in foreign-key order
                try (Statement st = con.createStatement()) {
                    st.executeUpdate("DELETE FROM bookings");
                    st.executeUpdate("DELETE FROM rides");
                    st.executeUpdate("DELETE FROM users");
                }

                // 1. Save Users
                String userSQL =
                    "INSERT INTO users (id, name, username, password_hash, role, phone) "
                    + "VALUES (?, ?, ?, ?, ?, ?)";

                try (PreparedStatement ps = con.prepareStatement(userSQL)) {

                    for (User user : data.users) {

                        ps.setInt(1, user.getId());
                        ps.setString(2, user.getName());
                        ps.setString(3, user.getUsername());
                        ps.setString(4, user.getPasswordHash());
                        ps.setString(5, user.getRole());

                        if (user instanceof Driver) {
                            ps.setString(6, ((Driver) user).getPhone());
                        } else {
                            ps.setNull(6, Types.VARCHAR);
                        }

                        ps.addBatch();
                    }

                    ps.executeBatch();
                }

                // 2. Save Rides
                String rideSQL =
                    "INSERT INTO rides (id, driver_id, source, destination, "
                    + "ride_date, departure_time, vehicle, total_seats, "
                    + "available_seats, fare_per_seat, active) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

                try (PreparedStatement ps = con.prepareStatement(rideSQL)) {

                    for (Ride ride : data.rides) {

                        ps.setInt(1, ride.getId());
                        ps.setInt(2, ride.getDriverId());
                        ps.setString(3, ride.getSource());
                        ps.setString(4, ride.getDestination());
                        ps.setDate(5, Date.valueOf(ride.getDate()));
                        ps.setTime(6, Time.valueOf(ride.getDepartureTime()));
                        ps.setString(7, ride.getVehicle());
                        ps.setInt(8, ride.getTotalSeats());
                        ps.setInt(9, ride.getAvailableSeats());
                        ps.setDouble(10, ride.getFarePerSeat());
                        ps.setBoolean(11, ride.isActive());

                        ps.addBatch();
                    }

                    ps.executeBatch();
                }

                // 3. Save Bookings
                String bookingSQL =
                    "INSERT INTO bookings (id, ride_id, passenger_id, status, created_at) "
                    + "VALUES (?, ?, ?, ?, ?)";

                try (PreparedStatement ps = con.prepareStatement(bookingSQL)) {

                    for (Booking booking : data.bookings) {

                        ps.setInt(1, booking.getId());
                        ps.setInt(2, booking.getRideId());
                        ps.setInt(3, booking.getPassengerId());
                        ps.setString(4, booking.getStatus().name());
                        ps.setTimestamp(
                            5, Timestamp.valueOf(booking.getCreatedAt())
                        );

                        ps.addBatch();
                    }

                    ps.executeBatch();
                }

                con.commit();

                System.out.println("RideHub data saved to MySQL successfully.");

            } catch (SQLException e) {

                con.rollback();
                throw e;
            }

        } catch (SQLException e) {

            throw new IllegalStateException(
                "Unable to save RideHub data: " + e.getMessage(), e
            );
        }
    }
}