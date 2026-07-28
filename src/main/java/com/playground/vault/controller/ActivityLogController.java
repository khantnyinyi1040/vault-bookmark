package com.playground.vault.controller;

import com.playground.vault.entity.ActivityLog;
import com.playground.vault.entity.User;
import com.playground.vault.repository.ActivityLogRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/logs")
public class ActivityLogController {

    private final ActivityLogRepository activityLogRepository;

    public ActivityLogController(ActivityLogRepository activityLogRepository) {
        this.activityLogRepository = activityLogRepository;
    }

    @GetMapping("/me")
    public ResponseEntity<List<ActivityLog>> getMyLogs(@AuthenticationPrincipal User currentUser) {
        // Returns activity logs strictly belonging to the currently logged in user
        return ResponseEntity.ok(activityLogRepository.findByUserIdOrderByCreatedAtDesc(currentUser.getId()));
    }
}