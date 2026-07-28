package com.playground.vault.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "activity_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ActivityLog extends BaseEntity {

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private String action; // e.g., "LOGIN_SUCCESS", "CREATE_BOOKMARK"

    private String provider; // e.g., "GOOGLE", "LOCAL"

    private String ipAddress;

    private String userAgent;
}