package com.example.board.post.domain;

public enum Category {
    GENERAL("General"),
    BUG("Bug"),
    FEATURE("Feature"),
    QUESTION("Question");

    private final String displayName;

    Category(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
