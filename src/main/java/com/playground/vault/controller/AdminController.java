package com.playground.vault.controller;

import com.playground.vault.entity.ActivityLog;
import com.playground.vault.repository.ActivityLogRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final ActivityLogRepository activityLogRepository;

    public AdminController(ActivityLogRepository activityLogRepository) {
        this.activityLogRepository = activityLogRepository;
    }

    @GetMapping("/logs")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ActivityLog>> getAllSystemLogs() {
        // Returns activity logs across ALL users in the entire system
        return ResponseEntity.ok(activityLogRepository.findAll());
    }
}