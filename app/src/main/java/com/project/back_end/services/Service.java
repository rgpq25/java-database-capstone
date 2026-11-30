package com.project.back_end.services;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * Shared business logic used by several controllers (token checks, logins, filtering, validation).
 *
 * Implemented so far: validateToken (Module 4, MVC login).
 * Still to implement in Module 5 (REST endpoints), as described by the course:
 *   - validateAdmin(Admin): check admin credentials and return a token
 *   - filterDoctor(name, specialty, time): filter doctors by any combination of the three
 *   - validateAppointment(Appointment): 1 = slot available, 0 = not available, -1 = doctor not found
 *   - validatePatient(Patient): false when a patient with the same email or phone exists
 *   - validatePatientLogin(Login): check patient credentials and return a token
 *   - filterPatient(condition, name, token): filter a patient's appointments
 */
@org.springframework.stereotype.Service
public class Service {

    private final TokenService tokenService;

    public Service(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    /**
     * Checks that the token is valid for the given role ("admin", "doctor" or "patient").
     * Returns 200 with an empty body when valid, or 401 with an "error" message when not.
     */
    public ResponseEntity<Map<String, String>> validateToken(String token, String user) {
        Map<String, String> response = new HashMap<>();
        if (!tokenService.validateToken(token, user)) {
            response.put("error", "Invalid or expired token");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }
        return ResponseEntity.ok(response);
    }
}
