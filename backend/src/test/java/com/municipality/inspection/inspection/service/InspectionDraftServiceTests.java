package com.municipality.inspection.inspection.service;

import com.municipality.inspection.business.entity.Business;
import com.municipality.inspection.business.repository.BusinessRepository;
import com.municipality.inspection.category.entity.BusinessCategory;
import com.municipality.inspection.criterion.entity.InspectionCriterion;
import com.municipality.inspection.criterion.repository.InspectionCriterionRepository;
import com.municipality.inspection.inspection.dto.CreateInspectionDraftRequest;
import com.municipality.inspection.inspection.dto.InspectionDraftResponse;
import com.municipality.inspection.inspection.dto.InspectionResultRequest;
import com.municipality.inspection.inspection.dto.UpdateInspectionDraftRequest;
import com.municipality.inspection.inspection.entity.Inspection;
import com.municipality.inspection.inspection.entity.ResultStatus;
import com.municipality.inspection.inspection.exception.DuplicateInspectionResultException;
import com.municipality.inspection.inspection.exception.InspectionAccessDeniedException;
import com.municipality.inspection.inspection.exception.InspectionVersionConflictException;
import com.municipality.inspection.inspection.exception.InvalidInspectionCriterionException;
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
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InspectionDraftServiceTests {

    @Test
    void shouldCreateDraftForAuthenticatedOfficer() {
        Fixture fixture = fixture();
        InspectionDraftService service = service(
                repository(InspectionRepository.class, (method, arguments) ->
                        method.getName().equals("saveAndFlush")
                                ? arguments[0]
                                : unsupported(method)),
                repository(BusinessRepository.class, (method, arguments) ->
                        method.getName().equals("findPublicById")
                                ? Optional.of(fixture.business())
                                : unsupported(method)),
                repository(InspectionCriterionRepository.class, (method, arguments) ->
                        method.getName().equals("findAllById")
                                ? List.of(fixture.globalCriterion())
                                : unsupported(method)),
                officerRepository(fixture.officer())
        );

        InspectionDraftResponse response = service.create(
                fixture.officer().getEmail(),
                createRequest(List.of(resultRequest(fixture.globalCriterion().getId())))
        );

        assertThat(response.status().name()).isEqualTo("DRAFT");
        assertThat(response.businessName()).isEqualTo("Mavi Kafe");
        assertThat(response.officerEmail()).isEqualTo("officer@example.com");
        assertThat(response.results()).hasSize(1);
        assertThat(response.results().getFirst().criterionName())
                .isEqualTo("Genel hijyen");
    }

    @Test
    void shouldListGlobalAndCategoryCriteriaForActiveBusiness() {
        Fixture fixture = fixture();
        InspectionCriterion categoryCriterion = new InspectionCriterion(
                "Kafe mutfak düzeni",
                "Hazırlık alanı temiz olmalıdır",
                fixture.business().getCategory(),
                BigDecimal.TWO,
                2
        );
        setField(categoryCriterion, "id", 42L);
        InspectionDraftService service = service(
                repository(InspectionRepository.class, this::unsupported),
                repository(BusinessRepository.class, (method, arguments) ->
                        method.getName().equals("findPublicById")
                                ? Optional.of(fixture.business())
                                : unsupported(method)),
                repository(InspectionCriterionRepository.class, (method, arguments) ->
                        method.getName().equals("findAvailableForCategory")
                                ? List.of(fixture.globalCriterion(), categoryCriterion)
                                : unsupported(method)),
                officerRepository(fixture.officer())
        );

        var response = service.availableCriteria(
                fixture.officer().getEmail(),
                fixture.business().getId()
        );

        assertThat(response).hasSize(2);
        assertThat(response.getFirst().global()).isTrue();
        assertThat(response.get(1).name()).isEqualTo("Kafe mutfak düzeni");
        assertThat(response.get(1).global()).isFalse();
    }

    @Test
    void shouldRejectDuplicateCriterionBeforeDatabaseLookup() {
        Fixture fixture = fixture();
        InspectionDraftService service = service(
                repository(InspectionRepository.class, this::unsupported),
                repository(BusinessRepository.class, (method, arguments) ->
                        Optional.of(fixture.business())),
                repository(InspectionCriterionRepository.class, this::unsupported),
                officerRepository(fixture.officer())
        );
        InspectionResultRequest result = resultRequest(
                fixture.globalCriterion().getId()
        );

        assertThatThrownBy(() -> service.create(
                fixture.officer().getEmail(),
                createRequest(List.of(result, result))
        )).isInstanceOf(DuplicateInspectionResultException.class);
    }

    @Test
    void shouldRejectCriterionFromAnotherCategory() {
        Fixture fixture = fixture();
        InspectionDraftService service = service(
                repository(InspectionRepository.class, this::unsupported),
                repository(BusinessRepository.class, (method, arguments) ->
                        Optional.of(fixture.business())),
                repository(InspectionCriterionRepository.class, (method, arguments) ->
                        List.of(fixture.otherCategoryCriterion())),
                officerRepository(fixture.officer())
        );

        assertThatThrownBy(() -> service.create(
                fixture.officer().getEmail(),
                createRequest(List.of(resultRequest(
                        fixture.otherCategoryCriterion().getId()
                )))
        )).isInstanceOf(InvalidInspectionCriterionException.class)
                .hasMessageContaining("kategorisine uygun değil");
    }

    @Test
    void shouldRejectAccessToAnotherOfficersDraft() {
        Fixture fixture = fixture();
        Inspection inspection = inspection(fixture);
        InspectionDraftService service = service(
                inspectionLookupRepository(inspection),
                repository(BusinessRepository.class, this::unsupported),
                repository(InspectionCriterionRepository.class, this::unsupported),
                repository(UserRepository.class, this::unsupported)
        );

        assertThatThrownBy(() -> service.getOwn("other@example.com", 50L))
                .isInstanceOf(InspectionAccessDeniedException.class);
    }

    @Test
    void shouldRejectStaleVersionBeforeChangingDraft() {
        Fixture fixture = fixture();
        Inspection inspection = inspection(fixture);
        setField(inspection, "version", 3L);
        InspectionDraftService service = service(
                inspectionLookupRepository(inspection),
                repository(BusinessRepository.class, this::unsupported),
                repository(InspectionCriterionRepository.class, this::unsupported),
                repository(UserRepository.class, this::unsupported)
        );

        assertThatThrownBy(() -> service.update(
                fixture.officer().getEmail(),
                50L,
                new UpdateInspectionDraftRequest(
                        Instant.now(),
                        2L,
                        List.of()
                )
        )).isInstanceOf(InspectionVersionConflictException.class);
    }

    @Test
    void shouldUpdateExistingResultWithoutCreatingDuplicate() {
        Fixture fixture = fixture();
        Inspection inspection = inspection(fixture);
        inspection.addResult(
                fixture.globalCriterion(),
                ResultStatus.COMPLIANT,
                "İlk not",
                "İlk public not",
                true
        );
        InspectionDraftService service = service(
                repository(InspectionRepository.class, (method, arguments) ->
                        switch (method.getName()) {
                            case "findAggregateById" -> Optional.of(inspection);
                            case "saveAndFlush" -> arguments[0];
                            default -> unsupported(method);
                        }),
                repository(BusinessRepository.class, this::unsupported),
                repository(InspectionCriterionRepository.class, (method, arguments) ->
                        method.getName().equals("findAllById")
                                ? List.of(fixture.globalCriterion())
                                : unsupported(method)),
                repository(UserRepository.class, this::unsupported)
        );

        InspectionDraftResponse response = service.update(
                fixture.officer().getEmail(),
                50L,
                new UpdateInspectionDraftRequest(
                        Instant.parse("2026-07-29T10:00:00Z"),
                        0L,
                        List.of(new InspectionResultRequest(
                                fixture.globalCriterion().getId(),
                                ResultStatus.NON_COMPLIANT,
                                "Yeni not",
                                "Yeni public not",
                                true
                        ))
                )
        );

        assertThat(response.results()).hasSize(1);
        assertThat(response.results().getFirst().resultStatus())
                .isEqualTo(ResultStatus.NON_COMPLIANT);
        assertThat(inspection.getResults()).hasSize(1);
    }

    private InspectionDraftService service(
            InspectionRepository inspectionRepository,
            BusinessRepository businessRepository,
            InspectionCriterionRepository criterionRepository,
            UserRepository userRepository) {
        return new InspectionDraftService(
                inspectionRepository,
                businessRepository,
                criterionRepository,
                userRepository
        );
    }

    private InspectionRepository inspectionLookupRepository(Inspection inspection) {
        return repository(InspectionRepository.class, (method, arguments) ->
                method.getName().equals("findAggregateById")
                        ? Optional.of(inspection)
                        : unsupported(method));
    }

    private UserRepository officerRepository(User officer) {
        return repository(UserRepository.class, (method, arguments) ->
                method.getName().equals("findByEmailIgnoreCase")
                        ? Optional.of(officer)
                        : unsupported(method));
    }

    private CreateInspectionDraftRequest createRequest(
            List<InspectionResultRequest> results) {
        return new CreateInspectionDraftRequest(
                20L,
                Instant.parse("2026-07-29T08:00:00Z"),
                results
        );
    }

    private InspectionResultRequest resultRequest(Long criterionId) {
        return new InspectionResultRequest(
                criterionId,
                ResultStatus.COMPLIANT,
                "Kontrol edildi",
                "Uygun bulundu",
                true
        );
    }

    private Inspection inspection(Fixture fixture) {
        Inspection inspection = new Inspection(
                fixture.business(),
                fixture.officer(),
                Instant.now()
        );
        setField(inspection, "id", 50L);
        return inspection;
    }

    private Fixture fixture() {
        BusinessCategory cafe = new BusinessCategory("Kafe", null);
        BusinessCategory market = new BusinessCategory("Market", null);
        setField(cafe, "id", 10L);
        setField(market, "id", 11L);

        Business business = new Business(
                "Mavi Kafe",
                null,
                cafe,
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

        InspectionCriterion global = new InspectionCriterion(
                "Genel hijyen",
                null,
                null,
                BigDecimal.ONE,
                1
        );
        setField(global, "id", 40L);

        InspectionCriterion other = new InspectionCriterion(
                "Market raf düzeni",
                null,
                market,
                BigDecimal.ONE,
                1
        );
        setField(other, "id", 41L);
        return new Fixture(business, officer, global, other);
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

    private record Fixture(
            Business business,
            User officer,
            InspectionCriterion globalCriterion,
            InspectionCriterion otherCategoryCriterion) {
    }
}
