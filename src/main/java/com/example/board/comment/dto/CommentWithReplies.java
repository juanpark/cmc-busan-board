package com.example.board.comment.dto;

import com.example.board.comment.domain.Comment;

import java.util.List;

public record CommentWithReplies(Comment comment, List<Comment> replies) {
}
