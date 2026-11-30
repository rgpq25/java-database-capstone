package com.project.back_end.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.project.back_end.models.Doctor;

/**
 * Data access for doctors. JpaRepository provides save, findById, findAll, delete, etc.
 */
@Repository
public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    /** Finds the doctor with this email, or null. Used for login and token checks. */
    Doctor findByEmail(String email);

    /** Doctors whose name contains the given text (case-sensitive partial match). */
    @Query("SELECT d FROM Doctor d WHERE d.name LIKE CONCAT('%', :name, '%')")
    List<Doctor> findByNameLike(@Param("name") String name);

    /** Doctors whose name contains the given text, ignoring case (used by the search bar). */
    List<Doctor> findByNameContainingIgnoreCase(String name);

    /** Doctors whose name contains the text (any case) and whose specialty matches exactly (any case). */
    List<Doctor> findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase(String name, String specialty);

    /** Doctors with the given specialty, ignoring case. */
    List<Doctor> findBySpecialtyIgnoreCase(String specialty);
}
