package com.municipality.inspection.dashboard.service;

import com.municipality.inspection.business.repository.BusinessRepository;
import com.municipality.inspection.category.repository.BusinessCategoryRepository;
import com.municipality.inspection.dashboard.dto.AdminDashboardResponse;
import com.municipality.inspection.dashboard.dto.BusinessDashboardMetrics;
import com.municipality.inspection.dashboard.dto.InspectionDashboardMetrics;
import com.municipality.inspection.dashboard.dto.UserDashboardMetrics;
import com.municipality.inspection.inspection.repository.InspectionRepository;
import com.municipality.inspection.user.repository.UserRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@Profile("!test")
public class AdminDashboardService {

    private final UserRepository userRepository;
    private final BusinessRepository businessRepository;
    private final BusinessCategoryRepository categoryRepository;
    private final InspectionRepository inspectionRepository;
    private final Clock clock;

    public AdminDashboardService(
            UserRepository userRepository,
            BusinessRepository businessRepository,
            BusinessCategoryRepository categoryRepository,
            InspectionRepository inspectionRepository,
            Clock clock) {
        this.userRepository = userRepository;
        this.businessRepository = businessRepository;
        this.categoryRepository = categoryRepository;
        this.inspectionRepository = inspectionRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public AdminDashboardResponse getDashboard() {
        Instant generatedAt = clock.instant();
        UserRepository.UserStatisticsProjection users =
                userRepository.getDashboardStatistics();
        BusinessRepository.BusinessStatisticsProjection businesses =
                businessRepository.getDashboardStatistics();
        BusinessCategoryRepository.CategoryStatisticsProjection categories =
                categoryRepository.getDashboardStatistics();
        InspectionRepository.InspectionStatisticsProjection inspections =
                inspectionRepository.getDashboardStatistics(
                        generatedAt.minus(30, ChronoUnit.DAYS)
                );

        return new AdminDashboardResponse(
                generatedAt,
                new UserDashboardMetrics(
                        value(users.getTotalUsers()),
                        value(users.getActiveUsers()),
                        value(users.getCitizens()),
                        value(users.getOfficers()),
                        value(users.getAdmins())
                ),
                new BusinessDashboardMetrics(
                        value(businesses.getTotalBusinesses()),
                        value(businesses.getActiveBusinesses()),
                        value(categories.getTotalCategories()),
                        value(categories.getActiveCategories())
                ),
                new InspectionDashboardMetrics(
                        value(inspections.getTotalInspections()),
                        value(inspections.getDraftInspections()),
                        value(inspections.getAwaitingCompletion()),
                        value(inspections.getCompletedInspections()),
                        value(inspections.getFailedInspections()),
                        value(inspections.getInspectionsLast30Days()),
                        score(inspections.getAverageCompletedScore())
                )
        );
    }

    private long value(Long number) {
        return number == null ? 0L : number;
    }

    private BigDecimal score(Double average) {
        return average == null
                ? null
                : BigDecimal.valueOf(average)
                        .setScale(2, RoundingMode.HALF_UP);
    }
}
