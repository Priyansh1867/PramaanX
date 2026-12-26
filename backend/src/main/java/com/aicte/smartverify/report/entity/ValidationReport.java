package com.aicte.smartverify.report.entity;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import org.hibernate.annotations.Immutable;
@Entity @Immutable @Getter @Builder @NoArgsConstructor @AllArgsConstructor
@Table(name="validation_reports", indexes=@Index(name="idx_report_application",columnList="application_id,generated_at"))
public class ValidationReport {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(name="application_id",nullable=false) private Long applicationId;
 @Column(nullable=false) private Long generatedBy;
 @Column(name="generated_at",nullable=false) private Instant generatedAt;
 @Lob @Column(nullable=false,columnDefinition="LONGBLOB") private byte[] pdf;
}
