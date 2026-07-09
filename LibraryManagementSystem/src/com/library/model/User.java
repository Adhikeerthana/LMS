package com.library.model;

/**
 * Represents a registered library member.
 */
public class User {
    private int id;
    private String name;
    private String email;
    private String phone;

    public User(int id, String name, String email, String phone) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.phone = phone;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }

    public void setName(String name) { this.name = name; }
    public void setEmail(String email) { this.email = email; }
    public void setPhone(String phone) { this.phone = phone; }

    public String toFileLine() {
        return id + "|" + name + "|" + email + "|" + phone;
    }

    public static User fromFileLine(String line) {
        String[] p = line.split("\\|", -1);
        return new User(Integer.parseInt(p[0]), p[1], p[2], p[3]);
    }

    @Override
    public String toString() {
        return String.format("[%d] %s | %s | %s", id, name, email, phone);
    }
}
