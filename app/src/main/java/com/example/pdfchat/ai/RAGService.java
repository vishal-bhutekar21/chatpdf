package com.example.pdfchat.ai;

import android.content.Context;
import android.util.Log;
import com.example.pdfchat.data.database.ChatPdfDatabase;
import com.example.pdfchat.data.database.entities.TextChunkEntity;
import com.example.pdfchat.utils.VectorUtils;
import com.example.pdfchat.utils.SecurityHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * RAG (Retrieval-Augmented Generation) service that combines vector search with chat generation
 */
public class RAGService {
    
    private static final String TAG = "RAGService";
    private static final int TOP_K_CHUNKS = 5;
    private static final double MIN_SIMILARITY_THRESHOLD = 0.01; // Lowered threshold
    private static final int MAX_CONTEXT_LENGTH = 4000;
    
    private final Context context;
    private final ChatPdfDatabase database;
    private final SecurityHelper securityHelper;
    private final Executor executor;
    
    public RAGService(Context context) {
        this.context = context;
        this.database = ChatPdfDatabase.getDatabase(context);
        this.securityHelper = new SecurityHelper(context);
        this.executor = Executors.newSingleThreadExecutor();
    }
    
    /**
     * Interface for RAG response callbacks
     */
    public interface RAGCallback {
        void onSuccess(RAGResponse response);
        void onError(String errorMessage);
        void onProgress(String progressMessage);
    }
    
    /**
     * RAG response containing the generated answer and metadata
     */
    public static class RAGResponse {
        public String answer;
        public List<SourceChunk> sourceChunks;
        public double maxSimilarity;
        public boolean hasRelevantContext;
        public boolean hasWebContent;
        
        public RAGResponse() {
            this.sourceChunks = new ArrayList<>();
            this.maxSimilarity = 0.0;
            this.hasRelevantContext = false;
            this.hasWebContent = false;
        }
        
        public RAGResponse(String answer) {
            this.answer = answer;
            this.sourceChunks = new ArrayList<>();
            this.maxSimilarity = 0.0;
            this.hasRelevantContext = false;
            this.hasWebContent = false;
        }
    }
    
    /**
     * Source chunk information for attribution
     */
    public static class SourceChunk {
        public long chunkId;
        public String text;
        public int pageNumber;
        public double similarity;
        
        public SourceChunk(long chunkId, String text, int pageNumber, double similarity) {
            this.chunkId = chunkId;
            this.text = text;
            this.pageNumber = pageNumber;
            this.similarity = similarity;
        }
    }
    
