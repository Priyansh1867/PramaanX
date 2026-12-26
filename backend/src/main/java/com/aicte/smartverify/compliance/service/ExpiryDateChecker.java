package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.compliance.dto.DocumentSnapshot;
import com.aicte.smartverify.compliance.entity.ComplianceRule;
import com.aicte.smartverify.compliance.entity.ComplianceStatus;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/** EXPIRY_CHECK rule. A document is still valid on its expiry date (Indian time). */
@Component
public class ExpiryDateChecker {

    private final Clock clock;

    public ExpiryDateChecker() {
        this(Clock.system(ZoneId.of("Asia/Kolkata")));
    }

    ExpiryDateChecker(Clock clock) {
        this.clock = clock;
    }

    public RuleOutcome check(ComplianceRule rule, List<DocumentSnapshot> documents) {
        List<DocumentSnapshot> relevant = (documents == null ? List.<DocumentSnapshot>of() : documents).stream()
                .filter(java.util.Objects::nonNull)
                .filter(d -> d.isOfType(rule.getRequiredDocumentType()))
                .toList();
        if (relevant.isEmpty()) {
            return new RuleOutcome(ComplianceStatus.NOT_APPLICABLE, "No document to check for expiry", null);
        }
        LocalDate today = LocalDate.now(clock);
        for (DocumentSnapshot d : relevant) {
            if (d.expiryDate() != null && d.expiryDate().isBefore(today)) {
                ComplianceStatus status = rule.isMandatory()
                        ? ComplianceStatus.NON_COMPLIANT
                        : ComplianceStatus.MANUAL_REVIEW_REQUIRED;
                return new RuleOutcome(status,
                        d.documentType() + " expired on " + d.expiryDate(), d.documentId());
            }
        }
        for (DocumentSnapshot d : relevant) {
            if (d.expiryExpected() && d.expiryDate() == null) {
                return new RuleOutcome(ComplianceStatus.MANUAL_REVIEW_REQUIRED,
                        "Expiry date could not be read for " + d.documentType(), d.documentId());
            }
        }
        return new RuleOutcome(ComplianceStatus.COMPLIANT, "No expired documents found",
                relevant.get(0).documentId());
    }
}
