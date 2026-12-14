package com.municipality.inspection.category.controller;

import com.municipality.inspection.common.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.municipality.inspection.category.dto.BusinessCategoryResponse;
import com.municipality.inspection.category.dto.CreateBusinessCategoryRequest;
import com.municipality.inspection.category.dto.UpdateBusinessCategoryRequest;
import com.municipality.inspection.category.service.BusinessCategoryService;
import com.municipality.inspection.common.dto.PageResponse;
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
@RequestMapping("/api/admin/categories")
@Profile("!test")
@Tag(name = "Kategori Yönetimi", description = "Yönetici kategori işlemleri")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class AdminBusinessCategoryController {

    private final BusinessCategoryService service;

    public AdminBusinessCategoryController(
            BusinessCategoryService service) {
        this.service = service;
    }

    @GetMapping
    PageResponse<BusinessCategoryResponse> search(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "ASC") Sort.Direction direction) {
        return service.search(
                name,
                active,
                page,
                size,
                sortBy,
                direction
        );
    }

    @GetMapping("/{id}")
    BusinessCategoryResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PostMapping
    ResponseEntity<BusinessCategoryResponse> create(
            @Valid @RequestBody CreateBusinessCategoryRequest request) {
        BusinessCategoryResponse response = service.create(request);
        return ResponseEntity
                .created(URI.create("/api/admin/categories/" + response.id()))
                .body(response);
    }

    @PutMapping("/{id}")
    BusinessCategoryResponse update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateBusinessCategoryRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    ResponseEntity<Void> deactivate(@PathVariable Long id) {
        service.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
