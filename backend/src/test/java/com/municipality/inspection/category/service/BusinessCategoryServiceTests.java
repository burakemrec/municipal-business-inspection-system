package com.municipality.inspection.category.service;

import com.municipality.inspection.category.dto.BusinessCategoryResponse;
import com.municipality.inspection.category.dto.CreateBusinessCategoryRequest;
import com.municipality.inspection.category.entity.BusinessCategory;
import com.municipality.inspection.category.exception.DuplicateBusinessCategoryException;
import com.municipality.inspection.category.exception.InvalidCategorySortException;
import com.municipality.inspection.category.repository.BusinessCategoryRepository;
import com.municipality.inspection.common.dto.PageResponse;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BusinessCategoryServiceTests {

    @Test
    void shouldCreateNormalizedCategory() {
        BusinessCategoryService service = new BusinessCategoryService(
                repository((method, arguments) -> switch (method.getName()) {
                    case "existsByNameIgnoreCase" -> false;
                    case "saveAndFlush" -> arguments[0];
                    default -> unsupported(method);
                })
        );

        BusinessCategoryResponse response = service.create(
                new CreateBusinessCategoryRequest(
                        "  Kafe  ",
                        "  Yeme içme işletmeleri  "
                )
        );

        assertThat(response.name()).isEqualTo("Kafe");
        assertThat(response.description())
                .isEqualTo("Yeme içme işletmeleri");
        assertThat(response.active()).isTrue();
    }

    @Test
    void shouldRejectDuplicateCategoryName() {
        BusinessCategoryService service = new BusinessCategoryService(
                repository((method, arguments) -> {
                    if (method.getName().equals("existsByNameIgnoreCase")) {
                        return true;
                    }
                    return unsupported(method);
                })
        );

        assertThatThrownBy(() -> service.create(
                new CreateBusinessCategoryRequest("Kafe", null)))
                .isInstanceOf(DuplicateBusinessCategoryException.class);
    }

    @Test
    void shouldSearchWithNormalizedFilterAndPagination() {
        BusinessCategory category =
                new BusinessCategory("Kafe", "Açıklama");
        BusinessCategoryService service = new BusinessCategoryService(
                repository((method, arguments) -> {
                    if (!method.getName().equals("search")) {
                        return unsupported(method);
                    }
                    assertThat(arguments[0]).isEqualTo("kafe");
                    assertThat(arguments[1]).isEqualTo(true);
                    Pageable pageable = (Pageable) arguments[2];
                    assertThat(pageable.getPageNumber()).isEqualTo(1);
                    assertThat(pageable.getPageSize()).isEqualTo(5);
                    assertThat(pageable.getSort().getOrderFor("name")
                            .getDirection()).isEqualTo(Sort.Direction.DESC);
                    return new PageImpl<>(
                            List.of(category),
                            pageable,
                            6
                    );
                })
        );

        PageResponse<BusinessCategoryResponse> result = service.search(
                "  KAFE ",
                true,
                1,
                5,
                "name",
                Sort.Direction.DESC
        );

        assertThat(result.content()).hasSize(1);
        assertThat(result.page()).isEqualTo(1);
        assertThat(result.totalElements()).isEqualTo(6);
        assertThat(result.totalPages()).isEqualTo(2);
    }

    @Test
    void shouldUseEmptyStringWhenNameFilterIsMissing() {
        BusinessCategoryService service = new BusinessCategoryService(
                repository((method, arguments) -> {
                    if (!method.getName().equals("search")) {
                        return unsupported(method);
                    }
                    assertThat(arguments[0]).isEqualTo("");
                    assertThat(arguments[1]).isEqualTo(false);
                    return new PageImpl<>(List.of());
                })
        );

        service.search(
                null,
                false,
                0,
                20,
                "name",
                Sort.Direction.ASC
        );
    }

    @Test
    void shouldDeactivateExistingCategory() {
        BusinessCategory category =
                new BusinessCategory("Kafe", null);
        BusinessCategoryService service = new BusinessCategoryService(
                repository((method, arguments) -> switch (method.getName()) {
                    case "findById" -> Optional.of(category);
                    case "saveAndFlush" -> arguments[0];
                    default -> unsupported(method);
                })
        );

        service.deactivate(1L);

        assertThat(category.isActive()).isFalse();
    }

    @Test
    void shouldRejectUnsupportedSortField() {
        BusinessCategoryService service = new BusinessCategoryService(
                repository((method, arguments) -> unsupported(method))
        );

        assertThatThrownBy(() -> service.search(
                null,
                null,
                0,
                20,
                "description",
                Sort.Direction.ASC
        )).isInstanceOf(InvalidCategorySortException.class);
    }

    private BusinessCategoryRepository repository(
            RepositoryAnswer answer) {
        return (BusinessCategoryRepository) Proxy.newProxyInstance(
                BusinessCategoryRepository.class.getClassLoader(),
                new Class<?>[]{BusinessCategoryRepository.class},
                (proxy, method, arguments) -> {
                    if (method.getName().equals("toString")) {
                        return "BusinessCategoryRepositoryTestDouble";
                    }
                    return answer.answer(method, arguments);
                }
        );
    }

    private static Object unsupported(Method method) {
        throw new UnsupportedOperationException(method.getName());
    }

    @FunctionalInterface
    private interface RepositoryAnswer {
        Object answer(Method method, Object[] arguments);
    }
}
