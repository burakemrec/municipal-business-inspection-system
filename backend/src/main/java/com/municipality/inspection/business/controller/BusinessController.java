package com.municipality.inspection.business.controller;

import com.municipality.inspection.common.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.municipality.inspection.business.dto.BusinessResponse;
import com.municipality.inspection.business.dto.CreateBusinessRequest;
import com.municipality.inspection.business.dto.UpdateBusinessRequest;
import com.municipality.inspection.business.service.BusinessService;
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
@RequestMapping("/api/businesses")
@Profile("!test")
@Tag(name = "İşletme Yönetimi", description = "Zabıta ve yönetici işletme işlemleri")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class BusinessController {

    private final BusinessService service;

    public BusinessController(BusinessService service) {
        this.service = service;
    }

    @GetMapping
    PageResponse<BusinessResponse> search(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String district,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "ASC") Sort.Direction direction) {
        return service.search(
                query,
                city,
                district,
                categoryId,
                active,
                page,
                size,
                sortBy,
                direction
        );
    }

    @GetMapping("/{id}")
    BusinessResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PostMapping
    ResponseEntity<BusinessResponse> create(
            @Valid @RequestBody CreateBusinessRequest request) {
        BusinessResponse response = service.create(request);
        return ResponseEntity
                .created(URI.create("/api/businesses/" + response.id()))
                .body(response);
    }

    @PutMapping("/{id}")
    BusinessResponse update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateBusinessRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    ResponseEntity<Void> deactivate(@PathVariable Long id) {
        service.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
