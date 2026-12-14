package com.municipality.inspection.scoring.bootstrap;

import com.municipality.inspection.inspection.repository.InspectionRepository;
import com.municipality.inspection.scoring.service.InspectionScoringService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Profile("!test")
@Order(20)
public class PendingInspectionScoringRecovery implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(
            PendingInspectionScoringRecovery.class
    );

    private final InspectionRepository inspectionRepository;
    private final InspectionScoringService scoringService;

    public PendingInspectionScoringRecovery(
            InspectionRepository inspectionRepository,
            InspectionScoringService scoringService) {
        this.inspectionRepository = inspectionRepository;
        this.scoringService = scoringService;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        for (Long inspectionId : inspectionRepository.findPendingScoringIds()) {
            try {
                scoringService.scorePending(inspectionId);
                LOGGER.info(
                        "Bekleyen denetim puanlaması tamamlandı: inspectionId={}",
                        inspectionId
                );
            } catch (RuntimeException exception) {
                LOGGER.error(
                        "Bekleyen denetim puanlaması tamamlanamadı: inspectionId={}, error={}",
                        inspectionId,
                        exception.getClass().getSimpleName()
                );
            }
        }
    }
}
