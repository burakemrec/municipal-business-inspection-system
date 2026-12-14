package com.municipality.inspection.inspection.service;

import com.municipality.inspection.inspection.dto.InspectionResponse;
import com.municipality.inspection.inspection.dto.SubmitInspectionRequest;
import com.municipality.inspection.inspection.entity.InspectionStatus;
import com.municipality.inspection.inspection.entity.ScoringStatus;
import com.municipality.inspection.scoring.service.InspectionScoringService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InspectionCompletionServiceTests {

    @Test
    void shouldSubmitAndImmediatelyCompleteScoring() {
        InspectionSubmissionService submissionService = mock(
                InspectionSubmissionService.class
        );
        InspectionScoringService scoringService = mock(
                InspectionScoringService.class
        );
        SubmitInspectionRequest request = new SubmitInspectionRequest(3L);
        InspectionResponse completed = completedResponse();
        when(scoringService.scorePending(15L)).thenReturn(completed);

        InspectionCompletionService service = new InspectionCompletionService(
                submissionService,
                scoringService
        );

        InspectionResponse response = service.complete(
                "officer@belediye.local",
                15L,
                request
        );

        verify(submissionService).submit(
                "officer@belediye.local",
                15L,
                request
        );
        verify(scoringService).scorePending(15L);
        assertThat(response.status()).isEqualTo(InspectionStatus.COMPLETED);
        assertThat(response.scoringStatus())
                .isEqualTo(ScoringStatus.COMPLETED);
        assertThat(response.totalScore()).isEqualByComparingTo("8.50");
    }

    private InspectionResponse completedResponse() {
        Instant now = Instant.now();
        return new InspectionResponse(
                15L,
                42L,
                "Fıstık Dalı Kafe",
                2L,
                "officer@belediye.local",
                InspectionStatus.COMPLETED,
                now,
                new BigDecimal("8.50"),
                "Denetim tamamlandı.",
                ScoringStatus.COMPLETED,
                now,
                now,
                4L,
                now,
                now
        );
    }
}
