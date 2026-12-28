package com.r4ai.rag;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.AbstractEmbeddingModel;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Deterministic, zero-network 384-dimensional local EmbeddingModel using signed feature hashing
 * over word unigrams, character trigrams, and e-commerce domain concepts.
 * Used when external embedding APIs (e.g. Groq) are unavailable; seamlessly replaced if OpenAI embeddings are enabled.
 */
public class LocalSemanticEmbeddingModel extends AbstractEmbeddingModel {

    public static final int DIMENSIONS = 384;
    private static final Pattern NON_ALNUM = Pattern.compile("[^a-z0-9]+");

    private static final Map<String, List<String>> DOMAIN_SYNONYMS = Map.ofEntries(
            Map.entry("headphones", List.of("electronics", "electronic", "device")),
            Map.entry("monitor", List.of("electronics", "electronic", "device")),
            Map.entry("laptop", List.of("electronics", "electronic", "device")),
            Map.entry("keyboard", List.of("electronics", "electronic", "device")),
            Map.entry("hoodie", List.of("apparel", "standard", "clothing")),
            Map.entry("clothing", List.of("apparel", "standard")),
            Map.entry("damaged", List.of("broken", "shipping", "replacement", "photo")),
            Map.entry("broken", List.of("damaged", "shipping", "replacement")),
            Map.entry("cracked", List.of("damaged", "shipping", "replacement")),
            Map.entry("refund", List.of("return", "returns", "money")),
            Map.entry("exchange", List.of("return", "returns")),
            Map.entry("cancel", List.of("cancellation", "processing")),
            Map.entry("cancelled", List.of("cancellation", "processing"))
    );

    @Override
    public EmbeddingResponse call(EmbeddingRequest request) {
        List<String> instructions = request.getInstructions();
        List<Embedding> results = new ArrayList<>(instructions.size());
        for (int i = 0; i < instructions.size(); i++) {
            results.add(new Embedding(embed(instructions.get(i)), i));
        }
        return new EmbeddingResponse(results);
    }

    @Override
    public float[] embed(Document document) {
        String text = document.getText() != null ? document.getText() : document.getFormattedContent();
        return embed(text);
    }

    @Override
    public float[] embed(String text) {
        float[] vec = new float[DIMENSIONS];
        if (text == null || text.isBlank()) {
            return vec;
        }
        String[] tokens = NON_ALNUM.split(text.toLowerCase(Locale.ROOT));
        for (String token : tokens) {
            if (token.length() < 2) {
                continue;
            }
            projectFeature("w:" + token, 1.5f, vec);
            if (token.length() >= 4) {
                for (int i = 0; i <= token.length() - 3; i++) {
                    projectFeature("g:" + token.substring(i, i + 3), 0.45f, vec);
                }
            }
            List<String> synonyms = DOMAIN_SYNONYMS.get(token);
            if (synonyms != null) {
                for (String syn : synonyms) {
                    projectFeature("w:" + syn, 1.1f, vec);
                }
            }
        }
        normalizeL2(vec);
        return vec;
    }

    @Override
    public int dimensions() {
        return DIMENSIONS;
    }

    private void projectFeature(String feature, float weight, float[] vec) {
        int h = murmurMix(feature.hashCode());
        int idx = Math.floorMod(h, DIMENSIONS);
        float sign = ((h >>> 31) == 0) ? 1.0f : -1.0f;
        vec[idx] += sign * weight;
    }

    private int murmurMix(int h) {
        h ^= (h >>> 16);
        h *= 0x85ebca6b;
        h ^= (h >>> 13);
        h *= 0xc2b2ae35;
        h ^= (h >>> 16);
        return h;
    }

    private void normalizeL2(float[] vec) {
        double sumSq = 0.0;
        for (float v : vec) {
            sumSq += (double) v * v;
        }
        if (sumSq <= 1e-12) {
            return;
        }
        float invNorm = (float) (1.0 / Math.sqrt(sumSq));
        for (int i = 0; i < vec.length; i++) {
            vec[i] *= invNorm;
        }
    }
}
