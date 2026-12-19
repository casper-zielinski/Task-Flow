package com.taskflow.taskflow.controller.backup;

import com.taskflow.taskflow.dto.BackupResponse;
import com.taskflow.taskflow.service.BackupService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/backup")
public class BackupController {

    private final BackupService backupService;

    public BackupController(BackupService backupService) {
        this.backupService = backupService;
    }

    @GetMapping
    public ResponseEntity<BackupResponse> downloadBackup() {
        BackupResponse backup = backupService.createBackup();
        ContentDisposition attachment = ContentDisposition.attachment()
                .filename(BackupService.fileName(backup.createdAt()))
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, attachment.toString())
                .body(backup);
    }
}
