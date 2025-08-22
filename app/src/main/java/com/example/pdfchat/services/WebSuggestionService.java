package com.example.pdfchat.services;

import android.util.Log;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Service for generating web-based and external source suggestions
 */
public class WebSuggestionService {
    
    private static final String TAG = "WebSuggestionService";
    private final Random random = new Random();
    
    /**
     * Generate intelligent web-based suggestions
     */
    /**
     * Generate general knowledge suggestions with a focus on being helpful to users
     */
    public List<SmartSuggestion> generateWebSuggestions(String query) {
        List<SmartSuggestion> suggestions = new ArrayList<>();
        
        try {
            // Always provide some general knowledge suggestions
            suggestions.addAll(generateGeneralKnowledgeSuggestions(query));
            
            // Add domain-specific suggestions based on query content
            suggestions.addAll(generateDomainSpecificSuggestions(query));
            
            // Add comparative suggestions
            suggestions.addAll(generateComparativeSuggestions(query));
            
            // Add trend-based suggestions
            suggestions.addAll(generateTrendBasedSuggestions(query));
            
            // Add educational suggestions
            suggestions.addAll(generateEducationalSuggestions(query));
            
        } catch (Exception e) {
            Log.e(TAG, "Error generating web suggestions", e);
        }
        
        return suggestions;
    }
    
    /**
     * Generate helpful general knowledge suggestions
     */
    private List<SmartSuggestion> generateGeneralKnowledgeSuggestions(String query) {
        List<SmartSuggestion> suggestions = new ArrayList<>();
        
        // Always add basic informational questions
        suggestions.add(new SmartSuggestion(
            "What is " + query + "?",
            SmartSuggestion.SuggestionType.GENERAL_KNOWLEDGE,
            0.9,
            "General Knowledge",
            "Get a comprehensive explanation from general knowledge"
        ));
        
        suggestions.add(new SmartSuggestion(
            "How does " + query + " work?",
            SmartSuggestion.SuggestionType.GENERAL_KNOWLEDGE,
            0.8,
            "General Knowledge",
            "Understand the process and mechanisms"
        ));
        
        suggestions.add(new SmartSuggestion(
            "What are the main characteristics of " + query + "?",
            SmartSuggestion.SuggestionType.GENERAL_KNOWLEDGE,
            0.7,
            "General Knowledge",
            "Learn about key features and properties"
        ));
        
        // Add context-aware suggestions based on query length
        if (query.length() > 3) {
            suggestions.add(new SmartSuggestion(
                "Can you explain " + query + " in simple terms?",
                SmartSuggestion.SuggestionType.GENERAL_KNOWLEDGE,
                0.6,
                "General Knowledge",
                "Get an easy-to-understand explanation"
            ));
        }
        
        return suggestions;
    }
    
    /**
     * Generate domain-specific suggestions
     */
    private List<SmartSuggestion> generateDomainSpecificSuggestions(String query) {
        List<SmartSuggestion> suggestions = new ArrayList<>();
        String lowerQuery = query.toLowerCase();
        
        // Technology domain
        if (containsAnyTech(lowerQuery)) {
            suggestions.add(new SmartSuggestion(
                "What are the latest trends in " + query + "?",
                SmartSuggestion.SuggestionType.WEB_ENHANCED,
                0.85,
                "Technology Trends",
                "Current developments and future outlook"
            ));
            
            suggestions.add(new SmartSuggestion(
                "How does " + query + " compare to competitors?",
                SmartSuggestion.SuggestionType.WEB_ENHANCED,
                0.8,
                "Competitive Analysis",
                "Market comparison and benchmarking"
            ));
            
            suggestions.add(new SmartSuggestion(
                "What are the implementation challenges of " + query + "?",
                SmartSuggestion.SuggestionType.WEB_ENHANCED,
                0.75,
                "Implementation Guide",
                "Practical challenges and solutions"
            ));
        }
        
        // Business domain
        if (containsAnyBusiness(lowerQuery)) {
            suggestions.add(new SmartSuggestion(
                "What is the market size for " + query + "?",
                SmartSuggestion.SuggestionType.WEB_ENHANCED,
                0.85,
                "Market Research",
                "Industry size and growth projections"
            ));
            
            suggestions.add(new SmartSuggestion(
                "What are the key success factors in " + query + "?",
                SmartSuggestion.SuggestionType.WEB_ENHANCED,
                0.8,
                "Business Strategy",
                "Critical success factors and best practices"
            ));
        }
        
        // Science domain
        if (containsAnyScience(lowerQuery)) {
            suggestions.add(new SmartSuggestion(
                "What are the recent discoveries in " + query + "?",
                SmartSuggestion.SuggestionType.WEB_ENHANCED,
                0.85,
                "Scientific Research",
                "Latest research findings and breakthroughs"
            ));
            
            suggestions.add(new SmartSuggestion(
                "What are the ethical implications of " + query + "?",
                SmartSuggestion.SuggestionType.WEB_ENHANCED,
                0.8,
                "Ethics & Society",
                "Ethical considerations and societal impact"
            ));
        }
        
        return suggestions;
    }
    
