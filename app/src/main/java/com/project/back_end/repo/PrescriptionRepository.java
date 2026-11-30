package com.project.back_end.repo;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import com.project.back_end.models.Prescription;

/**
 * Data access for prescriptions in MongoDB. MongoRepository provides save, findById, findAll, delete, etc.
 */
@Repository
public interface PrescriptionRepository extends MongoRepository<Prescription, String> {

    /** Prescriptions written for one appointment (the query is derived from the method name). */
    List<Prescription> findByAppointmentId(Long appointmentId);
}
