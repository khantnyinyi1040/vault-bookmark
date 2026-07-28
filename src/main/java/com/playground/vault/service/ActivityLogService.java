package com.playground.vault.service;

import com.playground.vault.entity.ActivityLog;
import com.playground.vault.repository.ActivityLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class ActivityLogService {

    private final ActivityLogRepository activityLogRepository;

    public ActivityLogService(ActivityLogRepository activityLogRepository) {
        this.activityLogRepository = activityLogRepository;
    }

    public void logAction(UUID userId, String action, String provider, HttpServletRequest request) {
        String clientIp = extractClientIp(request);
        String userAgent = request.getHeader("User-Agent");

        ActivityLog log = ActivityLog.builder()
                .userId(userId)
                .action(action)
                .provider(provider)
                .ipAddress(clientIp)
                .userAgent(userAgent)
                .build();

        activityLogRepository.save(log);
    }

    private String extractClientIp(HttpServletRequest request) {
        String xfHeader = request.getHeader("X-Forwarded-For");
        if (xfHeader == null) {
            return request.getRemoteAddr();
        }
        return xfHeader.split(",")[0]; // Handle proxies/load balancers
    }
}