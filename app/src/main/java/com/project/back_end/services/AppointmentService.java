package com.project.back_end.services;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;

import com.project.back_end.DTO.AppointmentDTO;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;

/**
 * Business logic for appointments: booking, rescheduling, cancelling, the doctor's daily list and status changes.
 * The acting patient or doctor always comes from the token, never from the request body.
 */
@org.springframework.stereotype.Service
public class AppointmentService {

    private static final Logger log = LoggerFactory.getLogger(AppointmentService.class);

    private final AppointmentRepository appointmentRepository;
    private final Service service;
    private final TokenService tokenService;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;

    public AppointmentService(AppointmentRepository appointmentRepository, Service service,
            TokenService tokenService, PatientRepository patientRepository, DoctorRepository doctorRepository) {
        this.appointmentRepository = appointmentRepository;
        this.service = service;
        this.tokenService = tokenService;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
    }

    /**
     * Books a new appointment for the patient who owns the token. The caller must have checked availability
     * with Service.validateAppointment first. 1 = booked, 0 = could not be saved.
     */
    @Transactional
    public int bookAppointment(Appointment appointment, String patientToken) {
        try {
            Patient patient = patientFromToken(patientToken);
            if (patient == null) {
                return 0;
            }
            appointment.setId(null);
            appointment.setPatient(patient);
            appointment.setDoctor(doctorRepository.getReferenceById(appointment.getDoctor().getId()));
            appointment.setStatus(Appointment.STATUS_SCHEDULED);
            appointmentRepository.save(appointment);
            return 1;
        } catch (Exception e) {
            log.error("Error booking appointment", e);
            return 0;
        }
    }

    /**
     * Moves an existing appointment to a new doctor/time. Only the patient who owns it can change it,
     * only while it is still scheduled, and only into a free slot.
     */
    @Transactional
    public ResponseEntity<Map<String, String>> updateAppointment(Appointment updated, String patientToken) {
        if (updated.getId() == null) {
            return message(HttpStatus.BAD_REQUEST, "Appointment id is required");
        }
        Appointment existing = appointmentRepository.findById(updated.getId()).orElse(null);
        if (existing == null) {
            return message(HttpStatus.NOT_FOUND, "Appointment not found");
        }
        Patient patient = patientFromToken(patientToken);
        if (patient == null || !existing.getPatient().getId().equals(patient.getId())) {
            return message(HttpStatus.FORBIDDEN, "You can only change your own appointments");
        }
        if (existing.getStatus() != Appointment.STATUS_SCHEDULED) {
            return message(HttpStatus.BAD_REQUEST, "Only scheduled appointments can be changed");
        }

        int check = service.validateAppointment(updated);
        if (check == -1) {
            return message(HttpStatus.BAD_REQUEST, "Invalid doctor id");
        }
        if (check == 0) {
            return message(HttpStatus.CONFLICT, "That time slot is not available");
        }

        existing.setDoctor(doctorRepository.getReferenceById(updated.getDoctor().getId()));
        existing.setAppointmentTime(updated.getAppointmentTime());
        appointmentRepository.save(existing);
        return message(HttpStatus.OK, "Appointment updated successfully");
    }

    /** Cancels (deletes) a scheduled appointment, freeing the slot. Only the owning patient can cancel. */
    @Transactional
    public ResponseEntity<Map<String, String>> cancelAppointment(long id, String patientToken) {
        Appointment appointment = appointmentRepository.findById(id).orElse(null);
        if (appointment == null) {
            return message(HttpStatus.NOT_FOUND, "Appointment not found");
        }
        Patient patient = patientFromToken(patientToken);
        if (patient == null || !appointment.getPatient().getId().equals(patient.getId())) {
            return message(HttpStatus.FORBIDDEN, "You can only cancel your own appointments");
        }
        if (appointment.getStatus() != Appointment.STATUS_SCHEDULED) {
            return message(HttpStatus.BAD_REQUEST, "Completed appointments can't be cancelled");
        }
        appointmentRepository.delete(appointment);
        return message(HttpStatus.OK, "Appointment cancelled successfully");
    }

    /**
     * The logged-in doctor's appointments on one day, optionally only for patients whose name contains
     * patientName. Returns { "appointments": [...] }.
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getAppointment(String patientName, LocalDate date, String doctorToken) {
        Map<String, Object> result = new HashMap<>();
        Doctor doctor = doctorRepository.findByEmail(tokenService.extractEmail(doctorToken));
        if (doctor == null) {
            result.put("appointments", List.of());
            return result;
        }

        boolean filterByName = patientName != null && !patientName.isBlank() && !"null".equalsIgnoreCase(patientName);
        List<Appointment> appointments = filterByName
                ? appointmentRepository.findByDoctorIdAndPatient_NameContainingIgnoreCaseAndAppointmentTimeBetween(
                        doctor.getId(), patientName.trim(), date.atStartOfDay(), date.atTime(23, 59, 59))
                : appointmentRepository.findByDoctorIdAndAppointmentTimeBetween(
                        doctor.getId(), date.atStartOfDay(), date.atTime(23, 59, 59));

        result.put("appointments", appointments.stream().map(AppointmentDTO::from).toList());
        return result;
    }

    /** Sets an appointment's status (e.g. 1 = completed once a prescription is written). */
    @Transactional
    public void changeStatus(int status, long id) {
        appointmentRepository.updateStatus(status, id);
    }

    /** True when the appointment exists and belongs to the doctor who owns the token. */
    @Transactional(readOnly = true)
    public boolean isDoctorsAppointment(Long appointmentId, String doctorToken) {
        if (appointmentId == null) {
            return false;
        }
        Doctor doctor = doctorRepository.findByEmail(tokenService.extractEmail(doctorToken));
        return doctor != null && appointmentRepository.findById(appointmentId)
                .map(a -> a.getDoctor().getId().equals(doctor.getId()))
                .orElse(false);
    }

    private Patient patientFromToken(String token) {
        return patientRepository.findByEmail(tokenService.extractEmail(token));
    }

    private static ResponseEntity<Map<String, String>> message(HttpStatus status, String text) {
        Map<String, String> response = new HashMap<>();
        response.put("message", text);
        return ResponseEntity.status(status).body(response);
    }
}
