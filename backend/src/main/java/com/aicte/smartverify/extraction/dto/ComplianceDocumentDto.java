package com.aicte.smartverify.extraction.dto;

import com.aicte.smartverify.document.entity.Document;
import com.aicte.smartverify.document.entity.DocumentStatus;
import com.aicte.smartverify.extraction.entity.ExtractedData;
import com.aicte.smartverify.extraction.entity.ExtractionStatus;

import java.time.LocalDate;

/**
 * Clean, immutable projection of document metadata and parsed compliance fields
 * tailored for M4's compliance evaluation engine.
 */
public record ComplianceDocumentDto(
        Long documentId,
        Long applicationId,
        String documentTypeCode,
        String originalFilename,
        DocumentStatus status,
        ExtractionStatus extractionStatus,
        boolean readable,
        boolean lowConfidence,
        Double confidenceScore,
        LocalDate issueDate,
        LocalDate expiryDate,
        boolean expired,
        boolean manualReviewRequired,
        String unreadableReason
) {
    public static ComplianceDocumentDto from(Document document, ExtractedData data, LocalDate today) {
        LocalDate referenceDate = today != null ? today : LocalDate.now();
        LocalDate issue = data != null ? data.getIssueDate() : null;
        LocalDate expiry = data != null ? data.getExpiryDate() : null;
        boolean isExpired = expiry != null && expiry.isBefore(referenceDate);
        boolean readable = data != null && data.isReadable();
        boolean lowConfidence = data == null || data.isLowConfidence();
        boolean manualReview = !readable || lowConfidence
                || (data != null && data.getExtractionStatus() == ExtractionStatus.FAILED);
        String typeCode = document.getDocumentType() != null ? document.getDocumentType().getCode() : null;

        return new ComplianceDocumentDto(
                document.getId(),
                document.getApplicationId(),
                typeCode,
                document.getOriginalFilename(),
                document.getStatus(),
                data != null ? data.getExtractionStatus() : ExtractionStatus.PENDING,
                readable,
                lowConfidence,
                data != null ? data.getConfidenceScore() : Double.valueOf(0.0),
                issue,
                expiry,
                isExpired,
                manualReview,
                data != null ? data.getUnreadableReason() : null
        );
    }
}
