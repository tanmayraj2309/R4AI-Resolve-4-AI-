package com.r4ai.rag;

import com.r4ai.dto.HybridSearchHit;
import com.r4ai.model.PolicyDocument;
import com.r4ai.repository.PolicyDocumentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Advanced RAG service implementing:
 * 1) TokenTextSplitter document chunking with metadata
 * 2) Semantic VectorStore retrieval with threshold &amp; metadata filter
 * 3) Lexical keyword scoring + Reciprocal Rank Fusion (RRF) (Lecture 12)
 */
@Service
public class HybridPolicyRagService {

    private static final Logger log = LoggerFactory.getLogger(HybridPolicyRagService.class);
    private static final Pattern NON_ALNUM = Pattern.compile("[^a-z0-9]+");
    private static final Set<String> STOP_WORDS = Set.of(
            "the", "is", "are", "was", "were", "can", "could", "would", "should", "what", "when", "where",
            "how", "for", "with", "from", "that", "this", "after", "within", "and", "or", "my", "our", "you",
            "your", "days", "day", "about", "does", "have", "has", "into", "they", "them", "will"
    );
    private static final int RRF_K = 60;

    private final VectorStore vectorStore;
    private final PolicyDocumentRepository policyRepository;
    private final TokenTextSplitter textSplitter;
    private final int defaultTopK;
    private final double defaultSimilarityThreshold;

    public HybridPolicyRagService(
            VectorStore vectorStore,
            PolicyDocumentRepository policyRepository,
            @Value("${r4ai.rag.top-k:4}") int defaultTopK,
            @Value("${r4ai.rag.similarity-threshold:0.35}") double defaultSimilarityThreshold) {
        this.vectorStore = vectorStore;
        this.policyRepository = policyRepository;
        this.textSplitter = TokenTextSplitter.builder()
                .withChunkSize(250)
                .withMinChunkSizeChars(50)
                .withMinChunkLengthToEmbed(5)
                .withMaxNumChunks(1000)
                .withKeepSeparator(true)
                .build();
        this.defaultTopK = defaultTopK;
        this.defaultSimilarityThreshold = defaultSimilarityThreshold;
    }

    public boolean reindexAllPolicies() {
        List<PolicyDocument> policies = policyRepository.findAll();
        if (policies.isEmpty()) {
            return true;
        }
        try {
            List<Document> rawDocs = policies.stream()
                    .map(p -> new Document(
                            p.getContent(),
                            Map.of(
                                    "sourceKey", p.getSourceKey(),
                                    "title", p.getTitle(),
                                    "category", p.getCategory()
                            )
                    ))
                    .toList();
            List<Document> chunks = textSplitter.apply(rawDocs);
            vectorStore.add(chunks);
            policies.forEach(p -> p.setIndexedInVectorStore(true));
            policyRepository.saveAll(policies);
            log.info("Indexed {} policy documents ({} chunks) into VectorStore.", policies.size(), chunks.size());
            return true;
        } catch (Exception ex) {
            log.warn("VectorStore indexing skipped/failed (check OPENAI_API_KEY). Falling back to lexical search. Cause: {}", ex.getMessage());
            return false;
        }
    }

    public PolicyDocument saveAndIndexPolicy(String sourceKey, String title, String category, String content) {
        PolicyDocument entity = policyRepository.findBySourceKey(sourceKey)
                .orElseGet(PolicyDocument::new);
        entity.setSourceKey(sourceKey);
        entity.setTitle(title);
        entity.setCategory(category.toUpperCase(Locale.ROOT));
        entity.setContent(content);
        entity.setUpdatedAt(java.time.Instant.now());

        boolean indexed = false;
        try {
            Document doc = new Document(
                    content,
                    Map.of(
                            "sourceKey", sourceKey,
                            "title", title,
                            "category", entity.getCategory()
                    )
            );
            vectorStore.add(textSplitter.apply(List.of(doc)));
            indexed = true;
        } catch (Exception ex) {
            log.warn("Could not embed policy '{}' into VectorStore yet: {}", sourceKey, ex.getMessage());
        }
        entity.setIndexedInVectorStore(indexed);
        return policyRepository.save(entity);
    }

