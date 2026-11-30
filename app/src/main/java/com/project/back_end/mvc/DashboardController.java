package com.project.back_end.mvc;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.project.back_end.services.Service;

/**
 * MVC controller (returns Thymeleaf view names, not JSON) for the role dashboards.
 * The token in the URL is checked first; an invalid or expired token goes back to the role selection page.
 */
@Controller
public class DashboardController {

    @Autowired
    private Service service;

    @GetMapping("/adminDashboard/{token}")
    public String adminDashboard(@PathVariable String token) {
        return isValid(token, "admin") ? "admin/adminDashboard" : "redirect:/";
    }

    @GetMapping("/doctorDashboard/{token}")
    public String doctorDashboard(@PathVariable String token) {
        return isValid(token, "doctor") ? "doctor/doctorDashboard" : "redirect:/";
    }

    // validateToken returns an empty map when the token is valid, or a map with an "error" entry when not.
    private boolean isValid(String token, String role) {
        Map<String, String> errors = service.validateToken(token, role).getBody();
        return errors == null || errors.isEmpty();
    }
}
