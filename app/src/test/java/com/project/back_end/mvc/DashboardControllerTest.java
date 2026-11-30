package com.project.back_end.mvc;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.project.back_end.services.Service;

/** Web-layer test: only the MVC controller is loaded; the token check is mocked, so no database is needed. */
@WebMvcTest(DashboardController.class)
class DashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private Service service;

    @BeforeEach
    void setUp() {
        // Any token is rejected unless a test says otherwise.
        when(service.validateToken(anyString(), anyString()))
                .thenReturn(ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid or expired token")));
        when(service.validateToken(eq("good-admin"), eq("admin"))).thenReturn(ResponseEntity.ok(Map.of()));
        when(service.validateToken(eq("good-doctor"), eq("doctor"))).thenReturn(ResponseEntity.ok(Map.of()));
    }

    @Test
    void validAdminTokenShowsAdminDashboard() throws Exception {
        mockMvc.perform(get("/adminDashboard/good-admin"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/adminDashboard"));
    }

    @Test
    void invalidAdminTokenRedirectsToRoleSelection() throws Exception {
        mockMvc.perform(get("/adminDashboard/bad-token"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void validDoctorTokenShowsDoctorDashboard() throws Exception {
        mockMvc.perform(get("/doctorDashboard/good-doctor"))
                .andExpect(status().isOk())
                .andExpect(view().name("doctor/doctorDashboard"));
    }

    @Test
    void doctorTokenCannotOpenAdminDashboard() throws Exception {
        mockMvc.perform(get("/adminDashboard/good-doctor"))
                .andExpect(redirectedUrl("/"));
    }
}
