package com.example.pdfchat.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Utility class for text processing operations
 */
public class TextUtils {
    
    private static final int DEFAULT_CHUNK_SIZE = 500;
    private static final int DEFAULT_OVERLAP = 100;
    private static final Pattern SENTENCE_PATTERN = Pattern.compile("[.!?]+\\s+");
    private static final Pattern PARAGRAPH_PATTERN = Pattern.compile("\\n\\s*\\n");
    
    /**
     * Result class for text chunks
     */
    public static class TextChunk {
        public String text;
        public int startPosition;
        public int endPosition;
        public int pageNumber;
        
        public TextChunk(String text, int startPosition, int endPosition, int pageNumber) {
            this.text = text;
            this.startPosition = startPosition;
            this.endPosition = endPosition;
            this.pageNumber = pageNumber;
        }
    }
    
    /**
     * Splits text into overlapping chunks
     */
    public static List<TextChunk> splitIntoChunks(String text, int chunkSize, int overlap) {
        List<TextChunk> chunks = new ArrayList<>();
        
        if (text == null || text.trim().isEmpty()) {
            return chunks;
        }
        
        text = cleanText(text);
        
        if (text.length() <= chunkSize) {
            chunks.add(new TextChunk(text, 0, text.length(), 1));
            return chunks;
        }
        
        int start = 0;
        int pageNumber = 1;
        
        while (start < text.length()) {
            int end = Math.min(start + chunkSize, text.length());
            
            // Try to end at a sentence boundary if possible
            if (end < text.length()) {
                int sentenceEnd = findBestSplitPoint(text, start, end);
                if (sentenceEnd > start && sentenceEnd < end) {
                    end = sentenceEnd;
                }
            }
            
            String chunkText = text.substring(start, end).trim();
            if (!chunkText.isEmpty()) {
                chunks.add(new TextChunk(chunkText, start, end, pageNumber));
            }
            
            // Move start position with overlap
            start = Math.max(start + 1, end - overlap);
            
            // Update page number based on page breaks in text
            pageNumber = estimatePageNumber(text, start);
        }
        
        return chunks;
    }
    
    /**
     * Splits text into chunks with default settings
     */
    public static List<TextChunk> splitIntoChunks(String text) {
        return splitIntoChunks(text, DEFAULT_CHUNK_SIZE, DEFAULT_OVERLAP);
    }
    
    /**
     * Finds the best point to split text (end of sentence or paragraph)
     */
    private static int findBestSplitPoint(String text, int start, int end) {
        // Look for paragraph breaks first
        for (int i = end - 1; i > start + 50; i--) {
            if (i < text.length() - 1 && text.charAt(i) == '\n' && text.charAt(i + 1) == '\n') {
                return i;
            }
        }
        
        // Look for sentence endings
        for (int i = end - 1; i > start + 50; i--) {
            char c = text.charAt(i);
            if ((c == '.' || c == '!' || c == '?') && 
                i < text.length() - 1 && 
                Character.isWhitespace(text.charAt(i + 1))) {
                return i + 1;
            }
        }
        
        // Look for any whitespace
        for (int i = end - 1; i > start + 50; i--) {
            if (Character.isWhitespace(text.charAt(i))) {
                return i;
            }
        }
        
        return end;
    }
    
    /**
     * Estimates page number based on text position
     */
    private static int estimatePageNumber(String text, int position) {
        // Simple estimation: assume ~2500 characters per page
        return Math.max(1, position / 2500 + 1);
    }
    
    /**
     * Cleans and normalizes text
     */
    public static String cleanText(String text) {
        if (text == null) return "";
        
        // Remove excessive whitespace
        text = text.replaceAll("\\s+", " ");
        
        // Remove control characters except newlines and tabs
        text = text.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F\\x7F]", "");
        
        // Normalize line breaks
        text = text.replaceAll("\\r\\n", "\n");
        text = text.replaceAll("\\r", "\n");
        
        // Remove excessive line breaks but preserve paragraph structure
        text = text.replaceAll("\\n{3,}", "\n\n");
        
        return text.trim();
    }
    
    /**
     * Extracts a preview/summary of text (first few sentences)
     */
    public static String extractPreview(String text, int maxLength) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        
        text = cleanText(text);
        
        if (text.length() <= maxLength) {
            return text;
        }
        
        // Try to end at a sentence boundary
        String preview = text.substring(0, maxLength);
        int lastSentence = Math.max(
            preview.lastIndexOf('.'),
            Math.max(preview.lastIndexOf('!'), preview.lastIndexOf('?'))
        );
        
        if (lastSentence > maxLength / 2) {
            return preview.substring(0, lastSentence + 1).trim();
        }
        
        // Fall back to word boundary
        int lastSpace = preview.lastIndexOf(' ');
        if (lastSpace > maxLength / 2) {
            return preview.substring(0, lastSpace).trim() + "...";
        }
        
        return preview.trim() + "...";
    }
    
    /**
     * Removes common PDF artifacts and formatting issues
     */
    public static String removePdfArtifacts(String text) {
        if (text == null) return "";
        
        // Remove page numbers (simple patterns)
        text = text.replaceAll("(?m)^\\s*\\d+\\s*$", "");
        
        // Remove headers and footers (lines that appear to be repeated)
        text = text.replaceAll("(?m)^\\s*Page \\d+ of \\d+\\s*$", "");
        
        // Fix hyphenated words split across lines
        text = text.replaceAll("([a-z])- *\\n *([a-z])", "$1$2");
        
        // Remove excessive spacing around punctuation
        text = text.replaceAll(" +([,.;:!?])", "$1");
        text = text.replaceAll("([,.;:!?]) +", "$1 ");
        
        return text;
    }
    
    /**
     * Validates if text contains meaningful content
     */
    public static boolean isValidText(String text) {
        if (text == null || text.trim().isEmpty()) {
            return false;
        }
        
        String cleaned = cleanText(text);
        
        // Check minimum length
        if (cleaned.length() < 10) {
            return false;
        }
        
        // Check for reasonable ratio of letters to total characters
        int letterCount = 0;
        for (char c : cleaned.toCharArray()) {
            if (Character.isLetter(c)) {
                letterCount++;
            }
        }
        
        double letterRatio = (double) letterCount / cleaned.length();
        return letterRatio > 0.5; // At least 50% letters
    }
    
    /**
     * Formats file size in human readable format
     */
    public static String formatFileSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        String pre = "KMGTPE".charAt(exp - 1) + "";
        return String.format("%.1f %sB", bytes / Math.pow(1024, exp), pre);
    }
}
