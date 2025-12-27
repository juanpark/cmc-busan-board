package com.example.board.post.service;

import com.example.board.post.domain.Category;
import com.example.board.post.domain.Post;
import com.example.board.post.repository.PostRepository;
import com.example.board.user.domain.Role;
import com.example.board.user.domain.User;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PostService {

    private final PostRepository postRepository;
    private static final Sort CREATED_AT_DESC = Sort.by(Sort.Direction.DESC, "createdAt");

    @Transactional(readOnly = true)
    public List<Post> getAllPosts() {
        return postRepository.findAll(CREATED_AT_DESC);
    }

    @Transactional(readOnly = true)
    public List<Post> getPostsByCategory(Category category) {
        return postRepository.findByCategory(category, CREATED_AT_DESC);
    }

    @Transactional(readOnly = true)
    public Post getPost(Long postId) {
        return postRepository.findById(postId)
                .orElseThrow(() -> new IllegalStateException("Post not found: " + postId));
    }

    @Transactional
    public Post createPost(String title, String content, User author) {
        Post post = new Post(title, content, author);
        return postRepository.save(post);
    }

    @Transactional
    public Post createPost(String title, String content, User author, Category category) {
        Post post = new Post(title, content, author, category);
        return postRepository.save(post);
    }

    @Transactional
    public void deletePost(Long postId, User currentUser) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new IllegalStateException("Post not found: " + postId));

        boolean isAuthor = post.getAuthor().getId().equals(currentUser.getId());
        boolean isAdmin = currentUser.getRole() == Role.ADMIN;

        if (!isAuthor && !isAdmin) {
            throw new IllegalStateException("Not authorized to delete this post");
        }

        postRepository.delete(post);
    }
}
