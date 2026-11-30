package com.project.back_end.services;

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
 * Business logic for patients: sign-up, profile and appointment history.
 * Appointments are always returned as AppointmentDTOs, so no passwords or nested entities leak out.
 */
@org.springframework.stereotype.Service
public class PatientService {

    private static final Logger log = LoggerFactory.getLogger(PatientService.class);

    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final TokenService tokenService;

    public PatientService(PatientRepository patientRepository, AppointmentRepository appointmentRepository,
            DoctorRepository doctorRepository, TokenService tokenService) {
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.tokenService = tokenService;
    }

    /** 1 = saved, 0 = error. */
    @Transactional
    public int createPatient(Patient patient) {
        try {
            patientRepository.save(patient);
            return 1;
        } catch (Exception e) {
            log.error("Error creating patient", e);
            return 0;
        }
    }

    /**
     * All appointments of the patient with this id. The token must belong to that same patient,
     * so one patient can't read another's history.
     */
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getPatientAppointment(Long id, String token) {
        Patient patient = patientRepository.findByEmail(tokenService.extractEmail(token));
        if (patient == null || !patient.getId().equals(id)) {
            return message(HttpStatus.UNAUTHORIZED, "You can only view your own appointments");
        }
        return appointments(appointmentRepository.findByPatientId(id));
    }

    /**
     * Appointments of a patient with the logged-in doctor only (used by the doctor's patient record page).
     */
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getPatientAppointmentForDoctor(Long patientId, String doctorToken) {
        Doctor doctor = doctorRepository.findByEmail(tokenService.extractEmail(doctorToken));
        if (doctor == null) {
            return message(HttpStatus.UNAUTHORIZED, "Doctor not found");
        }
        List<Appointment> withThisDoctor = appointmentRepository.findByPatientId(patientId).stream()
                .filter(a -> a.getDoctor().getId().equals(doctor.getId()))
                .toList();
        return appointments(withThisDoctor);
    }

    /** "past" = completed appointments (status 1), "future" = scheduled ones (status 0). */
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> filterByCondition(String condition, Long id) {
        Integer status = statusFor(condition);
        if (status == null) {
            return message(HttpStatus.BAD_REQUEST, "Condition must be 'past' or 'future'");
        }
        return appointments(appointmentRepository.findByPatient_IdAndStatusOrderByAppointmentTimeAsc(id, status));
    }

    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> filterByDoctor(String name, Long patientId) {
        return appointments(appointmentRepository.filterByDoctorNameAndPatientId(name, patientId));
    }

    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> filterByDoctorAndCondition(String condition, String name,
            Long patientId) {
        Integer status = statusFor(condition);
        if (status == null) {
            return message(HttpStatus.BAD_REQUEST, "Condition must be 'past' or 'future'");
        }
        return appointments(appointmentRepository.filterByDoctorNameAndPatientIdAndStatus(name, patientId, status));
    }

    /** The logged-in patient's profile as { "patient": {...} } (the password is never serialized). */
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getPatientDetails(String token) {
        Patient patient = patientRepository.findByEmail(tokenService.extractEmail(token));
        if (patient == null) {
            return message(HttpStatus.NOT_FOUND, "Patient not found");
        }
        Map<String, Object> response = new HashMap<>();
        response.put("patient", patient);
        return ResponseEntity.ok(response);
    }

    // ---------------------------------------------------------------- helpers

    private static Integer statusFor(String condition) {
        if ("past".equalsIgnoreCase(condition)) return Appointment.STATUS_COMPLETED;
        if ("future".equalsIgnoreCase(condition)) return Appointment.STATUS_SCHEDULED;
        return null;
    }

    private static ResponseEntity<Map<String, Object>> appointments(List<Appointment> list) {
        Map<String, Object> response = new HashMap<>();
        response.put("appointments", list.stream().map(AppointmentDTO::from).toList());
        return ResponseEntity.ok(response);
    }

    private static ResponseEntity<Map<String, Object>> message(HttpStatus status, String text) {
        Map<String, Object> response = new HashMap<>();
        response.put("message", text);
        return ResponseEntity.status(status).body(response);
    }
}
