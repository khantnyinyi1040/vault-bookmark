package com.playground.vault.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "bookmarks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Bookmark extends BaseEntity {

    @Column(nullable = false)
    private UUID userId; // Links item strictly to a specific User

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String url;

    private String notes;
}