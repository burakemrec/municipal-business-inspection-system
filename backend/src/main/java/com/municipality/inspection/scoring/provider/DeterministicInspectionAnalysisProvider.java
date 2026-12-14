package com.municipality.inspection.scoring.provider;

import com.municipality.inspection.inspection.entity.ResultStatus;
import com.municipality.inspection.scoring.provider.dto.InspectionAnalysisRequest;
import org.springframework.stereotype.Component;

@Component
public class DeterministicInspectionAnalysisProvider
        implements InspectionAnalysisProvider {

    @Override
    public String generateSummary(InspectionAnalysisRequest request) {
        long compliant = count(request, ResultStatus.COMPLIANT);
        long nonCompliant = count(request, ResultStatus.NON_COMPLIANT);
        long notApplicable = count(request, ResultStatus.NOT_APPLICABLE);

        return "%s işletmesinin denetim puanı %s/10. "
                .formatted(
                        request.businessName(),
                        request.deterministicScore().toPlainString()
                )
                + "Uygun kriter: %d, uygunsuz kriter: %d, uygulanamaz kriter: %d."
                .formatted(compliant, nonCompliant, notApplicable);
    }

    private long count(
            InspectionAnalysisRequest request,
            ResultStatus status) {
        return request.results()
                .stream()
                .filter(result -> result.resultStatus() == status)
                .count();
    }
}
