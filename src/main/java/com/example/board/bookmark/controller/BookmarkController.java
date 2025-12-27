package com.example.board.bookmark.controller;

import com.example.board.bookmark.service.BookmarkService;
import com.example.board.user.domain.User;
import com.example.board.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/bookmarks")
@RequiredArgsConstructor
public class BookmarkController {

    private final BookmarkService bookmarkService;
    private final UserService userService;

    @PostMapping("/toggle/{postId}")
    public ResponseEntity<Map<String, Boolean>> toggleBookmark(@PathVariable Long postId) {
        User currentUser = getCurrentUser();
        boolean bookmarked = bookmarkService.toggle(postId, currentUser);
        return ResponseEntity.ok(Map.of("bookmarked", bookmarked));
    }

    @GetMapping("/check/{postId}")
    public ResponseEntity<Map<String, Boolean>> checkBookmark(@PathVariable Long postId) {
        User currentUser = getCurrentUser();
        boolean bookmarked = bookmarkService.isBookmarked(postId, currentUser.getId());
        return ResponseEntity.ok(Map.of("bookmarked", bookmarked));
    }

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userService.findByEmail(email);
    }
}
