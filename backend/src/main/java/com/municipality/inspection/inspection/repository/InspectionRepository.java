package com.municipality.inspection.inspection.repository;

import com.municipality.inspection.inspection.entity.Inspection;
import com.municipality.inspection.inspection.entity.InspectionStatus;
import com.municipality.inspection.inspection.entity.ScoringStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.time.Instant;

public interface InspectionRepository extends JpaRepository<Inspection, Long> {

    boolean existsByBusinessIdAndStatus(
            Long businessId,
            InspectionStatus status);

    @Query("""
            SELECT inspection
            FROM Inspection inspection
            JOIN FETCH inspection.business business
            JOIN FETCH inspection.officer officer
            WHERE inspection.id = :id
            """)
    Optional<Inspection> findDetailedById(@Param("id") Long id);

    @Query("""
            SELECT DISTINCT inspection
            FROM Inspection inspection
            JOIN FETCH inspection.business business
            JOIN FETCH business.category businessCategory
            JOIN FETCH inspection.officer officer
            LEFT JOIN FETCH inspection.results result
            LEFT JOIN FETCH result.criterion criterion
            LEFT JOIN FETCH criterion.category criterionCategory
            WHERE inspection.id = :id
            """)
    Optional<Inspection> findAggregateById(@Param("id") Long id);

    Page<Inspection> findByOfficerIdAndStatus(
            Long officerId,
            InspectionStatus status,
            Pageable pageable);

    Page<Inspection> findByBusinessId(
            Long businessId,
            Pageable pageable);

    Page<Inspection> findByBusinessIdAndStatusAndScoringStatus(
            Long businessId,
            InspectionStatus status,
            ScoringStatus scoringStatus,
            Pageable pageable);

    @Query("""
            SELECT inspection.id
            FROM Inspection inspection
            WHERE inspection.status =
                com.municipality.inspection.inspection.entity.InspectionStatus.SCORING_PENDING
              AND inspection.scoringStatus =
                com.municipality.inspection.inspection.entity.ScoringStatus.PENDING
            ORDER BY inspection.id ASC
            """)
    List<Long> findPendingScoringIds();

    @EntityGraph(attributePaths = {"business", "results", "results.criterion"})
    Optional<Inspection>
    findFirstByBusinessIdAndStatusAndScoringStatusOrderByCompletedAtDescIdDesc(
            Long businessId,
            InspectionStatus status,
            ScoringStatus scoringStatus);

    @Query("""
            SELECT count(inspection) AS totalInspections,
                   sum(CASE WHEN inspection.status =
                       com.municipality.inspection.inspection.entity.InspectionStatus.DRAFT
                       THEN 1 ELSE 0 END) AS draftInspections,
                   sum(CASE WHEN inspection.status =
                       com.municipality.inspection.inspection.entity.InspectionStatus.SUBMITTED
                       OR inspection.status =
                       com.municipality.inspection.inspection.entity.InspectionStatus.SCORING_PENDING
                       THEN 1 ELSE 0 END) AS awaitingCompletion,
                   sum(CASE WHEN inspection.status =
                       com.municipality.inspection.inspection.entity.InspectionStatus.COMPLETED
                       AND inspection.scoringStatus =
                       com.municipality.inspection.inspection.entity.ScoringStatus.COMPLETED
                       THEN 1 ELSE 0 END) AS completedInspections,
                   sum(CASE WHEN inspection.status =
                       com.municipality.inspection.inspection.entity.InspectionStatus.SCORING_FAILED
                       OR inspection.scoringStatus =
                       com.municipality.inspection.inspection.entity.ScoringStatus.FAILED
                       THEN 1 ELSE 0 END) AS failedInspections,
                   sum(CASE WHEN inspection.inspectionDate >= :since
                       THEN 1 ELSE 0 END) AS inspectionsLast30Days,
                   avg(CASE WHEN inspection.status =
                       com.municipality.inspection.inspection.entity.InspectionStatus.COMPLETED
                       AND inspection.scoringStatus =
                       com.municipality.inspection.inspection.entity.ScoringStatus.COMPLETED
                       THEN inspection.totalScore ELSE NULL END)
                       AS averageCompletedScore
            FROM Inspection inspection
            """)
    InspectionStatisticsProjection getDashboardStatistics(
            @Param("since") Instant since);

    interface InspectionStatisticsProjection {

        Long getTotalInspections();

        Long getDraftInspections();

        Long getAwaitingCompletion();

        Long getCompletedInspections();

        Long getFailedInspections();

        Long getInspectionsLast30Days();

        Double getAverageCompletedScore();
    }
}
