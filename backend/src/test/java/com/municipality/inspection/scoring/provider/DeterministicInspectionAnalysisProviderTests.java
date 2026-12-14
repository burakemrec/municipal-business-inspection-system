package com.municipality.inspection.scoring.provider;

import com.municipality.inspection.inspection.entity.ResultStatus;
import com.municipality.inspection.scoring.provider.dto.InspectionAnalysisItem;
import com.municipality.inspection.scoring.provider.dto.InspectionAnalysisRequest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DeterministicInspectionAnalysisProviderTests {

    private final DeterministicInspectionAnalysisProvider provider =
            new DeterministicInspectionAnalysisProvider();

    @Test
    void shouldCreateTurkishSummaryWithoutExternalService() {
        InspectionAnalysisRequest request = new InspectionAnalysisRequest(
                "Mavi Kafe",
                new BigDecimal("7.50"),
                List.of(
                        item("Hijyen", ResultStatus.COMPLIANT),
                        item("Yangın", ResultStatus.NON_COMPLIANT),
                        item("Tabela", ResultStatus.NOT_APPLICABLE)
                )
        );

        String summary = provider.generateSummary(request);

        assertThat(summary)
                .contains("Mavi Kafe")
                .contains("7.50/10")
                .contains("Uygun kriter: 1")
                .contains("uygunsuz kriter: 1")
                .contains("uygulanamaz kriter: 1");
    }

    private InspectionAnalysisItem item(
            String name,
            ResultStatus status) {
        return new InspectionAnalysisItem(name, status, null);
    }
}
