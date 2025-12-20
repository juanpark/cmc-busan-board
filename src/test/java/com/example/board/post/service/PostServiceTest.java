package com.example.board.post.service;

import com.example.board.post.domain.Post;
import com.example.board.post.repository.PostRepository;
import com.example.board.user.domain.User;
import com.example.board.user.repository.UserRepository;
import com.example.board.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * PostService BDD Test
 *
 * Narrative:
 * As a board user,
 * I want to create and delete posts,
 * So that I can share content and manage my own posts.
 *
 * Week 1 Design Notes:
 * - Posts use physical delete (not soft-delete) because Week 1 does not require
 *   post recovery, audit trails, or orphan comment handling.
 *
 * - ADMIN deletion tests are intentionally deferred because the User entity
 *   currently has no role-mutation method (e.g., promoteToAdmin()).
 *   The business rule exists in PostService, but we cannot create ADMIN users
 *   through proper domain methods in tests without modifying production code.
 *
 * TODO: Add ADMIN deletion tests once User entity supports role promotion.
 */
@SpringBootTest
@Transactional
class PostServiceTest {

    @Autowired
    private PostService postService;

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserService userService;

    private User author;
    private User otherUser;

    @BeforeEach
    void setUp() {
        postRepository.deleteAll();
        userRepository.deleteAll();

        // Create test users via UserService (respects domain invariants)
        author = userService.register("author@example.com", "password123", "Author");
        otherUser = userService.register("other@example.com", "password123", "OtherUser");
    }

    @Nested
    @DisplayName("Scenario: Post Creation")
    class PostCreation {

        @Test
        @DisplayName("Given authenticated user, When creating a post, Then post is saved with author")
        void createPostSuccess() {
            // Given
            String title = "Test Title";
            String content = "Test Content";

            // When
            Post post = postService.createPost(title, content, author);

            // Then
            assertThat(post.getId()).isNotNull();
            assertThat(post.getTitle()).isEqualTo(title);
            assertThat(post.getContent()).isEqualTo(content);
            assertThat(post.getAuthor().getId()).isEqualTo(author.getId());
            assertThat(post.getCreatedAt()).isNotNull();
        }
    }

    @Nested
    @DisplayName("Scenario: Post Deletion")
    class PostDeletion {

        @Test
        @DisplayName("Given post author, When deleting own post, Then deletion succeeds")
        void deleteOwnPostSuccess() {
            // Given
            Post post = postService.createPost("Title", "Content", author);
            Long postId = post.getId();

            // When
            postService.deletePost(postId, author);

            // Then
            Optional<Post> deleted = postRepository.findById(postId);
            assertThat(deleted).isEmpty();
        }

        @Test
        @DisplayName("Given non-author user, When deleting someone else's post, Then IllegalStateException is thrown")
        void deleteOtherUserPostFails() {
            // Given
            Post post = postService.createPost("Title", "Content", author);
            Long postId = post.getId();

            // When & Then
            assertThatThrownBy(() -> postService.deletePost(postId, otherUser))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("Given non-existent post ID, When deleting, Then IllegalStateException is thrown")
        void deleteNonExistentPostFails() {
            // Given
            Long nonExistentId = 9999L;

            // When & Then
            assertThatThrownBy(() -> postService.deletePost(nonExistentId, author))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Post not found");
        }

        /*
         * TODO: ADMIN deletion test - deferred
         *
         * Business Rule: ADMIN users can delete any post regardless of ownership.
         * This behavior is implemented in PostService.deletePost().
         *
         * Test is deferred because:
         * - User entity has no promoteToAdmin() or role-mutation method
         * - Cannot create ADMIN users through proper domain methods
         * - Adding such method requires production code change
         *
         * Once User supports role promotion, add:
         *
         * @Test
         * @DisplayName("Given admin user, When deleting someone else's post, Then deletion succeeds")
         * void adminCanDeleteAnyPost() {
         *     // Given
         *     User admin = userService.register("admin@example.com", "password123", "Admin");
         *     admin.promoteToAdmin();
         *     Post post = postService.createPost("Title", "Content", author);
         *     Long postId = post.getId();
         *
         *     // When
         *     postService.deletePost(postId, admin);
         *
         *     // Then
         *     Optional<Post> deleted = postRepository.findById(postId);
         *     assertThat(deleted).isEmpty();
         * }
         */
    }
}
