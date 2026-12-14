package com.municipality.inspection.inspection.controller;

import com.municipality.inspection.inspection.dto.AvailableInspectionCriterionResponse;
import com.municipality.inspection.common.config.OpenApiConfig;
import com.municipality.inspection.inspection.dto.CreateInspectionDraftRequest;
import com.municipality.inspection.inspection.dto.InspectionDraftResponse;
import com.municipality.inspection.inspection.dto.InspectionResponse;
import com.municipality.inspection.inspection.dto.SubmitInspectionRequest;
import com.municipality.inspection.inspection.dto.UpdateInspectionDraftRequest;
import com.municipality.inspection.inspection.service.InspectionCompletionService;
import com.municipality.inspection.inspection.service.InspectionDraftService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@RestController
@RequestMapping("/api/officer/inspections")
@Profile("!test")
@Tag(name = "Zabıta Denetimleri", description = "Taslak ve gönderme işlemleri")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class OfficerInspectionController {

    private final InspectionDraftService inspectionDraftService;
    private final InspectionCompletionService inspectionCompletionService;

    public OfficerInspectionController(
            InspectionDraftService inspectionDraftService,
            InspectionCompletionService inspectionCompletionService) {
        this.inspectionDraftService = inspectionDraftService;
        this.inspectionCompletionService = inspectionCompletionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    InspectionDraftResponse create(
            Authentication authentication,
            @Valid @RequestBody CreateInspectionDraftRequest request) {
        return inspectionDraftService.create(authentication.getName(), request);
    }

    @GetMapping("/{id}")
    InspectionDraftResponse getOwn(
            Authentication authentication,
            @PathVariable Long id) {
        return inspectionDraftService.getOwn(authentication.getName(), id);
    }

    @GetMapping("/criteria")
    List<AvailableInspectionCriterionResponse> availableCriteria(
            Authentication authentication,
            @RequestParam Long businessId) {
        return inspectionDraftService.availableCriteria(
                authentication.getName(),
                businessId
        );
    }

    @PutMapping("/{id}")
    InspectionDraftResponse update(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody UpdateInspectionDraftRequest request) {
        return inspectionDraftService.update(authentication.getName(), id, request);
    }

    @PostMapping("/{id}/submit")
    InspectionResponse submit(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody SubmitInspectionRequest request) {
        return inspectionCompletionService.complete(
                authentication.getName(),
                id,
                request
        );
    }
}
