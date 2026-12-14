package com.municipality.inspection.integration;

import com.municipality.inspection.business.entity.Business;
import com.municipality.inspection.business.repository.BusinessRepository;
import com.municipality.inspection.category.entity.BusinessCategory;
import com.municipality.inspection.category.repository.BusinessCategoryRepository;
import com.municipality.inspection.criterion.entity.InspectionCriterion;
import com.municipality.inspection.criterion.repository.InspectionCriterionRepository;
import com.municipality.inspection.dashboard.dto.AdminDashboardResponse;
import com.municipality.inspection.dashboard.service.AdminDashboardService;
import com.municipality.inspection.inspection.entity.Inspection;
import com.municipality.inspection.inspection.entity.InspectionStatus;
import com.municipality.inspection.inspection.entity.ResultStatus;
import com.municipality.inspection.inspection.entity.ScoringStatus;
import com.municipality.inspection.inspection.repository.InspectionRepository;
import com.municipality.inspection.user.entity.Role;
import com.municipality.inspection.user.entity.User;
import com.municipality.inspection.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("integration")
@Testcontainers(disabledWithoutDocker = true)
@Transactional
class PostgreSqlIntegrationTests {

    @Container
    static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer("postgres:18.4-alpine")
                    .withDatabaseName("inspection_test")
                    .withUsername("inspection_test")
                    .withPassword("integration_test_password");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add(
                "security.jwt.secret",
                () -> "integration_test_jwt_secret_at_least_32_characters"
        );
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BusinessCategoryRepository categoryRepository;

    @Autowired
    private BusinessRepository businessRepository;

    @Autowired
    private InspectionCriterionRepository criterionRepository;

    @Autowired
    private InspectionRepository inspectionRepository;

    @Autowired
    private AdminDashboardService dashboardService;

    @Test
    void shouldApplyAllFlywayMigrationsAndOfficialCriteria() {
        Integer migrations = jdbcTemplate.queryForObject(
                """
                SELECT count(*)
                FROM flyway_schema_history
                WHERE success = true
                """,
                Integer.class
        );
        Integer publicIndex = jdbcTemplate.queryForObject(
                """
                SELECT count(*)
                FROM pg_indexes
                WHERE schemaname = 'public'
                  AND indexname = 'idx_inspection_public_history'
                """,
                Integer.class
        );
        Integer officialCriteria = jdbcTemplate.queryForObject(
                """
                SELECT count(*)
                FROM inspection_criterion
                WHERE category_id IS NULL
                  AND active = true
                """,
                Integer.class
        );

        assertThat(migrations).isEqualTo(5);
        assertThat(publicIndex).isEqualTo(1);
        assertThat(officialCriteria).isEqualTo(20);
    }

    @Test
    void shouldExecuteDashboardAggregateQueriesOnPostgreSql() {
        CompletedInspectionFixture fixture = saveCompletedInspection();
        userRepository.saveAndFlush(new User(
                "Vatandaş",
                "Kullanıcı",
                "citizen@example.com",
                "$2a$10$integrationTestHash",
                Role.CITIZEN
        ));

        AdminDashboardResponse dashboard =
                dashboardService.getDashboard();

        assertThat(dashboard.users().total()).isEqualTo(2);
        assertThat(dashboard.users().officers()).isEqualTo(1);
        assertThat(dashboard.users().citizens()).isEqualTo(1);
        assertThat(dashboard.businesses().totalBusinesses()).isEqualTo(1);
        assertThat(dashboard.businesses().totalCategories()).isEqualTo(1);
        assertThat(dashboard.inspections().total()).isEqualTo(1);
        assertThat(dashboard.inspections().completed()).isEqualTo(1);
        assertThat(dashboard.inspections().averageCompletedScore())
                .isEqualByComparingTo("8.00");
        assertThat(fixture.inspection().getId()).isNotNull();
    }

    @Test
    void shouldFetchLatestCompletedInspectionAggregate() {
        CompletedInspectionFixture fixture = saveCompletedInspection();

        Inspection latest = inspectionRepository
                .findFirstByBusinessIdAndStatusAndScoringStatusOrderByCompletedAtDescIdDesc(
                        fixture.business().getId(),
                        InspectionStatus.COMPLETED,
                        ScoringStatus.COMPLETED
                )
                .orElseThrow();

        assertThat(latest.getTotalScore()).isEqualByComparingTo("8.00");
        assertThat(latest.getBusiness().getName()).isEqualTo("Mavi Kafe");
        assertThat(latest.getResults()).singleElement().satisfies(result -> {
            assertThat(result.getCriterion().getName()).isEqualTo("Hijyen");
            assertThat(result.getPublicNote()).isEqualTo("Temiz bulundu");
        });
    }

    @Test
    void shouldFilterInactiveCategoriesWithoutNameOnPostgreSql() {
        BusinessCategory inactive = new BusinessCategory(
                "Pasif Kategori",
                "Filtre testi"
        );
        inactive.deactivate();
        categoryRepository.saveAndFlush(inactive);
        categoryRepository.saveAndFlush(new BusinessCategory(
                "Aktif Kategori",
                "Filtre testi"
        ));

        var result = categoryRepository.search(
                "",
                false,
                PageRequest.of(0, 10, Sort.by("name"))
        );

        assertThat(result.getContent())
                .extracting(BusinessCategory::getName)
                .containsExactly("Pasif Kategori");
    }

    private CompletedInspectionFixture saveCompletedInspection() {
        User officer = userRepository.saveAndFlush(new User(
                "Ayşe",
                "Yılmaz",
                "officer@example.com",
                "$2a$10$integrationTestHash",
                Role.OFFICER
        ));
        BusinessCategory category = categoryRepository.saveAndFlush(
                new BusinessCategory("Kafe", "Yeme içme işletmesi")
        );
        Business business = businessRepository.saveAndFlush(new Business(
                "Mavi Kafe",
                "Test işletmesi",
                category,
                "Atatürk Caddesi 10",
                "Kadıköy",
                "İstanbul",
                null,
                null,
                null
        ));
        InspectionCriterion criterion = criterionRepository.saveAndFlush(
                new InspectionCriterion(
                        "Hijyen",
                        "Genel hijyen kontrolü",
                        category,
                        new BigDecimal("2.00"),
                        1
                )
        );
        Inspection inspection = new Inspection(
                business,
                officer,
                Instant.now()
        );
        inspection.addResult(
                criterion,
                ResultStatus.COMPLIANT,
                "Zabıta özel notu",
                "Temiz bulundu",
                true
        );
        inspectionRepository.saveAndFlush(inspection);
        inspection.submit(Instant.now());
        inspection.requestScoring();
        inspection.completeScoring(
                new BigDecimal("8.00"),
                "Denetim özeti",
                Instant.now()
        );
        inspectionRepository.saveAndFlush(inspection);
        return new CompletedInspectionFixture(business, inspection);
    }

    private record CompletedInspectionFixture(
            Business business,
            Inspection inspection) {
    }
}
