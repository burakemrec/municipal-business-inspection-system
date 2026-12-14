package com.municipality.inspection.business.service;

import com.municipality.inspection.business.dto.PublicBusinessDetailResponse;
import com.municipality.inspection.business.dto.PublicBusinessSummaryResponse;
import com.municipality.inspection.business.entity.Business;
import com.municipality.inspection.business.exception.BusinessNotFoundException;
import com.municipality.inspection.business.exception.InvalidBusinessSortException;
import com.municipality.inspection.business.repository.BusinessRepository;
import com.municipality.inspection.category.entity.BusinessCategory;
import com.municipality.inspection.common.dto.PageResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@Profile("!test")
public class PublicBusinessService {

    private static final Map<String, String> SORT_FIELDS = Map.of(
            "name", "name",
            "city", "city",
            "district", "district",
            "categoryName", "category.name"
    );

    private final BusinessRepository repository;

    public PublicBusinessService(BusinessRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public PageResponse<PublicBusinessSummaryResponse> search(
            String query,
            String city,
            String district,
            Long categoryId,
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
        Page<PublicBusinessSummaryResponse> result = repository.searchPublic(
                        normalizeFilter(query),
                        normalizeFilter(city),
                        normalizeFilter(district),
                        categoryId == null ? -1L : categoryId,
                        pageable
                )
                .map(this::toSummary);
        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public PublicBusinessDetailResponse getById(Long id) {
        Business business = repository.findPublicById(id)
                .orElseThrow(() -> new BusinessNotFoundException(id));
        BusinessCategory category = business.getCategory();
        return new PublicBusinessDetailResponse(
                business.getId(),
                business.getName(),
                business.getDescription(),
                category.getName(),
                business.getAddress(),
                business.getDistrict(),
                business.getCity(),
                business.getLatitude(),
                business.getLongitude(),
                business.getPhone()
        );
    }

    private PublicBusinessSummaryResponse toSummary(Business business) {
        return new PublicBusinessSummaryResponse(
                business.getId(),
                business.getName(),
                business.getCategory().getName(),
                business.getDistrict(),
                business.getCity()
        );
    }

    private String normalizeFilter(String value) {
        return value == null || value.isBlank() ? "" : value.trim();
    }
}
