package com.municipality.inspection.business.service;

import com.municipality.inspection.business.dto.PublicBusinessDetailResponse;
import com.municipality.inspection.business.dto.PublicBusinessSummaryResponse;
import com.municipality.inspection.business.entity.Business;
import com.municipality.inspection.business.exception.BusinessNotFoundException;
import com.municipality.inspection.business.exception.InvalidBusinessSortException;
import com.municipality.inspection.business.repository.BusinessRepository;
import com.municipality.inspection.category.entity.BusinessCategory;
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

class PublicBusinessServiceTests {

    @Test
    void shouldSearchOnlyThroughPublicRepositoryQuery() {
        Business business = business();
        PublicBusinessService service = service((method, arguments) -> {
            if (!method.getName().equals("searchPublic")) {
                return unsupported(method);
            }
            assertThat(arguments[0]).isEqualTo("kafe");
            assertThat(arguments[1]).isEqualTo("İstanbul");
            assertThat(arguments[2]).isEqualTo("Kadıköy");
            assertThat(arguments[3]).isEqualTo(3L);
            Pageable pageable = (Pageable) arguments[4];
            assertThat(pageable.getPageNumber()).isEqualTo(1);
            assertThat(pageable.getPageSize()).isEqualTo(5);
            assertThat(pageable.getSort().getOrderFor("category.name")
                    .getDirection()).isEqualTo(Sort.Direction.DESC);
            return new PageImpl<>(List.of(business), pageable, 6);
        });

        PageResponse<PublicBusinessSummaryResponse> result = service.search(
                " kafe ",
                " İstanbul ",
                " Kadıköy ",
                3L,
                1,
                5,
                "categoryName",
                Sort.Direction.DESC
        );

        assertThat(result.content()).singleElement().satisfies(response -> {
            assertThat(response.name()).isEqualTo("Mavi Kafe");
            assertThat(response.categoryName()).isEqualTo("Kafe");
        });
        assertThat(result.totalElements()).isEqualTo(6);
    }

    @Test
    void shouldReturnSafePublicDetail() {
        PublicBusinessService service = service((method, arguments) ->
                method.getName().equals("findPublicById")
                        ? Optional.of(business())
                        : unsupported(method));

        PublicBusinessDetailResponse response = service.getById(1L);

        assertThat(response.name()).isEqualTo("Mavi Kafe");
        assertThat(response.categoryName()).isEqualTo("Kafe");
        assertThat(response.address()).isEqualTo("Atatürk Caddesi 10");
    }

    @Test
    void shouldHideInactiveOrMissingBusinessAsNotFound() {
        PublicBusinessService service = service((method, arguments) ->
                method.getName().equals("findPublicById")
                        ? Optional.empty()
                        : unsupported(method));

        assertThatThrownBy(() -> service.getById(99L))
                .isInstanceOf(BusinessNotFoundException.class);
    }

    @Test
    void shouldRejectManagementOnlySortField() {
        PublicBusinessService service = service(
                (method, arguments) -> unsupported(method)
        );

        assertThatThrownBy(() -> service.search(
                null,
                null,
                null,
                null,
                0,
                20,
                "active",
                Sort.Direction.ASC
        )).isInstanceOf(InvalidBusinessSortException.class);
    }

    private Business business() {
        return new Business(
                "Mavi Kafe",
                "Deniz manzaralı kafe",
                new BusinessCategory("Kafe", null),
                "Atatürk Caddesi 10",
                "Kadıköy",
                "İstanbul",
                null,
                null,
                "0212 000 00 00"
        );
    }

    private PublicBusinessService service(RepositoryAnswer answer) {
        BusinessRepository repository = (BusinessRepository) Proxy.newProxyInstance(
                BusinessRepository.class.getClassLoader(),
                new Class<?>[]{BusinessRepository.class},
                (proxy, method, arguments) -> {
                    if (method.getName().equals("toString")) {
                        return "BusinessRepositoryTestDouble";
                    }
                    return answer.answer(method, arguments);
                }
        );
        return new PublicBusinessService(repository);
    }

    private static Object unsupported(Method method) {
        throw new UnsupportedOperationException(method.getName());
    }

    @FunctionalInterface
    private interface RepositoryAnswer {
        Object answer(Method method, Object[] arguments);
    }
}
