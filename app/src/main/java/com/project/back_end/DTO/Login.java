package com.project.back_end.DTO;

/**
 * Login request body for doctors and patients: { "email": "...", "password": "..." }.
 * (Admins log in with their username, so they send an Admin object instead.)
 */
public class Login {

    private String email;
    private String password;

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
