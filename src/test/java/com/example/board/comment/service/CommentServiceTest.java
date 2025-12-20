package com.example.board.comment.service;

import com.example.board.comment.domain.Comment;
import com.example.board.comment.repository.CommentRepository;
import com.example.board.post.domain.Post;
import com.example.board.post.repository.PostRepository;
import com.example.board.post.service.PostService;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * CommentService BDD Test
 *
 * Narrative:
 * As a board user,
 * I want to create comments on posts and reply to other comments,
 * So that I can participate in discussions.
 *
 * Week 1 Design Notes:
 * - Comments use soft-delete (deleted flag + content replacement) instead of physical delete.
 *   This preserves the comment tree structure and prevents orphaned replies.
 *   Deleted comments remain in DB with content = "[deleted]" so reply chains stay intact.
 *
 * - ADMIN deletion tests are intentionally deferred because the User entity
 *   currently has no role-mutation method (e.g., promoteToAdmin()).
 *
 * TODO: Add ADMIN deletion tests once User entity supports role promotion.
 */
@SpringBootTest
@Transactional
class CommentServiceTest {

    @Autowired
    private CommentService commentService;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private PostService postService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserService userService;

    private User author;
    private User otherUser;
    private Post post;

    @BeforeEach
    void setUp() {
        commentRepository.deleteAll();
        postRepository.deleteAll();
        userRepository.deleteAll();

        // Create test users via UserService (respects domain invariants)
        author = userService.register("author@example.com", "password123", "Author");
        otherUser = userService.register("other@example.com", "password123", "OtherUser");

        // Create a post for comments
        post = postService.createPost("Test Post", "Post Content", author);
    }

    @Nested
    @DisplayName("Scenario: Comment Creation")
    class CommentCreation {

        @Test
        @DisplayName("Given authenticated user and existing post, When creating a root comment, Then comment is saved with author and post")
        void createRootCommentSuccess() {
            // Given
            String content = "This is a root comment";

            // When
            Comment comment = commentService.createComment(post.getId(), content, null, author);

            // Then
            assertThat(comment.getId()).isNotNull();
            assertThat(comment.getContent()).isEqualTo(content);
            assertThat(comment.getAuthor().getId()).isEqualTo(author.getId());
            assertThat(comment.getPost().getId()).isEqualTo(post.getId());
            assertThat(comment.getParent()).isNull();
            assertThat(comment.isDeleted()).isFalse();
            assertThat(comment.getCreatedAt()).isNotNull();
        }

        @Test
        @DisplayName("Given authenticated user, existing post, and existing comment, When creating a reply comment, Then comment is saved with parent comment")
        void createReplyCommentSuccess() {
            // Given
            Comment parentComment = commentService.createComment(post.getId(), "Parent comment", null, author);
            String replyContent = "This is a reply";

            // When
            Comment reply = commentService.createComment(post.getId(), replyContent, parentComment.getId(), otherUser);

            // Then
            assertThat(reply.getId()).isNotNull();
            assertThat(reply.getContent()).isEqualTo(replyContent);
            assertThat(reply.getAuthor().getId()).isEqualTo(otherUser.getId());
            assertThat(reply.getPost().getId()).isEqualTo(post.getId());
            assertThat(reply.getParent()).isNotNull();
            assertThat(reply.getParent().getId()).isEqualTo(parentComment.getId());
        }

        @Test
        @DisplayName("Given existing reply comment, When creating a reply to that reply, Then IllegalStateException is thrown")
        void createNestedReplyFails() {
            // Given
            Comment parentComment = commentService.createComment(post.getId(), "Parent comment", null, author);
            Comment replyComment = commentService.createComment(post.getId(), "Reply comment", parentComment.getId(), author);

            // When & Then
            assertThatThrownBy(() -> commentService.createComment(post.getId(), "Nested reply", replyComment.getId(), otherUser))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("Given non-existent post ID, When creating a comment, Then IllegalStateException is thrown")
        void createCommentOnNonExistentPostFails() {
            // Given
            Long nonExistentPostId = 9999L;

            // When & Then
            assertThatThrownBy(() -> commentService.createComment(nonExistentPostId, "Comment", null, author))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("Given non-existent parent comment ID, When creating a reply, Then IllegalStateException is thrown")
        void createReplyToNonExistentCommentFails() {
            // Given
            Long nonExistentParentId = 9999L;

            // When & Then
            assertThatThrownBy(() -> commentService.createComment(post.getId(), "Reply", nonExistentParentId, author))
                    .isInstanceOf(IllegalStateException.class);
        }
    }

    @Nested
    @DisplayName("Scenario: Comment Deletion (Soft Delete)")
    class CommentDeletion {

        @Test
        @DisplayName("Given comment author, When deleting own comment, Then comment is marked as deleted")
        void deleteOwnCommentSuccess() {
            // Given
            Comment comment = commentService.createComment(post.getId(), "Comment to delete", null, author);
            Long commentId = comment.getId();

            // When
            commentService.deleteComment(commentId, author);

            // Then
            Comment deleted = commentRepository.findById(commentId).orElseThrow();
            assertThat(deleted.isDeleted()).isTrue();
            assertThat(deleted.getContent()).isEqualTo("[deleted]");
        }

        @Test
        @DisplayName("Given non-author user, When deleting someone else's comment, Then IllegalStateException is thrown")
        void deleteOtherUserCommentFails() {
            // Given
            Comment comment = commentService.createComment(post.getId(), "Author's comment", null, author);
            Long commentId = comment.getId();

            // When & Then
            assertThatThrownBy(() -> commentService.deleteComment(commentId, otherUser))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("Given non-existent comment ID, When deleting, Then IllegalStateException is thrown")
        void deleteNonExistentCommentFails() {
            // Given
            Long nonExistentId = 9999L;

            // When & Then
            assertThatThrownBy(() -> commentService.deleteComment(nonExistentId, author))
                    .isInstanceOf(IllegalStateException.class);
        }

        /*
         * TODO: ADMIN deletion test - deferred
         *
         * Business Rule: ADMIN users can delete any comment regardless of ownership.
         * This behavior is implemented in CommentService.deleteComment().
         *
         * Test is deferred because:
         * - User entity has no promoteToAdmin() or role-mutation method
         * - Cannot create ADMIN users through proper domain methods
         * - Adding such method requires production code change
         *
         * Once User supports role promotion, add:
         *
         * @Test
         * @DisplayName("Given admin user, When deleting someone else's comment, Then deletion succeeds")
         * void adminCanDeleteAnyComment() {
         *     // Given
         *     User admin = userService.register("admin@example.com", "password123", "Admin");
         *     admin.promoteToAdmin();
         *     Comment comment = commentService.createComment(post.getId(), "Author's comment", null, author);
         *     Long commentId = comment.getId();
         *
         *     // When
         *     commentService.deleteComment(commentId, admin);
         *
         *     // Then
         *     Comment deleted = commentRepository.findById(commentId).orElseThrow();
         *     assertThat(deleted.isDeleted()).isTrue();
         *     assertThat(deleted.getContent()).isEqualTo("[deleted]");
         * }
         */
    }
}
