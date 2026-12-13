package com.autocare.assignment.model;

import java.time.Instant;

public class TaskNote {

    private String authorId;
    private String authorName;
    private String note;
    private Instant createdAt = Instant.now();

    public TaskNote() {
    }

    public TaskNote(String authorId, String authorName, String note) {
        this.authorId = authorId;
        this.authorName = authorName;
        this.note = note;
        this.createdAt = Instant.now();
    }

    public String getAuthorId() {
        return authorId;
    }

    public void setAuthorId(String authorId) {
        this.authorId = authorId;
    }

    public String getAuthorName() {
        return authorName;
    }

    public void setAuthorName(String authorName) {
        this.authorName = authorName;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
