package com.municipality.inspection.category.service;

import com.municipality.inspection.category.dto.BusinessCategoryResponse;
import com.municipality.inspection.category.dto.CreateBusinessCategoryRequest;
import com.municipality.inspection.category.dto.UpdateBusinessCategoryRequest;
import com.municipality.inspection.category.entity.BusinessCategory;
import com.municipality.inspection.category.exception.BusinessCategoryNotFoundException;
import com.municipality.inspection.category.exception.DuplicateBusinessCategoryException;
import com.municipality.inspection.category.exception.InvalidCategorySortException;
import com.municipality.inspection.category.repository.BusinessCategoryRepository;
import com.municipality.inspection.common.dto.PageResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Set;

@Service
@Profile("!test")
public class BusinessCategoryService {

    private static final Set<String> ALLOWED_SORT_FIELDS =
            Set.of("name", "active", "createdAt");

    private final BusinessCategoryRepository repository;

    public BusinessCategoryService(BusinessCategoryRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public PageResponse<BusinessCategoryResponse> search(
            String name,
            Boolean active,
            int page,
            int size,
            String sortBy,
            Sort.Direction direction) {
        validateSort(sortBy);
        PageRequest pageable = PageRequest.of(
                page,
                size,
                Sort.by(direction, sortBy)
        );
        Page<BusinessCategoryResponse> result = repository
                .search(normalizeFilter(name), active, pageable)
                .map(this::toResponse);
        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public BusinessCategoryResponse getById(Long id) {
        return toResponse(findById(id));
    }

    @Transactional
    public BusinessCategoryResponse create(
            CreateBusinessCategoryRequest request) {
        if (repository.existsByNameIgnoreCase(request.name().trim())) {
            throw new DuplicateBusinessCategoryException();
        }

        BusinessCategory category =
                new BusinessCategory(request.name(), request.description());
        return toResponse(save(category));
    }

    @Transactional
    public BusinessCategoryResponse update(
            Long id,
            UpdateBusinessCategoryRequest request) {
        BusinessCategory category = findById(id);
        if (repository.existsByNameIgnoreCaseAndIdNot(
                request.name().trim(),
                id)) {
            throw new DuplicateBusinessCategoryException();
        }

        category.update(
                request.name(),
                request.description(),
                request.active()
        );
        return toResponse(save(category));
    }

    @Transactional
    public void deactivate(Long id) {
        BusinessCategory category = findById(id);
        category.deactivate();
        save(category);
    }

    private BusinessCategory findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new BusinessCategoryNotFoundException(id));
    }

    private BusinessCategory save(BusinessCategory category) {
        try {
            return repository.saveAndFlush(category);
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateBusinessCategoryException();
        }
    }

    private void validateSort(String sortBy) {
        if (!ALLOWED_SORT_FIELDS.contains(sortBy)) {
            throw new InvalidCategorySortException(sortBy);
        }
    }

    private String normalizeFilter(String name) {
        if (name == null || name.isBlank()) {
            return "";
        }
        return name.trim().toLowerCase(Locale.ROOT);
    }

    private BusinessCategoryResponse toResponse(
            BusinessCategory category) {
        return new BusinessCategoryResponse(
                category.getId(),
                category.getName(),
                category.getDescription(),
                category.isActive(),
                category.getCreatedAt(),
                category.getUpdatedAt()
        );
    }
}
