package com.municipality.inspection.common.bootstrap;

import com.municipality.inspection.business.entity.Business;
import com.municipality.inspection.business.repository.BusinessRepository;
import com.municipality.inspection.category.entity.BusinessCategory;
import com.municipality.inspection.category.repository.BusinessCategoryRepository;
import com.municipality.inspection.criterion.entity.InspectionCriterion;
import com.municipality.inspection.criterion.repository.InspectionCriterionRepository;
import com.municipality.inspection.inspection.entity.Inspection;
import com.municipality.inspection.inspection.entity.InspectionStatus;
import com.municipality.inspection.inspection.repository.InspectionRepository;
import com.municipality.inspection.user.entity.Role;
import com.municipality.inspection.user.entity.User;
import com.municipality.inspection.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DevelopmentDemoDataBootstrapTests {

    @Mock
    private BusinessCategoryRepository categoryRepository;

    @Mock
    private InspectionCriterionRepository criterionRepository;

    @Mock
    private BusinessRepository businessRepository;

    @Mock
    private InspectionRepository inspectionRepository;

    @Mock
    private UserRepository userRepository;

    @Test
    void shouldDoNothingWhenDemoDataIsDisabled() {
        bootstrap(false).run(arguments());

        verifyNoInteractions(
                categoryRepository,
                criterionRepository,
                businessRepository,
                inspectionRepository,
                userRepository
        );
    }

    @Test
    void shouldCreateCompletedDemoInspectionsWhenEnabled() {
        User officer = new User(
                "Yerel",
                "Zabıta",
                "officer@belediye.local",
                "$2a$10$testHash",
                Role.OFFICER
        );
        when(userRepository.findByEmailIgnoreCase("officer@belediye.local"))
                .thenReturn(Optional.of(officer));
        when(categoryRepository.findByNameIgnoreCase(anyString()))
                .thenReturn(Optional.empty());
        mockOfficialCriteria();
        when(businessRepository
                .findByNameIgnoreCaseAndAddressIgnoreCaseAndDistrictIgnoreCaseAndCityIgnoreCase(
                        anyString(),
                        anyString(),
                        anyString(),
                        anyString()
                )).thenReturn(Optional.empty());
        when(inspectionRepository.existsByBusinessIdAndStatus(
                anyLong(),
                any(InspectionStatus.class)
        )).thenReturn(false);

        assignIdsOnSave(categoryRepository, BusinessCategory.class);
        assignIdsOnSave(businessRepository, Business.class);
        when(inspectionRepository.saveAndFlush(any(Inspection.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        bootstrap(true).run(arguments());

        verify(categoryRepository, org.mockito.Mockito.times(3))
                .saveAndFlush(any(BusinessCategory.class));
        verify(criterionRepository, never())
                .saveAndFlush(any(InspectionCriterion.class));
        verify(businessRepository, org.mockito.Mockito.times(4))
                .saveAndFlush(any(Business.class));
        verify(inspectionRepository, org.mockito.Mockito.times(4))
                .saveAndFlush(any(Inspection.class));

        ArgumentCaptor<Inspection> captor =
                ArgumentCaptor.forClass(Inspection.class);
        verify(inspectionRepository, org.mockito.Mockito.times(4))
                .save(captor.capture());
        assertThat(captor.getAllValues())
                .allSatisfy(inspection -> {
                    assertThat(inspection.getStatus())
                            .isEqualTo(InspectionStatus.COMPLETED);
                    assertThat(inspection.getTotalScore()).isNotNull();
                    assertThat(inspection.getResults()).isNotEmpty();
                });
    }

    @Test
    void shouldNotCreateInspectionWhenBusinessAlreadyHasCompletedResult() {
        User officer = new User(
                "Yerel",
                "Zabıta",
                "officer@belediye.local",
                "$2a$10$testHash",
                Role.OFFICER
        );
        when(userRepository.findByEmailIgnoreCase("officer@belediye.local"))
                .thenReturn(Optional.of(officer));
        when(categoryRepository.findByNameIgnoreCase(anyString()))
                .thenReturn(Optional.empty());
        mockOfficialCriteria();
        when(businessRepository
                .findByNameIgnoreCaseAndAddressIgnoreCaseAndDistrictIgnoreCaseAndCityIgnoreCase(
                        anyString(),
                        anyString(),
                        anyString(),
                        anyString()
                )).thenReturn(Optional.empty());
        when(inspectionRepository.existsByBusinessIdAndStatus(
                anyLong(),
                any(InspectionStatus.class)
        )).thenReturn(true);

        assignIdsOnSave(categoryRepository, BusinessCategory.class);
        assignIdsOnSave(businessRepository, Business.class);

        bootstrap(true).run(arguments());

        verify(inspectionRepository, never())
                .saveAndFlush(any(Inspection.class));
        verify(inspectionRepository, never()).save(any(Inspection.class));
    }

    private <T> void assignIdsOnSave(
            org.springframework.data.jpa.repository.JpaRepository<T, Long> repository,
            Class<T> type) {
        AtomicLong sequence = new AtomicLong(1);
        when(repository.saveAndFlush(any(type))).thenAnswer(invocation -> {
            T entity = invocation.getArgument(0);
            ReflectionTestUtils.setField(
                    entity,
                    "id",
                    sequence.getAndIncrement()
            );
            return entity;
        });
    }

    private void mockOfficialCriteria() {
        AtomicLong sequence = new AtomicLong(1);
        when(criterionRepository.findByNameIgnoreCaseAndCategoryIsNull(
                anyString()
        )).thenAnswer(invocation -> {
            InspectionCriterion criterion = new InspectionCriterion(
                    invocation.getArgument(0),
                    "Resmî gıda işletmesi denetim kriteri",
                    null,
                    BigDecimal.ONE,
                    Math.toIntExact(sequence.get())
            );
            ReflectionTestUtils.setField(
                    criterion,
                    "id",
                    sequence.getAndIncrement()
            );
            return Optional.of(criterion);
        });
    }

    private DevelopmentDemoDataBootstrap bootstrap(boolean enabled) {
        return new DevelopmentDemoDataBootstrap(
                categoryRepository,
                criterionRepository,
                businessRepository,
                inspectionRepository,
                userRepository,
                enabled,
                "officer@belediye.local"
        );
    }

    private DefaultApplicationArguments arguments() {
        return new DefaultApplicationArguments(new String[0]);
    }
}
