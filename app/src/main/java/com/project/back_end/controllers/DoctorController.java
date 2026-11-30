package com.project.back_end.controllers;

import java.time.LocalDate;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Doctor;
import com.project.back_end.services.DoctorService;
import com.project.back_end.services.Service;

import jakarta.validation.Valid;

/**
 * Doctor endpoints: listing, filtering, login, availability and admin-only management.
 * Base path: /doctor
 */
@RestController
@RequestMapping("${api.path}doctor")
public class DoctorController {

    private final DoctorService doctorService;
    private final Service service;

    public DoctorController(DoctorService doctorService, Service service) {
        this.doctorService = doctorService;
        this.service = service;
    }

    /** GET /doctor/availability/{user}/{doctorId}/{date}/{token}  →  { "doctorId", "date", "availableTimes" } */
    @GetMapping("/availability/{user}/{doctorId}/{date}/{token}")
    public ResponseEntity<Map<String, Object>> getDoctorAvailability(@PathVariable String user,
            @PathVariable Long doctorId, @PathVariable LocalDate date, @PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, user);
        if (!check.getStatusCode().is2xxSuccessful()) {
            return ResponseEntity.status(check.getStatusCode()).body(Map.copyOf(check.getBody()));
        }
        return ResponseEntity.ok(Map.of(
                "doctorId", doctorId,
                "date", date.toString(),
                "availableTimes", doctorService.getDoctorAvailability(doctorId, date)));
    }

    /** GET /doctor  →  { "doctors": [...] }  (public: patients browse doctors without logging in) */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getDoctor() {
        return ResponseEntity.ok(Map.of("doctors", doctorService.getDoctors()));
    }

    /** POST /doctor/{token}  (admin)  →  201 created, 409 email already used */
    @PostMapping("/{token}")
    public ResponseEntity<Map<String, String>> saveDoctor(@Valid @RequestBody Doctor doctor,
            @PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, "admin");
        if (!check.getStatusCode().is2xxSuccessful()) {
            return check;
        }
        return switch (doctorService.saveDoctor(doctor)) {
            case 1 -> message(HttpStatus.CREATED, "Doctor added to db");
            case -1 -> message(HttpStatus.CONFLICT, "A doctor with this email already exists");
            default -> message(HttpStatus.INTERNAL_SERVER_ERROR, "Some internal error occurred");
        };
    }

    /** POST /doctor/login  { "email", "password" }  →  200 { "token" } or 401 */
    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> doctorLogin(@RequestBody Login login) {
        return doctorService.validateDoctor(login);
    }

    /** PUT /doctor/{token}  (admin)  →  200 updated, 404 not found */
    @PutMapping("/{token}")
    public ResponseEntity<Map<String, String>> updateDoctor(@Valid @RequestBody Doctor doctor,
            @PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, "admin");
        if (!check.getStatusCode().is2xxSuccessful()) {
            return check;
        }
        return switch (doctorService.updateDoctor(doctor)) {
            case 1 -> message(HttpStatus.OK, "Doctor updated");
            case -1 -> message(HttpStatus.NOT_FOUND, "Doctor not found");
            default -> message(HttpStatus.INTERNAL_SERVER_ERROR, "Some internal error occurred");
        };
    }

    /** DELETE /doctor/{id}/{token}  (admin)  →  200 deleted (with their appointments), 404 not found */
    @DeleteMapping("/{id}/{token}")
    public ResponseEntity<Map<String, String>> deleteDoctor(@PathVariable long id, @PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, "admin");
        if (!check.getStatusCode().is2xxSuccessful()) {
            return check;
        }
        return switch (doctorService.deleteDoctor(id)) {
            case 1 -> message(HttpStatus.OK, "Doctor deleted successfully");
            case -1 -> message(HttpStatus.NOT_FOUND, "Doctor not found with id " + id);
            default -> message(HttpStatus.INTERNAL_SERVER_ERROR, "Some internal error occurred");
        };
    }

    /** GET /doctor/filter/{name}/{time}/{speciality}  ("null" = no filter)  →  { "doctors": [...] } */
    @GetMapping("/filter/{name}/{time}/{speciality}")
    public ResponseEntity<Map<String, Object>> filter(@PathVariable String name, @PathVariable String time,
            @PathVariable String speciality) {
        return ResponseEntity.ok(service.filterDoctor(name, speciality, time));
    }

    private static ResponseEntity<Map<String, String>> message(HttpStatus status, String text) {
        return ResponseEntity.status(status).body(Map.of("message", text));
    }
}
