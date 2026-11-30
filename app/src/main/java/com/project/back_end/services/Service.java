package com.project.back_end.services;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Admin;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AdminRepository;
import com.project.back_end.repo.PatientRepository;

/**
 * Shared business logic used by several controllers: token checks, logins, filtering and validation.
 * All error responses use the key "message", which is what the frontend displays.
 */
@org.springframework.stereotype.Service
public class Service {

    private static final Logger log = LoggerFactory.getLogger(Service.class);

    private final TokenService tokenService;
    private final AdminRepository adminRepository;
    private final PatientRepository patientRepository;
    private final DoctorService doctorService;
    private final PatientService patientService;

    public Service(TokenService tokenService, AdminRepository adminRepository, PatientRepository patientRepository,
            DoctorService doctorService, PatientService patientService) {
        this.tokenService = tokenService;
        this.adminRepository = adminRepository;
        this.patientRepository = patientRepository;
        this.doctorService = doctorService;
        this.patientService = patientService;
    }

    /**
     * Checks that the token is valid for the given role ("admin", "doctor" or "patient").
     * Returns 200 with an empty body when valid, or 401 with a "message" when not.
     */
    public ResponseEntity<Map<String, String>> validateToken(String token, String user) {
        Map<String, String> response = new HashMap<>();
        if (!tokenService.validateToken(token, user)) {
            response.put("message", "Invalid or expired token. Please log in again.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }
        return ResponseEntity.ok(response);
    }

    /** Admin login: 200 with a token (subject = username) when the credentials match, otherwise 401. */
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, String>> validateAdmin(Admin receivedAdmin) {
        Map<String, String> response = new HashMap<>();
        try {
            Admin admin = receivedAdmin.getUsername() == null ? null
                    : adminRepository.findByUsername(receivedAdmin.getUsername());
            if (admin == null || !admin.getPassword().equals(receivedAdmin.getPassword())) {
                response.put("message", "Invalid username or password");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }
            response.put("token", tokenService.generateToken(admin.getUsername()));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error during admin login", e);
            response.put("message", "Internal server error");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Filters doctors by any combination of name, specialty and time of day ("AM"/"PM").
     * Missing filters (null, blank or the string "null") are ignored. Returns { "doctors": [...] }.
     */
    public Map<String, Object> filterDoctor(String name, String specialty, String time) {
        String n = clean(name);
        String s = clean(specialty);
        String t = clean(time);

        if (n != null && s != null && t != null) return doctorService.filterDoctorsByNameSpecilityandTime(n, s, t);
        if (n != null && s != null) return doctorService.filterDoctorByNameAndSpecility(n, s);
        if (n != null && t != null) return doctorService.filterDoctorByNameAndTime(n, t);
        if (s != null && t != null) return doctorService.filterDoctorByTimeAndSpecility(s, t);
        if (n != null) return doctorService.findDoctorByName(n);
        if (s != null) return doctorService.filterDoctorBySpecility(s);
        if (t != null) return doctorService.filterDoctorsByTime(t);

        Map<String, Object> all = new HashMap<>();
        all.put("doctors", doctorService.getDoctors());
        return all;
    }

    /**
     * Checks that the doctor exists and that the requested start time is one of their free slots that day.
     * 1 = available, 0 = not available, -1 = doctor not found.
     * When the appointment already has an id (a reschedule), its own current slot does not count as booked.
     */
    public int validateAppointment(Appointment appointment) {
        Doctor doctor = appointment.getDoctor() == null ? null
                : doctorService.findDoctor(appointment.getDoctor().getId());
        if (doctor == null) {
            return -1;
        }
        if (appointment.getAppointmentTime() == null) {
            return 0;
        }
        List<String> freeSlots = doctorService.getDoctorAvailability(doctor.getId(),
                appointment.getAppointmentTime().toLocalDate(), appointment.getId());
        String start = appointment.getAppointmentTime().toLocalTime().toString().substring(0, 5);
        return DoctorService.hasSlotStartingAt(freeSlots, start) ? 1 : 0;
    }

    /** True when no patient already uses this email or phone (so the sign-up can go ahead). */
    public boolean validatePatient(Patient patient) {
        return patientRepository.findByEmailOrPhone(patient.getEmail(), patient.getPhone()) == null;
    }

    /** Patient login: 200 with a token (subject = email) when the credentials match, otherwise 401. */
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, String>> validatePatientLogin(Login login) {
        Map<String, String> response = new HashMap<>();
        try {
            Patient patient = login.getEmail() == null ? null : patientRepository.findByEmail(login.getEmail());
            if (patient == null || !patient.getPassword().equals(login.getPassword())) {
                response.put("message", "Invalid email or password");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }
            response.put("token", tokenService.generateToken(patient.getEmail()));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error during patient login", e);
            response.put("message", "Internal server error");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Filters the logged-in patient's appointments by condition ("past"/"future") and/or doctor name.
     * With neither filter, returns all of the patient's appointments.
     */
    public ResponseEntity<Map<String, Object>> filterPatient(String condition, String name, String token) {
        Patient patient = patientRepository.findByEmail(tokenService.extractEmail(token));
        if (patient == null) {
            Map<String, Object> response = new HashMap<>();
            response.put("message", "Patient not found");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }

        String c = clean(condition);
        String n = clean(name);
        if (c != null && n != null) return patientService.filterByDoctorAndCondition(c, n, patient.getId());
        if (c != null) return patientService.filterByCondition(c, patient.getId());
        if (n != null) return patientService.filterByDoctor(n, patient.getId());
        return patientService.getPatientAppointment(patient.getId(), token);
    }

    /** The frontend sends the text "null" for an empty filter; treat that, blanks and null the same. */
    private static String clean(String value) {
        return value == null || value.isBlank() || "null".equalsIgnoreCase(value) ? null : value.trim();
    }
}
