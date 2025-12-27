package com.example.board.comment.controller;

import com.example.board.comment.domain.Comment;
import com.example.board.comment.service.CommentService;
import com.example.board.user.domain.User;
import com.example.board.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;
    private final UserService userService;

    @GetMapping
    public ResponseEntity<List<Comment>> getCommentsByPost(@RequestParam Long postId) {
        List<Comment> comments = commentService.getCommentsByPost(postId);
        return ResponseEntity.ok(comments);
    }

    @PostMapping
    public ResponseEntity<Comment> createComment(@RequestBody Map<String, Object> request) {
        User currentUser = getCurrentUser();

        Long postId = ((Number) request.get("postId")).longValue();
        String content = (String) request.get("content");
        Long parentId = null;
        if (request.get("parentId") != null) {
            parentId = ((Number) request.get("parentId")).longValue();
        }

        Comment comment = commentService.createComment(postId, content, parentId, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(comment);
    }

    @DeleteMapping("/{commentId}")
    public ResponseEntity<Void> deleteComment(@PathVariable Long commentId) {
        User currentUser = getCurrentUser();
        commentService.deleteComment(commentId, currentUser);
        return ResponseEntity.ok().build();
    }

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userService.findByEmail(email);
    }
}
