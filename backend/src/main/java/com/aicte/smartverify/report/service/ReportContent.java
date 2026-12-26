package com.aicte.smartverify.report.service;
import com.aicte.smartverify.application.entity.Application;
import com.aicte.smartverify.compliance.service.ComplianceReportService;
import com.aicte.smartverify.anomaly.service.AnomalyWorkflow;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
@Service @RequiredArgsConstructor
public class ReportContent {
 private final ComplianceReportService compliance;
 private final AnomalyWorkflow anomalies;
 public List<String> build(Application app,String actor,Instant generatedAt) {
  var lines=new ArrayList<String>();
  lines.add("Application #"+app.getId()+": "+app.getTitle());
  lines.add("Institution: "+app.getInstitution().getName()+" | Academic year: "+app.getAcademicYear());
  lines.add("Workflow status: "+app.getStatus());
  lines.add("Generated (UTC): "+generatedAt+" | By: "+actor);
  lines.add("Saved results snapshot. This report does not approve an application. Unsupported font characters appear as ?.");
  lines.add("SUMMARY AND COMPLIANCE CHECKLIST");
  var report=compliance.getReport(app.getId());
  if(report.items().isEmpty()) lines.add("No saved compliance evaluations. Compliance has not been established.");
  else {
   lines.add("Score: "+report.summary().score()+" | Overall: "+report.summary().overallStatus()+" | Rules: "+report.summary().total());
   for(var item:report.items()) {
    lines.add(item.ruleCode()+" | "+item.status()+" | "+(item.mandatory()?"Mandatory":"Optional"));
    lines.add(item.description()+" | Reason: "+Objects.toString(item.reason(),"Not supplied"));
    lines.add("Document: "+Objects.toString(item.documentId(),"None")+" | Evaluated (UTC): "+Objects.toString(item.evaluatedAt(),"Unknown"));
   }
  }
  appendFindings(lines,app.getId());
  lines.add("REVIEWER DECISION");
  lines.add("Recorded status: "+app.getStatus()+" | Reviewed (UTC): "+Objects.toString(app.getReviewedAt(),"Not recorded"));
  lines.add("Comment: "+Objects.toString(app.getReviewComment(),"Not recorded"));
  return List.copyOf(lines);
 }
 private void appendFindings(List<String> lines,long applicationId) {
  lines.add("ANOMALIES AND EVIDENCE");
  lines.add("Findings support human review; advisory findings are not final decisions.");
  var findings=anomalies.list(applicationId,null);
  lines.add("Saved findings: "+findings.size());
  if(findings.isEmpty()) lines.add("No saved findings. This does not establish that all checks were run.");
  for(var item:findings) {
   lines.add("Finding #"+item.id()+" | "+item.severity()+" | "+item.status()+" | "+(item.advisory()?"AI advisory":"Rule finding"));
   lines.add("Field: "+item.field()+" | Type: "+item.type());
   lines.add("Saved evidence: "+Objects.toString(item.evidence(),"Not recorded"));
   for(var doc:item.documents()) lines.add("Source document #"+doc.documentId()+" | Version "+doc.versionNumber()+" (#"+doc.versionId()+")");
  }
 }
}
