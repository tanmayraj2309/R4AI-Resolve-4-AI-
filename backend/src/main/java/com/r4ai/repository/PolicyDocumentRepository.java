package com.r4ai.repository;

import com.r4ai.model.PolicyDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PolicyDocumentRepository extends JpaRepository<PolicyDocument, Long> {
    Optional<PolicyDocument> findBySourceKey(String sourceKey);
    List<PolicyDocument> findByCategoryIgnoreCase(String category);
}
