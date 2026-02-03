package com.example.hotelmanagement;

public class Details {
    private String username;
    private String phone;
    private String pass;

    public Details(int anInt, String string, String cursorString, String s) {

    }

    public Details(String username, String phone, String pass) {
        this.username = username;
        this.phone = phone;
        this.pass = pass;
    }

    public String getPhone() {
        return phone;
    }

    public String getUsername() {
        return username;
    }

    public String getPass() {
        return pass;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public void setPass(String pass) {
        this.pass = pass;
    }
}
