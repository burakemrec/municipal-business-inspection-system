package com.municipality.inspection.inspection.service;

import com.municipality.inspection.business.entity.Business;
import com.municipality.inspection.category.entity.BusinessCategory;
import com.municipality.inspection.criterion.entity.InspectionCriterion;
import com.municipality.inspection.inspection.dto.InspectionResponse;
import com.municipality.inspection.inspection.dto.SubmitInspectionRequest;
import com.municipality.inspection.inspection.entity.Inspection;
import com.municipality.inspection.inspection.entity.InspectionStatus;
import com.municipality.inspection.inspection.entity.ResultStatus;
import com.municipality.inspection.inspection.entity.ScoringStatus;
import com.municipality.inspection.inspection.exception.EmptyInspectionResultsException;
import com.municipality.inspection.inspection.exception.InspectionAccessDeniedException;
import com.municipality.inspection.inspection.exception.InspectionNotDraftException;
import com.municipality.inspection.inspection.exception.InspectionVersionConflictException;
import com.municipality.inspection.inspection.repository.InspectionRepository;
import com.municipality.inspection.user.entity.Role;
import com.municipality.inspection.user.entity.User;
import com.municipality.inspection.user.repository.UserRepository;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InspectionSubmissionServiceTests {

    @Test
    void shouldSubmitOwnedDraftAndQueueScoring() {
        Fixture fixture = fixture(true);
        InspectionSubmissionService service = service(
                inspectionRepository(fixture.inspection()),
                userRepository(fixture.officer())
        );

        InspectionResponse response = service.submit(
                fixture.officer().getEmail(),
                fixture.inspection().getId(),
                new SubmitInspectionRequest(0L)
        );

        assertThat(response.status())
                .isEqualTo(InspectionStatus.SCORING_PENDING);
        assertThat(response.scoringStatus()).isEqualTo(ScoringStatus.PENDING);
        assertThat(response.submittedAt()).isNotNull();
        assertThat(fixture.inspection().getSubmittedAt()).isNotNull();
    }

    @Test
    void shouldRejectEmptyDraft() {
        Fixture fixture = fixture(false);
        InspectionSubmissionService service = service(
                lookupOnlyRepository(fixture.inspection()),
                userRepository(fixture.officer())
        );

        assertThatThrownBy(() -> service.submit(
                fixture.officer().getEmail(),
                fixture.inspection().getId(),
                new SubmitInspectionRequest(0L)
        )).isInstanceOf(EmptyInspectionResultsException.class);
    }

    @Test
    void shouldRejectAnotherOfficersDraft() {
        Fixture fixture = fixture(true);
        InspectionSubmissionService service = service(
                lookupOnlyRepository(fixture.inspection()),
                userRepository(fixture.officer())
        );

        assertThatThrownBy(() -> service.submit(
                "other@example.com",
                fixture.inspection().getId(),
                new SubmitInspectionRequest(0L)
        )).isInstanceOf(InspectionAccessDeniedException.class);
    }

    @Test
    void shouldRejectStaleVersion() {
        Fixture fixture = fixture(true);
        setField(fixture.inspection(), "version", 2L);
        InspectionSubmissionService service = service(
                lookupOnlyRepository(fixture.inspection()),
                userRepository(fixture.officer())
        );

        assertThatThrownBy(() -> service.submit(
                fixture.officer().getEmail(),
                fixture.inspection().getId(),
                new SubmitInspectionRequest(1L)
        )).isInstanceOf(InspectionVersionConflictException.class);
    }

    @Test
    void shouldRejectAlreadySubmittedInspection() {
        Fixture fixture = fixture(true);
        fixture.inspection().submit(Instant.now());
        InspectionSubmissionService service = service(
                lookupOnlyRepository(fixture.inspection()),
                userRepository(fixture.officer())
        );

        assertThatThrownBy(() -> service.submit(
                fixture.officer().getEmail(),
                fixture.inspection().getId(),
                new SubmitInspectionRequest(0L)
        )).isInstanceOf(InspectionNotDraftException.class);
    }

    @Test
    void shouldRejectInactiveOfficer() {
        Fixture fixture = fixture(true);
        setField(fixture.officer(), "active", false);
        InspectionSubmissionService service = service(
                repository(InspectionRepository.class, this::unsupported),
                userRepository(fixture.officer())
        );

        assertThatThrownBy(() -> service.submit(
                fixture.officer().getEmail(),
                fixture.inspection().getId(),
                new SubmitInspectionRequest(0L)
        )).isInstanceOf(InspectionAccessDeniedException.class);
    }

    private InspectionSubmissionService service(
            InspectionRepository inspectionRepository,
            UserRepository userRepository) {
        return new InspectionSubmissionService(
                inspectionRepository,
                userRepository
        );
    }

    private InspectionRepository inspectionRepository(Inspection inspection) {
        return repository(InspectionRepository.class, (method, arguments) ->
                switch (method.getName()) {
                    case "findAggregateById" -> Optional.of(inspection);
                    case "saveAndFlush" -> arguments[0];
                    default -> unsupported(method);
                });
    }

    private InspectionRepository lookupOnlyRepository(Inspection inspection) {
        return repository(InspectionRepository.class, (method, arguments) ->
                method.getName().equals("findAggregateById")
                        ? Optional.of(inspection)
                        : unsupported(method));
    }

    private UserRepository userRepository(User officer) {
        return repository(UserRepository.class, (method, arguments) ->
                method.getName().equals("findByEmailIgnoreCase")
                        ? Optional.of(officer)
                        : unsupported(method));
    }

    private Fixture fixture(boolean withResult) {
        BusinessCategory category = new BusinessCategory("Kafe", null);
        setField(category, "id", 10L);
        Business business = new Business(
                "Mavi Kafe",
                null,
                category,
                "Atatürk Caddesi 10",
                "Kadıköy",
                "İstanbul",
                null,
                null,
                null
        );
        setField(business, "id", 20L);
        User officer = new User(
                "Ayşe",
                "Yılmaz",
                "officer@example.com",
                "$2a$10$testHash",
                Role.OFFICER
        );
        setField(officer, "id", 30L);
        Inspection inspection = new Inspection(
                business,
                officer,
                Instant.parse("2026-07-29T09:00:00Z")
        );
        setField(inspection, "id", 40L);
        if (withResult) {
            InspectionCriterion criterion = new InspectionCriterion(
                    "Genel hijyen",
                    null,
                    null,
                    BigDecimal.ONE,
                    1
            );
            setField(criterion, "id", 50L);
            inspection.addResult(
                    criterion,
                    ResultStatus.COMPLIANT,
                    "Kontrol edildi",
                    "Uygun bulundu",
                    true
            );
        }
        return new Fixture(inspection, officer);
    }

    private <T> T repository(Class<T> type, RepositoryAnswer answer) {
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

    private static void setField(Object target, String name, Object value) {
        try {
            Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }

    private Object unsupported(Method method, Object[] arguments) {
        return unsupported(method);
    }

    private static Object unsupported(Method method) {
        throw new UnsupportedOperationException(method.getName());
    }

    @FunctionalInterface
    private interface RepositoryAnswer {
        Object answer(Method method, Object[] arguments);
    }

    private record Fixture(Inspection inspection, User officer) {
    }
}
