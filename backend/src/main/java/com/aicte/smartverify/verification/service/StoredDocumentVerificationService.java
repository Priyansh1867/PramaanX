package com.aicte.smartverify.verification.service;

import com.aicte.smartverify.activity.service.WorkspaceAccess;
import com.aicte.smartverify.auth.entity.User;
import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.document.entity.Document;
import com.aicte.smartverify.document.repository.DocumentRepository;
import com.aicte.smartverify.document.service.LocalStorageService;
import com.aicte.smartverify.verification.dto.VerificationRecordResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;

/** Runs the QR check on the file M2 stored, so the caller cannot substitute another file. */
@Service
@RequiredArgsConstructor
public class StoredDocumentVerificationService {

    private final DocumentRepository documents;
    private final LocalStorageService storage;
    private final WorkspaceAccess access;
    private final VerificationService verificationService;

    @Transactional
    public VerificationRecordResponse verify(Long documentId, Authentication authentication) {
        User user = access.currentUser(authentication);
        Document document = documents.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document", "id", documentId));
        access.requireApplication(document.getApplicationId(), user);
        byte[] content;
        try {
            content = Files.readAllBytes(storage.resolveSafePath(document.getStorageKey()));
        } catch (IOException ex) {
            throw new ResourceNotFoundException("Stored file", "documentId", documentId);
        }
        return verificationService.verifyUploadedFile(documentId, document.getApplicationId(),
                document.getOriginalFilename(), document.getMimeType(), content, null, null);
    }
}
