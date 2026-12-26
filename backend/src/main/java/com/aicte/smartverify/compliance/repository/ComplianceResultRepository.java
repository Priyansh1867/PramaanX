package com.aicte.smartverify.compliance.repository;

import com.aicte.smartverify.compliance.entity.ComplianceResult;
import com.aicte.smartverify.compliance.entity.ComplianceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ComplianceResultRepository extends JpaRepository<ComplianceResult, Long> {

    List<ComplianceResult> findByApplicationId(Long applicationId);

    List<ComplianceResult> findByApplicationIdAndStatus(Long applicationId, ComplianceStatus status);

    /** The existing result of one rule for one application, so a re-run updates it instead of duplicating it. */
    Optional<ComplianceResult> findByApplicationIdAndRuleId(Long applicationId, Long ruleId);

    long countByApplicationId(Long applicationId);

    long countByApplicationIdAndStatus(Long applicationId, ComplianceStatus status);

    boolean existsByApplicationIdAndStatusIn(Long applicationId, Collection<ComplianceStatus> statuses);

    /** Results with their rules loaded, ordered by rule code, for the checklist screen. */
    @Query("select r from ComplianceResult r join fetch r.rule "
            + "where r.applicationId = :applicationId order by r.rule.ruleCode")
    List<ComplianceResult> findAllWithRule(@Param("applicationId") Long applicationId);

    /** Rows of {status, count} used to build the summary score. */
    @Query("select r.status, count(r) from ComplianceResult r "
            + "where r.applicationId = :applicationId group by r.status")
    List<Object[]> countGroupedByStatus(@Param("applicationId") Long applicationId);

    /** Results in one state across all applications, for the manual-review queue. */
    @Query("select r from ComplianceResult r join fetch r.rule where r.status = :status")
    List<ComplianceResult> findWithRuleByStatus(@Param("status") ComplianceStatus status);

    /** Clears an application's results before a full re-evaluation. Call inside a transaction. */
    @Modifying
    @Query("delete from ComplianceResult r where r.applicationId = :applicationId")
    int deleteAllForApplication(@Param("applicationId") Long applicationId);
}
