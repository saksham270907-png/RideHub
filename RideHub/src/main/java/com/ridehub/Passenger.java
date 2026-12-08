package com.ridehub;

public class Passenger extends User {

    private static final long serialVersionUID = 1L;

    // Normal registration
    public Passenger(int id, String name, String username, String password) {
        super(id, name, username, password);
    }

    // Restore passenger from database using an existing password hash
    public Passenger(int id, String name, String username,
                     String passwordHash, boolean alreadyHashed) {
        super(id, name, username, passwordHash, alreadyHashed);
    }

    @Override
    public String getRole() {
        return "PASSENGER";
    }
}