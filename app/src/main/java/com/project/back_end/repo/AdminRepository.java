package com.project.back_end.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.project.back_end.models.Admin;

/**
 * Data access for admins. JpaRepository provides save, findById, findAll, delete, etc.
 */
@Repository
public interface AdminRepository extends JpaRepository<Admin, Long> {

    /** Finds the admin with this username, or null if there is none. Used for login and token checks. */
    Admin findByUsername(String username);
}
