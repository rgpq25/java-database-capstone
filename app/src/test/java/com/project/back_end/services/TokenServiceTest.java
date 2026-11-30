package com.project.back_end.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.project.back_end.models.Admin;
import com.project.back_end.models.Doctor;
import com.project.back_end.repo.AdminRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;

/** Plain unit test: real JWT signing, mocked repositories. */
class TokenServiceTest {

    private static final String SECRET = "test-secret-that-is-at-least-32-bytes-long!";

    private TokenService tokenService;

    @BeforeEach
    void setUp() {
        AdminRepository adminRepository = mock(AdminRepository.class);
        DoctorRepository doctorRepository = mock(DoctorRepository.class);
        PatientRepository patientRepository = mock(PatientRepository.class);

        when(adminRepository.findByUsername("admin")).thenReturn(new Admin("admin", "secret"));
        when(doctorRepository.findByEmail("dr.adams@example.com")).thenReturn(new Doctor());

        tokenService = new TokenService(adminRepository, doctorRepository, patientRepository, SECRET);
    }

    @Test
    void tokenCarriesTheIdentifier() {
        String token = tokenService.generateToken("dr.adams@example.com");
        assertThat(tokenService.extractEmail(token)).isEqualTo("dr.adams@example.com");
    }

    @Test
    void tokenIsValidOnlyForTheMatchingRole() {
        String adminToken = tokenService.generateToken("admin");
        String doctorToken = tokenService.generateToken("dr.adams@example.com");

        assertThat(tokenService.validateToken(adminToken, "admin")).isTrue();
        assertThat(tokenService.validateToken(doctorToken, "doctor")).isTrue();
        assertThat(tokenService.validateToken(adminToken, "doctor")).isFalse();
        assertThat(tokenService.validateToken(doctorToken, "patient")).isFalse();
    }

    @Test
    void unknownUserIsRejected() {
        String token = tokenService.generateToken("nobody@example.com");
        assertThat(tokenService.validateToken(token, "doctor")).isFalse();
    }

    @Test
    void garbageOrTamperedTokensAreRejected() {
        String token = tokenService.generateToken("admin");
        String tampered = token.substring(0, token.length() - 2) + "xx";

        assertThat(tokenService.validateToken("not-a-jwt", "admin")).isFalse();
        assertThat(tokenService.validateToken(tampered, "admin")).isFalse();
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        TokenService other = new TokenService(mock(AdminRepository.class), mock(DoctorRepository.class),
                mock(PatientRepository.class), "a-completely-different-secret-of-32+-bytes");
        String foreignToken = other.generateToken("admin");

        assertThat(tokenService.validateToken(foreignToken, "admin")).isFalse();
    }
}
