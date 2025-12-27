package com.example.board.web.controller;

import com.example.board.bookmark.service.BookmarkService;
import com.example.board.comment.dto.CommentWithReplies;
import com.example.board.comment.service.CommentService;
import com.example.board.common.exception.DuplicateEmailException;
import com.example.board.post.domain.Category;
import com.example.board.post.domain.Post;
import com.example.board.post.service.PostService;
import com.example.board.user.domain.User;
import com.example.board.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Collections;
import java.util.List;
import java.util.Set;

@Controller
@RequiredArgsConstructor
public class PageController {

    private final PostService postService;
    private final CommentService commentService;
    private final UserService userService;
    private final BookmarkService bookmarkService;

    // ==================== Auth Pages ====================

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @GetMapping("/signup")
    public String signupPage() {
        return "signup";
    }

    @PostMapping("/signup")
    public String signup(@RequestParam String email,
                         @RequestParam String password,
                         @RequestParam String confirmPassword,
                         @RequestParam String nickname,
                         RedirectAttributes redirectAttributes) {
        // Validate password match
        if (!password.equals(confirmPassword)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Passwords do not match");
            return "redirect:/signup";
        }

        try {
            userService.register(email, password, nickname);
            return "redirect:/login?signup";
        } catch (DuplicateEmailException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Email already exists");
            return "redirect:/signup";
        }
    }

    // ==================== Board Pages ====================

    @GetMapping({"/", "/board"})
    public String boardPage(@RequestParam(required = false) String category, Model model) {
        List<Post> posts;
        Category selectedCategory = null;

        if (category != null && !category.isEmpty()) {
            try {
                selectedCategory = Category.valueOf(category.toUpperCase());
                posts = postService.getPostsByCategory(selectedCategory);
            } catch (IllegalArgumentException e) {
                posts = postService.getAllPosts();
            }
        } else {
            posts = postService.getAllPosts();
        }

        Set<Long> bookmarkedPostIds = getBookmarkedPostIds();
        model.addAttribute("posts", posts);
        model.addAttribute("bookmarkedPostIds", bookmarkedPostIds);
        model.addAttribute("categories", Category.values());
        model.addAttribute("selectedCategory", selectedCategory);
        return "board";
    }

    @GetMapping("/bookmarks")
    public String bookmarksPage(@RequestParam(required = false) String category, Model model) {
        User currentUser = getCurrentUser();
        List<Post> posts;
        Category selectedCategory = null;

        if (category != null && !category.isEmpty()) {
            try {
                selectedCategory = Category.valueOf(category.toUpperCase());
                posts = bookmarkService.getBookmarkedPostsByCategory(currentUser.getId(), selectedCategory);
            } catch (IllegalArgumentException e) {
                posts = bookmarkService.getBookmarkedPosts(currentUser.getId());
            }
        } else {
            posts = bookmarkService.getBookmarkedPosts(currentUser.getId());
        }

        model.addAttribute("posts", posts);
        model.addAttribute("bookmarkedPostIds", posts.stream().map(Post::getId).collect(java.util.stream.Collectors.toSet()));
        model.addAttribute("selectedCategory", selectedCategory);
        return "bookmarks";
    }

    // ==================== Post Pages ====================

    @GetMapping("/posts/new")
    public String newPostPage(Model model) {
        model.addAttribute("categories", Category.values());
        return "post-form";
    }

    @PostMapping("/posts")
    public String createPost(@RequestParam String title,
                             @RequestParam String content,
                             @RequestParam String category,
                             RedirectAttributes redirectAttributes) {
        User currentUser = getCurrentUser();
        Category cat = Category.valueOf(category.toUpperCase());
        Post post = postService.createPost(title, content, currentUser, cat);
        redirectAttributes.addFlashAttribute("successMessage", "Post created successfully");
        return "redirect:/posts/" + post.getId();
    }

    @GetMapping("/posts/{postId}")
    public String postDetailPage(@PathVariable Long postId, Model model, RedirectAttributes redirectAttributes) {
        try {
            Post post = postService.getPost(postId);
            List<CommentWithReplies> commentsWithReplies = commentService.getCommentsWithReplies(postId);

            // Check if current user is the author
            boolean isAuthor = false;
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
                isAuthor = post.getAuthor().getEmail().equals(auth.getName());
            }

            boolean isBookmarked = isAuthenticated() && bookmarkService.isBookmarked(postId, getCurrentUser().getId());

            model.addAttribute("post", post);
            model.addAttribute("commentsWithReplies", commentsWithReplies);
            model.addAttribute("isAuthor", isAuthor);
            model.addAttribute("isBookmarked", isBookmarked);
            return "post-detail";
        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Post not found");
            return "redirect:/board";
        }
    }

    @PostMapping("/posts/{postId}/delete")
    public String deletePost(@PathVariable Long postId, RedirectAttributes redirectAttributes) {
        try {
            User currentUser = getCurrentUser();
            postService.deletePost(postId, currentUser);
            redirectAttributes.addFlashAttribute("successMessage", "Post deleted successfully");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to delete post: " + e.getMessage());
            return "redirect:/posts/" + postId;
        }
        return "redirect:/board";
    }

    // ==================== Comment Actions ====================

    @PostMapping("/posts/{postId}/comments")
    public String createComment(@PathVariable Long postId,
                                @RequestParam String content,
                                @RequestParam(required = false) Long parentId,
                                RedirectAttributes redirectAttributes) {
        User currentUser = getCurrentUser();
        commentService.createComment(postId, content, parentId, currentUser);
        redirectAttributes.addFlashAttribute("successMessage", parentId != null ? "Reply added" : "Comment added");
        return "redirect:/posts/" + postId;
    }

    @PostMapping("/comments/{commentId}/delete")
    public String deleteComment(@PathVariable Long commentId,
                                @RequestParam Long postId,
                                RedirectAttributes redirectAttributes) {
        User currentUser = getCurrentUser();
        commentService.deleteComment(commentId, currentUser);
        redirectAttributes.addFlashAttribute("successMessage", "Comment deleted");
        return "redirect:/posts/" + postId;
    }

    // ==================== Helper Methods ====================

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userService.findByEmail(email);
    }

    private boolean isAuthenticated() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName());
    }

    private Set<Long> getBookmarkedPostIds() {
        if (!isAuthenticated()) {
            return Collections.emptySet();
        }
        return bookmarkService.getBookmarkedPostIds(getCurrentUser().getId());
    }
}
