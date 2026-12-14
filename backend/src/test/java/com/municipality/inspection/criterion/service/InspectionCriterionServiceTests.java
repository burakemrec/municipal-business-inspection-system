package com.municipality.inspection.criterion.service;

import com.municipality.inspection.category.entity.BusinessCategory;
import com.municipality.inspection.category.repository.BusinessCategoryRepository;
import com.municipality.inspection.common.dto.PageResponse;
import com.municipality.inspection.criterion.dto.CreateInspectionCriterionRequest;
import com.municipality.inspection.criterion.dto.CriterionScope;
import com.municipality.inspection.criterion.dto.InspectionCriterionResponse;
import com.municipality.inspection.criterion.entity.InspectionCriterion;
import com.municipality.inspection.criterion.exception.DuplicateInspectionCriterionException;
import com.municipality.inspection.criterion.exception.InactiveCriterionCategoryException;
import com.municipality.inspection.criterion.exception.InvalidCriterionSortException;
import com.municipality.inspection.criterion.repository.InspectionCriterionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InspectionCriterionServiceTests {

    @Test
    void shouldCreateGlobalCriterionWithoutCategoryLookup() {
        InspectionCriterionService service = service(
                criterionRepository((method, arguments) -> switch (method.getName()) {
                    case "existsByNameIgnoreCaseAndCategoryIsNull" -> false;
                    case "saveAndFlush" -> arguments[0];
                    default -> unsupported(method);
                }),
                categoryRepository((method, arguments) -> unsupported(method))
        );

        InspectionCriterionResponse response = service.create(request(null));

        assertThat(response.name()).isEqualTo("Hijyen");
        assertThat(response.global()).isTrue();
        assertThat(response.categoryId()).isNull();
        assertThat(response.weight()).isEqualByComparingTo("2.50");
    }

    @Test
    void shouldCreateCriterionForActiveCategory() {
        BusinessCategory category = new BusinessCategory("Kafe", null);
        InspectionCriterionService service = service(
                criterionRepository((method, arguments) -> switch (method.getName()) {
                    case "existsByNameIgnoreCaseAndCategoryId" -> false;
                    case "saveAndFlush" -> arguments[0];
                    default -> unsupported(method);
                }),
                categoryRepository((method, arguments) ->
                        method.getName().equals("findById")
                                ? Optional.of(category)
                                : unsupported(method))
        );

        InspectionCriterionResponse response = service.create(request(3L));

        assertThat(response.global()).isFalse();
        assertThat(response.categoryName()).isEqualTo("Kafe");
    }

    @Test
    void shouldRejectDuplicateWithinSameScope() {
        InspectionCriterionService service = service(
                criterionRepository((method, arguments) ->
                        method.getName().equals(
                                "existsByNameIgnoreCaseAndCategoryIsNull")
                                ? true
                                : unsupported(method)),
                categoryRepository((method, arguments) -> unsupported(method))
        );

        assertThatThrownBy(() -> service.create(request(null)))
                .isInstanceOf(DuplicateInspectionCriterionException.class);
    }

    @Test
    void shouldRejectInactiveCategory() {
        BusinessCategory category = new BusinessCategory("Eski", null);
        category.deactivate();
        InspectionCriterionService service = service(
                criterionRepository((method, arguments) ->
                        method.getName().equals(
                                "existsByNameIgnoreCaseAndCategoryId")
                                ? false
                                : unsupported(method)),
                categoryRepository((method, arguments) ->
                        method.getName().equals("findById")
                                ? Optional.of(category)
                                : unsupported(method))
        );

        assertThatThrownBy(() -> service.create(request(3L)))
                .isInstanceOf(InactiveCriterionCategoryException.class);
    }

    @Test
    void shouldSearchByScopeCategoryAndPagination() {
        InspectionCriterion criterion = new InspectionCriterion(
                "Hijyen",
                null,
                new BusinessCategory("Kafe", null),
                new BigDecimal("2.50"),
                10
        );
        InspectionCriterionService service = service(
                criterionRepository((method, arguments) -> {
                    if (!method.getName().equals("search")) {
                        return unsupported(method);
                    }
                    assertThat(arguments[0]).isEqualTo("hijyen");
                    assertThat(arguments[1]).isEqualTo(true);
                    assertThat(arguments[2]).isEqualTo("CATEGORY");
                    assertThat(arguments[3]).isEqualTo(3L);
                    Pageable pageable = (Pageable) arguments[4];
                    assertThat(pageable.getPageNumber()).isEqualTo(1);
                    assertThat(pageable.getPageSize()).isEqualTo(5);
                    assertThat(pageable.getSort().getOrderFor("displayOrder")
                            .getDirection()).isEqualTo(Sort.Direction.DESC);
                    return new PageImpl<>(List.of(criterion), pageable, 6);
                }),
                categoryRepository((method, arguments) -> unsupported(method))
        );

        PageResponse<InspectionCriterionResponse> response = service.search(
                " hijyen ",
                true,
                CriterionScope.CATEGORY,
                3L,
                1,
                5,
                "displayOrder",
                Sort.Direction.DESC
        );

        assertThat(response.content()).hasSize(1);
        assertThat(response.totalPages()).isEqualTo(2);
    }

    @Test
    void shouldRejectUnsupportedSortField() {
        InspectionCriterionService service = service(
                criterionRepository((method, arguments) -> unsupported(method)),
                categoryRepository((method, arguments) -> unsupported(method))
        );

        assertThatThrownBy(() -> service.search(
                null,
                null,
                CriterionScope.ALL,
                null,
                0,
                20,
                "description",
                Sort.Direction.ASC
        )).isInstanceOf(InvalidCriterionSortException.class);
    }

    private CreateInspectionCriterionRequest request(Long categoryId) {
        return new CreateInspectionCriterionRequest(
                " Hijyen ",
                " Genel hijyen ",
                categoryId,
                new BigDecimal("2.50"),
                10
        );
    }

    private InspectionCriterionService service(
            InspectionCriterionRepository criterionRepository,
            BusinessCategoryRepository categoryRepository) {
        return new InspectionCriterionService(
                criterionRepository,
                categoryRepository
        );
    }

    private InspectionCriterionRepository criterionRepository(
            RepositoryAnswer answer) {
        return proxy(InspectionCriterionRepository.class, answer);
    }

    private BusinessCategoryRepository categoryRepository(
            RepositoryAnswer answer) {
        return proxy(BusinessCategoryRepository.class, answer);
    }

    private <T> T proxy(Class<T> type, RepositoryAnswer answer) {
        return type.cast(Proxy.newProxyInstance(
                type.getClassLoader(),
                new Class<?>[]{type},
                (proxy, method, arguments) -> {
                    if (method.getName().equals("toString")) {
                        return type.getSimpleName() + "TestDouble";
                    }
                    return answer.answer(method, arguments);
                }
        ));
    }

    private static Object unsupported(Method method) {
        throw new UnsupportedOperationException(method.getName());
    }

    @FunctionalInterface
    private interface RepositoryAnswer {
        Object answer(Method method, Object[] arguments);
    }
}
