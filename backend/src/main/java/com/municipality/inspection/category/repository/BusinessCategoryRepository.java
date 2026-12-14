package com.municipality.inspection.category.repository;

import com.municipality.inspection.category.entity.BusinessCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface BusinessCategoryRepository
        extends JpaRepository<BusinessCategory, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    Optional<BusinessCategory> findByNameIgnoreCase(String name);

    @Query("""
            SELECT category
            FROM BusinessCategory category
            WHERE (:name IS NULL
                OR lower(category.name) LIKE lower(concat('%', :name, '%')))
              AND (:active IS NULL OR category.active = :active)
            """)
    Page<BusinessCategory> search(
            @Param("name") String name,
            @Param("active") Boolean active,
            Pageable pageable);

    @Query("""
            SELECT count(category) AS totalCategories,
                   sum(CASE WHEN category.active = true THEN 1 ELSE 0 END)
                       AS activeCategories
            FROM BusinessCategory category
            """)
    CategoryStatisticsProjection getDashboardStatistics();

    interface CategoryStatisticsProjection {

        Long getTotalCategories();

        Long getActiveCategories();
    }
}
