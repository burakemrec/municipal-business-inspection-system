package com.municipality.inspection.inspection.entity;

import com.municipality.inspection.business.entity.Business;
import com.municipality.inspection.category.entity.BusinessCategory;
import com.municipality.inspection.criterion.entity.InspectionCriterion;
import com.municipality.inspection.user.entity.Role;
import com.municipality.inspection.user.entity.User;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Version;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InspectionTests {

    @Test
    void shouldStartAsUnscoredDraft() {
        Instant inspectionDate = Instant.parse("2026-07-29T06:00:00Z");

        Inspection inspection = new Inspection(
                business(),
                user(Role.OFFICER),
                inspectionDate
        );

        assertThat(inspection.getStatus())
                .isEqualTo(InspectionStatus.DRAFT);
        assertThat(inspection.getScoringStatus())
                .isEqualTo(ScoringStatus.NOT_REQUESTED);
        assertThat(inspection.getInspectionDate())
                .isEqualTo(inspectionDate);
        assertThat(inspection.getTotalScore()).isNull();
        assertThat(inspection.getAiSummary()).isNull();
        assertThat(inspection.getSubmittedAt()).isNull();
        assertThat(inspection.getCompletedAt()).isNull();
        assertThat(inspection.getVersion()).isZero();
    }

    @Test
    void shouldRejectNonOfficerUser() {
        assertThatThrownBy(() -> new Inspection(
                business(),
                user(Role.CITIZEN),
                Instant.now()
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("OFFICER");

        assertThatThrownBy(() -> new Inspection(
                business(),
                user(Role.ADMIN),
                Instant.now()
        )).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldMaintainAuditTimestamps() {
        Inspection inspection = new Inspection(
                business(),
                user(Role.OFFICER),
                Instant.now()
        );

        inspection.onCreate();
        Instant createdAt = inspection.getCreatedAt();
        inspection.onUpdate();

        assertThat(createdAt).isNotNull();
        assertThat(inspection.getUpdatedAt())
                .isNotNull()
                .isAfterOrEqualTo(createdAt);
    }

    @Test
    void shouldMapRelationshipsAsLazyAndVersionFieldForOptimisticLocking()
            throws NoSuchFieldException {
        Field businessField = Inspection.class.getDeclaredField("business");
        Field officerField = Inspection.class.getDeclaredField("officer");
        Field versionField = Inspection.class.getDeclaredField("version");

        assertThat(businessField.getAnnotation(ManyToOne.class).fetch())
                .isEqualTo(FetchType.LAZY);
        assertThat(officerField.getAnnotation(ManyToOne.class).fetch())
                .isEqualTo(FetchType.LAZY);
        assertThat(versionField.isAnnotationPresent(Version.class)).isTrue();
    }

    @Test
    void shouldSubmitDraftAndRequestScoring() {
        Inspection inspection = new Inspection(
                business(),
                user(Role.OFFICER),
                Instant.now()
        );
        inspection.addResult(
                new InspectionCriterion(
                        "Genel hijyen",
                        null,
                        null,
                        BigDecimal.ONE,
                        1
                ),
                ResultStatus.COMPLIANT,
                null,
                "Uygun bulundu",
                true
        );
        Instant submittedAt = Instant.parse("2026-07-29T12:00:00Z");

        inspection.submit(submittedAt);

        assertThat(inspection.getStatus()).isEqualTo(InspectionStatus.SUBMITTED);
        assertThat(inspection.getSubmittedAt()).isEqualTo(submittedAt);

        inspection.requestScoring();

        assertThat(inspection.getStatus())
                .isEqualTo(InspectionStatus.SCORING_PENDING);
        assertThat(inspection.getScoringStatus())
                .isEqualTo(ScoringStatus.PENDING);
    }

    @Test
    void shouldRejectSubmittingEmptyDraft() {
        Inspection inspection = new Inspection(
                business(),
                user(Role.OFFICER),
                Instant.now()
        );

        assertThatThrownBy(() -> inspection.submit(Instant.now()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("at least one result");
    }

    @Test
    void shouldRejectInvalidSubmissionTransitions() {
        Inspection inspection = new Inspection(
                business(),
                user(Role.OFFICER),
                Instant.now()
        );

        assertThatThrownBy(inspection::requestScoring)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("submitted");
    }

    @Test
    void shouldCompletePendingScoring() {
        Inspection inspection = inspectionPendingScoring();
        Instant completedAt = Instant.parse("2026-07-29T13:00:00Z");

        inspection.completeScoring(new BigDecimal("7.50"), completedAt);

        assertThat(inspection.getStatus())
                .isEqualTo(InspectionStatus.COMPLETED);
        assertThat(inspection.getScoringStatus())
                .isEqualTo(ScoringStatus.COMPLETED);
        assertThat(inspection.getTotalScore())
                .isEqualByComparingTo("7.50");
        assertThat(inspection.getCompletedAt()).isEqualTo(completedAt);
    }

    @Test
    void shouldRejectInvalidScoreAndPrematureCompletion() {
        Inspection draft = new Inspection(
                business(),
                user(Role.OFFICER),
                Instant.now()
        );

        assertThatThrownBy(() -> draft.completeScoring(
                BigDecimal.TEN,
                Instant.now()
        )).isInstanceOf(IllegalStateException.class);

        Inspection pending = inspectionPendingScoring();
        assertThatThrownBy(() -> pending.completeScoring(
                new BigDecimal("10.01"),
                Instant.now()
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("between 0 and 10");
    }

    private Inspection inspectionPendingScoring() {
        Inspection inspection = new Inspection(
                business(),
                user(Role.OFFICER),
                Instant.now()
        );
        inspection.addResult(
                new InspectionCriterion(
                        "Genel hijyen",
                        null,
                        null,
                        BigDecimal.ONE,
                        1
                ),
                ResultStatus.COMPLIANT,
                null,
                null,
                false
        );
        inspection.submit(Instant.now());
        inspection.requestScoring();
        return inspection;
    }

    private Business business() {
        return new Business(
                "Mavi Kafe",
                null,
                new BusinessCategory("Kafe", null),
                "Atatürk Caddesi 10",
                "Kadıköy",
                "İstanbul",
                null,
                null,
                null
        );
    }

    private User user(Role role) {
        return new User(
                "Ayşe",
                "Yılmaz",
                role.name().toLowerCase() + "@example.com",
                "$2a$10$testHash",
                role
        );
    }
}
