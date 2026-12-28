package com.r4ai.controller;

import com.r4ai.dto.HybridSearchHit;
import com.r4ai.dto.PolicyCreateRequest;
import com.r4ai.model.PolicyDocument;
import com.r4ai.rag.HybridPolicyRagService;
import com.r4ai.repository.PolicyDocumentRepository;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/policies")
public class KnowledgeBaseController {

    private final PolicyDocumentRepository policyRepository;
    private final HybridPolicyRagService ragService;

    public KnowledgeBaseController(
            PolicyDocumentRepository policyRepository,
            HybridPolicyRagService ragService) {
        this.policyRepository = policyRepository;
        this.ragService = ragService;
    }

    @GetMapping
    public List<PolicyDocument> listPolicies() {
        return policyRepository.findAll();
    }

    @PostMapping
    public PolicyDocument upsertPolicy(@Valid @RequestBody PolicyCreateRequest request) {
        return ragService.saveAndIndexPolicy(
                request.sourceKey(),
                request.title(),
                request.category(),
                request.content()
        );
    }

    @PostMapping("/reindex")
    public Map<String, Object> reindexAll() {
        boolean ok = ragService.reindexAllPolicies();
        return Map.of("indexed", ok);
    }

    @GetMapping("/search")
    public List<HybridSearchHit> hybridSearch(
            @RequestParam("q") String query,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "topK", defaultValue = "4") int topK,
            @RequestParam(value = "threshold", defaultValue = "0.35") double threshold) {
        return ragService.search(query, category, topK, threshold);
    }
}
