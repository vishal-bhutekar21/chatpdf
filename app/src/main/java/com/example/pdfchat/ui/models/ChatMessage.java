package com.example.pdfchat.ui.models;

import com.example.pdfchat.ai.RAGService;
import java.util.List;

/**
 * Model class representing a chat message in the UI
 */
public class ChatMessage {
    
    public static final String TYPE_USER = "user";
    public static final String TYPE_BOT = "bot";
    
    private String type;
    private String content;
    private long timestamp;
    private List<RAGService.SourceChunk> sourceChunks;
    private double confidence;
    
    public ChatMessage(String type, String content, long timestamp) {
        this.type = type;
        this.content = content;
        this.timestamp = timestamp;
        this.confidence = 0.0;
    }
    
    public ChatMessage(String type, String content, long timestamp, 
                      List<RAGService.SourceChunk> sourceChunks, double confidence) {
        this.type = type;
        this.content = content;
        this.timestamp = timestamp;
        this.sourceChunks = sourceChunks;
        this.confidence = confidence;
    }
    
    // Getters
    public String getType() {
        return type;
    }
    
    public String getContent() {
        return content;
    }
    
    public long getTimestamp() {
        return timestamp;
    }
    
    public List<RAGService.SourceChunk> getSourceChunks() {
        return sourceChunks;
    }
    
    public double getConfidence() {
        return confidence;
    }
    
    public boolean isUser() {
        return TYPE_USER.equals(type);
    }
    
    public boolean isBot() {
        return TYPE_BOT.equals(type);
    }
    
    public boolean hasSourceChunks() {
        return sourceChunks != null && !sourceChunks.isEmpty();
    }
    
    // Setters
    public void setType(String type) {
        this.type = type;
    }
    
    public void setContent(String content) {
        this.content = content;
    }
    
    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
    
    public void setSourceChunks(List<RAGService.SourceChunk> sourceChunks) {
        this.sourceChunks = sourceChunks;
    }
    
    public void setConfidence(double confidence) {
        this.confidence = confidence;
    }
}
