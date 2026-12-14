package com.municipality.inspection.inspection.repository;

import com.municipality.inspection.inspection.entity.InspectionResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface InspectionResultRepository
        extends JpaRepository<InspectionResult, Long> {

    boolean existsByInspectionIdAndCriterionId(
            Long inspectionId,
            Long criterionId);

    @Query("""
            SELECT result
            FROM InspectionResult result
            JOIN FETCH result.criterion criterion
            WHERE result.inspection.id = :inspectionId
            ORDER BY criterion.displayOrder, criterion.name
            """)
    List<InspectionResult> findDetailedByInspectionId(
            @Param("inspectionId") Long inspectionId);
}
