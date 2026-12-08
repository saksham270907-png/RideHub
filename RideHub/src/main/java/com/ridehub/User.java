package com.ridehub;

import java.io.Serializable;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

public abstract class User implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int id;
    private final String name;
    private final String username;
    private final String password;

    protected User(int id, String name, String username, String password) {
        this(id, name, username, hashPassword(password), true);
    }

    protected User(int id, String name, String username,
                   String password, boolean alreadyHashed) {
        this.id = id;
        this.name = name;
        this.username = username;
        this.password = alreadyHashed ? password : hashPassword(password);
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return password;
    }

    public boolean passwordMatches(String candidate) {
        return password.equals(hashPassword(candidate));
    }

    private static String hashPassword(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(
                input.getBytes(java.nio.charset.StandardCharsets.UTF_8)
            );
            return Base64.getEncoder().encodeToString(hash);

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public abstract String getRole();
}