package com.aicte.smartverify.verification.controller;

import com.aicte.smartverify.common.dto.ApiResponse;
import com.aicte.smartverify.verification.dto.ManualReviewItem;
import com.aicte.smartverify.verification.service.ManualReviewQueueService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/verification")
@RequiredArgsConstructor
public class ManualReviewQueueController {

    private final ManualReviewQueueService service;

    @GetMapping("/manual-review-queue")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER')")
    public ResponseEntity<ApiResponse<List<ManualReviewItem>>> queue() {
        return ResponseEntity.ok(ApiResponse.success(service.getQueue()));
    }
}
