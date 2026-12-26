package com.aicte.smartverify.report;
import com.aicte.smartverify.report.service.*;
import com.aicte.smartverify.report.repository.*;
import com.aicte.smartverify.report.entity.*;
import com.aicte.smartverify.activity.service.WorkspaceAccess;
import com.aicte.smartverify.audit.service.AuditService;
import com.aicte.smartverify.auth.entity.User;
import com.aicte.smartverify.application.entity.Application;
import java.util.*;
import java.nio.file.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReportTest {
 @Test void emptyChecklistDoesNotClaimComplianceAndIncludesEvidenceVersions() {
  var compliance=mock(com.aicte.smartverify.compliance.service.ComplianceReportService.class);
  var anomalies=mock(com.aicte.smartverify.anomaly.service.AnomalyWorkflow.class);
  var institution=mock(com.aicte.smartverify.institution.entity.Institution.class);
  var app=Application.builder().id(7L).title("Renewal").institution(institution).academicYear("2026-2027").build();
  when(compliance.getReport(7L)).thenReturn(new com.aicte.smartverify.compliance.dto.ComplianceReportResponse(7L,null,List.of()));
  when(anomalies.list(7L,null)).thenReturn(List.of(new com.aicte.smartverify.anomaly.service.AnomalyWorkflow.Item(2L,"name","MISMATCH",com.aicte.smartverify.anomaly.entity.AnomalySeverity.HIGH,com.aicte.smartverify.anomaly.entity.AnomalyStatus.OPEN,"masked evidence",true,List.of(new com.aicte.smartverify.anomaly.service.AnomalyWorkflow.EvidenceDoc(3L,8L,2)))));
  String text=String.join("\n",new ReportContent(compliance,anomalies).build(app,"Reviewer",java.time.Instant.EPOCH));
  assertTrue(text.contains("Compliance has not been established"));assertTrue(text.contains("AI advisory"));assertTrue(text.contains("Source document #3 | Version 2 (#8)"));
 }
 @Test void controllerReturnsPrivatePdfAttachment() {
  var service=mock(ReportService.class);when(service.generate(7L,null)).thenReturn(new ReportService.Download("report-7.pdf",new byte[]{1,2,3}));
  var response=new com.aicte.smartverify.report.controller.ReportController(service).download(7L,null);
  assertEquals("application/pdf",response.getHeaders().getContentType().toString());
  assertEquals("no-store",response.getHeaders().getCacheControl());
  assertTrue(response.getHeaders().getFirst("Content-Disposition").contains("attachment"));assertEquals(3,response.getBody().length);
 }
 @Test void paginatesLongEvidenceAndKeepsLastLine() throws Exception {
  var lines=new ArrayList<String>();
  lines.add("Application #7 | Compliance checklist");
  for(int i=0;i<90;i++) lines.add("Finding #"+i+" | HIGH | OPEN | Saved evidence: "+"long-token".repeat(20));
  lines.add("END OF REPORT");
  byte[] bytes=new ReportPdf().render(lines);
  try(var pdf=Loader.loadPDF(bytes)) {
   assertTrue(pdf.getNumberOfPages()>2);
   String text=new PDFTextStripper().getText(pdf);
   assertTrue(text.contains("END OF REPORT"));assertTrue(text.contains("Finding #89"));
  }
  Files.createDirectories(Path.of("target/report-samples"));Files.write(Path.of("target/report-samples/multipage.pdf"),bytes);
 }
 @Test void handlesUnsupportedUnicodeAndControlCharacters() throws Exception {
  byte[] bytes=new ReportPdf().render(List.of("Institution हिन्दी 😀\nReview\ttext"));
  try(var pdf=Loader.loadPDF(bytes)) {assertTrue(new PDFTextStripper().getText(pdf).contains("Institution"));}
 }
 @Test void deniesNonReviewerBeforeLoadingSensitiveResults() {
  var access=mock(WorkspaceAccess.class);var content=mock(ReportContent.class);var pdf=mock(ReportPdf.class);
  var reports=mock(ValidationReportRepository.class);var exports=mock(ReportExportRepository.class);var audit=mock(AuditService.class);
  var user=mock(User.class);when(access.currentUser(null)).thenReturn(user);
  var service=new ReportService(access,content,pdf,reports,exports,audit);
  assertThrows(AccessDeniedException.class,()->service.generate(7L,null));
  verifyNoInteractions(content,pdf,reports,exports,audit);
 }
 @Test void rendererFailureDoesNotRecordAnExport() {
  var access=mock(WorkspaceAccess.class);var content=mock(ReportContent.class);var pdf=mock(ReportPdf.class);
  var reports=mock(ValidationReportRepository.class);var exports=mock(ReportExportRepository.class);var audit=mock(AuditService.class);
  var user=mock(User.class);var app=mock(Application.class);
  when(access.currentUser(null)).thenReturn(user);when(access.isReviewer(user)).thenReturn(true);when(access.requireApplication(7L,user)).thenReturn(app);
  when(pdf.render(any())).thenThrow(new IllegalStateException("renderer unavailable"));
  assertThrows(IllegalStateException.class,()->new ReportService(access,content,pdf,reports,exports,audit).generate(7L,null));
  verifyNoInteractions(reports,exports,audit);
 }
 @Test void recordsExactBytesAndServerResolvedActor() {
  var access=mock(WorkspaceAccess.class);var content=mock(ReportContent.class);var pdf=mock(ReportPdf.class);
  var reports=mock(ValidationReportRepository.class);var exports=mock(ReportExportRepository.class);var audit=mock(AuditService.class);
  var user=mock(User.class);var app=mock(Application.class);
  when(access.currentUser(null)).thenReturn(user);when(access.isReviewer(user)).thenReturn(true);when(access.requireApplication(7L,user)).thenReturn(app);when(user.getId()).thenReturn(9L);
  byte[] bytes={1,2,3};when(pdf.render(any())).thenReturn(bytes);
  when(reports.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
  var result=new ReportService(access,content,pdf,reports,exports,audit).generate(7L,null);
  assertArrayEquals(bytes,result.bytes());
  verify(exports).save(argThat(e->e.getActorUserId().equals(9L)&&e.getByteSize()==3));
  verify(audit).log(eq(7L),any(),contains("Prepared PDF"),isNull());
 }
}
