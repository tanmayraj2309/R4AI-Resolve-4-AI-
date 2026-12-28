package com.r4ai.rag;

import com.r4ai.model.PolicyDocument;
import com.r4ai.repository.PolicyDocumentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HybridPolicyRagServiceTest {

    @Test
    void ranksMatchingElectronicsPolicyHighestViaLexicalFallback() {
        VectorStore vectorStore = mock(VectorStore.class);
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenThrow(new RuntimeException("No API key in unit test"));

        PolicyDocumentRepository repo = mock(PolicyDocumentRepository.class);
        PolicyDocument general = new PolicyDocument(
                "general-return-policy",
                "General Return Policy",
                "RETURNS",
                "Standard apparel items can be returned within 30 days.",
                false
        );
        PolicyDocument electronics = new PolicyDocument(
                "electronics-return-policy",
                "Electronics Return Policy",
                "ELECTRONICS",
                "Electronic items like headphones and monitors have a strict 7-day return window.",
                false
        );
        when(repo.findAll()).thenReturn(List.of(general, electronics));

        HybridPolicyRagService service = new HybridPolicyRagService(vectorStore, repo, 4, 0.35);
        var hits = service.search("Can I return my electronics headphones after 10 days?", null, 2, 0.35);

        assertThat(hits).isNotEmpty();
        assertThat(hits.get(0).sourceKey()).isEqualTo("electronics-return-policy");
    }
}
