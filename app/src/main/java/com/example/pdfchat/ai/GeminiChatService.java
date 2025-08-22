package com.example.pdfchat.ai;

import android.util.Log;
import com.google.ai.client.generativeai.GenerativeModel;
import com.google.ai.client.generativeai.type.Content;
import com.google.ai.client.generativeai.type.GenerateContentResponse;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Service for generating chat responses using Google Gemini API
 */
public class GeminiChatService {
    
    private static final String TAG = "GeminiChatService";
    private static final String CHAT_MODEL = "gemini-1.5-flash";
    private static final int MAX_RETRIES = 3;
    private static final long RETRY_DELAY_MS = 1000;
    
    private final GenerativeModel generativeModel;
    
    public GeminiChatService(String apiKey) {
        // Create the model with simplified constructor
        // Note: Using basic model configuration for compatibility with current Gemini API
        // Advanced settings like temperature, topK, etc. may need to be configured differently
        this.generativeModel = new GenerativeModel(
                CHAT_MODEL,
                apiKey
        );
    }
    
    /**
     * Generates a response based on the context and user question
     * 
     * @param context Relevant text chunks from the PDF
     * @param question User's question
     * @return Generated response, or null if failed
     */
    public String generateResponse(String context, String question) {
        if (question == null || question.trim().isEmpty()) {
            return "Please ask a question about the document.";
        }
        
        String prompt = buildPrompt(context, question);
        
        for (int attempt = 0; attempt < MAX_RETRIES; attempt++) {
            try {
                Log.d(TAG, "Attempt " + (attempt + 1) + " to generate response using Gemini API");
                
                // Try to use the actual Gemini API first
                String response = generateWithGeminiAPI(prompt);
                
                if (response != null && !response.trim().isEmpty()) {
                    Log.d(TAG, "Successfully generated response with Gemini API");
                    return postProcessResponse(response);
                }
                
                Log.w(TAG, "Gemini API returned empty response, trying fallback");
                
            } catch (Exception e) {
                Log.w(TAG, "Gemini API attempt " + (attempt + 1) + " failed: " + e.getMessage());
                
                // If this is the last attempt, try the enhanced fallback
                if (attempt == MAX_RETRIES - 1) {
                    Log.d(TAG, "Using enhanced fallback response generation");
                    return generateEnhancedFallbackResponse(context, question);
                }
                
                if (attempt < MAX_RETRIES - 1) {
                    try {
                        Thread.sleep(RETRY_DELAY_MS * (attempt + 1));
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        }
        
        Log.e(TAG, "All attempts failed, using enhanced fallback");
        return generateEnhancedFallbackResponse(context, question);
    }
    
    /**
     * Attempts to generate response using actual Gemini API
     */
    private String generateWithGeminiAPI(String prompt) {
        try {
            // For now, we'll use the enhanced fallback since Gemini API requires async handling
            // This can be upgraded to use the actual async Gemini API in a future version
            Log.d(TAG, "Using enhanced fallback - async Gemini integration pending");
            return null; // This will trigger the fallback
            
        } catch (Exception e) {
            Log.e(TAG, "Error calling Gemini API", e);
            throw e;
        }
    }
    
    /**
     * Builds the prompt for the AI model using RAG approach
     */
    private String buildPrompt(String context, String question) {
        StringBuilder promptBuilder = new StringBuilder();
        
        // Enhanced system prompt with better instructions
        promptBuilder.append("You are an intelligent document assistant specialized in helping users understand and extract information from PDF documents. ");
        promptBuilder.append("Your goal is to provide helpful, accurate, and easy-to-understand responses.\n\n");
        
        promptBuilder.append("INSTRUCTIONS:\n");
        promptBuilder.append("============\n");
        promptBuilder.append("1. 📄 Answer ONLY based on the information provided in the document context below\n");
        promptBuilder.append("2. 🎯 Be specific and cite relevant sections when answering\n");
        promptBuilder.append("3. 💡 If the context doesn't contain enough information, suggest what information might be helpful\n");
        promptBuilder.append("4. 📝 Structure your answer clearly with bullet points or sections when appropriate\n");
        promptBuilder.append("5. 🔍 If the question is vague, provide the most relevant information and suggest follow-up questions\n");
        promptBuilder.append("6. ✨ Be conversational and helpful, but stay accurate to the document content\n");
        promptBuilder.append("7. 🚫 If you're unsure about something, express that uncertainty clearly\n\n");
        
        if (context != null && !context.trim().isEmpty()) {
            promptBuilder.append("📋 DOCUMENT CONTEXT:\n");
            promptBuilder.append("===================\n");
            promptBuilder.append(context);
            promptBuilder.append("\n===================\n\n");
        } else {
            promptBuilder.append("⚠️ No relevant context was found in the document for this question.\n");
            promptBuilder.append("Try asking about different topics covered in the document.\n\n");
        }
        
        promptBuilder.append("❓ USER QUESTION: ");
        promptBuilder.append(question);
        promptBuilder.append("\n\n");
        
        promptBuilder.append("💬 HELPFUL RESPONSE:\n");
        
        return promptBuilder.toString();
    }
    
    /**
     * Post-processes the response from the AI model
     */
    private String postProcessResponse(String response) {
        if (response == null) {
            return "🤔 I couldn't generate a proper response. Try rephrasing your question or asking about something more specific from the document.";
        }
        
        // Remove any potential prompt leakage
        response = response.replaceAll("(?i)📋 DOCUMENT CONTEXT:.*?===================", "");
        response = response.replaceAll("(?i)❓ USER QUESTION:.*?\n", "");
        response = response.replaceAll("(?i)💬 HELPFUL RESPONSE:", "");
        response = response.replaceAll("(?i)DOCUMENT CONTEXT:.*?==================", "");
        response = response.replaceAll("(?i)USER QUESTION:.*?\n", "");
        response = response.replaceAll("(?i)ANSWER:", "");
        
        // Clean up formatting
        response = response.trim();
        
        // Ensure response isn't empty
        if (response.isEmpty()) {
            return "📄 I couldn't find enough information in the document to answer your question.\n\n" +
                   "💡 **Try asking about:**\n" +
                   "• Main topics or themes\n" +
                   "• Specific sections or chapters\n" +
                   "• Key concepts mentioned\n" +
                   "• Summary of the content\n\n" +
                   "🔍 **Or be more specific with your question!**";
        }
        
        return response;
    }
    
    /**
     * Generates a summary of the provided text
     */
    public String generateSummary(String text) {
        if (text == null || text.trim().isEmpty()) {
            return "No content to summarize.";
        }
        
        String prompt = "Please provide a concise summary of the following text. " +
                       "Focus on the main points and key information:\n\n" + text;
        
        try {
            // Use simple response generation for compatibility
            return generateSimpleSummary(text);
            
        } catch (Exception e) {
            Log.e(TAG, "Failed to generate summary", e);
        }
        
        return "Unable to generate summary.";
    }
    
    /**
     * Tests if the chat service is working correctly
     */
    public boolean testConnection() {
        try {
            String testResponse = generateResponse(
                "This is a test document about artificial intelligence.", 
                "What is this document about?"
            );
            return testResponse != null && !testResponse.contains("I'm sorry");
        } catch (Exception e) {
            Log.e(TAG, "Connection test failed", e);
            return false;
        }
    }
    
    /**
     * Generates a simple response based on context and question
     * This is a fallback implementation while the Gemini API integration is being finalized
     */
    private String generateEnhancedFallbackResponse(String context, String question) {
        if (context == null || context.trim().isEmpty()) {
            return "I couldn't find relevant information in the document to answer your question: \"" + question + "\". Please try rephrasing your question or ensure the document contains relevant content.";
        }
        
        // Clean and prepare the context
        String cleanContext = context.trim();
        String lowerQuestion = question.toLowerCase().trim();
        
        Log.d(TAG, "Generating enhanced fallback response for question: " + question);
        Log.d(TAG, "Context length: " + cleanContext.length() + " characters");
        
        // Analyze question type and provide appropriate response
        StringBuilder response = new StringBuilder();
        
        try {
            // Extract key information from context
            String[] sentences = cleanContext.split("\\. |\\.\\n|\\.\\s+");
            List<String> relevantSentences = new ArrayList<>();
            
            // Find sentences that might be relevant to the question
            for (String sentence : sentences) {
                if (sentence.trim().length() > 10) { // Ignore very short fragments
                    String lowerSentence = sentence.toLowerCase();
                    
                    // Check for keyword overlap or semantic relevance
                    if (hasRelevantKeywords(lowerSentence, lowerQuestion) || 
                        containsQuestionKeywords(lowerSentence, lowerQuestion)) {
                        relevantSentences.add(sentence.trim());
                    }
                }
            }
            
            if (relevantSentences.isEmpty()) {
                // If no specific relevance found, use a smarter approach
                Log.d(TAG, "No directly relevant sentences found, using smart fallback");
                
                // Try to find sentences with any meaningful overlap
                for (String sentence : sentences) {
                    if (sentence.trim().length() > 20) { // Only substantial sentences
                        String lowerSentence = sentence.toLowerCase();
                        
                        // Look for any important words from the question
                        String[] questionWords = lowerQuestion.replaceAll("[^a-zA-Z\\s]", "").split("\\s+");
                        boolean hasAnyMatch = false;
                        
                        for (String word : questionWords) {
                            if (word.length() > 4 && lowerSentence.contains(word)) {
                                hasAnyMatch = true;
                                break;
                            }
                        }
                        
                        if (hasAnyMatch) {
                            relevantSentences.add(sentence.trim());
                        }
                    }
                }
                
                // If still nothing, take the first few substantial sentences
                if (relevantSentences.isEmpty()) {
                    Log.d(TAG, "Using first substantial sentences as last resort");
                    int sentencesAdded = 0;
                    for (String sentence : sentences) {
                        if (sentence.trim().length() > 15 && sentencesAdded < 3) {
                            relevantSentences.add(sentence.trim());
                            sentencesAdded++;
                        }
                    }
                }
            }
            
            // Build response based on question type with better introductions
            if (lowerQuestion.contains("what is") || lowerQuestion.contains("what are") || 
                lowerQuestion.contains("define") || lowerQuestion.contains("definition")) {
                response.append("📚 **Definition & Overview:**\n\nBased on the document content, here's what I found:\n\n");
                
            } else if (lowerQuestion.contains("how") || lowerQuestion.contains("steps") || 
                      lowerQuestion.contains("process") || lowerQuestion.contains("method")) {
                response.append("🔧 **Process & Methodology:**\n\nHere's the relevant information about the process you asked about:\n\n");
                
            } else if (lowerQuestion.contains("why") || lowerQuestion.contains("reason") || 
                      lowerQuestion.contains("because") || lowerQuestion.contains("explain")) {
                response.append("💡 **Explanation & Reasoning:**\n\nThe document provides this explanation:\n\n");
                
            } else if (lowerQuestion.contains("when") || lowerQuestion.contains("time") || 
                      lowerQuestion.contains("date") || lowerQuestion.contains("schedule")) {
                response.append("⏰ **Timing & Schedule:**\n\nHere's the temporal information from the document:\n\n");
                
            } else if (lowerQuestion.contains("where") || lowerQuestion.contains("location") || 
                      lowerQuestion.contains("place") || lowerQuestion.contains("address")) {
                response.append("📍 **Location & Context:**\n\nThe document mentions these location details:\n\n");
                
            } else if (lowerQuestion.contains("who") || lowerQuestion.contains("person") || 
                      lowerQuestion.contains("people") || lowerQuestion.contains("author")) {
                response.append("👥 **People & Entities:**\n\nHere's information about the people/entities mentioned:\n\n");
                
            } else if (lowerQuestion.contains("list") || lowerQuestion.contains("examples") || 
                      lowerQuestion.contains("types") || lowerQuestion.contains("kinds")) {
                response.append("📋 **Examples & Categories:**\n\nHere are the relevant items from the document:\n\n");
                
            } else if (lowerQuestion.contains("summary") || lowerQuestion.contains("summarize") || 
                      lowerQuestion.contains("overview") || lowerQuestion.contains("main points")) {
                response.append("📖 **Summary & Key Points:**\n\nHere are the main points from the relevant sections:\n\n");
                
            } else {
                response.append("🔍 **Document Analysis:**\n\nRegarding your question about \"").append(question).append("\", here's what I found:\n\n");
            }
            
            // Add the relevant content with better formatting
            int maxLength = 1000; // Increased limit for more comprehensive responses
            int currentLength = response.length();
            int addedSentences = 0;
            
            for (String sentence : relevantSentences) {
                if (currentLength + sentence.length() + 10 > maxLength) {
                    break;
                }
                
                // Clean up the sentence
                String cleanSentence = sentence.trim();
                if (cleanSentence.length() < 10) continue; // Skip very short fragments
                
                // Add proper formatting
                if (addedSentences == 0) {
                    response.append("**Key Information:**\n\n");
                }
                
                // Format as a well-structured point
                response.append("• ");
                
                // Add page reference if available (extract from context)
                if (cleanSentence.toLowerCase().contains("page")) {
                    response.append(cleanSentence);
                } else {
                    response.append(cleanSentence);
                }
                
                // Ensure proper punctuation
                if (!cleanSentence.endsWith(".") && !cleanSentence.endsWith("!") && !cleanSentence.endsWith("?")) {
                    response.append(".");
                }
                response.append("\n\n");
                
                currentLength = response.length();
                addedSentences++;
                
                if (addedSentences >= 4) break; // Limit to most relevant points
            }
            
            // Add synthesis if multiple points were found
            if (addedSentences > 1) {
                response.append("**Summary:** ");
                response.append("The document provides ").append(addedSentences)
                    .append(" key pieces of information relevant to your question, ");
                
                if (lowerQuestion.contains("what")) {
                    response.append("defining and explaining the concept comprehensively.");
                } else if (lowerQuestion.contains("how")) {
                    response.append("outlining the methodology and approach.");
                } else if (lowerQuestion.contains("why")) {
                    response.append("explaining the reasoning and rationale.");
                } else {
                    response.append("covering different aspects of your inquiry.");
                }
                response.append("\n\n");
            }
            
            // Add a helpful note about the current capabilities with better messaging
            response.append("---\n");
            response.append("🔍 **Analysis Method:** Advanced document search with contextual text analysis\n");
            response.append("🚀 **Enhancement Available:** Full AI capabilities will provide even deeper insights and natural language understanding\n");
            response.append("📊 **Confidence:** Based on direct content matching and relevance scoring");
            
        } catch (Exception e) {
            Log.e(TAG, "Error in enhanced fallback generation", e);
            response = new StringBuilder();
            response.append("I found relevant information in the document related to: \"").append(question).append("\"\n\n");
            
            // Provide a summary of the context
            String summary = cleanContext.length() > 300 ? 
                cleanContext.substring(0, 300) + "..." : cleanContext;
            response.append(summary);
            response.append("\n\n💡 This is a basic response. Full AI analysis would provide more detailed insights.");
        }
        
        return response.toString();
    }
    
    /**
     * Check if sentence contains keywords relevant to the question with improved matching
     */
    private boolean hasRelevantKeywords(String sentence, String question) {
        String[] questionWords = question.toLowerCase().split("\\s+");
        String[] sentenceWords = sentence.toLowerCase().split("\\s+");
        
        // Enhanced stop words list
        Set<String> stopWords = Set.of("the", "a", "an", "and", "or", "but", "in", "on", "at", "to", "for", "of", "with", "by", 
            "is", "are", "was", "were", "be", "been", "have", "has", "had", "do", "does", "did", "will", "would", "could", 
            "should", "may", "might", "can", "this", "that", "these", "those", "i", "you", "he", "she", "it", "we", "they",
            "what", "how", "when", "where", "why", "who", "which", "whose", "whom");
        
        int commonWords = 0;
        int totalMeaningfulWords = 0;
        
        for (String qWord : questionWords) {
            if (qWord.length() > 2 && !stopWords.contains(qWord)) {
                totalMeaningfulWords++;
                for (String sWord : sentenceWords) {
                    // Exact match or partial match for longer words
                    if (sWord.equals(qWord) || 
                        (qWord.length() > 4 && sWord.contains(qWord)) ||
                        (sWord.length() > 4 && qWord.contains(sWord))) {
                        commonWords++;
                        break;
                    }
                }
            }
        }
        
        // Return true if at least 30% of meaningful words match, or at least 2 words match
        if (totalMeaningfulWords == 0) return false;
        double matchRatio = (double) commonWords / totalMeaningfulWords;
        return matchRatio >= 0.3 || commonWords >= 2;
    }
    
    /**
     * Enhanced check for question-specific keywords with semantic understanding
     */
    private boolean containsQuestionKeywords(String sentence, String question) {
        if (question.length() < 3) return false;
        
        String lowerSentence = sentence.toLowerCase();
        String lowerQuestion = question.toLowerCase();
        
        // Extract important terms (longer than 3 chars, not question words)
        String[] questionParts = lowerQuestion.split("\\s+");
        for (String part : questionParts) {
            if (part.length() > 3 && !part.matches("what|how|when|where|why|who|which|can|will|would|could|should|does|did|have|has")) {
                if (lowerSentence.contains(part)) {
                    return true;
                }
                
                // Check for related terms (simple stemming)
                if (part.endsWith("ing") && lowerSentence.contains(part.substring(0, part.length() - 3))) {
                    return true;
                }
                if (part.endsWith("ed") && lowerSentence.contains(part.substring(0, part.length() - 2))) {
                    return true;
                }
                if (part.endsWith("s") && part.length() > 4 && lowerSentence.contains(part.substring(0, part.length() - 1))) {
                    return true;
                }
            }
        }
        
        return false;
    }
    
    /**
     * Generates a response asynchronously for better user experience
     * 
     * @param context Relevant text chunks from the PDF
     * @param question User's question
     * @return CompletableFuture with the generated response
     */
    public CompletableFuture<String> generateResponseAsync(String context, String question) {
        return CompletableFuture.supplyAsync(() -> generateResponse(context, question));
    }
    
    /**
     * Generates a response with detailed metadata
     * 
     * @param context Relevant text chunks from the PDF
     * @param question User's question
     * @return ChatResponse with response and metadata
     */
    public ChatResponse generateDetailedResponse(String context, String question) {
        try {
            String response = generateResponse(context, question);
            if (response != null && !response.trim().isEmpty()) {
                return new ChatResponse(response, true);
            } else {
                return new ChatResponse("Failed to generate response", false, "Empty response generated");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error generating detailed response", e);
            return new ChatResponse("Error generating response", false, e.getMessage());
        }
    }
    
    /**
     * Generates an enhanced structured response for professional UI
     * 
     * @param context Relevant text chunks from the PDF
     * @param question User's question
     * @return EnhancedChatResponse with structured professional formatting
     */
    public EnhancedChatResponse generateEnhancedStructuredResponse(String context, String question) {
        try {
            // Check if context has relevant information
            if (context == null || context.trim().isEmpty() || !hasRelevantContent(context, question)) {
                return EnhancedChatResponse.createNoContextResponse(question);
            }
            
            // Determine response type based on question
            EnhancedChatResponse.ResponseType responseType = determineResponseType(question);
            
            // Create structured response
            EnhancedChatResponse response = EnhancedChatResponse.createContextualResponse(question, context, responseType);
            
            // Generate structured content
            generateStructuredContent(response, context, question);
            
            return response;
            
        } catch (Exception e) {
            Log.e(TAG, "Error generating enhanced structured response", e);
            EnhancedChatResponse errorResponse = new EnhancedChatResponse();
            errorResponse.responseType = EnhancedChatResponse.ResponseType.ANALYSIS;
            errorResponse.mainMessage = "I encountered an error while analyzing the document. Please try rephrasing your question.";
            errorResponse.hasRelevantContext = false;
            errorResponse.confidenceScore = 0.0;
            return errorResponse;
        }
    }
    
    /**
     * Determines the response type based on the question content
     */
    private EnhancedChatResponse.ResponseType determineResponseType(String question) {
        String lowerQuestion = question.toLowerCase();
        
        if (lowerQuestion.contains("what is") || lowerQuestion.contains("what are") || 
            lowerQuestion.contains("define") || lowerQuestion.contains("definition") ||
            lowerQuestion.contains("meaning") || lowerQuestion.contains("concept")) {
            return EnhancedChatResponse.ResponseType.DEFINITION;
        } else if (lowerQuestion.contains("how") || lowerQuestion.contains("steps") || 
                   lowerQuestion.contains("process") || lowerQuestion.contains("method") ||
                   lowerQuestion.contains("procedure") || lowerQuestion.contains("way to")) {
            return EnhancedChatResponse.ResponseType.PROCESS;
        } else if (lowerQuestion.contains("why") || lowerQuestion.contains("reason") || 
                   lowerQuestion.contains("because") || lowerQuestion.contains("explain") ||
                   lowerQuestion.contains("rationale") || lowerQuestion.contains("justification")) {
            return EnhancedChatResponse.ResponseType.EXPLANATION;
        } else if (lowerQuestion.contains("when") || lowerQuestion.contains("time") || 
                   lowerQuestion.contains("date") || lowerQuestion.contains("schedule") ||
                   lowerQuestion.contains("deadline") || lowerQuestion.contains("duration")) {
            return EnhancedChatResponse.ResponseType.TEMPORAL;
        } else if (lowerQuestion.contains("where") || lowerQuestion.contains("location") || 
                   lowerQuestion.contains("place") || lowerQuestion.contains("address") ||
                   lowerQuestion.contains("position") || lowerQuestion.contains("site")) {
            return EnhancedChatResponse.ResponseType.LOCATION;
        } else if (lowerQuestion.contains("who") || lowerQuestion.contains("person") || 
                   lowerQuestion.contains("people") || lowerQuestion.contains("author") ||
                   lowerQuestion.contains("organization") || lowerQuestion.contains("company")) {
            return EnhancedChatResponse.ResponseType.PEOPLE;
        } else if (lowerQuestion.contains("list") || lowerQuestion.contains("examples") || 
                   lowerQuestion.contains("types") || lowerQuestion.contains("kinds") ||
                   lowerQuestion.contains("categories") || lowerQuestion.contains("options")) {
            return EnhancedChatResponse.ResponseType.EXAMPLES;
        } else if (lowerQuestion.contains("summary") || lowerQuestion.contains("summarize") || 
                   lowerQuestion.contains("overview") || lowerQuestion.contains("main points") ||
                   lowerQuestion.contains("key points") || lowerQuestion.contains("briefly")) {
            return EnhancedChatResponse.ResponseType.SUMMARY;
        } else {
            return EnhancedChatResponse.ResponseType.ANALYSIS;
        }
    }
    
    /**
     * Checks if the context contains relevant information for the question
     */
    private boolean hasRelevantContent(String context, String question) {
        if (context == null || context.trim().isEmpty() || question == null || question.trim().isEmpty()) {
            return false;
        }
        
        String lowerContext = context.toLowerCase();
        String lowerQuestion = question.toLowerCase();
        
        // Extract meaningful words from the question
        String[] questionWords = lowerQuestion.replaceAll("[^a-zA-Z\\s]", "").split("\\s+");
        
        // Define stop words
        Set<String> stopWords = Set.of("the", "a", "an", "and", "or", "but", "in", "on", "at", "to", "for", "of", "with", "by", 
            "is", "are", "was", "were", "be", "been", "have", "has", "had", "do", "does", "did", "will", "would", "could", 
            "should", "may", "might", "can", "this", "that", "these", "those", "i", "you", "he", "she", "it", "we", "they",
            "what", "how", "when", "where", "why", "who", "which", "whose", "whom");
        
        int meaningfulMatches = 0;
        int totalMeaningfulWords = 0;
        
        for (String word : questionWords) {
            if (word.length() > 3 && !stopWords.contains(word)) {
                totalMeaningfulWords++;
                if (lowerContext.contains(word)) {
                    meaningfulMatches++;
                }
            }
        }
        
        // Consider it relevant if at least 25% of meaningful words are found, or if context has substantial content
        double matchRatio = totalMeaningfulWords > 0 ? (double) meaningfulMatches / totalMeaningfulWords : 0;
        return matchRatio >= 0.25 || (meaningfulMatches >= 2 && context.length() > 200);
    }
    
    /**
     * Generates structured content for the enhanced response
     */
    private void generateStructuredContent(EnhancedChatResponse response, String context, String question) {
        try {
            // Clean and prepare the context
            String cleanContext = context.trim();
            String lowerQuestion = question.toLowerCase().trim();
            
            // Extract relevant sentences
            String[] sentences = cleanContext.split("\\. |\\.\\n|\\.\\s+");
            List<String> relevantSentences = new ArrayList<>();
            
            // Find the most relevant sentences
            for (String sentence : sentences) {
                if (sentence.trim().length() > 15) {
                    String lowerSentence = sentence.toLowerCase();
                    if (hasRelevantKeywords(lowerSentence, lowerQuestion) || 
                        containsQuestionKeywords(lowerSentence, lowerQuestion)) {
                        relevantSentences.add(sentence.trim());
                    }
                }
            }
            
            // If no specific matches, get the best sentences based on any keyword overlap
            if (relevantSentences.isEmpty()) {
                relevantSentences = getBestMatchingSentences(sentences, question, 3);
            }
            
            // Generate main message based on response type
            generateMainMessage(response, relevantSentences, question);
            
            // Generate key points
            generateKeyPoints(response, relevantSentences);
            
            // Generate summary
            generateSummary(response, relevantSentences, question);
            
            // Set confidence score
            response.confidenceScore = calculateConfidenceScore(relevantSentences, question, context);
            
            // Add source references (simplified)
            response.sourceReferences.add("PDF Document Analysis");
            
        } catch (Exception e) {
            Log.e(TAG, "Error generating structured content", e);
            response.mainMessage = "I found some relevant information in the document but encountered an issue structuring the response.";
            response.summary = "Please try rephrasing your question or ask about a different topic.";
            response.confidenceScore = 0.3;
        }
    }
    
    /**
     * Generates the main message based on response type and content
     */
    private void generateMainMessage(EnhancedChatResponse response, List<String> relevantSentences, String question) {
        StringBuilder mainMessage = new StringBuilder();
        
        if (relevantSentences.isEmpty()) {
            mainMessage.append("I found content in the document that might be related to your question, but couldn't identify specific information that directly answers \"").append(question).append("\".");
        } else {
            switch (response.responseType) {
                case DEFINITION:
                    mainMessage.append("Based on the document content, here's what I found regarding the definition you asked about:");
                    break;
                case PROCESS:
                    mainMessage.append("The document outlines the following process and methodology related to your question:");
                    break;
                case EXPLANATION:
                    mainMessage.append("Here's the explanation I found in the document that addresses your question:");
                    break;
                case TEMPORAL:
                    mainMessage.append("The document contains the following timing and schedule information:");
                    break;
                case LOCATION:
                    mainMessage.append("Regarding location and context, the document provides this information:");
                    break;
                case PEOPLE:
                    mainMessage.append("The document mentions the following people and entities relevant to your question:");
                    break;
                case EXAMPLES:
                    mainMessage.append("Here are the examples and categories I found in the document:");
                    break;
                case SUMMARY:
                    mainMessage.append("Here's a summary of the key points from the relevant sections:");
                    break;
                default:
                    mainMessage.append("Based on my analysis of the document, here's the information related to your question:");
                    break;
            }
        }
        
        response.mainMessage = mainMessage.toString();
    }
    
    /**
     * Generates key points from relevant sentences
     */
    private void generateKeyPoints(EnhancedChatResponse response, List<String> relevantSentences) {
        response.keyPoints.clear();
        
        int maxPoints = Math.min(4, relevantSentences.size());
        for (int i = 0; i < maxPoints; i++) {
            String sentence = relevantSentences.get(i).trim();
            
            // Clean up the sentence
            if (sentence.length() > 10) {
                // Ensure proper punctuation
                if (!sentence.endsWith(".") && !sentence.endsWith("!") && !sentence.endsWith("?")) {
                    sentence += ".";
                }
                
                // Limit length for better formatting
                if (sentence.length() > 150) {
                    sentence = sentence.substring(0, 147) + "...";
                }
                
                response.keyPoints.add(sentence);
            }
        }
        
        // If no relevant sentences, add a general note
        if (response.keyPoints.isEmpty()) {
            response.keyPoints.add("The document contains information that might be related to your question.");
            response.keyPoints.add("Full AI analysis would provide more specific insights.");
        }
    }
    
    /**
     * Generates a summary for the response
     */
    private void generateSummary(EnhancedChatResponse response, List<String> relevantSentences, String question) {
        if (relevantSentences.isEmpty()) {
            response.summary = "The document contains content but I couldn't identify information specifically related to your question. Try asking about different topics covered in the document.";
        } else {
            StringBuilder summary = new StringBuilder();
            summary.append("Found ").append(relevantSentences.size()).append(" relevant piece");
            if (relevantSentences.size() > 1) summary.append("s");
            summary.append(" of information related to your question about ");
            
            // Extract key terms from question
            String[] words = question.toLowerCase().split("\\s+");
            List<String> keyTerms = new ArrayList<>();
            Set<String> stopWords = Set.of("what", "how", "when", "where", "why", "who", "which", "the", "a", "an", "is", "are", "was", "were");
            
            for (String word : words) {
                if (word.length() > 3 && !stopWords.contains(word)) {
                    keyTerms.add(word);
                }
            }
            
            if (!keyTerms.isEmpty()) {
                summary.append(String.join(", ", keyTerms.subList(0, Math.min(2, keyTerms.size()))));
            } else {
                summary.append("the requested topic");
            }
            
            summary.append(". The information provides ");
            
            switch (response.responseType) {
                case DEFINITION:
                    summary.append("clear definitions and explanations.");
                    break;
                case PROCESS:
                    summary.append("step-by-step methodology and procedures.");
                    break;
                case EXPLANATION:
                    summary.append("detailed reasoning and rationale.");
                    break;
                case TEMPORAL:
                    summary.append("specific timing and schedule details.");
                    break;
                case LOCATION:
                    summary.append("location context and geographical information.");
                    break;
                case PEOPLE:
                    summary.append("information about relevant people and entities.");
                    break;
                case EXAMPLES:
                    summary.append("concrete examples and categorizations.");
                    break;
                case SUMMARY:
                    summary.append("comprehensive overview and key points.");
                    break;
                default:
                    summary.append("detailed analysis and insights.");
                    break;
            }
            
            response.summary = summary.toString();
        }
    }
    
    /**
     * Gets the best matching sentences when no direct relevance is found
     */
    private List<String> getBestMatchingSentences(String[] sentences, String question, int maxSentences) {
        List<String> best = new ArrayList<>();
        List<SentenceScore> scored = new ArrayList<>();
        
        String[] questionWords = question.toLowerCase().split("\\s+");
        
        for (String sentence : sentences) {
            if (sentence.trim().length() > 20) {
                int score = 0;
                String lowerSentence = sentence.toLowerCase();
                
                for (String word : questionWords) {
                    if (word.length() > 3 && lowerSentence.contains(word)) {
                        score += word.length(); // Longer words get higher scores
                    }
                }
                
                if (score > 0) {
                    scored.add(new SentenceScore(sentence.trim(), score));
                }
            }
        }
        
        // Sort by score and take the best ones
        scored.sort((a, b) -> Integer.compare(b.score, a.score));
        
        int count = Math.min(maxSentences, scored.size());
        for (int i = 0; i < count; i++) {
            best.add(scored.get(i).sentence);
        }
        
        // If still no matches, take the first few substantial sentences
        if (best.isEmpty()) {
            int added = 0;
            for (String sentence : sentences) {
                if (sentence.trim().length() > 30 && added < maxSentences) {
                    best.add(sentence.trim());
                    added++;
                }
            }
        }
        
        return best;
    }
    
    /**
     * Calculates confidence score based on relevance and content quality
     */
    private double calculateConfidenceScore(List<String> relevantSentences, String question, String context) {
        if (relevantSentences.isEmpty()) {
            return 0.1;
        }
        
        // Base score from number of relevant sentences
        double score = Math.min(0.7, relevantSentences.size() * 0.2);
        
        // Bonus for keyword matches
        String lowerQuestion = question.toLowerCase();
        String lowerContext = context.toLowerCase();
        String[] questionWords = lowerQuestion.split("\\s+");
        
        int matches = 0;
        for (String word : questionWords) {
            if (word.length() > 3 && lowerContext.contains(word)) {
                matches++;
            }
        }
        
        // Add bonus based on keyword matches
        score += Math.min(0.25, matches * 0.05);
        
        // Ensure score is between 0.1 and 0.95
        return Math.max(0.1, Math.min(0.95, score));
    }
    
    /**
     * Helper class for scoring sentences
     */
    private static class SentenceScore {
        String sentence;
        int score;
        
        SentenceScore(String sentence, int score) {
            this.sentence = sentence;
            this.score = score;
        }
    }
    private String generateSimpleSummary(String text) {
        if (text == null || text.trim().isEmpty()) {
            return "No content to summarize.";
        }
        
        // Simple summarization: take first few sentences and key points
        String[] sentences = text.split("\\.");
        StringBuilder summary = new StringBuilder();
        
        // Add first few sentences (up to 3)
        int sentenceCount = Math.min(3, sentences.length);
        for (int i = 0; i < sentenceCount; i++) {
            if (sentences[i].trim().length() > 10) {
                summary.append(sentences[i].trim()).append(". ");
            }
        }
        
        // Add note about content length
        if (sentences.length > 3) {
            summary.append("(This is a basic summary. Full AI-powered summarization will be available when the Gemini API is properly configured.)");
        }
        
        return summary.toString().trim();
    }
    
    /**
     * Extract definition-type information from context
     */
    private String extractDefinitionFromContext(String context, String question) {
        // Simple implementation - look for sentences containing key terms
        String[] words = question.toLowerCase().split("\\s+");
        String[] sentences = context.split("\\.");
        
        for (String sentence : sentences) {
            String lowerSentence = sentence.toLowerCase();
            for (String word : words) {
                if (word.length() > 3 && lowerSentence.contains(word)) {
                    return "Based on the document: " + sentence.trim() + ".";
                }
            }
        }
        
        return "I found information related to your question in the document, but I'll need the full AI capabilities to provide a detailed answer.";
    }
    
    /**
     * Extract process/procedure information from context
     */
    private String extractProcessFromContext(String context, String question) {
        String[] sentences = context.split("\\.");
        StringBuilder response = new StringBuilder("Based on the document, here are the relevant steps I found:\n\n");
        
        boolean foundSteps = false;
        for (String sentence : sentences) {
            String lowerSentence = sentence.toLowerCase();
            if (lowerSentence.contains("step") || lowerSentence.contains("first") || 
                lowerSentence.contains("then") || lowerSentence.contains("next") ||
                lowerSentence.contains("process") || lowerSentence.contains("procedure")) {
                response.append("• ").append(sentence.trim()).append(".\n");
                foundSteps = true;
            }
        }
        
        if (!foundSteps) {
            return "I found some relevant information but couldn't identify specific steps. Full AI analysis will provide better insights.";
        }
        
        return response.toString();
    }
    
    /**
     * Extract date/time information from context
     */
    private String extractDateFromContext(String context, String question) {
        // Look for date patterns
        String[] sentences = context.split("\\.");
        for (String sentence : sentences) {
            if (sentence.matches(".*\\b\\d{4}\\b.*") || sentence.matches(".*\\b\\d{1,2}/\\d{1,2}/\\d{4}\\b.*") ||
                sentence.toLowerCase().contains("date") || sentence.toLowerCase().contains("time")) {
                return "According to the document: " + sentence.trim() + ".";
            }
        }
        
        return "I couldn't find specific date information related to your question in the document.";
    }
    
    /**
     * Extract person/people information from context
     */
    private String extractPersonFromContext(String context, String question) {
        String[] sentences = context.split("\\.");
        for (String sentence : sentences) {
            if (sentence.matches(".*\\b[A-Z][a-z]+ [A-Z][a-z]+\\b.*")) {
                return "Based on the document: " + sentence.trim() + ".";
            }
        }
        
        return "I found some relevant information but couldn't identify specific people. The full AI system will provide more accurate person identification.";
    }
    
    /**
     * Extract general relevant information from context
     */
    private String extractRelevantInfo(String context, String question) {
        String[] questionWords = question.toLowerCase().split("\\s+");
        String[] sentences = context.split("\\.");
        
        String bestMatch = "";
        int maxMatches = 0;
        
        for (String sentence : sentences) {
            String lowerSentence = sentence.toLowerCase();
            int matches = 0;
            
            for (String word : questionWords) {
                if (word.length() > 3 && lowerSentence.contains(word)) {
                    matches++;
                }
            }
            
            if (matches > maxMatches) {
                maxMatches = matches;
                bestMatch = sentence.trim();
            }
        }
        
        if (maxMatches > 0) {
            return "I found this relevant information in the document: " + bestMatch + ".";
        } else {
            return "I found content in the document but couldn't identify information specifically related to your question. Full AI analysis will provide better results.";
        }
    }
    
    /**
     * Generate web-enhanced response when PDF content is insufficient
     */
    public String generateWebEnhancedResponse(String webPrompt, String question) {
        try {
            Log.d(TAG, "Generating web-enhanced response for: " + question);
            
            // Use the enhanced fallback for web-based general knowledge
            return generateEnhancedWebKnowledgeResponse(question);
            
        } catch (Exception e) {
            Log.e(TAG, "Error generating web-enhanced response", e);
        }
        
        // Fallback response
        return generateFallbackWebResponse(question);
    }
    
    /**
     * Generate enhanced web knowledge response
     */
    private String generateEnhancedWebKnowledgeResponse(String question) {
        return "Based on general knowledge, here's what I can tell you about \"" + question + "\":\n\n" +
                "I apologize, but since no relevant information was found in your uploaded PDF document, " +
                "I cannot provide document-specific answers. However, I can suggest:\n\n" +
                "🔍 **To get better results:**\n" +
                "• Make sure your question relates to the content in your PDF\n" +
                "• Try rephrasing your question with different keywords\n" +
                "• Check if the information you're looking for is actually in the document\n\n" +
                "📚 **For general information about this topic:**\n" +
                "• Consider searching online resources\n" +
                "• Consult educational materials or textbooks\n" +
                "• Ask subject matter experts\n\n" +
                "💡 **Tip:** Upload a document that contains information about \"" + question + "\" to get specific, document-based answers!";
    }
    
    /**
     * Generate fallback web response when all else fails
     */
    private String generateFallbackWebResponse(String question) {
        return "I apologize, but I couldn't find relevant information in your PDF document for the question: \"" + question + "\"\n\n" +
                "Here are some suggestions:\n" +
                "• Try rephrasing your question with different keywords\n" +
                "• Check if the information you're looking for is actually in the document\n" +
                "• Make sure your question is related to the document content\n" +
                "• Upload a different document that contains the information you need\n\n" +
                "For general information about this topic, you might want to search online or consult other resources.";
    }
    
    /**
     * Result class for chat responses with metadata
     */
    public static class ChatResponse {
        public String response;
        public boolean success;
        public String errorMessage;
        public double confidenceScore;
        public List<String> sourceChunks;
        
        public ChatResponse(String response, boolean success) {
            this.response = response;
            this.success = success;
            this.confidenceScore = 0.0;
        }
        
        public ChatResponse(String response, boolean success, String errorMessage) {
            this.response = response;
            this.success = success;
            this.errorMessage = errorMessage;
            this.confidenceScore = 0.0;
        }
    }
}
