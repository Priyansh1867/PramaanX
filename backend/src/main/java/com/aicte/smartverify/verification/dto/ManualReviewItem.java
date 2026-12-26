package com.aicte.smartverify.verification.dto;

import java.time.Instant;

/** One thing waiting for an official. source is VERIFICATION or COMPLIANCE. */
public record ManualReviewItem(String source, Long applicationId, Long documentId,
                               String reason, Instant since) {
}
