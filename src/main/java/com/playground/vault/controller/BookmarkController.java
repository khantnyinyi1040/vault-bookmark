package com.playground.vault.controller;

import com.playground.vault.dto.BookmarkRequestDto;
import com.playground.vault.dto.BookmarkResponseDto;
import com.playground.vault.entity.User;
import com.playground.vault.service.BookmarkService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/bookmarks")
public class BookmarkController {

    private final BookmarkService bookmarkService;

    public BookmarkController(BookmarkService bookmarkService) {
        this.bookmarkService = bookmarkService;
    }

    @PostMapping
    public ResponseEntity<BookmarkResponseDto> createBookmark(@RequestBody BookmarkRequestDto request,
                                                           @AuthenticationPrincipal User currentUser,
                                                           HttpServletRequest httpRequest) {
        return ResponseEntity.ok(bookmarkService.createBookmark(request, currentUser, httpRequest));
    }

    @GetMapping
    public ResponseEntity<List<BookmarkResponseDto>> getBookmarks(@AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(bookmarkService.getUserBookmarks(currentUser));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteBookmark(@PathVariable UUID id,
                                                 @AuthenticationPrincipal User currentUser,
                                                 HttpServletRequest httpRequest) {
        bookmarkService.deleteBookmark(id, currentUser, httpRequest);
        return ResponseEntity.ok("Bookmark deleted successfully");
    }
}