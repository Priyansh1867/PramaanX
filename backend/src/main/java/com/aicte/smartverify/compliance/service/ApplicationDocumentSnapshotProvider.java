package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.compliance.dto.DocumentSnapshot;
import com.aicte.smartverify.document.entity.Document;
import com.aicte.smartverify.document.entity.DocumentStatus;
import com.aicte.smartverify.document.entity.DocumentVersion;
import com.aicte.smartverify.document.repository.DocumentRepository;
import com.aicte.smartverify.document.repository.DocumentVersionRepository;
import com.aicte.smartverify.extraction.dto.ComplianceDocumentDto;
import com.aicte.smartverify.extraction.entity.ExtractedData;
import com.aicte.smartverify.extraction.repository.ExtractedDataRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Reads M2's documents, with the extraction of each current version, for the compliance engine. */
@Component
@RequiredArgsConstructor
public class ApplicationDocumentSnapshotProvider {

    private final DocumentRepository documents;
    private final DocumentVersionRepository versions;
    private final ExtractedDataRepository extractions;

    @Transactional(readOnly = true)
    public List<DocumentSnapshot> forApplication(Long applicationId) {
        return documents.findByApplicationIdOrderByCreatedAtDesc(applicationId).stream()
                .filter(d -> d.getStatus() != DocumentStatus.ARCHIVED)
                .map(this::snapshot)
                .toList();
    }

    private DocumentSnapshot snapshot(Document document) {
        Optional<DocumentVersion> version =
                versions.findByDocumentIdAndVersionNumber(document.getId(), document.getCurrentVersion());
        ExtractedData data = version.flatMap(v -> extractions
                        .findFirstByDocumentIdAndDocumentVersionIdOrderByCreatedAtDescIdDesc(document.getId(), v.getId()))
                .orElse(null);
        ComplianceDocumentDto dto = ComplianceDocumentDto.from(document, data, LocalDate.now());
        return new DocumentSnapshot(dto.documentId(), dto.documentTypeCode(), dto.expiryDate(),
                // A missing date is only trusted if the file was read well or a person checked it.
                dto.manualReviewRequired() && (data == null || !data.isManuallyEdited()),
                version.map(DocumentVersion::getCreatedAt).orElse(null));
    }
}
