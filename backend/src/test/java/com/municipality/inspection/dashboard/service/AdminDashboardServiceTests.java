package com.municipality.inspection.dashboard.service;

import com.municipality.inspection.business.repository.BusinessRepository;
import com.municipality.inspection.category.repository.BusinessCategoryRepository;
import com.municipality.inspection.dashboard.dto.AdminDashboardResponse;
import com.municipality.inspection.inspection.repository.InspectionRepository;
import com.municipality.inspection.user.repository.UserRepository;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class AdminDashboardServiceTests {

    private static final Instant NOW =
            Instant.parse("2026-07-31T10:00:00Z");

    @Test
    void shouldMapAggregateStatisticsWithoutLoadingEntities() {
        AdminDashboardService service = new AdminDashboardService(
                repository(
                        UserRepository.class,
                        userStatistics()
                ),
                repository(
                        BusinessRepository.class,
                        businessStatistics()
                ),
                repository(
                        BusinessCategoryRepository.class,
                        categoryStatistics()
                ),
                inspectionRepository(),
                Clock.fixed(NOW, ZoneOffset.UTC)
        );

        AdminDashboardResponse response = service.getDashboard();

        assertThat(response.generatedAt()).isEqualTo(NOW);
        assertThat(response.users().total()).isEqualTo(120);
        assertThat(response.users().officers()).isEqualTo(15);
        assertThat(response.businesses().activeBusinesses()).isEqualTo(42);
        assertThat(response.businesses().activeCategories()).isEqualTo(8);
        assertThat(response.inspections().completed()).isEqualTo(150);
        assertThat(response.inspections().last30Days()).isEqualTo(27);
        assertThat(response.inspections().averageCompletedScore())
                .isEqualByComparingTo("7.46");
    }

    @Test
    void shouldUseZeroAndNullForEmptyAggregateValues() {
        AdminDashboardService service = new AdminDashboardService(
                repository(
                        UserRepository.class,
                        emptyUserStatistics()
                ),
                repository(
                        BusinessRepository.class,
                        emptyBusinessStatistics()
                ),
                repository(
                        BusinessCategoryRepository.class,
                        emptyCategoryStatistics()
                ),
                repository(
                        InspectionRepository.class,
                        emptyInspectionStatistics()
                ),
                Clock.fixed(NOW, ZoneOffset.UTC)
        );

        AdminDashboardResponse response = service.getDashboard();

        assertThat(response.users().total()).isZero();
        assertThat(response.businesses().totalBusinesses()).isZero();
        assertThat(response.inspections().total()).isZero();
        assertThat(response.inspections().averageCompletedScore()).isNull();
    }

    private InspectionRepository inspectionRepository() {
        return proxy(InspectionRepository.class, (method, arguments) -> {
            assertThat(method.getName())
                    .isEqualTo("getDashboardStatistics");
            assertThat(arguments[0]).isEqualTo(
                    Instant.parse("2026-07-01T10:00:00Z")
            );
            return inspectionStatistics();
        });
    }

    private <T> T repository(Class<T> type, Object statistics) {
        return proxy(type, (method, arguments) -> {
            assertThat(method.getName())
                    .isEqualTo("getDashboardStatistics");
            return statistics;
        });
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

    private UserRepository.UserStatisticsProjection userStatistics() {
        return new UserRepository.UserStatisticsProjection() {
            public Long getTotalUsers() { return 120L; }
            public Long getActiveUsers() { return 110L; }
            public Long getCitizens() { return 100L; }
            public Long getOfficers() { return 15L; }
            public Long getAdmins() { return 5L; }
        };
    }

    private BusinessRepository.BusinessStatisticsProjection
    businessStatistics() {
        return new BusinessRepository.BusinessStatisticsProjection() {
            public Long getTotalBusinesses() { return 50L; }
            public Long getActiveBusinesses() { return 42L; }
        };
    }

    private BusinessCategoryRepository.CategoryStatisticsProjection
    categoryStatistics() {
        return new BusinessCategoryRepository.CategoryStatisticsProjection() {
            public Long getTotalCategories() { return 10L; }
            public Long getActiveCategories() { return 8L; }
        };
    }

    private InspectionRepository.InspectionStatisticsProjection
    inspectionStatistics() {
        return new InspectionRepository.InspectionStatisticsProjection() {
            public Long getTotalInspections() { return 200L; }
            public Long getDraftInspections() { return 20L; }
            public Long getAwaitingCompletion() { return 25L; }
            public Long getCompletedInspections() { return 150L; }
            public Long getFailedInspections() { return 5L; }
            public Long getInspectionsLast30Days() { return 27L; }
            public Double getAverageCompletedScore() { return 7.456D; }
        };
    }

    private UserRepository.UserStatisticsProjection emptyUserStatistics() {
        return new UserRepository.UserStatisticsProjection() {
            public Long getTotalUsers() { return 0L; }
            public Long getActiveUsers() { return null; }
            public Long getCitizens() { return null; }
            public Long getOfficers() { return null; }
            public Long getAdmins() { return null; }
        };
    }

    private BusinessRepository.BusinessStatisticsProjection
    emptyBusinessStatistics() {
        return new BusinessRepository.BusinessStatisticsProjection() {
            public Long getTotalBusinesses() { return 0L; }
            public Long getActiveBusinesses() { return null; }
        };
    }

    private BusinessCategoryRepository.CategoryStatisticsProjection
    emptyCategoryStatistics() {
        return new BusinessCategoryRepository.CategoryStatisticsProjection() {
            public Long getTotalCategories() { return 0L; }
            public Long getActiveCategories() { return null; }
        };
    }

    private InspectionRepository.InspectionStatisticsProjection
    emptyInspectionStatistics() {
        return new InspectionRepository.InspectionStatisticsProjection() {
            public Long getTotalInspections() { return 0L; }
            public Long getDraftInspections() { return null; }
            public Long getAwaitingCompletion() { return null; }
            public Long getCompletedInspections() { return null; }
            public Long getFailedInspections() { return null; }
            public Long getInspectionsLast30Days() { return null; }
            public Double getAverageCompletedScore() { return null; }
        };
    }

    @FunctionalInterface
    private interface RepositoryAnswer {
        Object answer(Method method, Object[] arguments);
    }
}
