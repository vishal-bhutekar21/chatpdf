package com.example.pdfchat.utils;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Utility class for vector operations and similarity calculations
 */
public class VectorUtils {
    
    private static final Gson gson = new Gson();
    
    /**
     * Converts a float array to JSON string for storage
     */
    public static String vectorToJson(float[] vector) {
        if (vector == null) return null;
        return gson.toJson(vector);
    }
    
    /**
     * Converts JSON string back to float array
     */
    public static float[] jsonToVector(String json) {
        if (json == null || json.isEmpty()) return null;
        try {
            Type floatArrayType = new TypeToken<float[]>(){}.getType();
            return gson.fromJson(json, floatArrayType);
        } catch (Exception e) {
            return null;
        }
    }
    
    /**
     * Calculates cosine similarity between two vectors
     * Returns a value between -1 and 1, where 1 is most similar
     */
    public static double cosineSimilarity(float[] vectorA, float[] vectorB) {
        if (vectorA == null || vectorB == null || vectorA.length != vectorB.length) {
            return 0.0;
        }
        
        double dotProduct = 0.0;
        double normA = 0.0;
        double normB = 0.0;
        
        for (int i = 0; i < vectorA.length; i++) {
            dotProduct += vectorA[i] * vectorB[i];
            normA += Math.pow(vectorA[i], 2);
            normB += Math.pow(vectorB[i], 2);
        }
        
        if (normA == 0.0 || normB == 0.0) {
            return 0.0;
        }
        
        return dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
    }
    
    /**
     * Calculates Euclidean distance between two vectors
     * Lower values indicate more similarity
     */
    public static double euclideanDistance(float[] vectorA, float[] vectorB) {
        if (vectorA == null || vectorB == null || vectorA.length != vectorB.length) {
            return Double.MAX_VALUE;
        }
        
        double sum = 0.0;
        for (int i = 0; i < vectorA.length; i++) {
            double diff = vectorA[i] - vectorB[i];
            sum += diff * diff;
        }
        
        return Math.sqrt(sum);
    }
    
    /**
     * Result class for similarity search
     */
    public static class SimilarityResult {
        public long chunkId;
        public String text;
        public double similarity;
        public int pageNumber;
        
        public SimilarityResult(long chunkId, String text, double similarity, int pageNumber) {
            this.chunkId = chunkId;
            this.text = text;
            this.similarity = similarity;
            this.pageNumber = pageNumber;
        }
    }
    
    /**
     * Finds the most similar chunks to a query vector
     */
    public static List<SimilarityResult> findMostSimilar(
            float[] queryVector,
            List<ChunkVector> chunkVectors,
            int topK,
            double minSimilarity) {
        
        List<SimilarityResult> results = new ArrayList<>();
        
        for (ChunkVector chunkVector : chunkVectors) {
            float[] vector = jsonToVector(chunkVector.embeddingVector);
            if (vector != null) {
                double similarity = cosineSimilarity(queryVector, vector);
                if (similarity >= minSimilarity) {
                    results.add(new SimilarityResult(
                        chunkVector.chunkId,
                        chunkVector.text,
                        similarity,
                        chunkVector.pageNumber
                    ));
                }
            }
        }
        
        // Sort by similarity (highest first)
        Collections.sort(results, new Comparator<SimilarityResult>() {
            @Override
            public int compare(SimilarityResult a, SimilarityResult b) {
                return Double.compare(b.similarity, a.similarity);
            }
        });
        
        // Return top K results
        return results.subList(0, Math.min(topK, results.size()));
    }
    
    /**
     * Helper class to hold chunk vector data
     */
    public static class ChunkVector {
        public long chunkId;
        public String text;
        public String embeddingVector;
        public int pageNumber;
        
        public ChunkVector(long chunkId, String text, String embeddingVector, int pageNumber) {
            this.chunkId = chunkId;
            this.text = text;
            this.embeddingVector = embeddingVector;
            this.pageNumber = pageNumber;
        }
    }
    
    /**
     * Normalizes a vector to unit length
     */
    public static float[] normalizeVector(float[] vector) {
        if (vector == null) return null;
        
        double norm = 0.0;
        for (float value : vector) {
            norm += value * value;
        }
        norm = Math.sqrt(norm);
        
        if (norm == 0.0) return vector;
        
        float[] normalized = new float[vector.length];
        for (int i = 0; i < vector.length; i++) {
            normalized[i] = (float) (vector[i] / norm);
        }
        
        return normalized;
    }
}
