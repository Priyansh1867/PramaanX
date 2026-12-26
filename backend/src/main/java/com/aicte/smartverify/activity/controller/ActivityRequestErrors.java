package com.aicte.smartverify.activity.controller;

import com.aicte.smartverify.audit.controller.AuditController;
import com.aicte.smartverify.notification.controller.NotificationController;
import com.aicte.smartverify.dashboard.controller.DashboardController;
import com.aicte.smartverify.common.dto.ApiResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = {AuditController.class, NotificationController.class,
        DashboardController.class, ApplicationUploadController.class, ExtractionReviewController.class,
        com.aicte.smartverify.report.controller.ReportController.class})
public class ActivityRequestErrors {
    @ExceptionHandler({MethodArgumentTypeMismatchException.class, HttpMessageNotReadableException.class,
            MissingServletRequestParameterException.class})
    public ResponseEntity<ApiResponse<Void>> invalidRequest(Exception error) {
        return ResponseEntity.badRequest().body(ApiResponse.error("Invalid request parameters or body"));
    }
}
