package com.municipality.inspection.scoring.bootstrap;

import com.municipality.inspection.inspection.repository.InspectionRepository;
import com.municipality.inspection.scoring.service.InspectionScoringService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PendingInspectionScoringRecoveryTests {

    @Test
    void shouldScoreEveryPendingInspectionOnStartup() {
        InspectionRepository repository = mock(InspectionRepository.class);
        InspectionScoringService scoringService = mock(
                InspectionScoringService.class
        );
        when(repository.findPendingScoringIds())
                .thenReturn(List.of(15L, 18L));
        PendingInspectionScoringRecovery recovery =
                new PendingInspectionScoringRecovery(
                        repository,
                        scoringService
                );

        recovery.run(new DefaultApplicationArguments(new String[0]));

        verify(scoringService).scorePending(15L);
        verify(scoringService).scorePending(18L);
    }
}
