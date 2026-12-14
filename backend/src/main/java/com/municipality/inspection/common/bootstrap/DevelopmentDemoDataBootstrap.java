package com.municipality.inspection.common.bootstrap;

import com.municipality.inspection.business.entity.Business;
import com.municipality.inspection.business.repository.BusinessRepository;
import com.municipality.inspection.category.entity.BusinessCategory;
import com.municipality.inspection.category.repository.BusinessCategoryRepository;
import com.municipality.inspection.criterion.entity.InspectionCriterion;
import com.municipality.inspection.criterion.repository.InspectionCriterionRepository;
import com.municipality.inspection.inspection.entity.Inspection;
import com.municipality.inspection.inspection.entity.InspectionStatus;
import com.municipality.inspection.inspection.entity.ResultStatus;
import com.municipality.inspection.inspection.repository.InspectionRepository;
import com.municipality.inspection.user.entity.Role;
import com.municipality.inspection.user.entity.User;
import com.municipality.inspection.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
@Profile("dev")
@Order(10)
public class DevelopmentDemoDataBootstrap implements ApplicationRunner {

    private final BusinessCategoryRepository categoryRepository;
    private final InspectionCriterionRepository criterionRepository;
    private final BusinessRepository businessRepository;
    private final InspectionRepository inspectionRepository;
    private final UserRepository userRepository;
    private final boolean enabled;
    private final String officerEmail;

    public DevelopmentDemoDataBootstrap(
            BusinessCategoryRepository categoryRepository,
            InspectionCriterionRepository criterionRepository,
            BusinessRepository businessRepository,
            InspectionRepository inspectionRepository,
            UserRepository userRepository,
            @Value("${app.demo-data.enabled:false}") boolean enabled,
            @Value("${app.bootstrap.officer-email:}") String officerEmail) {
        this.categoryRepository = categoryRepository;
        this.criterionRepository = criterionRepository;
        this.businessRepository = businessRepository;
        this.inspectionRepository = inspectionRepository;
        this.userRepository = userRepository;
        this.enabled = enabled;
        this.officerEmail = officerEmail;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        if (!enabled) {
            return;
        }

        User officer = userRepository.findByEmailIgnoreCase(officerEmail)
                .filter(user -> user.getRole() == Role.OFFICER)
                .orElseThrow(() -> new IllegalStateException(
                        "DEV_OFFICER_EMAIL must reference an OFFICER before demo data is created"
                ));

        BusinessCategory restaurant = category(
                "Restoran",
                "Yeme ve içme hizmeti sunan işletmeler"
        );
        BusinessCategory bakery = category(
                "Fırın",
                "Ekmek ve unlu mamul üretimi yapan işletmeler"
        );
        BusinessCategory market = category(
                "Market",
                "Perakende gıda ve temel ihtiyaç işletmeleri"
        );

        InspectionCriterion hygiene = globalCriterion(
                "İşyerinin detaylı genel temizliği ve tertip düzeni uygun mu?"
        );
        InspectionCriterion storage = globalCriterion(
                "Gıdalar uygun koşullarda muhafaza ediliyor mu?"
        );
        InspectionCriterion priceList = globalCriterion(
                "Fiyat tarifesi var mı?"
        );
        InspectionCriterion productionSeparation = globalCriterion(
                "Hazırlama, pişirme ve bulaşık yıkama bölümleri ayrı şekilde mi?"
        );
        InspectionCriterion expiryDates = globalCriterion(
                "Ürünlerin son kullanma tarihi satışa uygun mu?"
        );
        InspectionCriterion priceConsistency = globalCriterion(
                "Fiyat tarifesi ile kasa fiyatları uyumlu mu?"
        );

        Business kebabHouse = business(
                "Zeugma Kebap Evi",
                "Geleneksel Gaziantep mutfağı sunan örnek restoran.",
                restaurant,
                "Atatürk Bulvarı No: 42",
                "Şahinbey",
                "Gaziantep",
                "0342 000 00 01"
        );
        Business cafe = business(
                "Fıstık Dalı Kafe",
                "Kahve ve yöresel tatlı servisi sunan örnek işletme.",
                restaurant,
                "Gazi Muhtar Paşa Bulvarı No: 18",
                "Şehitkamil",
                "Gaziantep",
                "0342 000 00 02"
        );
        Business stoneBakery = business(
                "Tarihi Taş Fırını",
                "Mahalle ekmeği ve unlu mamul üreten örnek fırın.",
                bakery,
                "Karagöz Caddesi No: 7",
                "Şahinbey",
                "Gaziantep",
                "0342 000 00 03"
        );
        Business neighborhoodMarket = business(
                "Alleben Mahalle Marketi",
                "Gıda ve temel ihtiyaç ürünleri satan örnek market.",
                market,
                "Alleben Caddesi No: 25",
                "Şehitkamil",
                "Gaziantep",
                "0342 000 00 04"
        );

        completedInspection(
                kebabHouse,
                officer,
                Instant.now().minus(12, ChronoUnit.DAYS),
                new BigDecimal("6.67"),
                "İşletme genel olarak uygun bulundu. Gıda saklama düzeninin geliştirilmesi önerildi.",
                List.of(
                        result(hygiene, ResultStatus.COMPLIANT,
                                "Ortak alanlar temiz ve düzenliydi."),
                        result(storage, ResultStatus.NON_COMPLIANT,
                                "Soğuk dolap yerleşiminin düzenlenmesi istendi."),
                        result(priceList, ResultStatus.COMPLIANT,
                                "Güncel fiyat listesi girişte görünür durumdaydı.")
                )
        );
        completedInspection(
                cafe,
                officer,
                Instant.now().minus(7, ChronoUnit.DAYS),
                new BigDecimal("10.00"),
                "İncelenen bütün kriterler uygun bulundu.",
                List.of(
                        result(hygiene, ResultStatus.COMPLIANT,
                                "Salon ve servis alanları temizdi."),
                        result(storage, ResultStatus.COMPLIANT,
                                "Soğuk zincir ve kapalı saklama koşulları uygundu."),
                        result(priceList, ResultStatus.COMPLIANT,
                                "Fiyat listesi kolayca görülebiliyordu.")
                )
        );
        completedInspection(
                stoneBakery,
                officer,
                Instant.now().minus(18, ChronoUnit.DAYS),
                new BigDecimal("4.00"),
                "Üretim alanında iyileştirme gerekiyor; ürün gramajları uygun bulundu.",
                List.of(
                        result(productionSeparation, ResultStatus.NON_COMPLIANT,
                                "Hazırlama ve bulaşık alanlarının ayrılması istendi."),
                        result(expiryDates, ResultStatus.COMPLIANT,
                                "Kontrol edilen ürünlerin tarihleri uygundu.")
                )
        );
        completedInspection(
                neighborhoodMarket,
                officer,
                Instant.now().minus(4, ChronoUnit.DAYS),
                new BigDecimal("6.00"),
                "Raf kontrolleri uygun, etiket görünürlüğünde küçük eksikler bulundu.",
                List.of(
                        result(expiryDates, ResultStatus.COMPLIANT,
                                "Kontrol edilen raflarda tarihi geçmiş ürün bulunmadı."),
                        result(priceConsistency, ResultStatus.NON_COMPLIANT,
                                "Bazı ürünlerde tarife ve kasa fiyatı uyumu sağlanmalıdır.")
                )
        );
    }

