package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.compliance.dto.DocumentSnapshot;
import com.aicte.smartverify.compliance.entity.ComplianceRule;
import com.aicte.smartverify.compliance.entity.ComplianceStatus;
import com.aicte.smartverify.compliance.entity.RuleType;
import com.aicte.smartverify.verification.entity.VerificationRecord;
import com.aicte.smartverify.verification.repository.VerificationRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Runs every active rule of a category against an application's documents. */
@Service
@RequiredArgsConstructor
public class ComplianceEvaluationService {

    private final ComplianceRuleService ruleService;
    private final VerificationRecordRepository recordRepository;
    private final RequiredDocumentCheck requiredDocumentCheck;
    private final ExpiryDateChecker expiryDateChecker;
    private final VerificationGate verificationGate;

    @Transactional(readOnly = true)
    public Map<ComplianceRule, RuleOutcome> evaluate(Long applicationId, String category,
                                                     List<DocumentSnapshot> documents) {
        if (applicationId == null || applicationId <= 0) {
            throw new IllegalArgumentException("applicationId must be a positive number");
        }
        List<ComplianceRule> rules = ruleService.findActiveRules(category);
        if (rules.isEmpty()) {
            throw new IllegalArgumentException("No active compliance rules for category: " + category);
        }

        // Records arrive newest first, so the first one seen per document is the latest.
        Map<Long, VerificationRecord> latest = new HashMap<>();
        recordRepository.findByApplicationIdOrderByCreatedAtDesc(applicationId)
                .forEach(r -> latest.putIfAbsent(r.getDocumentId(), r));

        // A check made before the current file was uploaded says nothing about that file.
        for (DocumentSnapshot d : documents) {
            VerificationRecord record = latest.get(d.documentId());
            if (record != null && d.uploadedAt() != null && record.getCreatedAt() != null
                    && record.getCreatedAt().isBefore(d.uploadedAt())) {
                latest.remove(d.documentId());
            }
        }

        Map<ComplianceRule, RuleOutcome> outcomes = new LinkedHashMap<>();
        for (ComplianceRule rule : rules) {
            outcomes.put(rule, evaluateRule(rule, documents, latest));
        }
        return outcomes;
    }

    private RuleOutcome evaluateRule(ComplianceRule rule, List<DocumentSnapshot> documents,
                                     Map<Long, VerificationRecord> latest) {
        if (rule.getRuleType() == RuleType.MANUAL_CHECK) {
            return new RuleOutcome(ComplianceStatus.MANUAL_REVIEW_REQUIRED,
                    "Needs review by an authorised official", null);
        }
        if (rule.getRuleType() == RuleType.REQUIRED_DOCUMENT) {
            RuleOutcome outcome = requiredDocumentCheck.check(rule, documents);
            return verificationGate.apply(outcome, outcome.documentId(), latest.get(outcome.documentId()));
        }
        RuleOutcome outcome = expiryDateChecker.check(rule, documents);
        for (DocumentSnapshot d : documents) {
            if (outcome.status() == ComplianceStatus.COMPLIANT && d.isOfType(rule.getRequiredDocumentType())) {
                outcome = verificationGate.apply(outcome, d.documentId(), latest.get(d.documentId()));
            }
        }
        return outcome;
    }
}
