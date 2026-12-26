package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.compliance.entity.ComplianceResult;
import com.aicte.smartverify.compliance.entity.ComplianceRule;
import com.aicte.smartverify.compliance.entity.ComplianceStatus;
import com.aicte.smartverify.compliance.entity.RuleType;
import com.aicte.smartverify.compliance.repository.ComplianceResultRepository;
import com.aicte.smartverify.document.entity.Document;
import com.aicte.smartverify.document.entity.DocumentType;
import com.aicte.smartverify.document.entity.DocumentVersion;
import com.aicte.smartverify.document.repository.DocumentRepository;
import com.aicte.smartverify.document.repository.DocumentVersionRepository;
import com.aicte.smartverify.extraction.entity.ExtractedData;
import com.aicte.smartverify.extraction.repository.ExtractedDataRepository;
import com.aicte.smartverify.verification.repository.VerificationRecordRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** M2 documents through to saved results. Real services; only the repositories are mocked. */
class ComplianceFlowIntegrationTest {

    private final DocumentRepository documents = mock(DocumentRepository.class);
    private final DocumentVersionRepository versions = mock(DocumentVersionRepository.class);
    private final ExtractedDataRepository extractions = mock(ExtractedDataRepository.class);
    private final ComplianceRuleService rules = mock(ComplianceRuleService.class);
    private final ComplianceResultRepository results = mock(ComplianceResultRepository.class);

    private List<ComplianceStatus> run(ExtractedData data) {
        Document noc = Document.builder().id(5L).applicationId(1L).currentVersion(1)
                .documentType(DocumentType.builder().code("NOC").build()).build();
        when(documents.findByApplicationIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(noc));
        when(versions.findByDocumentIdAndVersionNumber(5L, 1))
                .thenReturn(Optional.of(DocumentVersion.builder().id(9L).build()));
        when(extractions.findFirstByDocumentIdAndDocumentVersionIdOrderByCreatedAtDescIdDesc(5L, 9L))
                .thenReturn(Optional.ofNullable(data));
        when(rules.findActiveRules("EOA")).thenReturn(List.of(
                rule(1L, "EOA-DOC-01", RuleType.REQUIRED_DOCUMENT),
                rule(2L, "EOA-EXP-01", RuleType.EXPIRY_CHECK)));
        when(results.saveAll(any())).thenAnswer(call -> call.getArgument(0));

        var provider = new ApplicationDocumentSnapshotProvider(documents, versions, extractions);
        var evaluation = new ComplianceEvaluationService(rules, mock(VerificationRecordRepository.class),
                new RequiredDocumentCheck(), new ExpiryDateChecker(), new VerificationGate());
        return new ComplianceResultService(evaluation, results)
                .evaluateAndSave(1L, "EOA", provider.forApplication(1L)).stream()
                .map(ComplianceResult::getStatus)
                .toList();
    }

    private ComplianceRule rule(Long id, String code, RuleType type) {
        return ComplianceRule.builder().id(id).ruleCode(code).ruleType(type)
                .requiredDocumentType("NOC").build();
    }

    private ExtractedData readable(LocalDate expiry) {
        return ExtractedData.builder().readable(true).lowConfidence(false).expiryDate(expiry).build();
    }

    @Test
    void validDocumentPassesBothRules() {
        assertEquals(List.of(ComplianceStatus.COMPLIANT, ComplianceStatus.COMPLIANT),
                run(readable(LocalDate.now().plusYears(1))));
    }

    @Test
    void expiredDocumentFailsTheExpiryRule() {
        assertEquals(List.of(ComplianceStatus.COMPLIANT, ComplianceStatus.NON_COMPLIANT),
                run(readable(LocalDate.now().minusYears(1))));
    }

    @Test
    void missingExtractionGoesToManualReview() {
        assertEquals(List.of(ComplianceStatus.COMPLIANT, ComplianceStatus.MANUAL_REVIEW_REQUIRED),
                run(null));
    }
}
