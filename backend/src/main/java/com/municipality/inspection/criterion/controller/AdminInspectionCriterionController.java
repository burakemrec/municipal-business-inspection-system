package com.municipality.inspection.criterion.controller;

import com.municipality.inspection.common.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.municipality.inspection.common.dto.PageResponse;
import com.municipality.inspection.criterion.dto.CreateInspectionCriterionRequest;
import com.municipality.inspection.criterion.dto.CriterionScope;
import com.municipality.inspection.criterion.dto.InspectionCriterionResponse;
import com.municipality.inspection.criterion.dto.UpdateInspectionCriterionRequest;
import com.municipality.inspection.criterion.service.InspectionCriterionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@Validated
@RestController
@RequestMapping("/api/admin/criteria")
@Profile("!test")
@Tag(name = "Kriter Yönetimi", description = "Yönetici denetim kriteri işlemleri")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class AdminInspectionCriterionController {

    private final InspectionCriterionService service;

    public AdminInspectionCriterionController(
            InspectionCriterionService service) {
        this.service = service;
    }

    @GetMapping
    PageResponse<InspectionCriterionResponse> search(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "ALL") CriterionScope scope,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "displayOrder") String sortBy,
            @RequestParam(defaultValue = "ASC") Sort.Direction direction) {
        return service.search(
                name,
                active,
                scope,
                categoryId,
                page,
                size,
                sortBy,
                direction
        );
    }

    @GetMapping("/{id}")
    InspectionCriterionResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PostMapping
    ResponseEntity<InspectionCriterionResponse> create(
            @Valid @RequestBody CreateInspectionCriterionRequest request) {
        InspectionCriterionResponse response = service.create(request);
        return ResponseEntity
                .created(URI.create("/api/admin/criteria/" + response.id()))
                .body(response);
    }

    @PutMapping("/{id}")
    InspectionCriterionResponse update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateInspectionCriterionRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    ResponseEntity<Void> deactivate(@PathVariable Long id) {
        service.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
