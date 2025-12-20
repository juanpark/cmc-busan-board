package com.example.board.auth.dto;

import com.example.board.user.domain.Role;
import com.example.board.user.domain.User;

import java.time.LocalDateTime;

public class UserResponse {

    private final Long id;
    private final String email;
    private final String nickname;
    private final Role role;
    private final LocalDateTime createdAt;

    private UserResponse(Long id, String email, String nickname, Role role, LocalDateTime createdAt) {
        this.id = id;
        this.email = email;
        this.nickname = nickname;
        this.role = role;
        this.createdAt = createdAt;
    }

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getNickname(),
                user.getRole(),
                user.getCreatedAt()
        );
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getNickname() {
        return nickname;
    }

    public Role getRole() {
        return role;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
