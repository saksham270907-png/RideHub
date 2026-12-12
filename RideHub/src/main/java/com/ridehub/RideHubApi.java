package com.ridehub;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RideHubApi {

    private static RideHubService service;
    private static AppData data;

    public static void main(String[] args) {

        try {
            DataStore store = new DataStore();
            data = store.load();

            service = new RideHubService(data, store);

            HttpServer server = HttpServer.create(
                new InetSocketAddress("localhost", 8080), 0
            );

            // =================================
            // HEALTH CHECK API
            // =================================

            server.createContext("/api/health", exchange -> {
                addCorsHeaders(exchange);

                if (handleOptions(exchange)) return;

                if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) {
                    sendResponse(exchange, 405,
                        error("Method not allowed"));
                    return;
                }

                sendResponse(exchange, 200,
                    "{\"status\":\"success\",\"message\":\"RideHub API is running!\"}");
            });

            // =================================
            // REGISTRATION API
            // =================================

            server.createContext("/api/register", exchange -> {
                addCorsHeaders(exchange);

                if (handleOptions(exchange)) return;

                if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                    sendResponse(exchange, 405,
                        error("Method not allowed"));
                    return;
                }

                try {
                    String body = readBody(exchange);

                    String name = getJsonValue(body, "name");
                    String username = getJsonValue(body, "username");
                    String password = getJsonValue(body, "password");
                    String role = getJsonValue(body, "role");
                    String phone = getJsonValue(body, "phone");

                    if (name == null || username == null ||
                        password == null || role == null) {

                        sendResponse(exchange, 400,
                            error("Please fill all required fields."));
                        return;
                    }

                    User user;

                    if (role.equalsIgnoreCase("DRIVER")) {

                        if (phone == null || phone.isBlank()) {
                            sendResponse(exchange, 400,
                                error("Phone number is required for drivers."));
                            return;
                        }

                        user = service.registerDriver(
                            name, username, password, phone
                        );

                    } else if (role.equalsIgnoreCase("PASSENGER")) {

                        user = service.registerPassenger(
                            name, username, password
                        );

                    } else {
                        sendResponse(exchange, 400,
                            error("Invalid role selected."));
                        return;
                    }

                    sendResponse(exchange, 201,
                        success("Registration successful!", user));

                } catch (IllegalArgumentException e) {
                    sendResponse(exchange, 400, error(e.getMessage()));

                } catch (Exception e) {
                    e.printStackTrace();
                    sendResponse(exchange, 500,
                        error("Registration failed due to a server error."));
                }
            });

            // =================================
            // LOGIN API
            // =================================

            server.createContext("/api/login", exchange -> {
                addCorsHeaders(exchange);

                if (handleOptions(exchange)) return;

                if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                    sendResponse(exchange, 405,
                        error("Method not allowed"));
                    return;
                }

                try {
                    String body = readBody(exchange);

                    String username = getJsonValue(body, "username");
                    String password = getJsonValue(body, "password");

                    if (username == null || password == null ||
                        username.isBlank() || password.isBlank()) {

                        sendResponse(exchange, 400,
                            error("Username and password are required."));
                        return;
                    }

                    User user = service.login(username, password);

                    if (user == null) {
                        sendResponse(exchange, 401,
                            error("Invalid username or password."));
                        return;
                    }

                    sendResponse(exchange, 200,
                        success("Login successful!", user));

                } catch (Exception e) {
                    e.printStackTrace();
                    sendResponse(exchange, 500,
                        error("Login failed due to a server error."));
                }
            });

            // =================================
            // RIDES API
            // GET  /api/rides?driverId=1  -> Fetch driver's rides
            // POST /api/rides             -> Publish a ride
            // =================================

            server.createContext("/api/rides", exchange -> {
                addCorsHeaders(exchange);

                if (handleOptions(exchange)) return;

                // GET: Fetch rides belonging to the requested driver
                if (exchange.getRequestMethod().equalsIgnoreCase("GET")) {
                    try {
                        String query = exchange.getRequestURI().getQuery();
                        String driverIdText = null;

                        if (query != null) {
                            for (String parameter : query.split("&")) {
                                String[] parts = parameter.split("=", 2);
                                if (parts.length == 2 && parts[0].equals("driverId")) {
                                    driverIdText = parts[1];
                                    break;
                                }
                            }
                        }

                        if (driverIdText == null || driverIdText.isBlank()) {
                            sendResponse(exchange, 400, error("Driver ID is required."));
                            return;
                        }

                        int driverId = Integer.parseInt(driverIdText);
                        Driver driver = null;

                        for (User user : data.users) {
                            if (user.getId() == driverId && user instanceof Driver) {
                                driver = (Driver) user;
                                break;
                            }
                        }

                        if (driver == null) {
                            sendResponse(exchange, 404, error("Driver not found."));
                            return;
                        }

                        StringBuilder response = new StringBuilder();
                        response.append("{\"status\":\"success\",\"rides\":[");

                        boolean first = true;
                        for (Ride ride : service.getRidesForDriver(driver)) {
                            if (!first) response.append(",");
                            first = false;

                            response.append("{")
                                .append("\"id\":").append(ride.getId()).append(",")
                                .append("\"driverId\":").append(ride.getDriverId()).append(",")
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

                    } catch (NumberFormatException e) {
                        sendResponse(exchange, 400, error("Invalid driver ID."));
                    } catch (Exception e) {
                        e.printStackTrace();
                        sendResponse(exchange, 500, error("Failed to fetch rides."));
                    }
                    return;
                }

                // POST: Publish a new ride
                if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                    sendResponse(exchange, 405, error("Method not allowed"));
                    return;
                }

                try {
                    String body = readBody(exchange);

                    String driverIdText = getJsonValue(body, "driverId");
                    String source = getJsonValue(body, "source");
                    String destination = getJsonValue(body, "destination");
                    String dateText = getJsonValue(body, "date");
                    String timeText = getJsonValue(body, "departureTime");
                    String vehicle = getJsonValue(body, "vehicle");
                    String seatsText = getJsonValue(body, "seats");
                    String fareText = getJsonValue(body, "fare");

                    if (driverIdText == null || source == null ||
                        destination == null || dateText == null ||
                        timeText == null || vehicle == null ||
                        seatsText == null || fareText == null) {

                        sendResponse(exchange, 400,
                            error("Please provide all ride details."));
                        return;
                    }

                    int driverId = Integer.parseInt(driverIdText);
                    Driver driver = null;

                    for (User user : data.users) {
                        if (user.getId() == driverId && user instanceof Driver) {
                            driver = (Driver) user;
                            break;
                        }
                    }

                    if (driver == null) {
                        sendResponse(exchange, 404, error("Driver not found."));
                        return;
                    }

                    LocalDate date = LocalDate.parse(dateText);
                    LocalTime time = LocalTime.parse(timeText);
                    int seats = Integer.parseInt(seatsText);
                    double fare = Double.parseDouble(fareText);

                    Ride ride = service.publishRide(
                        driver, source, destination, date, time, vehicle, seats, fare
                    );

                    String response =
                        "{\"status\":\"success\"," +
                        "\"message\":\"Ride published successfully!\"," +
                        "\"ride\":{" +
                        "\"id\":" + ride.getId() + "," +
                        "\"driverId\":" + ride.getDriverId() + "," +
                        "\"driverName\":\"" + escape(ride.getDriverName()) + "\"," +
                        "\"source\":\"" + escape(ride.getSource()) + "\"," +
                        "\"destination\":\"" + escape(ride.getDestination()) + "\"," +
                        "\"date\":\"" + ride.getDate() + "\"," +
                        "\"departureTime\":\"" + ride.getDepartureTime() + "\"," +
                        "\"vehicle\":\"" + escape(ride.getVehicle()) + "\"," +
                        "\"totalSeats\":" + ride.getTotalSeats() + "," +
                        "\"availableSeats\":" + ride.getAvailableSeats() + "," +
                        "\"farePerSeat\":" + ride.getFarePerSeat() +
                        "}}";

                    sendResponse(exchange, 201, response);

                } catch (NumberFormatException | DateTimeParseException e) {
                    sendResponse(exchange, 400,
                        error("Invalid number, date or time format."));
                } catch (IllegalArgumentException | IllegalStateException e) {
                    sendResponse(exchange, 400, error(e.getMessage()));
                } catch (Exception e) {
                    e.printStackTrace();
                    sendResponse(exchange, 500, error("Failed to publish ride."));
                }
            });

            // =================================
            // START SERVER
            // =================================

            PassengerApiRoutes.register(server, service, data);
            DriverBookingApiRoutes.register(server, service, data);

            server.start();

            System.out.println("==================================");
            System.out.println("       RIDEHUB API SERVER");
            System.out.println("==================================");
            System.out.println("Server running at:");
            System.out.println("http://localhost:8080");
            System.out.println("==================================");

        } catch (Exception e) {
            System.out.println("Failed to start RideHub API!");
            e.printStackTrace();
        }
    }

    // =================================
    // CORS HEADERS
    // =================================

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

    // =================================
    // OPTIONS REQUEST
    // =================================

    private static boolean handleOptions(HttpExchange exchange)
            throws IOException {

        if (exchange.getRequestMethod().equalsIgnoreCase("OPTIONS")) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return true;
        }

        return false;
    }

    // =================================
    // READ REQUEST BODY
    // =================================

    private static String readBody(HttpExchange exchange)
            throws IOException {

        return new String(
            exchange.getRequestBody().readAllBytes(),
            StandardCharsets.UTF_8
        );
    }

    // =================================
    // EXTRACT JSON VALUE
    // =================================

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

    // =================================
    // SUCCESS RESPONSE
    // =================================

    private static String success(String message, User user) {

        return "{\"status\":\"success\"," +
            "\"message\":\"" + escape(message) + "\"," +
            "\"user\":{" +
            "\"id\":" + user.getId() + "," +
            "\"name\":\"" + escape(user.getName()) + "\"," +
            "\"username\":\"" + escape(user.getUsername()) + "\"," +
            "\"role\":\"" + escape(user.getRole()) + "\"" +
            "}}";
    }

    // =================================
    // ERROR RESPONSE
    // =================================

    private static String error(String message) {

        return "{\"status\":\"error\",\"message\":\"" +
            escape(message) + "\"}";
    }

    // =================================
    // ESCAPE JSON STRINGS
    // =================================

    private static String escape(String value) {

        return value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t");
    }

    // =================================
    // SEND HTTP RESPONSE
    // =================================

    private static void sendResponse(
        HttpExchange exchange,
        int statusCode,
        String response
    ) throws IOException {

        byte[] responseBytes = response.getBytes(StandardCharsets.UTF_8);

        exchange.sendResponseHeaders(statusCode, responseBytes.length);

        try (OutputStream os = exchange.getResponseBody()) {
            os.write(responseBytes);
        }
    }
}