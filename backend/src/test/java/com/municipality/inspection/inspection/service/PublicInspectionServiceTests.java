package com.municipality.inspection.inspection.service;

import com.municipality.inspection.business.entity.Business;
import com.municipality.inspection.business.exception.BusinessNotFoundException;
import com.municipality.inspection.business.repository.BusinessRepository;
import com.municipality.inspection.category.entity.BusinessCategory;
import com.municipality.inspection.common.dto.PageResponse;
import com.municipality.inspection.criterion.entity.InspectionCriterion;
import com.municipality.inspection.inspection.dto.PublicInspectionDetailResponse;
import com.municipality.inspection.inspection.dto.PublicInspectionSummaryResponse;
import com.municipality.inspection.inspection.entity.Inspection;
import com.municipality.inspection.inspection.entity.InspectionStatus;
import com.municipality.inspection.inspection.entity.ResultStatus;
import com.municipality.inspection.inspection.entity.ScoringStatus;
import com.municipality.inspection.inspection.exception.PublicInspectionNotFoundException;
import com.municipality.inspection.inspection.repository.InspectionRepository;
import com.municipality.inspection.user.entity.Role;
import com.municipality.inspection.user.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PublicInspectionServiceTests {

    @Test
    void shouldReturnOnlyCompletedHistoryNewestFirst() {
        Inspection inspection = completedInspection();
        PublicInspectionService service = service(
                publicBusinessRepository(inspection.getBusiness()),
                inspectionRepository((method, arguments) -> {
                    assertThat(method.getName())
                            .isEqualTo("findByBusinessIdAndStatusAndScoringStatus");
                    assertThat(arguments[0]).isEqualTo(20L);
                    assertThat(arguments[1])
                            .isEqualTo(InspectionStatus.COMPLETED);
                    assertThat(arguments[2])
                            .isEqualTo(ScoringStatus.COMPLETED);
                    Pageable pageable = (Pageable) arguments[3];
                    assertThat(pageable.getPageNumber()).isEqualTo(1);
                    assertThat(pageable.getPageSize()).isEqualTo(5);
                    assertThat(pageable.getSort().getOrderFor("completedAt")
                            .isDescending()).isTrue();
                    return new PageImpl<>(
                            List.of(inspection),
                            pageable,
                            6
                    );
                })
        );

        PageResponse<PublicInspectionSummaryResponse> response =
                service.history(20L, 1, 5);

        assertThat(response.totalElements()).isEqualTo(6);
        assertThat(response.content()).singleElement().satisfies(item -> {
            assertThat(item.totalScore()).isEqualByComparingTo("7.50");
            assertThat(item.aiSummary()).isEqualTo("Kısa public özet");
        });
    }

    @Test
    void shouldReturnLatestWithOnlyPublicVisibleResults() {
        Inspection inspection = completedInspection();
        PublicInspectionService service = service(
                publicBusinessRepository(inspection.getBusiness()),
                inspectionRepository((method, arguments) -> {
                    assertThat(method.getName()).contains(
                            "findFirstByBusinessIdAndStatusAndScoringStatus"
                    );
                    return Optional.of(inspection);
                })
        );

        PublicInspectionDetailResponse response = service.latest(20L);

        assertThat(response.businessName()).isEqualTo("Mavi Kafe");
        assertThat(response.results()).singleElement().satisfies(result -> {
            assertThat(result.criterionName()).isEqualTo("Hijyen");
            assertThat(result.publicNote()).isEqualTo("Temiz bulundu");
        });
    }

    @Test
    void shouldHideInactiveOrMissingBusiness() {
        PublicInspectionService service = service(
                businessRepository((method, arguments) -> Optional.empty()),
                inspectionRepository((method, arguments) ->
                        unsupported(method))
        );

        assertThatThrownBy(() -> service.history(99L, 0, 20))
                .isInstanceOf(BusinessNotFoundException.class);
    }

    @Test
    void shouldReturnNotFoundWhenBusinessHasNoCompletedInspection() {
        Business business = business();
        PublicInspectionService service = service(
                publicBusinessRepository(business),
                inspectionRepository((method, arguments) -> Optional.empty())
        );

        assertThatThrownBy(() -> service.latest(20L))
                .isInstanceOf(PublicInspectionNotFoundException.class);
    }

    private PublicInspectionService service(
            BusinessRepository businessRepository,
            InspectionRepository inspectionRepository) {
        return new PublicInspectionService(
                businessRepository,
                inspectionRepository
        );
    }

    private BusinessRepository publicBusinessRepository(Business business) {
        return businessRepository((method, arguments) ->
                method.getName().equals("findPublicById")
                        ? Optional.of(business)
                        : unsupported(method));
    }

    private BusinessRepository businessRepository(RepositoryAnswer answer) {
        return proxy(BusinessRepository.class, answer);
    }

    private InspectionRepository inspectionRepository(
            RepositoryAnswer answer) {
        return proxy(InspectionRepository.class, answer);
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

    private Inspection completedInspection() {
        Business business = business();
        User officer = new User(
                "Ayşe",
                "Yılmaz",
                "officer@example.com",
                "$2a$10$testHash",
                Role.OFFICER
        );
        Inspection inspection = new Inspection(
                business,
                officer,
                Instant.parse("2026-07-30T09:00:00Z")
        );
        setField(inspection, "id", 40L);
        inspection.addResult(
                criterion("Hijyen"),
                ResultStatus.COMPLIANT,
                "Yalnızca zabıtanın göreceği özel not",
                "Temiz bulundu",
                true
        );
        inspection.addResult(
                criterion("Depo düzeni"),
                ResultStatus.NON_COMPLIANT,
                "Gizli uygunsuzluk ayrıntısı",
                null,
                false
        );
        inspection.submit(Instant.parse("2026-07-30T10:00:00Z"));
        inspection.requestScoring();
        inspection.completeScoring(
                new BigDecimal("7.50"),
                "Kısa public özet",
                Instant.parse("2026-07-30T10:01:00Z")
        );
        return inspection;
    }

    private Business business() {
        Business business = new Business(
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
        setField(business, "id", 20L);
        return business;
    }

    private InspectionCriterion criterion(String name) {
        return new InspectionCriterion(
                name,
                null,
                null,
                BigDecimal.ONE,
                1
        );
    }

    private static void setField(Object target, String name, Object value) {
        try {
            Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }

    private static Object unsupported(Method method) {
        throw new UnsupportedOperationException(method.getName());
    }

    @FunctionalInterface
    private interface RepositoryAnswer {
        Object answer(Method method, Object[] arguments);
    }
}
