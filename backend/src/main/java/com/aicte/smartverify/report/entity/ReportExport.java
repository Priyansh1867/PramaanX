package com.aicte.smartverify.report.entity;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import org.hibernate.annotations.Immutable;
@Entity @Immutable @Getter @Builder @NoArgsConstructor @AllArgsConstructor
@Table(name="report_exports")
public class ReportExport {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="report_id",nullable=false) private ValidationReport report;
 @Column(nullable=false) private Long actorUserId;
 @Column(nullable=false) private Instant generatedAt;
 @Column(nullable=false) private long byteSize;
 @Column(nullable=false,length=100) private String fileName;
}