    /**
     * Processes a question using RAG approach
     */
    public void processQuestion(long documentId, String question, RAGCallback callback) {
        executor.execute(() -> {
            try {
                callback.onProgress("Analyzing question...");
                
                // Get API key
                String apiKey = securityHelper.getApiKey();
                if (apiKey == null || apiKey.trim().isEmpty()) {
                    callback.onError("No API key configured. Please set up your Gemini API key in settings.");
                    return;
                }
                
                // Generate embedding for the question
                callback.onProgress("Processing question...");
                GeminiEmbeddingService embeddingService = new GeminiEmbeddingService(apiKey);
                float[] questionEmbedding = embeddingService.generateEmbedding(question);
                
                // Fallback: if embedding generation fails, try with dummy embeddings or text-based search
                if (questionEmbedding == null) {
                    Log.w(TAG, "Failed to generate question embedding, trying fallback approach");
                    callback.onProgress("Using alternative search method...");
                    
                    // Try to get some chunks anyway and provide a response
                    List<TextChunkEntity> anyChunks = database.textChunkDao().getChunksByDocumentIdSync(documentId);
                    if (!anyChunks.isEmpty()) {
                        // Build context from first few chunks
                        StringBuilder contextBuilder = new StringBuilder();
                        int chunksToUse = Math.min(3, anyChunks.size());
                        
                        for (int i = 0; i < chunksToUse; i++) {
                            if (i > 0) contextBuilder.append("\n\n");
                            contextBuilder.append("[Page ").append(anyChunks.get(i).getPageNumber()).append("] ");
                            contextBuilder.append(anyChunks.get(i).getTextContent());
                        }
                        
                        String context = contextBuilder.toString();
                        
                        // Generate response using chat service
                        callback.onProgress("Generating response...");
                        GeminiChatService chatService = new GeminiChatService(apiKey);
                        String answer = chatService.generateResponse(context, question);
                        
                        RAGResponse response = new RAGResponse(answer != null ? answer : 
                            "I found some content in the document, but had trouble processing your specific question. " +
                            "Here's some general information from the document that might be helpful:\n\n" + 
                            context.substring(0, Math.min(500, context.length())) + "...");
                        
                        callback.onSuccess(response);
                        return;
                    }
                    
                    callback.onError("Failed to process your question. Please try again or rephrase your question.");
                    return;
                }
                
                // Retrieve and rank relevant chunks
                callback.onProgress("Searching document...");
                List<VectorUtils.SimilarityResult> similarChunks = findSimilarChunks(
                    documentId, 
                    questionEmbedding
                );
                
                if (similarChunks.isEmpty()) {
                    Log.w(TAG, "No similar chunks found, providing helpful fallback message");
                    
                    // Try to provide some general information about the document
                    List<TextChunkEntity> anyChunks = database.textChunkDao().getChunksByDocumentIdSync(documentId);
                    String fallbackMessage;
                    
                    if (anyChunks.isEmpty()) {
                        fallbackMessage = "❌ I couldn't find any content in the document. The document might not have been processed correctly.\n\n" +
                                        "🔧 **Try:**\n" +
                                        "• Re-uploading the PDF\n" +
                                        "• Checking if the PDF contains readable text\n" +
                                        "• Using a different PDF file";
                    } else {
                        fallbackMessage = "🔍 I couldn't find specific information related to your question, but I can see the document contains content.\n\n" +
                                        "💡 **Try asking about:**\n" +
                                        "• \"What is this document about?\"\n" +
                                        "• \"Summarize the main topics\"\n" +
                                        "• \"What are the key points?\"\n" +
                                        "• \"Tell me about [specific topic]\"\n\n" +
                                        "📄 **Or be more specific with your question about the document content.**";
                    }
                    
                    RAGResponse response = new RAGResponse(fallbackMessage);
                    callback.onSuccess(response);
                    return;
                }
                
                // Build context from similar chunks
                callback.onProgress("Preparing context...");
                String context = buildContext(similarChunks);
                
                // Generate response using chat service
                callback.onProgress("Generating response...");
                GeminiChatService chatService = new GeminiChatService(apiKey);
                String answer = chatService.generateResponse(context, question);
                
                // Build RAG response with metadata
                RAGResponse response = buildRAGResponse(answer, similarChunks);
                callback.onSuccess(response);
                
            } catch (Exception e) {
                Log.e(TAG, "Error processing question with RAG", e);
                callback.onError("An unexpected error occurred. Please try again.");
            }
        });
    }
    
    /**
     * Finds similar chunks using vector similarity search
     */
    private List<VectorUtils.SimilarityResult> findSimilarChunks(long documentId, float[] questionEmbedding) {
        try {
            // Get all processed chunks for the document
            List<TextChunkEntity> allChunks = database.textChunkDao().getProcessedChunksByDocumentId(documentId);
            
            Log.d(TAG, "Found " + allChunks.size() + " processed chunks for document " + documentId);
            
            if (allChunks.isEmpty()) {
                Log.w(TAG, "No processed chunks found for document " + documentId);
                // Fallback: try to get any chunks even without embeddings
                List<TextChunkEntity> anyChunks = database.textChunkDao().getChunksByDocumentIdSync(documentId);
                Log.d(TAG, "Fallback: Found " + anyChunks.size() + " total chunks");
                
                if (!anyChunks.isEmpty()) {
                    // Return text-based results without embeddings
                    List<VectorUtils.SimilarityResult> fallbackResults = new ArrayList<>();
                    for (int i = 0; i < Math.min(anyChunks.size(), TOP_K_CHUNKS); i++) {
                        TextChunkEntity chunk = anyChunks.get(i);
                        fallbackResults.add(new VectorUtils.SimilarityResult(
                            chunk.getId(),
                            chunk.getTextContent(),
                            0.5, // Default similarity score
                            chunk.getPageNumber()
                        ));
                    }
                    return fallbackResults;
                }
                return new ArrayList<>();
            }
            
            // Convert to VectorUtils format
            List<VectorUtils.ChunkVector> chunkVectors = new ArrayList<>();
            for (TextChunkEntity chunk : allChunks) {
                if (chunk.getEmbeddingVector() != null) {
                    chunkVectors.add(new VectorUtils.ChunkVector(
                        chunk.getId(),
                        chunk.getTextContent(),
                        chunk.getEmbeddingVector(),
                        chunk.getPageNumber()
                    ));
                }
            }
            
            Log.d(TAG, "Converting " + chunkVectors.size() + " chunks with embeddings");
            
            if (chunkVectors.isEmpty()) {
                Log.w(TAG, "No chunks with valid embeddings found");
                // Fallback to text-based search
                return performTextBasedSearch(allChunks, questionEmbedding);
            }
            
            // Find most similar chunks
            List<VectorUtils.SimilarityResult> results = VectorUtils.findMostSimilar(
                questionEmbedding,
                chunkVectors,
                TOP_K_CHUNKS,
                MIN_SIMILARITY_THRESHOLD
            );
            
            Log.d(TAG, "Found " + results.size() + " similar chunks above threshold " + MIN_SIMILARITY_THRESHOLD);
            
            // If no results above threshold, lower the bar and try again
            if (results.isEmpty()) {
                Log.d(TAG, "No chunks above threshold, trying with lower threshold");
                results = VectorUtils.findMostSimilar(
                    questionEmbedding,
                    chunkVectors,
                    TOP_K_CHUNKS,
                    0.0 // Any similarity
                );
                Log.d(TAG, "Found " + results.size() + " chunks with any similarity");
            }
            
            return results;
            
        } catch (Exception e) {
            Log.e(TAG, "Error finding similar chunks", e);
            return new ArrayList<>();
        }
    }
    