    public List<HybridSearchHit> search(String query, String categoryFilter, Integer topKOverride, Double thresholdOverride) {
        int topK = topKOverride != null && topKOverride > 0 ? topKOverride : defaultTopK;
        double threshold = thresholdOverride != null ? thresholdOverride : defaultSimilarityThreshold;

        List<PolicyDocument> allPolicies = (categoryFilter != null && !categoryFilter.isBlank())
                ? policyRepository.findByCategoryIgnoreCase(categoryFilter.trim())
                : policyRepository.findAll();

        Map<String, PolicyDocument> byKey = allPolicies.stream()
                .collect(Collectors.toMap(PolicyDocument::getSourceKey, p -> p, (a, b) -> a, LinkedHashMap::new));

        List<String> vectorRankedKeys = new ArrayList<>();
        Map<String, Double> vectorScores = new HashMap<>();
        try {
            SearchRequest.Builder reqBuilder = SearchRequest.builder()
                    .query(query)
                    .topK(Math.max(topK * 2, 6))
                    .similarityThreshold(threshold);
            if (categoryFilter != null && !categoryFilter.isBlank()) {
                String safeCat = categoryFilter.trim().replace("'", "");
                reqBuilder.filterExpression("category == '" + safeCat.toUpperCase(Locale.ROOT) + "'");
            }
            List<Document> semanticDocs = vectorStore.similaritySearch(reqBuilder.build());
            if (semanticDocs != null) {
                for (Document doc : semanticDocs) {
                    Object keyObj = doc.getMetadata().get("sourceKey");
                    if (keyObj == null) {
                        continue;
                    }
                    String key = keyObj.toString();
                    double score = doc.getScore() != null ? doc.getScore() : 0.75;
                    if (!vectorRankedKeys.contains(key)) {
                        vectorRankedKeys.add(key);
                        vectorScores.put(key, score);
                    } else {
                        vectorScores.merge(key, score, Math::max);
                    }
                }
            }
        } catch (Exception ex) {
            log.debug("Semantic vector search unavailable, using lexical retrieval only: {}", ex.getMessage());
        }

        // Lexical keyword ranking (BM25-inspired term overlap + title boost)
        List<String> tokens = tokenize(query);
        Map<String, Double> keywordScores = new HashMap<>();
        for (PolicyDocument policy : allPolicies) {
            double score = computeKeywordScore(tokens, policy);
            if (score > 0.0) {
                keywordScores.put(policy.getSourceKey(), score);
            }
        }

        List<String> keywordRankedKeys = keywordScores.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .map(Map.Entry::getKey)
                .toList();

        // Reciprocal Rank Fusion (RRF): combine semantic and lexical rank lists
        Map<String, Double> rrfScores = new HashMap<>();
        for (int i = 0; i < vectorRankedKeys.size(); i++) {
            String key = vectorRankedKeys.get(i);
            rrfScores.merge(key, 1.0 / (RRF_K + i + 1), Double::sum);
        }
        for (int i = 0; i < keywordRankedKeys.size(); i++) {
            String key = keywordRankedKeys.get(i);
            rrfScores.merge(key, 1.0 / (RRF_K + i + 1), Double::sum);
        }

        return rrfScores.entrySet().stream()
                .filter(e -> byKey.containsKey(e.getKey()))
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .limit(topK)
                .map(entry -> {
                    PolicyDocument doc = byKey.get(entry.getKey());
                    return new HybridSearchHit(
                            doc.getSourceKey(),
                            doc.getTitle(),
                            doc.getCategory(),
                            doc.getContent().trim(),
                            round4(vectorScores.getOrDefault(doc.getSourceKey(), 0.0)),
                            round4(keywordScores.getOrDefault(doc.getSourceKey(), 0.0)),
                            round4(entry.getValue())
                    );
                })
                .sorted(Comparator.comparingDouble(HybridSearchHit::rrfScore).reversed())
                .toList();
    }

    public String formatContextBlock(List<HybridSearchHit> hits) {
        if (hits == null || hits.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (HybridSearchHit hit : hits) {
            sb.append("<policy source=\"").append(hit.sourceKey())
              .append("\" category=\"").append(hit.category()).append("\">\n")
              .append(hit.title()).append("\n")
              .append(hit.snippet()).append("\n")
              .append("</policy>\n");
        }
        return sb.toString();
    }

    List<String> tokenize(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        String[] parts = NON_ALNUM.split(text.toLowerCase(Locale.ROOT));
        List<String> result = new ArrayList<>();
        for (String part : parts) {
            if (part.length() >= 2 && !STOP_WORDS.contains(part)) {
                result.add(part);
            }
        }
        return result;
    }

    double computeKeywordScore(List<String> queryTokens, PolicyDocument policy) {
        if (queryTokens.isEmpty()) {
            return 0.0;
        }
        String titleLower = policy.getTitle().toLowerCase(Locale.ROOT);
        String categoryLower = policy.getCategory().toLowerCase(Locale.ROOT);
        String bodyLower = policy.getContent().toLowerCase(Locale.ROOT);

        double score = 0.0;
        for (String token : queryTokens) {
            if (titleLower.contains(token) || categoryLower.contains(token)) {
                score += 2.0;
            }
            if (bodyLower.contains(token)) {
                score += 1.0;
            }
        }
        return score / queryTokens.size();
    }

    private double round4(double value) {
        return Math.round(value * 10000.0) / 10000.0;
    }
}
