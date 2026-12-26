package com.aicte.smartverify.verification.controller;

import com.aicte.smartverify.common.dto.ApiResponse;
import com.aicte.smartverify.verification.dto.VerificationRecordResponse;
import com.aicte.smartverify.verification.service.StoredDocumentVerificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/verification")
@RequiredArgsConstructor
public class StoredVerificationController {

    private final StoredDocumentVerificationService service;

    @PostMapping("/{documentId}/stored")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER','INSTITUTION')")
    public ResponseEntity<ApiResponse<VerificationRecordResponse>> verifyStored(
            @PathVariable("documentId") Long documentId, Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
                "Verification check recorded", service.verify(documentId, authentication)));
    }
}
