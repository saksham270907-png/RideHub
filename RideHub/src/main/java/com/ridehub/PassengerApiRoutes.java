package com.ridehub;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PassengerApiRoutes {

    private static RideHubService service;
    private static AppData data;

    public static void register(HttpServer server,
                                RideHubService rideService,
                                AppData appData) {

        service = rideService;
        data = appData;

        // =====================================
        // SEARCH RIDES API
        // GET /api/rides/search
        // =====================================

        server.createContext("/api/rides/search", exchange -> {

            addCorsHeaders(exchange);

            if (handleOptions(exchange)) return;

            if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) {
                sendResponse(exchange, 405, error("Method not allowed."));
                return;
            }

            try {

                String source = getQueryValue(exchange, "source");
                String destination = getQueryValue(exchange, "destination");
                String dateText = getQueryValue(exchange, "date");

                if (source == null || destination == null || dateText == null) {
                    sendResponse(exchange, 400,
                        error("Please provide source, destination and date."));
                    return;
                }

                LocalDate date = LocalDate.parse(dateText);

                List<Ride> rides = service.searchRides(
                    source, destination, date
                );

                StringBuilder response = new StringBuilder();

                response.append("{\"status\":\"success\",\"rides\":[");

                boolean first = true;

                for (Ride ride : rides) {

                    if (!first) response.append(",");
                    first = false;

                    response.append("{")
                        .append("\"id\":").append(ride.getId()).append(",")
                        .append("\"driverId\":").append(ride.getDriverId()).append(",")
                        .append("\"driverName\":\"").append(escape(ride.getDriverName())).append("\",")
                        .append("\"source\":\"").append(escape(ride.getSource())).append("\",")
                        .append("\"destination\":\"").append(escape(ride.getDestination())).append("\",")
                        .append("\"date\":\"").append(ride.getDate()).append("\",")
                        .append("\"departureTime\":\"").append(ride.getDepartureTime()).append("\",")
                        .append("\"vehicle\":\"").append(escape(ride.getVehicle())).append("\",")
                        .append("\"totalSeats\":").append(ride.getTotalSeats()).append(",")
                        .append("\"availableSeats\":").append(ride.getAvailableSeats()).append(",")
                        .append("\"farePerSeat\":").append(ride.getFarePerSeat())
                        .append("}");
                }

                response.append("]}");

                sendResponse(exchange, 200, response.toString());

            } catch (Exception e) {

                e.printStackTrace();

                sendResponse(exchange, 400,
                    error("Unable to search rides. Check the entered details."));
            }
        });


        // =====================================
        // BOOK RIDE API
        // POST /api/bookings
        // =====================================

        server.createContext("/api/bookings", exchange -> {

            addCorsHeaders(exchange);

            if (handleOptions(exchange)) return;

            // POST: Request a booking
            if (exchange.getRequestMethod().equalsIgnoreCase("POST")) {

                try {

                    String body = readBody(exchange);

                    String passengerIdText = getJsonValue(body, "passengerId");
                    String rideIdText = getJsonValue(body, "rideId");

                    if (passengerIdText == null || rideIdText == null) {
                        sendResponse(exchange, 400,
                            error("Passenger ID and Ride ID are required."));
                        return;
                    }

                    int passengerId = Integer.parseInt(passengerIdText);
                    int rideId = Integer.parseInt(rideIdText);

                    Passenger passenger = null;

                    for (User user : data.users) {

                        if (user.getId() == passengerId &&
                            user instanceof Passenger) {

                            passenger = (Passenger) user;
                            break;
                        }
                    }

                    if (passenger == null) {
                        sendResponse(exchange, 404,
                            error("Passenger not found."));
                        return;
                    }

                    Booking booking = service.requestBooking(
                        passenger, rideId
                    );

                    String response =
                        "{\"status\":\"success\"," +
                        "\"message\":\"Booking request submitted successfully!\"," +
                        "\"booking\":{" +
                        "\"id\":" + booking.getId() + "," +
                        "\"rideId\":" + booking.getRideId() + "," +
                        "\"passengerId\":" + booking.getPassengerId() + "," +
                        "\"status\":\"" + booking.getStatus() + "\"" +
                        "}}";

                    sendResponse(exchange, 201, response);

                } catch (NumberFormatException e) {

                    sendResponse(exchange, 400,
                        error("Invalid passenger ID or ride ID."));

                } catch (IllegalArgumentException | IllegalStateException e) {

                    sendResponse(exchange, 400, error(e.getMessage()));

                } catch (Exception e) {

                    e.printStackTrace();

                    sendResponse(exchange, 500,
                        error("Booking request failed."));
                }

                return;
            }


            // GET: Fetch passenger bookings
            if (exchange.getRequestMethod().equalsIgnoreCase("GET")) {

                try {

                    String passengerIdText =
                        getQueryValue(exchange, "passengerId");

                    if (passengerIdText == null) {
                        sendResponse(exchange, 400,
                            error("Passenger ID is required."));
                        return;
                    }

                    int passengerId = Integer.parseInt(passengerIdText);

                    Passenger passenger = null;

                    for (User user : data.users) {

                        if (user.getId() == passengerId &&
                            user instanceof Passenger) {

                            passenger = (Passenger) user;
                            break;
                        }
                    }

                    if (passenger == null) {
                        sendResponse(exchange, 404,
                            error("Passenger not found."));
                        return;
                    }

                    List<Booking> bookings =
                        service.getBookingsForPassenger(passenger);

                    StringBuilder response = new StringBuilder();

                    response.append("{\"status\":\"success\",\"bookings\":[");

                    boolean first = true;

                    for (Booking booking : bookings) {

                        Ride ride = null;

                        for (Ride item : data.rides) {
                            if (item.getId() == booking.getRideId()) {
                                ride = item;
                                break;
                            }
                        }

                        if (ride == null) continue;

                        if (!first) response.append(",");
                        first = false;

                        response.append("{")
                            .append("\"id\":").append(booking.getId()).append(",")
                            .append("\"rideId\":").append(booking.getRideId()).append(",")
                            .append("\"source\":\"").append(escape(ride.getSource())).append("\",")
                            .append("\"destination\":\"").append(escape(ride.getDestination())).append("\",")
                            .append("\"date\":\"").append(ride.getDate()).append("\",")
                            .append("\"departureTime\":\"").append(ride.getDepartureTime()).append("\",")
                            .append("\"farePerSeat\":").append(ride.getFarePerSeat()).append(",")
                            .append("\"status\":\"").append(booking.getStatus()).append("\"")
                            .append("}");
                    }

                    response.append("]}");

                    sendResponse(exchange, 200, response.toString());

                } catch (NumberFormatException e) {

                    sendResponse(exchange, 400,
                        error("Invalid passenger ID."));

                } catch (Exception e) {

                    e.printStackTrace();

                    sendResponse(exchange, 500,
                        error("Unable to fetch passenger bookings."));
                }

                return;
            }

            sendResponse(exchange, 405, error("Method not allowed."));
        });
    }


    // =====================================
    // QUERY PARAMETER
    // =====================================

    private static String getQueryValue(
        HttpExchange exchange, String key
    ) {

        String query = exchange.getRequestURI().getRawQuery();

        if (query == null) return null;

        for (String parameter : query.split("&")) {

            String[] parts = parameter.split("=", 2);

            if (parts.length == 2 && parts[0].equals(key)) {

                return URLDecoder.decode(
                    parts[1], StandardCharsets.UTF_8
                );
            }
        }

        return null;
    }


    // =====================================
    // JSON VALUE
    // =====================================

    private static String getJsonValue(String json, String key) {

        Pattern pattern = Pattern.compile(
            "\"" + Pattern.quote(key) +
            "\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\""
        );

        Matcher matcher = pattern.matcher(json);

        if (!matcher.find()) return null;

        return matcher.group(1)
            .replace("\\\"", "\"")
            .replace("\\\\", "\\")
            .replace("\\n", "\n")
            .replace("\\r", "\r")
            .replace("\\t", "\t");
    }


    // =====================================
    // READ BODY
    // =====================================

    private static String readBody(HttpExchange exchange)
            throws IOException {

        return new String(
            exchange.getRequestBody().readAllBytes(),
            StandardCharsets.UTF_8
        );
    }


    // =====================================
    // CORS
    // =====================================

    private static void addCorsHeaders(HttpExchange exchange) {

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Origin", "*"
        );

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Methods", "GET, POST, OPTIONS"
        );

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Headers", "Content-Type"
        );

        exchange.getResponseHeaders().set(
            "Content-Type", "application/json; charset=UTF-8"
        );
    }


    // =====================================
    // OPTIONS
    // =====================================

    private static boolean handleOptions(HttpExchange exchange)
            throws IOException {

        if (exchange.getRequestMethod().equalsIgnoreCase("OPTIONS")) {

            exchange.sendResponseHeaders(204, -1);
            exchange.close();

            return true;
        }

        return false;
    }


    // =====================================
    // ESCAPE JSON
    // =====================================

    private static String escape(String value) {

        return value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t");
    }


    // =====================================
    // ERROR RESPONSE
    // =====================================

    private static String error(String message) {

        return "{\"status\":\"error\",\"message\":\"" +
            escape(message) + "\"}";
    }


    // =====================================
    // SEND RESPONSE
    // =====================================

    private static void sendResponse(
        HttpExchange exchange,
        int statusCode,
        String response
    ) throws IOException {

        byte[] responseBytes =
            response.getBytes(StandardCharsets.UTF_8);

        exchange.sendResponseHeaders(
            statusCode, responseBytes.length
        );

        try (OutputStream os = exchange.getResponseBody()) {
            os.write(responseBytes);
        }
    }
}