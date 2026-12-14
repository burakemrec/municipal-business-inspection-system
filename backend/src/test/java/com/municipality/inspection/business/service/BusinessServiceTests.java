package com.municipality.inspection.business.service;

import com.municipality.inspection.business.dto.BusinessResponse;
import com.municipality.inspection.business.dto.CreateBusinessRequest;
import com.municipality.inspection.business.entity.Business;
import com.municipality.inspection.business.exception.DuplicateBusinessException;
import com.municipality.inspection.business.exception.InactiveBusinessCategoryException;
import com.municipality.inspection.business.exception.InvalidBusinessSortException;
import com.municipality.inspection.business.repository.BusinessRepository;
import com.municipality.inspection.category.entity.BusinessCategory;
import com.municipality.inspection.category.repository.BusinessCategoryRepository;
import com.municipality.inspection.common.dto.PageResponse;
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

class BusinessServiceTests {

    @Test
    void shouldCreateBusinessWithActiveCategory() {
        BusinessCategory category = new BusinessCategory("Kafe", null);
        BusinessService service = service(
                businessRepository((method, arguments) -> switch (method.getName()) {
                    case "existsByNameIgnoreCaseAndAddressIgnoreCaseAndDistrictIgnoreCaseAndCityIgnoreCase" ->
                            false;
                    case "saveAndFlush" -> arguments[0];
                    default -> unsupported(method);
                }),
                categoryRepository((method, arguments) ->
                        method.getName().equals("findById")
                                ? Optional.of(category)
                                : unsupported(method))
        );

        BusinessResponse response = service.create(request());

        assertThat(response.name()).isEqualTo("Mavi Kafe");
        assertThat(response.categoryName()).isEqualTo("Kafe");
        assertThat(response.city()).isEqualTo("İstanbul");
        assertThat(response.active()).isTrue();
    }

    @Test
    void shouldRejectDuplicateBusinessIdentity() {
        BusinessService service = service(
                businessRepository((method, arguments) ->
                        method.getName().startsWith("existsByNameIgnoreCase")
                                ? true
                                : unsupported(method)),
                categoryRepository((method, arguments) -> unsupported(method))
        );

        assertThatThrownBy(() -> service.create(request()))
                .isInstanceOf(DuplicateBusinessException.class);
    }

    @Test
    void shouldRejectInactiveCategory() {
        BusinessCategory category = new BusinessCategory("Eski", null);
        category.deactivate();
        BusinessService service = service(
                businessRepository((method, arguments) ->
                        method.getName().startsWith("existsByNameIgnoreCase")
                                ? false
                                : unsupported(method)),
                categoryRepository((method, arguments) ->
                        method.getName().equals("findById")
                                ? Optional.of(category)
                                : unsupported(method))
        );

        assertThatThrownBy(() -> service.create(request()))
                .isInstanceOf(InactiveBusinessCategoryException.class);
    }

    @Test
    void shouldNormalizeFiltersAndApplyPagination() {
        Business business = business();
        BusinessService service = service(
                businessRepository((method, arguments) -> {
                    if (!method.getName().equals("search")) {
                        return unsupported(method);
                    }
                    assertThat(arguments[0]).isEqualTo("MAVİ");
                    assertThat(arguments[1]).isEqualTo("İstanbul");
                    assertThat(arguments[2]).isEqualTo("Kadıköy");
                    assertThat(arguments[3]).isEqualTo(1L);
                    assertThat(arguments[4]).isEqualTo(true);
                    Pageable pageable = (Pageable) arguments[5];
                    assertThat(pageable.getPageNumber()).isEqualTo(1);
                    assertThat(pageable.getPageSize()).isEqualTo(5);
                    assertThat(pageable.getSort().getOrderFor("category.name")
                            .getDirection()).isEqualTo(Sort.Direction.DESC);
                    return new PageImpl<>(List.of(business), pageable, 6);
                }),
                categoryRepository((method, arguments) -> unsupported(method))
        );

        PageResponse<BusinessResponse> result = service.search(
                " MAVİ ",
                " İstanbul ",
                " Kadıköy ",
                1L,
                true,
                1,
                5,
                "categoryName",
                Sort.Direction.DESC
        );

        assertThat(result.content()).hasSize(1);
        assertThat(result.totalElements()).isEqualTo(6);
        assertThat(result.totalPages()).isEqualTo(2);
    }

    @Test
    void shouldRejectUnsupportedSortField() {
        BusinessService service = service(
                businessRepository((method, arguments) -> unsupported(method)),
                categoryRepository((method, arguments) -> unsupported(method))
        );

        assertThatThrownBy(() -> service.search(
                null, null, null, null, null,
                0, 20, "description", Sort.Direction.ASC
        )).isInstanceOf(InvalidBusinessSortException.class);
    }

    private CreateBusinessRequest request() {
        return new CreateBusinessRequest(
                " Mavi Kafe ",
                null,
                1L,
                " Atatürk Caddesi 10 ",
                " Kadıköy ",
                " İstanbul ",
                new BigDecimal("40.990000"),
                new BigDecimal("29.030000"),
                null
        );
    }

    private Business business() {
        return new Business(
                "Mavi Kafe",
                null,
                new BusinessCategory("Kafe", null),
                "Atatürk Caddesi 10",
                "Kadıköy",
                "İstanbul",
                null,
                null,
                null
        );
    }

    private BusinessService service(
            BusinessRepository businessRepository,
            BusinessCategoryRepository categoryRepository) {
        return new BusinessService(businessRepository, categoryRepository);
    }

    private BusinessRepository businessRepository(RepositoryAnswer answer) {
        return proxy(BusinessRepository.class, answer);
    }

    private BusinessCategoryRepository categoryRepository(RepositoryAnswer answer) {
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
