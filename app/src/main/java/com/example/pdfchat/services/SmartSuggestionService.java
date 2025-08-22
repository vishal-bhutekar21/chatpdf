package com.example.pdfchat.services;

import android.content.Context;
import android.util.Log;
import com.example.pdfchat.ai.RAGService;
import com.example.pdfchat.data.database.ChatPdfDatabase;
import com.example.pdfchat.data.database.entities.TextChunkEntity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Service for providing intelligent suggestions from both PDF content and external sources
 */
public class SmartSuggestionService {
    
    private static final String TAG = "SmartSuggestionService";
    private static final int MAX_SUGGESTIONS = 8;
    private static final int MIN_QUERY_LENGTH = 2;
    
    private final Context context;
    private final ChatPdfDatabase database;
    private final RAGService ragService;
    private final WebSuggestionService webSuggestionService;
    private final Executor executor;
    
    public SmartSuggestionService(Context context) {
        this.context = context;
        this.database = ChatPdfDatabase.getDatabase(context);
        this.ragService = new RAGService(context);
        this.webSuggestionService = new WebSuggestionService();
        this.executor = Executors.newCachedThreadPool();
    }
    
    /**
     * Get intelligent suggestions combining PDF content and external sources
     */
    public CompletableFuture<List<SmartSuggestion>> getSmartSuggestions(String query, long documentId) {
        if (query == null || query.trim().length() < MIN_QUERY_LENGTH) {
            return CompletableFuture.completedFuture(new ArrayList<>());
        }
        
        return CompletableFuture.supplyAsync(() -> {
            List<SmartSuggestion> suggestions = new ArrayList<>();
            
            try {
                // Get PDF-based suggestions
                List<SmartSuggestion> pdfSuggestions = getPdfBasedSuggestions(query, documentId);
                suggestions.addAll(pdfSuggestions);
                
                // Get web/external suggestions
                List<SmartSuggestion> webSuggestions = getWebBasedSuggestions(query);
                suggestions.addAll(webSuggestions);
                
                // Remove duplicates and rank suggestions
                suggestions = rankAndDeduplicateSuggestions(suggestions, query);
                
                // Limit to MAX_SUGGESTIONS
                if (suggestions.size() > MAX_SUGGESTIONS) {
                    suggestions = suggestions.subList(0, MAX_SUGGESTIONS);
                }
                
            } catch (Exception e) {
                Log.e(TAG, "Error generating smart suggestions", e);
            }
            
            return suggestions;
        }, executor);
    }
    
    /**
     * Get suggestions based on PDF content
     */
    private List<SmartSuggestion> getPdfBasedSuggestions(String query, long documentId) {
        List<SmartSuggestion> suggestions = new ArrayList<>();
        
        try {
            // Get relevant text chunks from PDF
            List<TextChunkEntity> textChunks = database.textChunkDao().searchChunks(documentId, "%" + query + "%");
            
            Set<String> addedSuggestions = new HashSet<>();
            
            // If no relevant chunks found with search, try to get any chunks for general suggestions
            if (textChunks.isEmpty()) {
                Log.d(TAG, "No specific chunks found for query: " + query + ", trying general document content");
                // Get some general chunks from the document
                List<TextChunkEntity> generalChunks = database.textChunkDao().getChunksByDocumentIdSync(documentId);
                if (!generalChunks.isEmpty()) {
                    // Add document-general suggestions
                    suggestions.add(new SmartSuggestion(
                        "What is the main topic of this document?",
                        SmartSuggestion.SuggestionType.PDF_CONTENT,
                        0.8,
                        "Document Overview",
                        "Get a general summary of the document content"
                    ));
                    
                    suggestions.add(new SmartSuggestion(
                        "Can you summarize the key points about " + query + "?",
                        SmartSuggestion.SuggestionType.PDF_CONTENT,
                        0.7,
                        "Content Analysis",
                        "Search for information related to your query"
                    ));
                    
                    suggestions.add(new SmartSuggestion(
                        "What does this document say about " + query + "?",
                        SmartSuggestion.SuggestionType.PDF_CONTENT,
                        0.6,
                        "Document Search",
                        "Find any mentions of your topic in the document"
                    ));
                }
            } else {
                // Process found chunks normally
                for (TextChunkEntity chunk : textChunks) {
                // Extract potential questions/topics from the chunk
                List<String> extractedSuggestions = extractSuggestionsFromText(chunk.getTextContent(), query);
                
                for (String suggestion : extractedSuggestions) {
                    if (!addedSuggestions.contains(suggestion.toLowerCase())) {
                        suggestions.add(new SmartSuggestion(
                            suggestion,
                            SmartSuggestion.SuggestionType.PDF_CONTENT,
                            calculateRelevanceScore(suggestion, query),
                            "From page " + chunk.getPageNumber(),
                            chunk.getTextContent().substring(0, Math.min(100, chunk.getTextContent().length())) + "..."
                        ));
                        addedSuggestions.add(suggestion.toLowerCase());
                    }
                    
                    if (suggestions.size() >= MAX_SUGGESTIONS / 2) break;
                }
                if (suggestions.size() >= MAX_SUGGESTIONS / 2) break;
                }
            }
            
            // Add topic-based suggestions if we have room
            if (suggestions.size() < MAX_SUGGESTIONS / 2) {
                addTopicBasedSuggestions(suggestions, query, addedSuggestions);
            }
            
        } catch (Exception e) {
            Log.e(TAG, "Error getting PDF-based suggestions", e);
        }
        
        return suggestions;
    }
    
