package com.example.board.bookmark.service;

import com.example.board.bookmark.domain.Bookmark;
import com.example.board.bookmark.repository.BookmarkRepository;
import com.example.board.post.domain.Category;
import com.example.board.post.domain.Post;
import com.example.board.post.repository.PostRepository;
import com.example.board.user.domain.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BookmarkService {

    private final BookmarkRepository bookmarkRepository;
    private final PostRepository postRepository;

    @Transactional
    public boolean toggle(Long postId, User user) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new IllegalStateException("Post not found: " + postId));

        Optional<Bookmark> existing = bookmarkRepository.findByUserIdAndPostId(user.getId(), postId);

        if (existing.isPresent()) {
            bookmarkRepository.delete(existing.get());
            return false;
        } else {
            Bookmark bookmark = new Bookmark(user, post);
            bookmarkRepository.save(bookmark);
            return true;
        }
    }

    @Transactional(readOnly = true)
    public boolean isBookmarked(Long postId, Long userId) {
        return bookmarkRepository.existsByUserIdAndPostId(userId, postId);
    }

    @Transactional(readOnly = true)
    public List<Post> getBookmarkedPosts(Long userId) {
        return bookmarkRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(Bookmark::getPost)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<Post> getBookmarkedPostsByCategory(Long userId, Category category) {
        return getBookmarkedPosts(userId).stream()
                .filter(post -> post.getCategory() == category)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Set<Long> getBookmarkedPostIds(Long userId) {
        return bookmarkRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(bookmark -> bookmark.getPost().getId())
                .collect(Collectors.toSet());
    }
}
