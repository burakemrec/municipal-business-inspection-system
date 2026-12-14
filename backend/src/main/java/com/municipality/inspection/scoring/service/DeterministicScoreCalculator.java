package com.municipality.inspection.scoring.service;

import com.municipality.inspection.inspection.entity.InspectionResult;
import com.municipality.inspection.inspection.entity.ResultStatus;
import com.municipality.inspection.scoring.exception.NoApplicableInspectionResultException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Component
public class DeterministicScoreCalculator {

    private static final BigDecimal COMPLIANT_POINT = BigDecimal.TEN;
    private static final int SCORE_SCALE = 2;

    public BigDecimal calculate(
            Long inspectionId,
            List<InspectionResult> results) {
        BigDecimal weightedPointTotal = BigDecimal.ZERO;
        BigDecimal applicableWeightTotal = BigDecimal.ZERO;

        for (InspectionResult result : results) {
            if (result.getResultStatus() == ResultStatus.NOT_APPLICABLE) {
                continue;
            }
            BigDecimal weight = result.getCriterionWeight();
            applicableWeightTotal = applicableWeightTotal.add(weight);
            if (result.getResultStatus() == ResultStatus.COMPLIANT) {
                weightedPointTotal = weightedPointTotal.add(
                        weight.multiply(COMPLIANT_POINT)
                );
            }
        }

        if (applicableWeightTotal.signum() == 0) {
            throw new NoApplicableInspectionResultException(inspectionId);
        }
        return weightedPointTotal.divide(
                applicableWeightTotal,
                SCORE_SCALE,
                RoundingMode.HALF_UP
        );
    }
}
