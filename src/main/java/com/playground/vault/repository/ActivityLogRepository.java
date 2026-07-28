package com.playground.vault.repository;

import com.playground.vault.entity.ActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ActivityLogRepository extends JpaRepository<ActivityLog, UUID> {
    // Orders by the BaseEntity 'createdAt' field
    List<ActivityLog> findByUserIdOrderByCreatedAtDesc(UUID userId);
}