    /**
     * Get suggestions from web/external sources
     */
    private List<SmartSuggestion> getWebBasedSuggestions(String query) {
        List<SmartSuggestion> suggestions = new ArrayList<>();
        
        try {
            // Generate contextual web suggestions
            suggestions.addAll(generateContextualWebSuggestions(query));
            
            // Add common question patterns
            suggestions.addAll(generateCommonQuestionPatterns(query));
            
        } catch (Exception e) {
            Log.e(TAG, "Error getting web-based suggestions", e);
        }
        
        return suggestions;
    }
    
    /**
     * Extract potential questions/suggestions from text content
     */
    private List<String> extractSuggestionsFromText(String text, String query) {
        List<String> suggestions = new ArrayList<>();
        String lowerText = text.toLowerCase();
        String lowerQuery = query.toLowerCase();
        
        // Split text into sentences
        String[] sentences = text.split("\\. |\\?|\\!");
        
        for (String sentence : sentences) {
            sentence = sentence.trim();
            if (sentence.length() < 20 || sentence.length() > 150) continue;
            
            String lowerSentence = sentence.toLowerCase();
            
            // If sentence contains query terms, create suggestions
            if (lowerSentence.contains(lowerQuery)) {
                // Extract key concepts
                String[] words = sentence.split("\\s+");
                if (words.length >= 3) {
                    // Generate "What is..." questions
                    for (String word : words) {
                        if (word.length() > 4 && Character.isUpperCase(word.charAt(0))) {
                            suggestions.add("What is " + word + "?");
                            suggestions.add("Explain " + word);
                        }
                    }
                    
                    // Generate "How does..." questions
                    if (lowerSentence.contains("process") || lowerSentence.contains("method") || lowerSentence.contains("procedure")) {
                        suggestions.add("How does this process work?");
                        suggestions.add("What are the steps involved?");
                    }
                    
                    // Generate "Why..." questions
                    if (lowerSentence.contains("because") || lowerSentence.contains("reason") || lowerSentence.contains("due to")) {
                        suggestions.add("Why does this happen?");
                        suggestions.add("What are the reasons for this?");
                    }
                }
            }
        }
        
        return suggestions;
    }
    
    /**
     * Add topic-based suggestions
     */
    private void addTopicBasedSuggestions(List<SmartSuggestion> suggestions, String query, Set<String> addedSuggestions) {
        String lowerQuery = query.toLowerCase();
        
        // Common academic/research topics
        String[] topicPatterns = {
            "What is the main purpose of %s?",
            "How does %s work?",
            "What are the benefits of %s?",
            "What are the limitations of %s?",
            "Can you explain %s in detail?",
            "What are the key features of %s?",
            "How is %s implemented?",
            "What are examples of %s?"
        };
        
        for (String pattern : topicPatterns) {
            String suggestion = String.format(pattern, query);
            if (!addedSuggestions.contains(suggestion.toLowerCase()) && suggestions.size() < MAX_SUGGESTIONS / 2) {
                suggestions.add(new SmartSuggestion(
                    suggestion,
                    SmartSuggestion.SuggestionType.PDF_CONTENT,
                    0.7,
                    "Topic-based suggestion",
                    "Explore this topic in the document"
                ));
                addedSuggestions.add(suggestion.toLowerCase());
            }
        }
    }
    
