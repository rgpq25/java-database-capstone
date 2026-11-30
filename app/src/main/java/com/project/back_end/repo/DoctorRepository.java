package com.project.back_end.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.project.back_end.models.Doctor;

/**
 * Data access for doctors. JpaRepository provides save, findById, findAll, delete, etc.
 * The search queries use LIKE with CONCAT('%', ..., '%') for partial matches, and LOWER(...) on both
 * sides where the match should ignore upper/lower case.
 */
@Repository
public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    /** Finds the doctor with this email, or null. Used for login and token checks. */
    Doctor findByEmail(String email);

    /** Doctors whose name contains the given text (case-sensitive partial match). */
    @Query("SELECT d FROM Doctor d WHERE d.name LIKE CONCAT('%', :name, '%')")
    List<Doctor> findByNameLike(@Param("name") String name);

    /** Doctors whose name contains the given text, ignoring case (used by the search bar). */
    @Query("SELECT d FROM Doctor d WHERE LOWER(d.name) LIKE LOWER(CONCAT('%', :name, '%'))")
    List<Doctor> findByNameContainingIgnoreCase(@Param("name") String name);

    /** Doctors whose name contains the text and whose specialty matches exactly, both ignoring case. */
    @Query("SELECT d FROM Doctor d "
            + "WHERE LOWER(d.name) LIKE LOWER(CONCAT('%', :name, '%')) "
            + "AND LOWER(d.specialty) = LOWER(:specialty)")
    List<Doctor> findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase(@Param("name") String name,
            @Param("specialty") String specialty);

    /** Doctors with the given specialty, ignoring case. */
    @Query("SELECT d FROM Doctor d WHERE LOWER(d.specialty) = LOWER(:specialty)")
    List<Doctor> findBySpecialtyIgnoreCase(@Param("specialty") String specialty);
}
