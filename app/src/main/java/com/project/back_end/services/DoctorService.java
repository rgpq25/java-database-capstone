package com.project.back_end.services;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Doctor;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.DoctorRepository;

/**
 * Business logic for doctors: availability, CRUD, login and filtering.
 */
@org.springframework.stereotype.Service
public class DoctorService {

    private static final Logger log = LoggerFactory.getLogger(DoctorService.class);

    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final TokenService tokenService;

    public DoctorService(DoctorRepository doctorRepository, AppointmentRepository appointmentRepository,
            TokenService tokenService) {
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.tokenService = tokenService;
    }

    // ---------------------------------------------------------------- availability

    /**
     * The doctor's time slots on the given date that are not booked yet, e.g. ["09:00-10:00", "14:00-15:00"].
     * Returns an empty list if the doctor doesn't exist.
     */
    @Transactional(readOnly = true)
    public List<String> getDoctorAvailability(Long doctorId, LocalDate date) {
        return getDoctorAvailability(doctorId, date, null);
    }

    /**
     * Same as above, but ignores one appointment when counting booked slots.
     * Used when a patient reschedules: their own current slot should not block them.
     */
    @Transactional(readOnly = true)
    public List<String> getDoctorAvailability(Long doctorId, LocalDate date, Long ignoredAppointmentId) {
        Doctor doctor = doctorRepository.findById(doctorId).orElse(null);
        if (doctor == null) {
            return List.of();
        }

        Set<String> bookedStarts = appointmentRepository
                .findByDoctorIdAndAppointmentTimeBetween(doctorId, date.atStartOfDay(), date.atTime(23, 59, 59))
                .stream()
                .filter(a -> ignoredAppointmentId == null || !ignoredAppointmentId.equals(a.getId()))
                .map(a -> a.getAppointmentTime().toLocalTime().toString().substring(0, 5)) // "09:00"
                .collect(Collectors.toSet());

        return doctor.getAvailableTimes().stream()
                .filter(slot -> !bookedStarts.contains(startOf(slot)))
                .toList();
    }

    // ---------------------------------------------------------------- CRUD

    /** 1 = saved, -1 = a doctor with this email already exists, 0 = unexpected error. */
    @Transactional
    public int saveDoctor(Doctor doctor) {
        try {
            if (doctorRepository.findByEmail(doctor.getEmail()) != null) {
                return -1;
            }
            doctorRepository.save(doctor);
            return 1;
        } catch (Exception e) {
            log.error("Error saving doctor", e);
            return 0;
        }
    }

    /** 1 = updated, -1 = doctor not found, 0 = unexpected error. */
    @Transactional
    public int updateDoctor(Doctor doctor) {
        try {
            if (doctor.getId() == null || !doctorRepository.existsById(doctor.getId())) {
                return -1;
            }
            doctorRepository.save(doctor);
            return 1;
        } catch (Exception e) {
            log.error("Error updating doctor", e);
            return 0;
        }
    }

    @Transactional(readOnly = true)
    public List<Doctor> getDoctors() {
        return doctorRepository.findAll();
    }

    /** Deletes the doctor and all of their appointments. 1 = deleted, -1 = not found, 0 = unexpected error. */
    @Transactional
    public int deleteDoctor(long id) {
        try {
            if (!doctorRepository.existsById(id)) {
                return -1;
            }
            appointmentRepository.deleteAllByDoctorId(id);
            doctorRepository.deleteById(id);
            return 1;
        } catch (Exception e) {
            log.error("Error deleting doctor {}", id, e);
            return 0;
        }
    }

    // ---------------------------------------------------------------- login

    /** 200 with a token when the email and password match, otherwise 401. */
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, String>> validateDoctor(Login login) {
        Map<String, String> response = new HashMap<>();
        try {
            Doctor doctor = login.getEmail() == null ? null : doctorRepository.findByEmail(login.getEmail());
            if (doctor == null || !doctor.getPassword().equals(login.getPassword())) {
                response.put("message", "Invalid email or password");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }
            response.put("token", tokenService.generateToken(doctor.getEmail()));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error during doctor login", e);
            response.put("message", "Internal server error");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /** Doctors whose name contains the text (any case), wrapped as { "doctors": [...] }. */
    @Transactional(readOnly = true)
    public Map<String, Object> findDoctorByName(String name) {
        return wrap(doctorRepository.findByNameContainingIgnoreCase(name));
    }

    // ---------------------------------------------------------------- filters
    // Each returns { "doctors": [...] }. "time" is "AM" or "PM": a doctor matches when at least one
    // of their slots starts before noon (AM) or at/after noon (PM).

    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorsByNameSpecilityandTime(String name, String specialty, String amOrPm) {
        return wrap(filterDoctorByTime(
                doctorRepository.findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase(name, specialty), amOrPm));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorByNameAndTime(String name, String amOrPm) {
        return wrap(filterDoctorByTime(doctorRepository.findByNameContainingIgnoreCase(name), amOrPm));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorByNameAndSpecility(String name, String specialty) {
        return wrap(doctorRepository.findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase(name, specialty));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorByTimeAndSpecility(String specialty, String amOrPm) {
        return wrap(filterDoctorByTime(doctorRepository.findBySpecialtyIgnoreCase(specialty), amOrPm));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorBySpecility(String specialty) {
        return wrap(doctorRepository.findBySpecialtyIgnoreCase(specialty));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorsByTime(String amOrPm) {
        return wrap(filterDoctorByTime(doctorRepository.findAll(), amOrPm));
    }

    /** Keeps the doctors who have at least one slot in the morning ("AM") or afternoon ("PM"). */
    public List<Doctor> filterDoctorByTime(List<Doctor> doctors, String amOrPm) {
        boolean wantMorning = "AM".equalsIgnoreCase(amOrPm);
        return doctors.stream()
                .filter(d -> d.getAvailableTimes().stream()
                        .anyMatch(slot -> isMorning(slot) == wantMorning))
                .toList();
    }

    // ---------------------------------------------------------------- helpers

    private static String startOf(String slot) {
        return slot.split("-")[0].trim(); // "09:00-10:00" -> "09:00"
    }

    private static boolean isMorning(String slot) {
        return Integer.parseInt(startOf(slot).split(":")[0]) < 12;
    }

    private static Map<String, Object> wrap(List<Doctor> doctors) {
        Map<String, Object> result = new HashMap<>();
        result.put("doctors", doctors);
        return result;
    }

    /** True when the slot list contains a slot starting at the given time, e.g. "09:00". */
    static boolean hasSlotStartingAt(List<String> slots, String startTime) {
        return slots.stream().anyMatch(slot -> startOf(slot).equals(startTime));
    }

    /** Used by Service.validateAppointment. */
    Doctor findDoctor(Long id) {
        return id == null ? null : doctorRepository.findById(id).orElse(null);
    }

    /** Used by AppointmentService to find the logged-in doctor. */
    Doctor findDoctorByEmail(String email) {
        return doctorRepository.findByEmail(email);
    }
}
