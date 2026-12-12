package com.ridehub;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.net.URLDecoder;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DriverBookingApiRoutes {

    private static RideHubService service;
    private static AppData data;

    public static void register(
            HttpServer server,
            RideHubService rideService,
            AppData appData) {

        service = rideService;
        data = appData;

        // GET: Fetch driver's booking requests
        server.createContext("/api/driver/bookings", exchange -> {

            addCors(exchange);

            if (exchange.getRequestMethod().equalsIgnoreCase("OPTIONS")) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) {
                send(exchange, 405,
                        "{\"status\":\"error\",\"message\":\"Method not allowed\"}");
                return;
            }

            try {
                String query = exchange.getRequestURI().getRawQuery();
                String driverIdText = getParameter(query, "driverId");

                if (driverIdText == null) {
                    send(exchange, 400, error("Driver ID is required."));
                    return;
                }

                int driverId = Integer.parseInt(driverIdText);
                Driver driver = findDriver(driverId);

                if (driver == null) {
                    send(exchange, 404, error("Driver not found."));
                    return;
                }

                List<Booking> bookings = service.getBookingsForDriver(driver);

                StringBuilder json = new StringBuilder();
                json.append("{\"status\":\"success\",\"bookings\":[");

                boolean first = true;

                for (Booking booking : bookings) {

                    Ride ride = findRide(booking.getRideId());

                    if (ride == null) continue;

                    if (!first) json.append(",");
                    first = false;

                    json.append("{")
                        .append("\"id\":").append(booking.getId()).append(",")
                        .append("\"rideId\":").append(ride.getId()).append(",")
                        .append("\"passengerId\":").append(booking.getPassengerId()).append(",")
                        .append("\"passengerName\":\"").append(escape(booking.getPassengerName())).append("\",")
                        .append("\"source\":\"").append(escape(ride.getSource())).append("\",")
                        .append("\"destination\":\"").append(escape(ride.getDestination())).append("\",")
                        .append("\"date\":\"").append(ride.getDate()).append("\",")
                        .append("\"departureTime\":\"").append(ride.getDepartureTime()).append("\",")
                        .append("\"vehicle\":\"").append(escape(ride.getVehicle())).append("\",")
                        .append("\"farePerSeat\":").append(ride.getFarePerSeat()).append(",")
                        .append("\"status\":\"").append(booking.getStatus()).append("\"")
                        .append("}");
                }

                json.append("]}");

                send(exchange, 200, json.toString());

            } catch (NumberFormatException e) {
                send(exchange, 400, error("Invalid driver ID."));
            } catch (Exception e) {
                e.printStackTrace();
                send(exchange, 500, error("Could not load booking requests."));
            }
        });


        // POST: Accept or reject booking
        server.createContext("/api/driver/booking-decision", exchange -> {

            addCors(exchange);

            if (exchange.getRequestMethod().equalsIgnoreCase("OPTIONS")) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                send(exchange, 405, error("Method not allowed"));
                return;
            }

            try {
                String body = readBody(exchange);

                String driverIdText = getJsonValue(body, "driverId");
                String bookingIdText = getJsonValue(body, "bookingId");
                String decision = getJsonValue(body, "decision");

                if (driverIdText == null ||
                    bookingIdText == null ||
                    decision == null) {

                    send(exchange, 400, error("Missing booking details."));
                    return;
                }

                int driverId = Integer.parseInt(driverIdText);
                int bookingId = Integer.parseInt(bookingIdText);

                Driver driver = findDriver(driverId);

                if (driver == null) {
                    send(exchange, 404, error("Driver not found."));
                    return;
                }

                boolean accept;

                if (decision.equalsIgnoreCase("ACCEPT")) {
                    accept = true;
                } else if (decision.equalsIgnoreCase("REJECT")) {
                    accept = false;
                } else {
                    send(exchange, 400, error("Invalid decision."));
                    return;
                }

                service.decideBooking(driver, bookingId, accept);

                send(exchange, 200,
                    "{\"status\":\"success\",\"message\":\"Booking updated successfully.\"}");

            } catch (NumberFormatException e) {
                send(exchange, 400, error("Invalid ID."));
            } catch (IllegalArgumentException | IllegalStateException e) {
                send(exchange, 400, error(e.getMessage()));
            } catch (Exception e) {
                e.printStackTrace();
                send(exchange, 500, error("Could not update booking."));
            }
        });
    }


    private static Driver findDriver(int id) {
        for (User user : data.users) {
            if (user.getId() == id && user instanceof Driver) {
                return (Driver) user;
            }
        }
        return null;
    }


    private static Ride findRide(int id) {
        for (Ride ride : data.rides) {
            if (ride.getId() == id) {
                return ride;
            }
        }
        return null;
    }


    private static String getParameter(String query, String key) {
        if (query == null) return null;

        for (String parameter : query.split("&")) {
            String[] parts = parameter.split("=", 2);

            if (parts.length == 2 && parts[0].equals(key)) {
                return URLDecoder.decode(parts[1], StandardCharsets.UTF_8);
            }
        }

        return null;
    }


    private static String getJsonValue(String json, String key) {
        Pattern pattern = Pattern.compile(
            "\"" + Pattern.quote(key) + "\"\\s*:\\s*\"([^\"]*)\""
        );

        Matcher matcher = pattern.matcher(json);

        return matcher.find() ? matcher.group(1) : null;
    }


    private static String readBody(HttpExchange exchange) throws IOException {
        try (InputStream input = exchange.getRequestBody()) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }


    private static String escape(String value) {
        if (value == null) return "";

        return value.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r");
    }


    private static String error(String message) {
        return "{\"status\":\"error\",\"message\":\"" + escape(message) + "\"}";
    }


    private static void addCors(HttpExchange exchange) {
        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Origin", "*"
        );

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Methods", "GET, POST, OPTIONS"
        );

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Headers", "Content-Type"
        );
    }


    private static void send(
            HttpExchange exchange,
            int status,
            String response) throws IOException {

        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
            "Content-Type", "application/json; charset=UTF-8"
        );

        exchange.sendResponseHeaders(status, bytes.length);

        try (var output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }
}