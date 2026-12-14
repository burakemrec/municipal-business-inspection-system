package com.municipality.inspection.scoring.service;

import com.municipality.inspection.business.entity.Business;
import com.municipality.inspection.category.entity.BusinessCategory;
import com.municipality.inspection.criterion.entity.InspectionCriterion;
import com.municipality.inspection.inspection.dto.InspectionResponse;
import com.municipality.inspection.inspection.entity.Inspection;
import com.municipality.inspection.inspection.entity.InspectionStatus;
import com.municipality.inspection.inspection.entity.ResultStatus;
import com.municipality.inspection.inspection.entity.ScoringStatus;
import com.municipality.inspection.inspection.repository.InspectionRepository;
import com.municipality.inspection.scoring.exception.InspectionNotPendingScoringException;
import com.municipality.inspection.scoring.provider.InspectionAnalysisProvider;
import com.municipality.inspection.user.entity.Role;
import com.municipality.inspection.user.entity.User;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InspectionScoringServiceTests {

    @Test
    void shouldCalculateAndCompletePendingInspection() {
        Inspection inspection = pendingInspection();
        InspectionScoringService service = new InspectionScoringService(
                repository(inspection),
                new DeterministicScoreCalculator(),
                summaryProvider()
        );

        InspectionResponse response = service.scorePending(inspection.getId());

        assertThat(response.totalScore()).isEqualByComparingTo("2.50");
        assertThat(response.status()).isEqualTo(InspectionStatus.COMPLETED);
        assertThat(response.scoringStatus()).isEqualTo(ScoringStatus.COMPLETED);
        assertThat(response.aiSummary()).isEqualTo("Güvenli test özeti");
        assertThat(response.completedAt()).isNotNull();
    }

    @Test
    void shouldRejectDraftInspection() {
        Inspection draft = inspection();
        setField(draft, "id", 40L);
        InspectionScoringService service = new InspectionScoringService(
                lookupRepository(draft),
                new DeterministicScoreCalculator(),
                summaryProvider()
        );

        assertThatThrownBy(() -> service.scorePending(40L))
                .isInstanceOf(InspectionNotPendingScoringException.class);
    }

    private InspectionAnalysisProvider summaryProvider() {
        return request -> {
            assertThat(request.businessName()).isEqualTo("Mavi Kafe");
            assertThat(request.deterministicScore())
                    .isEqualByComparingTo("2.50");
            assertThat(request.results()).hasSize(2);
            return "Güvenli test özeti";
        };
    }

    private InspectionRepository repository(Inspection inspection) {
        return proxy((method, arguments) -> switch (method.getName()) {
            case "findAggregateById" -> Optional.of(inspection);
            case "saveAndFlush" -> arguments[0];
            default -> unsupported(method);
        });
    }

    private InspectionRepository lookupRepository(Inspection inspection) {
        return proxy((method, arguments) ->
                method.getName().equals("findAggregateById")
                        ? Optional.of(inspection)
                        : unsupported(method));
    }

    private InspectionRepository proxy(RepositoryAnswer answer) {
        return InspectionRepository.class.cast(Proxy.newProxyInstance(
                InspectionRepository.class.getClassLoader(),
                new Class<?>[]{InspectionRepository.class},
                (proxy, method, arguments) -> {
                    if (method.getName().equals("toString")) {
                        return "InspectionRepositoryTestDouble";
                    }
                    return answer.answer(method, arguments);
                }
        ));
    }

    private Inspection pendingInspection() {
        Inspection inspection = inspection();
        setField(inspection, "id", 40L);
        inspection.addResult(
                criterion("Hijyen", "1.00"),
                ResultStatus.COMPLIANT,
                null,
                null,
                false
        );
        inspection.addResult(
                criterion("Yangın", "3.00"),
                ResultStatus.NON_COMPLIANT,
                null,
                null,
                false
        );
        inspection.submit(Instant.now());
        inspection.requestScoring();
        return inspection;
    }

    private Inspection inspection() {
        BusinessCategory category = new BusinessCategory("Kafe", null);
        setField(category, "id", 10L);
        Business business = new Business(
                "Mavi Kafe",
                null,
                category,
                "Atatürk Caddesi 10",
                "Kadıköy",
                "İstanbul",
                null,
                null,
                null
        );
        setField(business, "id", 20L);
        User officer = new User(
                "Ayşe",
                "Yılmaz",
                "officer@example.com",
                "$2a$10$testHash",
                Role.OFFICER
        );
        setField(officer, "id", 30L);
        return new Inspection(business, officer, Instant.now());
    }

    private InspectionCriterion criterion(String name, String weight) {
        return new InspectionCriterion(
                name,
                null,
                null,
                new BigDecimal(weight),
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