    /**
     * Fallback text-based search when embeddings are not available
     */
    private List<VectorUtils.SimilarityResult> performTextBasedSearch(List<TextChunkEntity> chunks, float[] questionEmbedding) {
        Log.d(TAG, "Performing fallback text-based search");
        List<VectorUtils.SimilarityResult> results = new ArrayList<>();
        
        // Simply return the first few chunks as a fallback
        for (int i = 0; i < Math.min(chunks.size(), TOP_K_CHUNKS); i++) {
            TextChunkEntity chunk = chunks.get(i);
            results.add(new VectorUtils.SimilarityResult(
                chunk.getId(),
                chunk.getTextContent(),
                0.3, // Default similarity score for text-based fallback
                chunk.getPageNumber()
            ));
        }
        
        return results;
    }
    
    /**
     * Builds context string from similar chunks
     */
    private String buildContext(List<VectorUtils.SimilarityResult> similarChunks) {
        StringBuilder contextBuilder = new StringBuilder();
        int totalLength = 0;
        
        for (int i = 0; i < similarChunks.size(); i++) {
            VectorUtils.SimilarityResult chunk = similarChunks.get(i);
            
            // Add chunk with page reference
            String chunkText = String.format("[Page %d] %s", chunk.pageNumber, chunk.text);
            
            // Check if adding this chunk would exceed the context length limit
            if (totalLength + chunkText.length() > MAX_CONTEXT_LENGTH) {
                break;
            }
            
            if (i > 0) {
                contextBuilder.append("\n\n");
            }
            
            contextBuilder.append(chunkText);
            totalLength += chunkText.length();
        }
        
        return contextBuilder.toString();
    }
    
    /**
     * Builds RAG response with metadata
     */
    private RAGResponse buildRAGResponse(String answer, List<VectorUtils.SimilarityResult> similarChunks) {
        RAGResponse response = new RAGResponse(answer);
        
        // Add source chunks
        for (VectorUtils.SimilarityResult chunk : similarChunks) {
            response.sourceChunks.add(new SourceChunk(
                chunk.chunkId,
                chunk.text,
                chunk.pageNumber,
                chunk.similarity
            ));
        }
        
        // Set metadata
        if (!similarChunks.isEmpty()) {
            response.maxSimilarity = similarChunks.get(0).similarity;
            response.hasRelevantContext = response.maxSimilarity > MIN_SIMILARITY_THRESHOLD;
        }
        
        return response;
    }
    
    /**
     * Generates a summary of the document
     */
    public void generateDocumentSummary(long documentId, RAGCallback callback) {
        executor.execute(() -> {
            try {
                callback.onProgress("Generating document summary...");
                
                String apiKey = securityHelper.getApiKey();
                if (apiKey == null || apiKey.trim().isEmpty()) {
                    callback.onError("No API key configured.");
                    return;
                }
                
                // Get a sample of chunks from different parts of the document
                List<TextChunkEntity> chunks = database.textChunkDao().getChunksByDocumentIdSync(documentId);
                
                if (chunks.isEmpty()) {
                    callback.onError("No content found to summarize.");
                    return;
                }
                
                // Take chunks from beginning, middle, and end
                StringBuilder sampleText = new StringBuilder();
                int chunkCount = Math.min(10, chunks.size());
                int step = Math.max(1, chunks.size() / chunkCount);
                
                for (int i = 0; i < chunks.size(); i += step) {
                    if (sampleText.length() > 0) {
                        sampleText.append("\n\n");
                    }
                    sampleText.append(chunks.get(i).getTextContent());
                    
                    if (sampleText.length() > 3000) { // Limit total text length
                        break;
                    }
                }
                
                // Generate summary
                GeminiChatService chatService = new GeminiChatService(apiKey);
                String summary = chatService.generateSummary(sampleText.toString());
                
                RAGResponse response = new RAGResponse(summary);
                response.hasRelevantContext = true;
                callback.onSuccess(response);
                
            } catch (Exception e) {
                Log.e(TAG, "Error generating document summary", e);
                callback.onError("Failed to generate summary.");
            }
        });
    }
    
