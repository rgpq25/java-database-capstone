package com.project.back_end.repo;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.project.back_end.models.Appointment;

/**
 * Data access for appointments. JpaRepository provides save, findById, findAll, delete, etc.
 */
@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    /** A doctor's appointments in a time range (e.g. one day). */
    @Query("SELECT a FROM Appointment a LEFT JOIN FETCH a.doctor d "
            + "WHERE d.id = :doctorId AND a.appointmentTime BETWEEN :start AND :end")
    List<Appointment> findByDoctorIdAndAppointmentTimeBetween(@Param("doctorId") Long doctorId,
            @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    /** A doctor's appointments in a time range, limited to patients whose name contains the text (any case). */
    @Query("SELECT a FROM Appointment a LEFT JOIN FETCH a.doctor d LEFT JOIN FETCH a.patient p "
            + "WHERE d.id = :doctorId AND LOWER(p.name) LIKE LOWER(CONCAT('%', :patientName, '%')) "
            + "AND a.appointmentTime BETWEEN :start AND :end")
    List<Appointment> findByDoctorIdAndPatient_NameContainingIgnoreCaseAndAppointmentTimeBetween(
            @Param("doctorId") Long doctorId, @Param("patientName") String patientName,
            @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    /** Removes all of a doctor's appointments (used before deleting the doctor). */
    @Modifying
    @Transactional
    @Query("DELETE FROM Appointment a WHERE a.doctor.id = :doctorId")
    void deleteAllByDoctorId(@Param("doctorId") Long doctorId);

    /** All of a patient's appointments. */
    List<Appointment> findByPatientId(Long patientId);

    /** A patient's appointments with a given status, oldest first. */
    List<Appointment> findByPatient_IdAndStatusOrderByAppointmentTimeAsc(Long patientId, int status);

    /** A patient's appointments with doctors whose name contains the text (any case). */
    @Query("SELECT a FROM Appointment a "
            + "WHERE LOWER(a.doctor.name) LIKE LOWER(CONCAT('%', :doctorName, '%')) AND a.patient.id = :patientId")
    List<Appointment> filterByDoctorNameAndPatientId(@Param("doctorName") String doctorName,
            @Param("patientId") Long patientId);

    /** Same as above, limited to one status. */
    @Query("SELECT a FROM Appointment a "
            + "WHERE LOWER(a.doctor.name) LIKE LOWER(CONCAT('%', :doctorName, '%')) "
            + "AND a.patient.id = :patientId AND a.status = :status")
    List<Appointment> filterByDoctorNameAndPatientIdAndStatus(@Param("doctorName") String doctorName,
            @Param("patientId") Long patientId, @Param("status") int status);

    /** Changes only the status column of one appointment. */
    @Modifying
    @Transactional
    @Query("UPDATE Appointment a SET a.status = :status WHERE a.id = :id")
    void updateStatus(@Param("status") int status, @Param("id") long id);
}
