package com.municipality.inspection.scoring.service;

import com.municipality.inspection.business.entity.Business;
import com.municipality.inspection.category.entity.BusinessCategory;
import com.municipality.inspection.criterion.entity.InspectionCriterion;
import com.municipality.inspection.inspection.entity.Inspection;
import com.municipality.inspection.inspection.entity.InspectionResult;
import com.municipality.inspection.inspection.entity.ResultStatus;
import com.municipality.inspection.scoring.exception.NoApplicableInspectionResultException;
import com.municipality.inspection.user.entity.Role;
import com.municipality.inspection.user.entity.User;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DeterministicScoreCalculatorTests {

    private final DeterministicScoreCalculator calculator =
            new DeterministicScoreCalculator();

    @Test
    void shouldCalculateWeightedScore() {
        List<InspectionResult> results = results(
                result("Hijyen", "1.00", ResultStatus.COMPLIANT),
                result("Yangın", "3.00", ResultStatus.NON_COMPLIANT)
        );

        assertThat(calculator.calculate(1L, results))
                .isEqualByComparingTo("2.50");
    }

    @Test
    void shouldExcludeNotApplicableWeight() {
        List<InspectionResult> results = results(
                result("Hijyen", "1.00", ResultStatus.COMPLIANT),
                result("Asansör", "9.00", ResultStatus.NOT_APPLICABLE)
        );

        assertThat(calculator.calculate(1L, results))
                .isEqualByComparingTo("10.00");
    }

    @Test
    void shouldRoundHalfUpToTwoDecimals() {
        List<InspectionResult> results = results(
                result("Hijyen", "1.00", ResultStatus.COMPLIANT),
                result("Yangın", "2.00", ResultStatus.NON_COMPLIANT)
        );

        assertThat(calculator.calculate(1L, results))
                .isEqualByComparingTo("3.33");
    }

    @Test
    void shouldReturnZeroWhenAllApplicableResultsAreNonCompliant() {
        List<InspectionResult> results = results(
                result("Hijyen", "2.00", ResultStatus.NON_COMPLIANT)
        );

        assertThat(calculator.calculate(1L, results))
                .isEqualByComparingTo("0.00");
    }

    @Test
    void shouldRejectWhenEveryResultIsNotApplicable() {
        List<InspectionResult> results = results(
                result("Asansör", "2.00", ResultStatus.NOT_APPLICABLE)
        );

        assertThatThrownBy(() -> calculator.calculate(1L, results))
                .isInstanceOf(NoApplicableInspectionResultException.class);
    }

    private InspectionResult result(
            String name,
            String weight,
            ResultStatus status) {
        return inspection().addResult(
                new InspectionCriterion(
                        name,
                        null,
                        null,
                        new BigDecimal(weight),
                        1
                ),
                status,
                null,
                null,
                false
        );
    }

    private List<InspectionResult> results(InspectionResult... results) {
        return List.of(results);
    }

    private Inspection inspection() {
        BusinessCategory category = new BusinessCategory("Kafe", null);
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
        User officer = new User(
                "Ayşe",
                "Yılmaz",
                "officer@example.com",
                "$2a$10$testHash",
                Role.OFFICER
        );
        return new Inspection(business, officer, Instant.now());
    }
}
