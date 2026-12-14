package com.municipality.inspection.inspection.entity;

import com.municipality.inspection.business.entity.Business;
import com.municipality.inspection.category.entity.BusinessCategory;
import com.municipality.inspection.criterion.entity.InspectionCriterion;
import com.municipality.inspection.user.entity.Role;
import com.municipality.inspection.user.entity.User;
import jakarta.persistence.CascadeType;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InspectionResultTests {

    @Test
    void shouldAddNormalizedResultToInspection() {
        Inspection inspection = inspection();
        InspectionCriterion criterion = criterion("Hijyen");

        InspectionResult result = inspection.addResult(
                criterion,
                ResultStatus.NON_COMPLIANT,
                "  Zemin temiz değil  ",
                "  Temizlik iyileştirilmelidir  ",
                true
        );

        assertThat(inspection.getResults()).containsExactly(result);
        assertThat(result.getInspection()).isSameAs(inspection);
        assertThat(result.getCriterion()).isSameAs(criterion);
        assertThat(result.getResultStatus())
                .isEqualTo(ResultStatus.NON_COMPLIANT);
        assertThat(result.getOfficerNote()).isEqualTo("Zemin temiz değil");
        assertThat(result.getPublicNote())
                .isEqualTo("Temizlik iyileştirilmelidir");
        assertThat(result.isPublicVisible()).isTrue();
    }

    @Test
    void shouldRequirePublicNoteWhenVisible() {
        assertThatThrownBy(() -> inspection().addResult(
                criterion("Hijyen"),
                ResultStatus.COMPLIANT,
                null,
                " ",
                true
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("public note");
    }

    @Test
    void shouldRejectSameCriterionTwice() {
        Inspection inspection = inspection();
        InspectionCriterion criterion = criterion("Hijyen");
        inspection.addResult(
                criterion,
                ResultStatus.COMPLIANT,
                null,
                null,
                false
        );

        assertThatThrownBy(() -> inspection.addResult(
                criterion,
                ResultStatus.NON_COMPLIANT,
                null,
                null,
                false
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void shouldRemoveOwnedResultAndExposeUnmodifiableCollection() {
        Inspection inspection = inspection();
        InspectionResult result = inspection.addResult(
                criterion("Hijyen"),
                ResultStatus.NOT_APPLICABLE,
                null,
                null,
                false
        );

        assertThatThrownBy(() -> inspection.getResults().clear())
                .isInstanceOf(UnsupportedOperationException.class);

        inspection.removeResult(result);

        assertThat(inspection.getResults()).isEmpty();
        assertThat(result.getInspection()).isNull();
    }

    @Test
    void shouldMapOwnershipAndLazyRelationships() throws NoSuchFieldException {
        Field resultsField = Inspection.class.getDeclaredField("results");
        OneToMany oneToMany = resultsField.getAnnotation(OneToMany.class);
        Field inspectionField =
                InspectionResult.class.getDeclaredField("inspection");
        Field criterionField =
                InspectionResult.class.getDeclaredField("criterion");

        assertThat(oneToMany.cascade()).contains(CascadeType.ALL);
        assertThat(oneToMany.orphanRemoval()).isTrue();
        assertThat(inspectionField.getAnnotation(ManyToOne.class).fetch())
                .isEqualTo(FetchType.LAZY);
        assertThat(criterionField.getAnnotation(ManyToOne.class).fetch())
                .isEqualTo(FetchType.LAZY);
    }

    @Test
    void shouldSnapshotCriterionWeight() {
        InspectionCriterion criterion = criterion("Hijyen");
        InspectionResult result = inspection().addResult(
                criterion,
                ResultStatus.COMPLIANT,
                null,
                null,
                false
        );

        criterion.update(
                criterion.getName(),
                criterion.getDescription(),
                criterion.getCategory(),
                new BigDecimal("9.00"),
                criterion.getDisplayOrder(),
                true
        );

        assertThat(result.getCriterionWeight())
                .isEqualByComparingTo("1.00");
        assertThat(criterion.getWeight()).isEqualByComparingTo("9.00");
    }

    private Inspection inspection() {
        return new Inspection(
                business(),
                new User(
                        "Ayşe",
                        "Yılmaz",
                        "officer@example.com",
                        "$2a$10$testHash",
                        Role.OFFICER
                ),
                Instant.now()
        );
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

    private InspectionCriterion criterion(String name) {
        return new InspectionCriterion(
                name,
                null,
                null,
                BigDecimal.ONE,
                0
        );
    }
}
