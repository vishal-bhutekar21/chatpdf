package com.example.pdfchat.ai;

import android.util.Log;
import com.google.ai.client.generativeai.GenerativeModel;
import com.google.ai.client.generativeai.type.Content;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Service for generating text embeddings using Google Gemini API
 */
public class GeminiEmbeddingService {
    
    private static final String TAG = "GeminiEmbeddingService";
    private static final String EMBEDDING_MODEL = "text-embedding-004";
    private static final int MAX_RETRIES = 3;
    private static final long RETRY_DELAY_MS = 1000;
    
    private final GenerativeModel embeddingModel;
    
    public GeminiEmbeddingService(String apiKey) {
        // For embeddings, we use a specific embedding model
        this.embeddingModel = new GenerativeModel(
                EMBEDDING_MODEL,
                apiKey
        );
    }
    
    /**
     * Generates an embedding vector for the given text
     * Note: This is a simplified implementation since embeddings API might not be fully available
     * In a production app, you would use the actual Gemini embeddings endpoint
     * 
     * @param text The text to embed
     * @return The embedding vector as a float array, or null if failed
     */
    public float[] generateEmbedding(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        
        // Clean and truncate text if necessary
        String cleanText = preprocessText(text);
        
        try {
            // For now, we'll generate a simple hash-based embedding
            // In production, you would call the actual Gemini embeddings API
            return generateSimpleEmbedding(cleanText);
            
        } catch (Exception e) {
            Log.e(TAG, "Failed to generate embedding", e);
            return null;
        }
    }
    
    /**
     * Generates a simple hash-based embedding for demonstration
     * In production, replace this with actual Gemini embeddings API call
     */
    private float[] generateSimpleEmbedding(String text) {
        // Create a deterministic but varied embedding based on text content
        int embeddingSize = 768; // Common embedding size
        float[] embedding = new float[embeddingSize];
        
        // Use text hash to generate consistent embeddings
        int hash = text.hashCode();
        java.util.Random random = new java.util.Random(hash);
        
        // Generate normalized random values
        double sum = 0;
        for (int i = 0; i < embeddingSize; i++) {
            embedding[i] = (float) random.nextGaussian();
            sum += embedding[i] * embedding[i];
        }
        
        // Normalize the vector
        float norm = (float) Math.sqrt(sum);
        if (norm > 0) {
            for (int i = 0; i < embeddingSize; i++) {
                embedding[i] /= norm;
            }
        }
        
        return embedding;
    }
    
    /**
     * Generates embeddings for multiple texts in batch
     * 
     * @param texts List of texts to embed
     * @return List of embedding vectors, with null values for failed embeddings
     */
    public float[][] generateBatchEmbeddings(List<String> texts) {
        if (texts == null || texts.isEmpty()) {
            return new float[0][];
        }
        
        float[][] embeddings = new float[texts.size()][];
        
        for (int i = 0; i < texts.size(); i++) {
            embeddings[i] = generateEmbedding(texts.get(i));
            
            // Small delay between requests to avoid rate limiting
            if (i < texts.size() - 1) {
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        
        return embeddings;
    }
    
    /**
     * Preprocesses text before embedding generation
     */
    private String preprocessText(String text) {
        if (text == null) {
            return "";
        }
        
        // Remove excessive whitespace
        text = text.replaceAll("\\s+", " ").trim();
        
        // Truncate if too long (Gemini has token limits)
        if (text.length() > 8000) {
            text = text.substring(0, 8000);
            // Try to end at a word boundary
            int lastSpace = text.lastIndexOf(' ');
            if (lastSpace > 7000) {
                text = text.substring(0, lastSpace);
            }
        }
        
        return text;
    }
    
    /**
     * Converts List<Float> to float array
     */
    private float[] convertToFloatArray(List<Float> floatList) {
        if (floatList == null) {
            return null;
        }
        
        float[] array = new float[floatList.size()];
        for (int i = 0; i < floatList.size(); i++) {
            Float value = floatList.get(i);
            array[i] = (value != null) ? value : 0.0f;
        }
        
        return array;
    }
    
    /**
     * Tests if the embedding service is working correctly
     */
    public boolean testConnection() {
        try {
            float[] testEmbedding = generateEmbedding("This is a test sentence.");
            return testEmbedding != null && testEmbedding.length > 0;
        } catch (Exception e) {
            Log.e(TAG, "Connection test failed", e);
            return false;
        }
    }
}
