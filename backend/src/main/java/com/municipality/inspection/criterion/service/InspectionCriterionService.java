package com.municipality.inspection.criterion.service;

import com.municipality.inspection.category.entity.BusinessCategory;
import com.municipality.inspection.category.exception.BusinessCategoryNotFoundException;
import com.municipality.inspection.category.repository.BusinessCategoryRepository;
import com.municipality.inspection.common.dto.PageResponse;
import com.municipality.inspection.criterion.dto.CreateInspectionCriterionRequest;
import com.municipality.inspection.criterion.dto.CriterionScope;
import com.municipality.inspection.criterion.dto.InspectionCriterionResponse;
import com.municipality.inspection.criterion.dto.UpdateInspectionCriterionRequest;
import com.municipality.inspection.criterion.entity.InspectionCriterion;
import com.municipality.inspection.criterion.exception.DuplicateInspectionCriterionException;
import com.municipality.inspection.criterion.exception.InactiveCriterionCategoryException;
import com.municipality.inspection.criterion.exception.InspectionCriterionNotFoundException;
import com.municipality.inspection.criterion.exception.InvalidCriterionSortException;
import com.municipality.inspection.criterion.repository.InspectionCriterionRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@Profile("!test")
public class InspectionCriterionService {

    private static final Map<String, String> SORT_FIELDS = Map.of(
            "name", "name",
            "weight", "weight",
            "active", "active",
            "displayOrder", "displayOrder",
            "createdAt", "createdAt",
            "categoryName", "category.name"
    );

    private final InspectionCriterionRepository criterionRepository;
    private final BusinessCategoryRepository categoryRepository;

    public InspectionCriterionService(
            InspectionCriterionRepository criterionRepository,
            BusinessCategoryRepository categoryRepository) {
        this.criterionRepository = criterionRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<InspectionCriterionResponse> search(
            String name,
            Boolean active,
            CriterionScope scope,
            Long categoryId,
            int page,
            int size,
            String sortBy,
            Sort.Direction direction) {
        String entitySortField = SORT_FIELDS.get(sortBy);
        if (entitySortField == null) {
            throw new InvalidCriterionSortException(sortBy);
        }
        PageRequest pageable = PageRequest.of(
                page,
                size,
                Sort.by(direction, entitySortField)
        );
        Page<InspectionCriterionResponse> result = criterionRepository.search(
                        normalizeFilter(name),
                        active,
                        scope.name(),
                        categoryId == null ? -1L : categoryId,
                        pageable
                )
                .map(this::toResponse);
        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public InspectionCriterionResponse getById(Long id) {
        return toResponse(findById(id));
    }

    @Transactional
    public InspectionCriterionResponse create(
            CreateInspectionCriterionRequest request) {
        ensureUnique(request.name(), request.categoryId(), null);
        BusinessCategory category = findActiveCategory(request.categoryId());
        InspectionCriterion criterion = new InspectionCriterion(
                request.name(),
                request.description(),
                category,
                request.weight(),
                request.displayOrder()
        );
        return toResponse(save(criterion));
    }

    @Transactional
    public InspectionCriterionResponse update(
            Long id,
            UpdateInspectionCriterionRequest request) {
        InspectionCriterion criterion = findById(id);
        ensureUnique(request.name(), request.categoryId(), id);
        BusinessCategory category = findActiveCategory(request.categoryId());
        criterion.update(
                request.name(),
                request.description(),
                category,
                request.weight(),
                request.displayOrder(),
                request.active()
        );
        return toResponse(save(criterion));
    }

    @Transactional
    public void deactivate(Long id) {
        InspectionCriterion criterion = findById(id);
        criterion.deactivate();
        save(criterion);
    }

    private InspectionCriterion findById(Long id) {
        return criterionRepository.findById(id)
                .orElseThrow(() -> new InspectionCriterionNotFoundException(id));
    }

    private BusinessCategory findActiveCategory(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        BusinessCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new BusinessCategoryNotFoundException(categoryId));
        if (!category.isActive()) {
            throw new InactiveCriterionCategoryException(categoryId);
        }
        return category;
    }

    private void ensureUnique(String name, Long categoryId, Long excludedId) {
        String normalizedName = name.trim();
        boolean exists;
        if (categoryId == null) {
            exists = excludedId == null
                    ? criterionRepository
                            .existsByNameIgnoreCaseAndCategoryIsNull(normalizedName)
                    : criterionRepository
                            .existsByNameIgnoreCaseAndCategoryIsNullAndIdNot(
                                    normalizedName,
                                    excludedId
                            );
        } else {
            exists = excludedId == null
                    ? criterionRepository
                            .existsByNameIgnoreCaseAndCategoryId(
                                    normalizedName,
                                    categoryId
                            )
                    : criterionRepository
                            .existsByNameIgnoreCaseAndCategoryIdAndIdNot(
                                    normalizedName,
                                    categoryId,
                                    excludedId
                            );
        }
        if (exists) {
            throw new DuplicateInspectionCriterionException();
        }
    }

    private InspectionCriterion save(InspectionCriterion criterion) {
        try {
            return criterionRepository.saveAndFlush(criterion);
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateInspectionCriterionException();
        }
    }

    private String normalizeFilter(String value) {
        return value == null || value.isBlank() ? "" : value.trim();
    }

    private InspectionCriterionResponse toResponse(
            InspectionCriterion criterion) {
        BusinessCategory category = criterion.getCategory();
        return new InspectionCriterionResponse(
                criterion.getId(),
                criterion.getName(),
                criterion.getDescription(),
                category == null ? null : category.getId(),
                category == null ? null : category.getName(),
                category == null,
                criterion.getWeight(),
                criterion.isActive(),
                criterion.getDisplayOrder(),
                criterion.getCreatedAt(),
                criterion.getUpdatedAt()
        );
    }
}
