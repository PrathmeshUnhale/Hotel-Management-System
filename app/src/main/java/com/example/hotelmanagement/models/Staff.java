package com.example.hotelmanagement.models;

public class Staff {
    private String id; // Unique identifier for the staff
    private String name; // Staff member's name
    private String email; // Staff member's email
    private String position; // Staff member's position

    // Constructor
    public Staff(String id, String name, String email, String position) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.position = position;
    }

    // Getters
    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPosition() {
        return position;
    }

    // Optionally, you can add setters if needed
} 