    /**
     * Generate comparative suggestions
     */
    private List<SmartSuggestion> generateComparativeSuggestions(String query) {
        List<SmartSuggestion> suggestions = new ArrayList<>();
        
        String[] comparativeTemplates = {
            "How does " + query + " differ from traditional approaches?",
            "What are the advantages of " + query + " over alternatives?",
            query + " vs alternatives: which is better?",
            "When should you choose " + query + " over other options?",
            "What makes " + query + " unique in its field?"
        };
        
        for (int i = 0; i < Math.min(2, comparativeTemplates.length); i++) {
            int index = random.nextInt(comparativeTemplates.length);
            suggestions.add(new SmartSuggestion(
                comparativeTemplates[index],
                SmartSuggestion.SuggestionType.WEB_ENHANCED,
                0.7 + (random.nextDouble() * 0.2),
                "Comparative Analysis",
                "Detailed comparison with alternatives"
            ));
        }
        
        return suggestions;
    }
    
    /**
     * Generate trend-based suggestions
     */
    private List<SmartSuggestion> generateTrendBasedSuggestions(String query) {
        List<SmartSuggestion> suggestions = new ArrayList<>();
        
        suggestions.add(new SmartSuggestion(
            "What is the future outlook for " + query + "?",
            SmartSuggestion.SuggestionType.WEB_ENHANCED,
            0.75,
            "Future Trends",
            "Predictions and forecasts for the field"
        ));
        
        suggestions.add(new SmartSuggestion(
            "How has " + query + " evolved in recent years?",
            SmartSuggestion.SuggestionType.WEB_ENHANCED,
            0.7,
            "Historical Evolution",
            "Timeline of development and changes"
        ));
        
        suggestions.add(new SmartSuggestion(
            "What are experts saying about " + query + "?",
            SmartSuggestion.SuggestionType.WEB_ENHANCED,
            0.75,
            "Expert Opinions",
            "Industry expert insights and commentary"
        ));
        
        return suggestions;
    }
    
    /**
     * Generate educational suggestions
     */
    private List<SmartSuggestion> generateEducationalSuggestions(String query) {
        List<SmartSuggestion> suggestions = new ArrayList<>();
        
        String[] educationalTemplates = {
            "What are the fundamentals of " + query + "?",
            "How can beginners learn " + query + "?",
            "What are common mistakes in " + query + "?",
            "What resources are available for " + query + "?",
            "What skills are needed for " + query + "?"
        };
        
        for (String template : educationalTemplates) {
            suggestions.add(new SmartSuggestion(
                template,
                SmartSuggestion.SuggestionType.GENERAL_KNOWLEDGE,
                0.6 + (random.nextDouble() * 0.3),
                "Educational Content",
                "Learning resources and guidance"
            ));
        }
        
        return suggestions;
    }
    
    /**
     * Check if query contains technology-related terms
     */
    private boolean containsAnyTech(String query) {
        String[] techTerms = {
            "ai", "artificial intelligence", "machine learning", "deep learning",
            "neural network", "algorithm", "software", "programming", "technology",
            "computer", "digital", "automation", "robotics", "blockchain",
            "cloud computing", "data science", "cybersecurity", "iot", "api"
        };
        
        return containsAny(query, Arrays.asList(techTerms));
    }
    
    /**
     * Check if query contains business-related terms
     */
    private boolean containsAnyBusiness(String query) {
        String[] businessTerms = {
            "business", "market", "strategy", "company", "enterprise",
            "management", "leadership", "finance", "investment", "revenue",
            "profit", "growth", "customer", "sales", "marketing",
            "operations", "supply chain", "economics", "industry"
        };
        
        return containsAny(query, Arrays.asList(businessTerms));
    }
    
    /**
     * Check if query contains science-related terms
     */
    private boolean containsAnyScience(String query) {
        String[] scienceTerms = {
            "research", "study", "analysis", "experiment", "hypothesis",
            "theory", "methodology", "data", "statistics", "biology",
            "chemistry", "physics", "medicine", "psychology", "sociology",
            "environment", "climate", "genetics", "neuroscience"
        };
        
        return containsAny(query, Arrays.asList(scienceTerms));
    }
    
    /**
     * Utility method to check if text contains any of the specified terms
     */
    private boolean containsAny(String text, List<String> terms) {
        for (String term : terms) {
            if (text.contains(term)) {
                return true;
            }
        }
        return false;
    }
}
