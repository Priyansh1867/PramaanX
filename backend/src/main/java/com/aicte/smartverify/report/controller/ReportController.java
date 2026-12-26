package com.aicte.smartverify.report.controller;
import com.aicte.smartverify.report.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/reports") @RequiredArgsConstructor
public class ReportController {
 private final ReportService reports;
 @GetMapping("/{applicationId}")
 public ResponseEntity<byte[]> download(@PathVariable Long applicationId,Authentication auth) {
  var file=reports.generate(applicationId,auth);
  return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
   .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(file.fileName()).build().toString())
   .header(HttpHeaders.CACHE_CONTROL,"no-store").header("X-Content-Type-Options","nosniff")
   .contentLength(file.bytes().length).body(file.bytes());
 }
}