    /**
     * Tests if the RAG service is properly configured
     */
    public boolean isConfigured() {
        return securityHelper.hasApiKey();
    }
    
    /**
     * Enhanced question processing with web fallback
     */
    public void processQuestionWithWebFallback(long documentId, String question, RAGCallback callback) {
        executor.execute(() -> {
            try {
                callback.onProgress("Analyzing question...");
                
                // Get API key
                String apiKey = securityHelper.getApiKey();
                if (apiKey == null || apiKey.trim().isEmpty()) {
                    callback.onError("No API key configured. Please set up your Gemini API key in settings.");
                    return;
                }

                // Generate embedding for the question
                callback.onProgress("Processing question...");
                GeminiEmbeddingService embeddingService = new GeminiEmbeddingService(apiKey);
                float[] questionEmbedding = embeddingService.generateEmbedding(question);

                List<VectorUtils.SimilarityResult> similarChunks = new ArrayList<>();
                String pdfContext = "";
                double maxSimilarity = 0.0;

                // Try to find relevant chunks if embedding worked
                if (questionEmbedding != null) {
                    callback.onProgress("Searching document content...");
                    similarChunks = findSimilarChunks(documentId, questionEmbedding);
                    pdfContext = buildContext(similarChunks);
                    maxSimilarity = similarChunks.isEmpty() ? 0.0 : similarChunks.get(0).similarity;
                }

                Log.d(TAG, "PDF search results - Max similarity: " + maxSimilarity + ", Context length: " + pdfContext.length());

                String finalAnswer;
                boolean usedWebKnowledge = false;

                // Check if PDF content is sufficient (higher threshold for better quality)
                if (maxSimilarity > 0.3 && pdfContext.length() > 150) {
                    // Use PDF-based response
                    callback.onProgress("Generating response from document...");
                    GeminiChatService chatService = new GeminiChatService(apiKey);
                    finalAnswer = chatService.generateResponse(pdfContext, question);
                    
                    if (finalAnswer == null || finalAnswer.trim().isEmpty()) {
                        finalAnswer = "I found some relevant content in the document, but I'm having trouble generating a specific response. The information might be related to your question, but please try rephrasing for better results.";
                    }
                } else {
                    // Use web-enhanced response
                    callback.onProgress("No relevant document content found. Using general knowledge...");
                    usedWebKnowledge = true;
                    
                    GeminiChatService chatService = new GeminiChatService(apiKey);
                    finalAnswer = chatService.generateWebEnhancedResponse("", question);
                    
                    if (finalAnswer == null || finalAnswer.trim().isEmpty()) {
                        finalAnswer = generateWebFallbackAnswer(question);
                    }
                }

                // Create source chunks for UI display
                List<SourceChunk> sourceChunks = new ArrayList<>();
                for (VectorUtils.SimilarityResult result : similarChunks) {
                    sourceChunks.add(new SourceChunk(
                        result.chunkId,
                        result.text.length() > 200 ? result.text.substring(0, 200) + "..." : result.text,
                        result.pageNumber,
                        result.similarity
                    ));
                }

                // Create response
                RAGResponse response = new RAGResponse();
                response.answer = finalAnswer;
                response.sourceChunks = sourceChunks;
                response.maxSimilarity = maxSimilarity;
                response.hasWebContent = usedWebKnowledge;

                callback.onSuccess(response);

            } catch (Exception e) {
                Log.e(TAG, "Error in enhanced question processing", e);
                callback.onError("Failed to process question: " + e.getMessage());
            }
        });
    }
    
    /**
     * Generate web fallback answer when all other methods fail
     */
    private String generateWebFallbackAnswer(String question) {
        return "I apologize, but I couldn't find relevant information in your PDF document for your question about: \"" + question + "\"\n\n" +
                "🔍 **Suggestions to get better results:**\n" +
                "• Try rephrasing your question with different keywords\n" +
                "• Check if the information is actually present in the document\n" +
                "• Make sure your question relates to the document content\n" +
                "• Consider uploading a different document with the information you need\n\n" +
                "📚 **For general information about this topic**, you might want to:\n" +
                "• Search online using search engines\n" +
                "• Consult academic databases or libraries\n" +
                "• Ask subject matter experts\n" +
                "• Check educational resources and textbooks\n\n" +
                "I'm designed to help you understand and analyze your uploaded documents, so please feel free to ask questions that relate to the content you've shared!";
    }
}
