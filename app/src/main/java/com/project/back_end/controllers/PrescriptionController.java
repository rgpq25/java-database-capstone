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

import com.project.back_end.models.Appointment;
import com.project.back_end.models.Prescription;
import com.project.back_end.services.AppointmentService;
import com.project.back_end.services.PrescriptionService;
import com.project.back_end.services.Service;

import jakarta.validation.Valid;

/**
 * Prescription endpoints (doctor only, for the doctor's own appointments). Base path: /prescription
 */
@RestController
@RequestMapping("${api.path}prescription")
public class PrescriptionController {

    private final PrescriptionService prescriptionService;
    private final Service service;
    private final AppointmentService appointmentService;

    public PrescriptionController(PrescriptionService prescriptionService, Service service,
            AppointmentService appointmentService) {
        this.prescriptionService = prescriptionService;
        this.service = service;
        this.appointmentService = appointmentService;
    }

    /**
     * POST /prescription/{token}  →  201 saved, 400 already exists, 403 not this doctor's appointment.
     * On success the appointment is marked completed (status 1).
     */
    @PostMapping("/{token}")
    public ResponseEntity<Map<String, String>> savePrescription(@Valid @RequestBody Prescription prescription,
            @PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, "doctor");
        if (!check.getStatusCode().is2xxSuccessful()) {
            return check;
        }
        if (!appointmentService.isDoctorsAppointment(prescription.getAppointmentId(), token)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "You can only write prescriptions for your own appointments"));
        }
        ResponseEntity<Map<String, String>> result = prescriptionService.savePrescription(prescription);
        if (result.getStatusCode() == HttpStatus.CREATED) {
            appointmentService.changeStatus(Appointment.STATUS_COMPLETED, prescription.getAppointmentId());
        }
        return result;
    }

    /** GET /prescription/{appointmentId}/{token}  →  { "prescription": [...] } */
    @GetMapping("/{appointmentId}/{token}")
    public ResponseEntity<?> getPrescription(@PathVariable Long appointmentId, @PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, "doctor");
        if (!check.getStatusCode().is2xxSuccessful()) {
            return check;
        }
        if (!appointmentService.isDoctorsAppointment(appointmentId, token)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "You can only view prescriptions for your own appointments"));
        }
        return prescriptionService.getPrescription(appointmentId);
    }
}