    private BusinessCategory category(String name, String description) {
        return categoryRepository.findByNameIgnoreCase(name)
                .orElseGet(() -> categoryRepository.saveAndFlush(
                        new BusinessCategory(name, description)
                ));
    }

    private InspectionCriterion globalCriterion(String name) {
        return criterionRepository
                .findByNameIgnoreCaseAndCategoryIsNull(name)
                .orElseThrow(() -> new IllegalStateException(
                        "Flyway food inspection criterion is missing: " + name
                ));
    }

    private Business business(
            String name,
            String description,
            BusinessCategory category,
            String address,
            String district,
            String city,
            String phone) {
        return businessRepository
                .findByNameIgnoreCaseAndAddressIgnoreCaseAndDistrictIgnoreCaseAndCityIgnoreCase(
                        name,
                        address,
                        district,
                        city
                )
                .orElseGet(() -> businessRepository.saveAndFlush(
                        new Business(
                                name,
                                description,
                                category,
                                address,
                                district,
                                city,
                                null,
                                null,
                                phone
                        )
                ));
    }

    private void completedInspection(
            Business business,
            User officer,
            Instant inspectionDate,
            BigDecimal score,
            String summary,
            List<DemoResult> results) {
        if (inspectionRepository.existsByBusinessIdAndStatus(
                business.getId(),
                InspectionStatus.COMPLETED)) {
            return;
        }

        Inspection inspection = new Inspection(
                business,
                officer,
                inspectionDate
        );
        results.forEach(result -> inspection.addResult(
                result.criterion(),
                result.status(),
                "Geliştirme demo verisi",
                result.publicNote(),
                true
        ));

        // Önce taslağı kalıcılaştırarak created_at değerinin oluşmasını sağlarız.
        // Böylece submitted_at veritabanındaki yaşam döngüsü kısıtını ihlal etmez.
        inspectionRepository.saveAndFlush(inspection);
        Instant submissionTime = Instant.now();
        inspection.submit(submissionTime);
        inspection.requestScoring();
        inspection.completeScoring(
                score,
                summary,
                submissionTime.plusSeconds(1)
        );
        inspectionRepository.save(inspection);
    }

    private DemoResult result(
            InspectionCriterion criterion,
            ResultStatus status,
            String publicNote) {
        return new DemoResult(criterion, status, publicNote);
    }

    private record DemoResult(
            InspectionCriterion criterion,
            ResultStatus status,
            String publicNote) {
    }
}
