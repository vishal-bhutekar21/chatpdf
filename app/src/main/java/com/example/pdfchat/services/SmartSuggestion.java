package com.example.pdfchat.services;

/**
 * Model class representing a smart suggestion with multiple source types
 */
public class SmartSuggestion {
    
    public enum SuggestionType {
        PDF_CONTENT("📄", "From Document"),
        WEB_ENHANCED("🌐", "Web Enhanced"),
        GENERAL_KNOWLEDGE("🧠", "General Knowledge"),
        CONTEXTUAL("💡", "Contextual");
        
        public final String icon;
        public final String label;
        
        SuggestionType(String icon, String label) {
            this.icon = icon;
            this.label = label;
        }
    }
    
    private String text;
    private SuggestionType type;
    private double relevanceScore;
    private String source;
    private String preview;
    private boolean isFromPdf;
    private long timestamp;
    
    public SmartSuggestion(String text, SuggestionType type, double relevanceScore, String source, String preview) {
        this.text = text;
        this.type = type;
        this.relevanceScore = relevanceScore;
        this.source = source;
        this.preview = preview;
        this.isFromPdf = (type == SuggestionType.PDF_CONTENT);
        this.timestamp = System.currentTimeMillis();
    }
    
    // Getters
    public String getText() {
        return text;
    }
    
    public SuggestionType getType() {
        return type;
    }
    
    public double getRelevanceScore() {
        return relevanceScore;
    }
    
    public String getSource() {
        return source;
    }
    
    public String getPreview() {
        return preview;
    }
    
    public boolean isFromPdf() {
        return isFromPdf;
    }
    
    public long getTimestamp() {
        return timestamp;
    }
    
    public String getTypeIcon() {
        return type.icon;
    }
    
    public String getTypeLabel() {
        return type.label;
    }
    
    // Setters
    public void setText(String text) {
        this.text = text;
    }
    
    public void setType(SuggestionType type) {
        this.type = type;
        this.isFromPdf = (type == SuggestionType.PDF_CONTENT);
    }
    
    public void setRelevanceScore(double relevanceScore) {
        this.relevanceScore = relevanceScore;
    }
    
    public void setSource(String source) {
        this.source = source;
    }
    
    public void setPreview(String preview) {
        this.preview = preview;
    }
    
    @Override
    public String toString() {
        return "SmartSuggestion{" +
                "text='" + text + '\'' +
                ", type=" + type +
                ", relevanceScore=" + relevanceScore +
                ", source='" + source + '\'' +
                '}';
    }
    
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        
        SmartSuggestion that = (SmartSuggestion) obj;
        return text != null ? text.equals(that.text) : that.text == null;
    }
    
    @Override
    public int hashCode() {
        return text != null ? text.hashCode() : 0;
    }
}
