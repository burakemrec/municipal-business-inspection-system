package com.municipality.inspection.business.repository;

import com.municipality.inspection.business.entity.Business;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface BusinessRepository extends JpaRepository<Business, Long> {

    boolean existsByNameIgnoreCaseAndAddressIgnoreCaseAndDistrictIgnoreCaseAndCityIgnoreCase(
            String name,
            String address,
            String district,
            String city);

    boolean existsByNameIgnoreCaseAndAddressIgnoreCaseAndDistrictIgnoreCaseAndCityIgnoreCaseAndIdNot(
            String name,
            String address,
            String district,
            String city,
            Long id);

    Optional<Business> findByNameIgnoreCaseAndAddressIgnoreCaseAndDistrictIgnoreCaseAndCityIgnoreCase(
            String name,
            String address,
            String district,
            String city);

    @Query(
            value = """
                    SELECT business
                    FROM Business business
                    JOIN FETCH business.category category
                    WHERE (:query = ''
                        OR lower(business.name) LIKE lower(concat('%', :query, '%'))
                        OR lower(business.address) LIKE lower(concat('%', :query, '%')))
                      AND (:city = '' OR lower(business.city) = lower(:city))
                      AND (:district = '' OR lower(business.district) = lower(:district))
                      AND (:categoryId IS NULL OR category.id = :categoryId)
                      AND (:active IS NULL OR business.active = :active)
                    """,
            countQuery = """
                    SELECT count(business)
                    FROM Business business
                    WHERE (:query = ''
                        OR lower(business.name) LIKE lower(concat('%', :query, '%'))
                        OR lower(business.address) LIKE lower(concat('%', :query, '%')))
                      AND (:city = '' OR lower(business.city) = lower(:city))
                      AND (:district = '' OR lower(business.district) = lower(:district))
                      AND (:categoryId IS NULL OR business.category.id = :categoryId)
                      AND (:active IS NULL OR business.active = :active)
                    """
    )
    Page<Business> search(
            @Param("query") String query,
            @Param("city") String city,
            @Param("district") String district,
            @Param("categoryId") Long categoryId,
            @Param("active") Boolean active,
            Pageable pageable);

    @Query("""
            SELECT business
            FROM Business business
            JOIN FETCH business.category category
            WHERE business.id = :id
              AND business.active = true
              AND category.active = true
            """)
    Optional<Business> findPublicById(@Param("id") Long id);

    @Query(
            value = """
                    SELECT business
                    FROM Business business
                    JOIN FETCH business.category category
                    WHERE business.active = true
                      AND category.active = true
                      AND (:query = ''
                        OR lower(business.name) LIKE lower(concat('%', :query, '%'))
                        OR lower(business.address) LIKE lower(concat('%', :query, '%'))
                        OR lower(business.district) LIKE lower(concat('%', :query, '%'))
                        OR lower(business.city) LIKE lower(concat('%', :query, '%'))
                        OR lower(category.name) LIKE lower(concat('%', :query, '%')))
                      AND (:city = '' OR lower(business.city) = lower(:city))
                      AND (:district = '' OR lower(business.district) = lower(:district))
                      AND (:categoryId = -1 OR category.id = :categoryId)
                    """,
            countQuery = """
                    SELECT count(business)
                    FROM Business business
                    JOIN business.category category
                    WHERE business.active = true
                      AND category.active = true
                      AND (:query = ''
                        OR lower(business.name) LIKE lower(concat('%', :query, '%'))
                        OR lower(business.address) LIKE lower(concat('%', :query, '%'))
                        OR lower(business.district) LIKE lower(concat('%', :query, '%'))
                        OR lower(business.city) LIKE lower(concat('%', :query, '%'))
                        OR lower(category.name) LIKE lower(concat('%', :query, '%')))
                      AND (:city = '' OR lower(business.city) = lower(:city))
                      AND (:district = '' OR lower(business.district) = lower(:district))
                      AND (:categoryId = -1 OR category.id = :categoryId)
                    """
    )
    Page<Business> searchPublic(
            @Param("query") String query,
            @Param("city") String city,
            @Param("district") String district,
            @Param("categoryId") Long categoryId,
            Pageable pageable);

    @Query("""
            SELECT count(business) AS totalBusinesses,
                   sum(CASE WHEN business.active = true THEN 1 ELSE 0 END)
                       AS activeBusinesses
            FROM Business business
            """)
    BusinessStatisticsProjection getDashboardStatistics();

    interface BusinessStatisticsProjection {

        Long getTotalBusinesses();

        Long getActiveBusinesses();
    }
}
