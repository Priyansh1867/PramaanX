package com.aicte.smartverify.verification.service;

import com.aicte.smartverify.compliance.entity.ComplianceStatus;
import com.aicte.smartverify.compliance.repository.ComplianceResultRepository;
import com.aicte.smartverify.verification.dto.ManualReviewItem;
import com.aicte.smartverify.verification.entity.VerificationStatus;
import com.aicte.smartverify.verification.repository.VerificationRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Everything waiting for manual review, oldest first. */
@Service
@RequiredArgsConstructor
public class ManualReviewQueueService {

    private static final List<VerificationStatus> WAITING = List.of(
            VerificationStatus.MANUAL_REVIEW_REQUIRED,
            VerificationStatus.SOURCE_UNAVAILABLE,
            VerificationStatus.VERIFICATION_PENDING);

    private final VerificationRecordRepository records;
    private final ComplianceResultRepository results;

    @Transactional(readOnly = true)
    public List<ManualReviewItem> getQueue() {
        List<ManualReviewItem> queue = new ArrayList<>();
        records.findByStatusInOrderByCreatedAtAsc(WAITING).stream()
                // Keep only the latest attempt of each document.
                .filter(r -> records.findFirstByDocumentIdOrderByCreatedAtDesc(r.getDocumentId())
                        .map(latest -> latest.getId().equals(r.getId()))
                        .orElse(false))
                .forEach(r -> queue.add(new ManualReviewItem("VERIFICATION", r.getApplicationId(),
                        r.getDocumentId(), r.getResponseSummary(), r.getCreatedAt())));
        results.findWithRuleByStatus(ComplianceStatus.MANUAL_REVIEW_REQUIRED)
                .forEach(r -> queue.add(new ManualReviewItem("COMPLIANCE", r.getApplicationId(),
                        r.getDocumentId(), r.getRule().getRuleCode() + ": " + r.getReason(), r.getEvaluatedAt())));
        queue.sort(Comparator.comparing(ManualReviewItem::since,
                Comparator.nullsLast(Comparator.naturalOrder())));
        return queue;
    }
}