    /**
     * Generate contextual web suggestions
     */
    private List<SmartSuggestion> generateContextualWebSuggestions(String query) {
        List<SmartSuggestion> suggestions = new ArrayList<>();
        String lowerQuery = query.toLowerCase();
        
        // Technology-related suggestions
        if (containsAny(lowerQuery, Arrays.asList("ai", "artificial intelligence", "machine learning", "deep learning", "neural network"))) {
            suggestions.add(new SmartSuggestion(
                "What are the latest developments in " + query + "?",
                SmartSuggestion.SuggestionType.WEB_ENHANCED,
                0.8,
                "Technology trends",
                "Current industry developments and research"
            ));
            suggestions.add(new SmartSuggestion(
                "How is " + query + " used in real-world applications?",
                SmartSuggestion.SuggestionType.WEB_ENHANCED,
                0.7,
                "Practical applications",
                "Real-world use cases and implementations"
            ));
        }
        
        // Scientific topics
        if (containsAny(lowerQuery, Arrays.asList("research", "study", "analysis", "experiment", "data"))) {
            suggestions.add(new SmartSuggestion(
                "What are the key findings about " + query + "?",
                SmartSuggestion.SuggestionType.WEB_ENHANCED,
                0.8,
                "Research insights",
                "Latest research findings and conclusions"
            ));
            suggestions.add(new SmartSuggestion(
                "What methodologies are used for " + query + "?",
                SmartSuggestion.SuggestionType.WEB_ENHANCED,
                0.7,
                "Research methods",
                "Common approaches and methodologies"
            ));
        }
        
        // Business/Industry topics
        if (containsAny(lowerQuery, Arrays.asList("business", "market", "industry", "company", "strategy"))) {
            suggestions.add(new SmartSuggestion(
                "What are the market trends for " + query + "?",
                SmartSuggestion.SuggestionType.WEB_ENHANCED,
                0.8,
                "Market analysis",
                "Current market trends and forecasts"
            ));
            suggestions.add(new SmartSuggestion(
                "What are the challenges in " + query + "?",
                SmartSuggestion.SuggestionType.WEB_ENHANCED,
                0.7,
                "Industry challenges",
                "Common obstacles and solutions"
            ));
        }
        
        return suggestions;
    }
    
    /**
     * Generate common question patterns
     */
    private List<SmartSuggestion> generateCommonQuestionPatterns(String query) {
        List<SmartSuggestion> suggestions = new ArrayList<>();
        
        String[] patterns = {
            "Compare " + query + " with alternatives",
            "What are the pros and cons of " + query + "?",
            "How has " + query + " evolved over time?",
            "What are the future prospects of " + query + "?",
            "What are common misconceptions about " + query + "?",
            "How do experts view " + query + "?"
        };
        
        for (String pattern : patterns) {
            suggestions.add(new SmartSuggestion(
                pattern,
                SmartSuggestion.SuggestionType.GENERAL_KNOWLEDGE,
                0.6,
                "General inquiry",
                "Comprehensive analysis and comparison"
            ));
        }
        
        return suggestions;
    }
    
    /**
     * Rank and deduplicate suggestions
     */
    private List<SmartSuggestion> rankAndDeduplicateSuggestions(List<SmartSuggestion> suggestions, String query) {
        // Remove duplicates
        Set<String> seen = new HashSet<>();
        List<SmartSuggestion> uniqueSuggestions = new ArrayList<>();
        
        for (SmartSuggestion suggestion : suggestions) {
            String key = suggestion.getText().toLowerCase().trim();
            if (!seen.contains(key)) {
                seen.add(key);
                uniqueSuggestions.add(suggestion);
            }
        }
        
        // Sort by relevance score (descending) and type priority
        uniqueSuggestions.sort((a, b) -> {
            // First priority: PDF content suggestions
            if (a.getType() != b.getType()) {
                if (a.getType() == SmartSuggestion.SuggestionType.PDF_CONTENT) return -1;
                if (b.getType() == SmartSuggestion.SuggestionType.PDF_CONTENT) return 1;
            }
            
            // Second priority: relevance score
            return Double.compare(b.getRelevanceScore(), a.getRelevanceScore());
        });
        
        return uniqueSuggestions;
    }
    
    /**
     * Calculate relevance score between suggestion and query
     */
    private double calculateRelevanceScore(String suggestion, String query) {
        String lowerSuggestion = suggestion.toLowerCase();
        String lowerQuery = query.toLowerCase();
        
        double score = 0.0;
        
        // Exact match bonus
        if (lowerSuggestion.contains(lowerQuery)) {
            score += 0.5;
        }
        
        // Word overlap score
        String[] suggestionWords = lowerSuggestion.split("\\s+");
        String[] queryWords = lowerQuery.split("\\s+");
        
        int matches = 0;
        for (String queryWord : queryWords) {
            for (String suggestionWord : suggestionWords) {
                if (suggestionWord.contains(queryWord) || queryWord.contains(suggestionWord)) {
                    matches++;
                    break;
                }
            }
        }
        
        if (queryWords.length > 0) {
            score += (double) matches / queryWords.length * 0.5;
        }
        
        return Math.min(1.0, score);
    }
    
    /**
     * Check if text contains any of the specified terms
     */
    private boolean containsAny(String text, List<String> terms) {
        for (String term : terms) {
            if (text.contains(term)) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * Interface for suggestion callbacks
     */
    public interface SuggestionCallback {
        void onSuggestionsReceived(List<SmartSuggestion> suggestions);
        void onError(String error);
    }
}
