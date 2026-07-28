package com.playground.vault.service;

import com.playground.vault.dto.BookmarkRequestDto;
import com.playground.vault.dto.BookmarkResponseDto;
import com.playground.vault.entity.Bookmark;
import com.playground.vault.entity.User;
import com.playground.vault.repository.BookmarkRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class BookmarkService {

    private final BookmarkRepository bookmarkRepository;
    private final ActivityLogService activityLogService;

    public BookmarkService(BookmarkRepository bookmarkRepository, ActivityLogService activityLogService) {
        this.bookmarkRepository = bookmarkRepository;
        this.activityLogService = activityLogService;
    }

    public BookmarkResponseDto createBookmark(BookmarkRequestDto request, User currentUser, HttpServletRequest httpRequest) {
        Bookmark bookmark = Bookmark.builder()
                .userId(currentUser.getId()) // Scope bookmark strictly to current user
                .title(request.getTitle())
                .url(request.getUrl())
                .notes(request.getNotes())
                .build();

        Bookmark saved = bookmarkRepository.save(bookmark);

        // Audit log event
        activityLogService.logAction(currentUser.getId(), "CREATE_BOOKMARK", currentUser.getProvider().name(), httpRequest);

        return mapToResponse(saved);
    }

    public List<BookmarkResponseDto> getUserBookmarks(User currentUser) {
        // Query strictly by current user ID to enforce data isolation
        return bookmarkRepository.findByUserId(currentUser.getId())
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public void deleteBookmark(UUID bookmarkId, User currentUser, HttpServletRequest httpRequest) {
        // Find bookmark ensuring it belongs to current user
        Bookmark bookmark = bookmarkRepository.findByIdAndUserId(bookmarkId, currentUser.getId())
                .orElseThrow(() -> new RuntimeException("Bookmark not found or access denied"));

        bookmarkRepository.delete(bookmark);

        // Audit log event
        activityLogService.logAction(currentUser.getId(), "DELETE_BOOKMARK", currentUser.getProvider().name(), httpRequest);
    }

    private BookmarkResponseDto mapToResponse(Bookmark bookmark) {
        return BookmarkResponseDto.builder()
                .id(bookmark.getId())
                .title(bookmark.getTitle())
                .url(bookmark.getUrl())
                .notes(bookmark.getNotes())
                .createdAt(bookmark.getCreatedAt())
                .build();
    }
}