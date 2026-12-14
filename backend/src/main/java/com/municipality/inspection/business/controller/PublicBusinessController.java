package com.municipality.inspection.business.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import com.municipality.inspection.business.dto.PublicBusinessDetailResponse;
import com.municipality.inspection.business.dto.PublicBusinessSummaryResponse;
import com.municipality.inspection.business.service.PublicBusinessService;
import com.municipality.inspection.common.dto.PageResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Sort;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/public/businesses")
@Profile("!test")
@Tag(name = "Public İşletmeler", description = "Vatandaşa açık işletme bilgileri")
public class PublicBusinessController {

    private final PublicBusinessService service;

    public PublicBusinessController(PublicBusinessService service) {
        this.service = service;
    }

    @GetMapping
    PageResponse<PublicBusinessSummaryResponse> search(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String district,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "ASC") Sort.Direction direction) {
        return service.search(
                query,
                city,
                district,
                categoryId,
                page,
                size,
                sortBy,
                direction
        );
    }

    @GetMapping("/{id}")
    PublicBusinessDetailResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }
}
