package com.project.back_end.services;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.project.back_end.repo.AdminRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/**
 * Creates and checks the JWT tokens used to log in.
 * The token's subject identifies the user: the username for admins, the email for doctors and patients.
 */
@Component
public class TokenService {

    private static final long SEVEN_DAYS_MS = 7L * 24 * 60 * 60 * 1000;

    private final AdminRepository adminRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final String jwtSecret;

    public TokenService(AdminRepository adminRepository,
            DoctorRepository doctorRepository,
            PatientRepository patientRepository,
            @Value("${jwt.secret}") String jwtSecret) {
        this.adminRepository = adminRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.jwtSecret = jwtSecret;
    }

    /** HMAC-SHA key built from the jwt.secret property (must be at least 32 bytes for HS256). */
    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
    }

    /** Creates a signed token for the given identifier that expires in 7 days. */
    public String generateToken(String identifier) {
        Date now = new Date();
        return Jwts.builder()
                .subject(identifier)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + SEVEN_DAYS_MS))
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * Returns the identifier (subject) stored in the token.
     * Throws a JwtException if the signature is wrong or the token has expired.
     */
    public String extractIdentifier(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    /** Same as extractIdentifier; the course calls it extractEmail because doctors and patients use their email. */
    public String extractEmail(String token) {
        return extractIdentifier(token);
    }

    /**
     * True when the token is correctly signed, not expired, and belongs to an existing user of the given role
     * ("admin", "doctor" or "patient"). Any problem returns false instead of throwing.
     */
    public boolean validateToken(String token, String role) {
        try {
            String identifier = extractIdentifier(token);
            return switch (role) {
                case "admin" -> adminRepository.findByUsername(identifier) != null;
                case "doctor" -> doctorRepository.findByEmail(identifier) != null;
                case "patient" -> patientRepository.findByEmail(identifier) != null;
                default -> false;
            };
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }
}
