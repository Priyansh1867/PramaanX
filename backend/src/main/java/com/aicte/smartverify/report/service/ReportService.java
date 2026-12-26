package com.aicte.smartverify.report.service;
import com.aicte.smartverify.activity.service.WorkspaceAccess;
import com.aicte.smartverify.report.entity.*;
import com.aicte.smartverify.report.repository.*;
import com.aicte.smartverify.audit.service.AuditService;
import com.aicte.smartverify.audit.entity.AuditAction;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service @RequiredArgsConstructor
public class ReportService {
 private final WorkspaceAccess access;
 private final ReportContent content;
 private final ReportPdf pdf;
 private final ValidationReportRepository reports;
 private final ReportExportRepository exports;
 private final AuditService audit;
 public record Download(String fileName,byte[] bytes) {}
 @Transactional
 public Download generate(Long id,Authentication authentication) {
  var actor=access.currentUser(authentication);
  if(!access.isReviewer(actor)) throw new AccessDeniedException("Reviewer access required for reports");
  var app=access.requireApplication(id,actor);
  var now=Instant.now();
  byte[] bytes=pdf.render(content.build(app,actor.getFullName(),now));
  var report=reports.save(ValidationReport.builder().applicationId(id).generatedBy(actor.getId()).generatedAt(now).pdf(bytes).build());
  String name="pramaanx-application-"+id+"-report-"+report.getId()+".pdf";
  recordExport(report,actor.getId(),now,name,bytes.length,authentication);
  return new Download(name,bytes);
 }
 private void recordExport(ValidationReport report,Long actor,Instant now,String name,long size,Authentication authentication) {
  audit.log(report.getApplicationId(),AuditAction.REPORT_EXPORTED,"Prepared PDF report #"+report.getId()+" for export",authentication);
  exports.save(ReportExport.builder().report(report).actorUserId(actor).generatedAt(now).fileName(name).byteSize(size).build());
 }
}
