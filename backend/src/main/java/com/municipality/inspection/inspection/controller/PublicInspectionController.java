package com.municipality.inspection.inspection.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import com.municipality.inspection.common.dto.PageResponse;
import com.municipality.inspection.inspection.dto.PublicInspectionDetailResponse;
import com.municipality.inspection.inspection.dto.PublicInspectionSummaryResponse;
import com.municipality.inspection.inspection.service.PublicInspectionService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.context.annotation.Profile;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/public/businesses/{businessId}/inspections")
@Profile("!test")
@Tag(name = "Public Denetimler", description = "Vatandaşa açık denetim sonuçları")
public class PublicInspectionController {

    private final PublicInspectionService service;

    public PublicInspectionController(PublicInspectionService service) {
        this.service = service;
    }

    @GetMapping
    PageResponse<PublicInspectionSummaryResponse> history(
            @PathVariable Long businessId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.history(businessId, page, size);
    }

    @GetMapping("/latest")
    PublicInspectionDetailResponse latest(
            @PathVariable Long businessId) {
        return service.latest(businessId);
    }
}
