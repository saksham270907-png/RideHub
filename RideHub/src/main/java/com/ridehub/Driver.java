package com.ridehub;

public class Driver extends User {

    private static final long serialVersionUID = 1L;
    private final String phone;

    public Driver(int id, String name, String username, String password, String phone) {
        super(id, name, username, password);
        this.phone = phone;
    }

    public Driver(int id, String name, String username,
                  String passwordHash, String phone, boolean alreadyHashed) {
        super(id, name, username, passwordHash, alreadyHashed);
        this.phone = phone;
    }

    public String getPhone() {
        return phone;
    }

    public String getRole() {
        return "DRIVER";
    }
}