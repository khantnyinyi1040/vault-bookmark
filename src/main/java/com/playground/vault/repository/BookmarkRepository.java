package com.playground.vault.repository;

import com.playground.vault.entity.Bookmark;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BookmarkRepository extends JpaRepository<Bookmark, UUID> {

    List<Bookmark> findByUserId(UUID userId);
    Optional<Bookmark> findByIdAndUserId(UUID id, UUID userId);
}

