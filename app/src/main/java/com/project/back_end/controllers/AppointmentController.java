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

import com.project.back_end.models.Appointment;
import com.project.back_end.services.AppointmentService;
import com.project.back_end.services.Service;

import jakarta.validation.Valid;

/**
 * Appointment endpoints. Base path: /appointments
 * Doctors read their daily list; patients book, reschedule and cancel their own appointments.
 */
@RestController
@RequestMapping("/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final Service service;

    public AppointmentController(AppointmentService appointmentService, Service service) {
        this.appointmentService = appointmentService;
        this.service = service;
    }

    /** GET /appointments/{date}/{patientName}/{token}  (doctor; patientName "null" = all)  →  { "appointments" } */
    @GetMapping("/{date}/{patientName}/{token}")
    public ResponseEntity<?> getAppointments(@PathVariable LocalDate date, @PathVariable String patientName,
            @PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, "doctor");
        if (!check.getStatusCode().is2xxSuccessful()) {
            return check;
        }
        return ResponseEntity.ok(appointmentService.getAppointment(patientName, date, token));
    }

    /** POST /appointments/{token}  (patient)  →  201 booked, 400 bad doctor, 409 slot taken */
    @PostMapping("/{token}")
    public ResponseEntity<Map<String, String>> bookAppointment(@Valid @RequestBody Appointment appointment,
            @PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, "patient");
        if (!check.getStatusCode().is2xxSuccessful()) {
            return check;
        }
        appointment.setId(null); // a new booking never reuses an id from the request
        int availability = service.validateAppointment(appointment);
        if (availability == -1) {
            return message(HttpStatus.BAD_REQUEST, "Invalid doctor id");
        }
        if (availability == 0) {
            return message(HttpStatus.CONFLICT, "Appointment already booked for given time or doctor not available");
        }
        if (appointmentService.bookAppointment(appointment, token) == 1) {
            return message(HttpStatus.CREATED, "Appointment Booked");
        }
        return message(HttpStatus.INTERNAL_SERVER_ERROR, "Could not book the appointment");
    }

    /** PUT /appointments/{token}  (patient, own appointment)  →  200 updated or an error message */
    @PutMapping("/{token}")
    public ResponseEntity<Map<String, String>> updateAppointment(@Valid @RequestBody Appointment appointment,
            @PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, "patient");
        if (!check.getStatusCode().is2xxSuccessful()) {
            return check;
        }
        return appointmentService.updateAppointment(appointment, token);
    }

    /** DELETE /appointments/{id}/{token}  (patient, own scheduled appointment)  →  200 cancelled */
    @DeleteMapping("/{id}/{token}")
    public ResponseEntity<Map<String, String>> cancelAppointment(@PathVariable long id, @PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, "patient");
        if (!check.getStatusCode().is2xxSuccessful()) {
            return check;
        }
        return appointmentService.cancelAppointment(id, token);
    }

    private static ResponseEntity<Map<String, String>> message(HttpStatus status, String text) {
        return ResponseEntity.status(status).body(Map.of("message", text));
    }
}
