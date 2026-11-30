package com.project.back_end.controllers;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Patient;
import com.project.back_end.services.PatientService;
import com.project.back_end.services.Service;

import jakarta.validation.Valid;

/**
 * Patient endpoints: sign-up, login, profile and appointment history. Base path: /patient
 */
@RestController
@RequestMapping("/patient")
public class PatientController {

    private final PatientService patientService;
    private final Service service;

    public PatientController(PatientService patientService, Service service) {
        this.patientService = patientService;
        this.service = service;
    }

    /** GET /patient/{token}  →  { "patient": {...} } */
    @GetMapping("/{token}")
    public ResponseEntity<?> getPatient(@PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, "patient");
        if (!check.getStatusCode().is2xxSuccessful()) {
            return check;
        }
        return patientService.getPatientDetails(token);
    }

    /** POST /patient  (sign-up)  →  201 created, 409 email or phone already registered */
    @PostMapping
    public ResponseEntity<Map<String, String>> createPatient(@Valid @RequestBody Patient patient) {
        if (!service.validatePatient(patient)) {
            return message(HttpStatus.CONFLICT, "Patient with email id or phone no already exist");
        }
        if (patientService.createPatient(patient) == 1) {
            return message(HttpStatus.CREATED, "Signup successful");
        }
        return message(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error");
    }

    /** POST /patient/login  { "email", "password" }  →  200 { "token" } or 401 */
    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestBody Login login) {
        return service.validatePatientLogin(login);
    }

    /**
     * GET /patient/{id}/{user}/{token}  →  { "appointments": [...] }
     * user = "patient": the patient's own history; user = "doctor": only their appointments with this doctor.
     */
    @GetMapping("/{id}/{user}/{token}")
    public ResponseEntity<?> getPatientAppointment(@PathVariable Long id, @PathVariable String user,
            @PathVariable String token) {
        if (!"patient".equals(user) && !"doctor".equals(user)) {
            return message(HttpStatus.BAD_REQUEST, "user must be 'patient' or 'doctor'");
        }
        ResponseEntity<Map<String, String>> check = service.validateToken(token, user);
        if (!check.getStatusCode().is2xxSuccessful()) {
            return check;
        }
        return "doctor".equals(user)
                ? patientService.getPatientAppointmentForDoctor(id, token)
                : patientService.getPatientAppointment(id, token);
    }

    /** GET /patient/filter/{condition}/{name}/{token}  (condition: past/future, "null" = no filter) */
    @GetMapping("/filter/{condition}/{name}/{token}")
    public ResponseEntity<?> filterPatientAppointment(@PathVariable String condition, @PathVariable String name,
            @PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, "patient");
        if (!check.getStatusCode().is2xxSuccessful()) {
            return check;
        }
        return service.filterPatient(condition, name, token);
    }

    private static ResponseEntity<Map<String, String>> message(HttpStatus status, String text) {
        return ResponseEntity.status(status).body(Map.of("message", text));
    }
}
