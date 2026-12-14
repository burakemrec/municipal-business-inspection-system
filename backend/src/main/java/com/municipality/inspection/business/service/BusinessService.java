package com.municipality.inspection.business.service;

import com.municipality.inspection.business.dto.BusinessResponse;
import com.municipality.inspection.business.dto.CreateBusinessRequest;
import com.municipality.inspection.business.dto.UpdateBusinessRequest;
import com.municipality.inspection.business.entity.Business;
import com.municipality.inspection.business.exception.BusinessNotFoundException;
import com.municipality.inspection.business.exception.DuplicateBusinessException;
import com.municipality.inspection.business.exception.InactiveBusinessCategoryException;
import com.municipality.inspection.business.exception.InvalidBusinessSortException;
import com.municipality.inspection.business.repository.BusinessRepository;
import com.municipality.inspection.category.entity.BusinessCategory;
import com.municipality.inspection.category.exception.BusinessCategoryNotFoundException;
import com.municipality.inspection.category.repository.BusinessCategoryRepository;
import com.municipality.inspection.common.dto.PageResponse;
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
public class BusinessService {

    private static final Map<String, String> SORT_FIELDS = Map.of(
            "name", "name",
            "city", "city",
            "district", "district",
            "active", "active",
            "createdAt", "createdAt",
            "categoryName", "category.name"
    );

    private final BusinessRepository businessRepository;
    private final BusinessCategoryRepository categoryRepository;

    public BusinessService(
            BusinessRepository businessRepository,
            BusinessCategoryRepository categoryRepository) {
        this.businessRepository = businessRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<BusinessResponse> search(
            String query,
            String city,
            String district,
            Long categoryId,
            Boolean active,
            int page,
            int size,
            String sortBy,
            Sort.Direction direction) {
        String entitySortField = SORT_FIELDS.get(sortBy);
        if (entitySortField == null) {
            throw new InvalidBusinessSortException(sortBy);
        }
        PageRequest pageable = PageRequest.of(
                page,
                size,
                Sort.by(direction, entitySortField)
        );
        Page<BusinessResponse> result = businessRepository.search(
                        normalizeFilter(query),
                        normalizeFilter(city),
                        normalizeFilter(district),
                        categoryId,
                        active,
                        pageable
                )
                .map(this::toResponse);
        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public BusinessResponse getById(Long id) {
        return toResponse(findBusiness(id));
    }

    @Transactional
    public BusinessResponse create(CreateBusinessRequest request) {
        ensureUniqueIdentity(
                request.name(),
                request.address(),
                request.district(),
                request.city(),
                null
        );
        BusinessCategory category = findActiveCategory(request.categoryId());
        Business business = new Business(
                request.name(),
                request.description(),
                category,
                request.address(),
                request.district(),
                request.city(),
                request.latitude(),
                request.longitude(),
                request.phone()
        );
        return toResponse(save(business));
    }

    @Transactional
    public BusinessResponse update(Long id, UpdateBusinessRequest request) {
        Business business = findBusiness(id);
        ensureUniqueIdentity(
                request.name(),
                request.address(),
                request.district(),
                request.city(),
                id
        );
        BusinessCategory category = findActiveCategory(request.categoryId());
        business.update(
                request.name(),
                request.description(),
                category,
                request.address(),
                request.district(),
                request.city(),
                request.latitude(),
                request.longitude(),
                request.phone(),
                request.active()
        );
        return toResponse(save(business));
    }

    @Transactional
    public void deactivate(Long id) {
        Business business = findBusiness(id);
        business.deactivate();
        save(business);
    }

    private Business findBusiness(Long id) {
        return businessRepository.findById(id)
                .orElseThrow(() -> new BusinessNotFoundException(id));
    }

    private BusinessCategory findActiveCategory(Long id) {
        BusinessCategory category = categoryRepository.findById(id)
                .orElseThrow(() -> new BusinessCategoryNotFoundException(id));
        if (!category.isActive()) {
            throw new InactiveBusinessCategoryException(id);
        }
        return category;
    }

    private void ensureUniqueIdentity(
            String name,
            String address,
            String district,
            String city,
            Long excludedId) {
        boolean exists = excludedId == null
                ? businessRepository
                        .existsByNameIgnoreCaseAndAddressIgnoreCaseAndDistrictIgnoreCaseAndCityIgnoreCase(
                                name.trim(),
                                address.trim(),
                                district.trim(),
                                city.trim()
                        )
                : businessRepository
                        .existsByNameIgnoreCaseAndAddressIgnoreCaseAndDistrictIgnoreCaseAndCityIgnoreCaseAndIdNot(
                                name.trim(),
                                address.trim(),
                                district.trim(),
                                city.trim(),
                                excludedId
                        );
        if (exists) {
            throw new DuplicateBusinessException();
        }
    }

    private Business save(Business business) {
        try {
            return businessRepository.saveAndFlush(business);
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateBusinessException();
        }
    }

    private String normalizeFilter(String value) {
        return value == null || value.isBlank()
                ? ""
                : value.trim();
    }

    private BusinessResponse toResponse(Business business) {
        BusinessCategory category = business.getCategory();
        return new BusinessResponse(
                business.getId(),
                business.getName(),
                business.getDescription(),
                category.getId(),
                category.getName(),
                business.getAddress(),
                business.getDistrict(),
                business.getCity(),
                business.getLatitude(),
                business.getLongitude(),
                business.getPhone(),
                business.isActive(),
                business.getCreatedAt(),
                business.getUpdatedAt()
        );
    }
}
