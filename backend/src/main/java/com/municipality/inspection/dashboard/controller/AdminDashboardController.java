package com.municipality.inspection.dashboard.controller;

import com.municipality.inspection.common.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.municipality.inspection.dashboard.dto.AdminDashboardResponse;
import com.municipality.inspection.dashboard.service.AdminDashboardService;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/dashboard")
@Profile("!test")
@Tag(name = "Yönetici Dashboard", description = "Sistem özet metrikleri")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class AdminDashboardController {

    private final AdminDashboardService service;

    public AdminDashboardController(AdminDashboardService service) {
        this.service = service;
    }

    @GetMapping
    AdminDashboardResponse getDashboard() {
        return service.getDashboard();
    }
}
