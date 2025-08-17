package com.example.pdfchat.ai;

import java.util.List;
import java.util.ArrayList;

/**
 * Enhanced response structure for professional chat responses
 */
public class EnhancedChatResponse {
    
    public enum ResponseType {
        DEFINITION("📚", "DEFINITION & OVERVIEW"),
        PROCESS("🔧", "PROCESS & METHODOLOGY"),
        EXPLANATION("💡", "EXPLANATION & REASONING"),
        TEMPORAL("⏰", "TIMING & SCHEDULE"),
        LOCATION("📍", "LOCATION & CONTEXT"),
        PEOPLE("👥", "PEOPLE & ENTITIES"),
        EXAMPLES("📋", "EXAMPLES & CATEGORIES"),
        SUMMARY("📖", "SUMMARY & KEY POINTS"),
        ANALYSIS("🔍", "DOCUMENT ANALYSIS"),
        NO_CONTEXT("⚠️", "NO RELEVANT CONTEXT");
        
        public final String icon;
        public final String title;
        
        ResponseType(String icon, String title) {
            this.icon = icon;
            this.title = title;
        }
    }
    
    public ResponseType responseType;
    public String mainMessage;
    public List<String> keyPoints;
    public String summary;
    public boolean hasRelevantContext;
    public double confidenceScore;
    public List<String> sourceReferences;
    public String analysisMethod;
    public long timestamp;
    
    public EnhancedChatResponse() {
        this.keyPoints = new ArrayList<>();
        this.sourceReferences = new ArrayList<>();
        this.hasRelevantContext = true;
        this.confidenceScore = 0.0;
        this.timestamp = System.currentTimeMillis();
        this.analysisMethod = "Advanced document search with contextual analysis";
    }
    
    /**
     * Create a no-context response when document doesn't have relevant information
     */
    public static EnhancedChatResponse createNoContextResponse(String question) {
        EnhancedChatResponse response = new EnhancedChatResponse();
        response.responseType = ResponseType.NO_CONTEXT;
        response.hasRelevantContext = false;
        response.mainMessage = "I couldn't find specific information related to your question \"" + question + "\" in the current document.";
        response.summary = "The document doesn't appear to contain relevant content for this query. Consider asking about different topics or uploading a more relevant document.";
        response.confidenceScore = 0.0;
        return response;
    }
    
    /**
     * Create a structured response with context
     */
    public static EnhancedChatResponse createContextualResponse(String question, String context, ResponseType type) {
        EnhancedChatResponse response = new EnhancedChatResponse();
        response.responseType = type;
        response.hasRelevantContext = true;
        return response;
    }
    
    /**
     * Format the response for display
     */
    public String getFormattedResponse() {
        if (!hasRelevantContext) {
            return mainMessage;
        }
        
        StringBuilder formatted = new StringBuilder();
        
        // Add main message
        if (mainMessage != null && !mainMessage.isEmpty()) {
            formatted.append(mainMessage);
        }
        
        // Add key points if available
        if (keyPoints != null && !keyPoints.isEmpty()) {
            formatted.append("\n\n📚 **Key Information:**\n\n");
            for (String point : keyPoints) {
                formatted.append("• ").append(point).append("\n");
            }
        }
        
        // Add summary if available
        if (summary != null && !summary.isEmpty()) {
            formatted.append("\n💡 **Summary:** ").append(summary);
        }
        
        return formatted.toString();
    }
}
