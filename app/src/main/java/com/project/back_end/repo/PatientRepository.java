package com.project.back_end.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.project.back_end.models.Patient;

/**
 * Data access for patients. JpaRepository provides save, findById, findAll, delete, etc.
 */
@Repository
public interface PatientRepository extends JpaRepository<Patient, Long> {

    /** Finds the patient with this email, or null. Used for login and token checks. */
    Patient findByEmail(String email);

    /** Finds a patient matching either the email or the phone, or null. Used to block duplicate sign-ups. */
    Patient findByEmailOrPhone(String email, String phone);
}
