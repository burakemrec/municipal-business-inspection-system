package com.municipality.inspection.criterion.repository;

import com.municipality.inspection.criterion.entity.InspectionCriterion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface InspectionCriterionRepository
        extends JpaRepository<InspectionCriterion, Long> {

    boolean existsByNameIgnoreCaseAndCategoryIsNull(String name);

    boolean existsByNameIgnoreCaseAndCategoryIsNullAndIdNot(
            String name,
            Long id);

    Optional<InspectionCriterion> findByNameIgnoreCaseAndCategoryIsNull(
            String name);

    boolean existsByNameIgnoreCaseAndCategoryId(
            String name,
            Long categoryId);

    boolean existsByNameIgnoreCaseAndCategoryIdAndIdNot(
            String name,
            Long categoryId,
            Long id);

    Optional<InspectionCriterion> findByNameIgnoreCaseAndCategoryId(
            String name,
            Long categoryId);

    @Query(
            value = """
                    SELECT criterion
                    FROM InspectionCriterion criterion
                    LEFT JOIN FETCH criterion.category category
                    WHERE (:name = ''
                        OR lower(criterion.name) LIKE lower(concat('%', :name, '%')))
                      AND (:active IS NULL OR criterion.active = :active)
                      AND (
                        :scope = 'ALL'
                        OR (:scope = 'GLOBAL' AND category IS NULL)
                        OR (:scope = 'CATEGORY' AND category IS NOT NULL)
                      )
                      AND (:categoryId = -1 OR category.id = :categoryId)
                    """,
            countQuery = """
                    SELECT count(criterion)
                    FROM InspectionCriterion criterion
                    LEFT JOIN criterion.category category
                    WHERE (:name = ''
                        OR lower(criterion.name) LIKE lower(concat('%', :name, '%')))
                      AND (:active IS NULL OR criterion.active = :active)
                      AND (
                        :scope = 'ALL'
                        OR (:scope = 'GLOBAL' AND category IS NULL)
                        OR (:scope = 'CATEGORY' AND category IS NOT NULL)
                      )
                      AND (:categoryId = -1 OR category.id = :categoryId)
                    """
    )
    Page<InspectionCriterion> search(
            @Param("name") String name,
            @Param("active") Boolean active,
            @Param("scope") String scope,
            @Param("categoryId") Long categoryId,
            Pageable pageable);

    @Query("""
            SELECT criterion
            FROM InspectionCriterion criterion
            LEFT JOIN FETCH criterion.category category
            WHERE criterion.active = true
              AND (category IS NULL OR category.id = :categoryId)
            ORDER BY criterion.displayOrder ASC, criterion.id ASC
            """)
    List<InspectionCriterion> findAvailableForCategory(
            @Param("categoryId") Long categoryId);
}
