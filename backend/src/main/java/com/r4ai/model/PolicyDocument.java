package com.r4ai.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "policy_documents")
public class PolicyDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String sourceKey;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(nullable = false, length = 64)
    private String category;

    @Column(nullable = false, length = 8000)
    private String content;

    private boolean indexedInVectorStore;

    private Instant updatedAt;

    public PolicyDocument() {
    }

    public PolicyDocument(String sourceKey, String title, String category, String content, boolean indexedInVectorStore) {
        this.sourceKey = sourceKey;
        this.title = title;
        this.category = category;
        this.content = content;
        this.indexedInVectorStore = indexedInVectorStore;
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSourceKey() {
        return sourceKey;
    }

    public void setSourceKey(String sourceKey) {
        this.sourceKey = sourceKey;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public boolean isIndexedInVectorStore() {
        return indexedInVectorStore;
    }

    public void setIndexedInVectorStore(boolean indexedInVectorStore) {
        this.indexedInVectorStore = indexedInVectorStore;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
