package com.example.board.comment.service;

import com.example.board.comment.domain.Comment;
import com.example.board.comment.dto.CommentWithReplies;
import com.example.board.comment.repository.CommentRepository;
import com.example.board.post.domain.Post;
import com.example.board.post.repository.PostRepository;
import com.example.board.user.domain.Role;
import com.example.board.user.domain.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;

    @Transactional(readOnly = true)
    public List<Comment> getCommentsByPost(Long postId) {
        return commentRepository.findByPostIdOrderByCreatedAtAsc(postId);
    }

    @Transactional(readOnly = true)
    public List<CommentWithReplies> getCommentsWithReplies(Long postId) {
        List<Comment> rootComments = commentRepository.findByPostIdAndParentIsNullOrderByCreatedAtAsc(postId);
        return rootComments.stream()
                .map(comment -> new CommentWithReplies(
                        comment,
                        commentRepository.findByParentIdOrderByCreatedAtAsc(comment.getId())
                ))
                .toList();
    }

    @Transactional
    public Comment createComment(Long postId, String content, Long parentId, User currentUser) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new IllegalStateException("Post not found: " + postId));

        Comment parent = null;
        if (parentId != null) {
            parent = commentRepository.findById(parentId)
                    .orElseThrow(() -> new IllegalStateException("Parent comment not found: " + parentId));

            if (!parent.getPost().getId().equals(postId)) {
                throw new IllegalStateException("Parent comment does not belong to this post");
            }

            if (parent.getParent() != null) {
                throw new IllegalStateException("Cannot reply to a reply (max 1-level depth)");
            }
        }

        Comment comment = new Comment(post, currentUser, content, parent);
        return commentRepository.save(comment);
    }

    @Transactional
    public void deleteComment(Long commentId, User currentUser) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new IllegalStateException("Comment not found: " + commentId));

        boolean isAuthor = comment.getAuthor().getId().equals(currentUser.getId());
        boolean isAdmin = currentUser.getRole() == Role.ADMIN;

        if (!isAuthor && !isAdmin) {
            throw new IllegalStateException("Not authorized to delete this comment");
        }

        comment.markAsDeleted();
    }
}
