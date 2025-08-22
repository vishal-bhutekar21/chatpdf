package com.example.pdfchat.viewmodels;

import android.app.Application;
import android.net.Uri;
import android.util.Log;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.work.Data;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;
import androidx.work.Constraints;
import androidx.work.NetworkType;
import androidx.work.OutOfQuotaPolicy;

import com.example.pdfchat.ai.RAGService;
import com.example.pdfchat.ai.GeminiChatService;
import com.example.pdfchat.ai.EnhancedChatResponse;
import com.example.pdfchat.data.database.ChatPdfDatabase;
import com.example.pdfchat.data.database.entities.DocumentEntity;
import com.example.pdfchat.data.database.entities.ChatMessageEntity;
import com.example.pdfchat.ui.models.ChatMessage;
import com.example.pdfchat.workers.PdfProcessorWorker;
import com.example.pdfchat.utils.SecurityHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * ViewModel for MainActivity
 * Manages UI state and coordinates between UI and data layers
 */
public class MainViewModel extends AndroidViewModel {
    
    private static final String TAG = "MainViewModel";
    
    private final ChatPdfDatabase database;
    private final RAGService ragService;
    private final GeminiChatService geminiChatService;
    private final SecurityHelper securityHelper;
    private final Executor executor;
    
    // LiveData for UI state
    private final MutableLiveData<List<ChatMessage>> chatMessages = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<DocumentEntity> currentDocument = new MutableLiveData<>();
    private final MutableLiveData<String> processingStatus = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<String> currentWorkId = new MutableLiveData<>();
    
    private long currentDocumentId = -1;
    
    public MainViewModel(Application application) {
        super(application);
        this.database = ChatPdfDatabase.getDatabase(application);
        this.ragService = new RAGService(application);
        this.securityHelper = new SecurityHelper(application);
        this.executor = Executors.newSingleThreadExecutor();
        
        // Initialize GeminiChatService with API key
        String apiKey = securityHelper.getApiKey();
        this.geminiChatService = new GeminiChatService(apiKey != null ? apiKey : "");
        
        loadLatestDocument();
    }
    
    // Public getters for LiveData
    public LiveData<List<ChatMessage>> getChatMessages() {
        return chatMessages;
    }
    
    public LiveData<DocumentEntity> getCurrentDocument() {
        return currentDocument;
    }
    
    public LiveData<String> getProcessingStatus() {
        return processingStatus;
    }
    
    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }
    
    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }
    
    public LiveData<String> getCurrentWorkId() {
        return currentWorkId;
    }
    
    public LiveData<WorkInfo> getCurrentWorkInfo() {
        String workId = currentWorkId.getValue();
        if (workId != null) {
            try {
                return WorkManager.getInstance(getApplication())
                        .getWorkInfoByIdLiveData(java.util.UUID.fromString(workId));
            } catch (Exception e) {
                Log.e(TAG, "Error getting work info", e);
            }
        }
        return new MutableLiveData<>();
    }
    
    /**
     * Processes a PDF document
     */
    public void processPdfDocument(Uri pdfUri) {
        if (!securityHelper.hasApiKey()) {
            errorMessage.setValue("Please configure your API key in settings first.");
            return;
        }
        
        executor.execute(() -> {
            try {
                // Get file name from URI
                String fileName = "document_" + System.currentTimeMillis() + ".pdf";
                
                // Create work request for PDF processing
                Data inputData = new Data.Builder()
                        .putString(PdfProcessorWorker.KEY_PDF_URI, pdfUri.toString())
                        .putString(PdfProcessorWorker.KEY_DOCUMENT_NAME, fileName)
                        .putLong(PdfProcessorWorker.KEY_FILE_SIZE, 0L) // We don't have size info from URI
                        .build();
                
                // Create constraints for the work request
                Constraints constraints = new Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build();
                
                OneTimeWorkRequest workRequest = new OneTimeWorkRequest.Builder(PdfProcessorWorker.class)
                        .setInputData(inputData)
                        .setConstraints(constraints)
                        .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                        .build();
                
                WorkManager workManager = WorkManager.getInstance(getApplication());
                workManager.enqueue(workRequest);
                
                // Store the work ID for observation from the UI
                currentWorkId.postValue(workRequest.getId().toString());
                processingStatus.postValue("processing");
                
            } catch (Exception e) {
                Log.e(TAG, "Error starting PDF processing", e);
                errorMessage.postValue("Failed to start PDF processing: " + e.getMessage());
                processingStatus.postValue("error");
            }
        });
    }
    
    /**
     * Sends a chat message with enhanced AI response
     */
    public void sendMessage(String messageText) {
        if (currentDocumentId == -1) {
            errorMessage.setValue("Please upload a PDF document first.");
            return;
        }
        
        if (messageText == null || messageText.trim().isEmpty()) {
            return;
        }
        
        // Add user message to chat
        ChatMessage userMessage = new ChatMessage(
            ChatMessage.TYPE_USER,
            messageText.trim(),
            System.currentTimeMillis()
        );
        
        List<ChatMessage> currentMessages = chatMessages.getValue();
        if (currentMessages == null) {
            currentMessages = new ArrayList<>();
        }
        currentMessages.add(userMessage);
        chatMessages.setValue(new ArrayList<>(currentMessages));
        
        // Save user message to database
        executor.execute(() -> {
            ChatMessageEntity messageEntity = new ChatMessageEntity(
                currentDocumentId,
                ChatMessage.TYPE_USER,
                messageText.trim(),
                System.currentTimeMillis()
            );
            database.chatMessageDao().insert(messageEntity);
        });
        
        // Set loading state
        isLoading.setValue(true);
        
        // Process with enhanced RAG that includes web fallback
        ragService.processQuestionWithWebFallback(currentDocumentId, messageText, new RAGService.RAGCallback() {
            @Override
            public void onSuccess(RAGService.RAGResponse ragResponse) {
                // Use RAG context to generate enhanced response
                executor.execute(() -> {
                    try {
                        // Build context from RAG results
                        StringBuilder contextBuilder = new StringBuilder();
                        if (ragResponse.sourceChunks != null && !ragResponse.sourceChunks.isEmpty()) {
                            for (RAGService.SourceChunk chunk : ragResponse.sourceChunks) {
                                contextBuilder.append(chunk.text).append("\n\n");
                            }
                        }
                        
                        String context = contextBuilder.toString().trim();
                        
                        // Generate enhanced response
                        EnhancedChatResponse enhancedResponse = geminiChatService.generateEnhancedStructuredResponse(context, messageText);
                        
                        // Create bot message with enhanced response
                        ChatMessage botMessage = new ChatMessage(
                            ChatMessage.TYPE_BOT,
                            enhancedResponse,
                            System.currentTimeMillis()
                        );
                        
                        // Update source chunks from RAG
                        if (ragResponse.sourceChunks != null && !ragResponse.sourceChunks.isEmpty()) {
                            botMessage.setSourceChunks(ragResponse.sourceChunks);
                        }
                        
                        // Update UI on main thread
                        List<ChatMessage> messages = chatMessages.getValue();
                        if (messages == null) {
                            messages = new ArrayList<>();
                        }
                        messages.add(botMessage);
                        chatMessages.postValue(new ArrayList<>(messages));
                        
                        // Save bot message to database
                        ChatMessageEntity messageEntity = new ChatMessageEntity(
                            currentDocumentId,
                            ChatMessage.TYPE_BOT,
                            enhancedResponse.getFormattedResponse(),
                            System.currentTimeMillis()
                        );
                        messageEntity.setConfidenceScore(enhancedResponse.confidenceScore);
                        database.chatMessageDao().insert(messageEntity);
                        
                    } catch (Exception e) {
                        Log.e(TAG, "Error generating enhanced response", e);
                        
                        // Fallback to standard RAG response
                        ChatMessage botMessage = new ChatMessage(
                            ChatMessage.TYPE_BOT,
                            ragResponse.answer,
                            System.currentTimeMillis(),
                            ragResponse.sourceChunks,
                            ragResponse.maxSimilarity
                        );
                        
                        List<ChatMessage> messages = chatMessages.getValue();
                        if (messages == null) {
                            messages = new ArrayList<>();
                        }
                        messages.add(botMessage);
                        chatMessages.postValue(new ArrayList<>(messages));
                        
                        // Save fallback message
                        ChatMessageEntity messageEntity = new ChatMessageEntity(
                            currentDocumentId,
                            ChatMessage.TYPE_BOT,
                            ragResponse.answer,
                            System.currentTimeMillis()
                        );
                        messageEntity.setConfidenceScore(ragResponse.maxSimilarity);
                        database.chatMessageDao().insert(messageEntity);
                    } finally {
                        isLoading.postValue(false);
                    }
                });
            }
            
            @Override
            public void onError(String error) {
                isLoading.postValue(false);
                errorMessage.postValue(error);
            }
            
            @Override
            public void onProgress(String progress) {
                // Could show progress in UI if needed
            }
        });
    }
    
    /**
     * Clears the current chat
     */
    public void clearChat() {
        if (currentDocumentId == -1) {
            return;
        }
        
        executor.execute(() -> {
            database.chatMessageDao().deleteMessagesByDocumentId(currentDocumentId);
        });
        
        chatMessages.setValue(new ArrayList<>());
    }
    
    /**
     * Refreshes data from database
     */
    public void refreshData() {
        loadLatestDocument();
        if (currentDocumentId != -1) {
            loadChatMessages();
        }
    }
    
    /**
     * Clears error message
     */
    public void clearError() {
        errorMessage.setValue(null);
    }
    
    private void loadLatestDocument() {
        executor.execute(() -> {
            try {
                DocumentEntity document = database.documentDao().getLatestProcessedDocumentSync();
                if (document != null) {
                    currentDocumentId = document.getId();
                    currentDocument.postValue(document);
                    loadChatMessages();
                }
            } catch (Exception e) {
                Log.e(TAG, "Error loading latest document", e);
            }
        });
    }
    
    private void loadChatMessages() {
        if (currentDocumentId == -1) {
            return;
        }
        
        executor.execute(() -> {
            try {
                List<ChatMessageEntity> messageEntities = database.chatMessageDao()
                        .getMessagesByDocumentIdSync(currentDocumentId);
                
                List<ChatMessage> messages = new ArrayList<>();
                for (ChatMessageEntity entity : messageEntities) {
                    ChatMessage message = new ChatMessage(
                        entity.getMessageType(),
                        entity.getContent(),
                        entity.getTimestamp()
                    );
                    message.setConfidence(entity.getConfidenceScore());
                    messages.add(message);
                }
                
                chatMessages.postValue(messages);
                
            } catch (Exception e) {
                Log.e(TAG, "Error loading chat messages", e);
            }
        });
    }
    
    private void handleWorkProgress(WorkInfo workInfo) {
        switch (workInfo.getState()) {
            case RUNNING:
                Data progress = workInfo.getProgress();
                String message = progress.getString(PdfProcessorWorker.KEY_PROGRESS_MESSAGE);
                if (message != null) {
                    processingStatus.postValue("processing");
                }
                break;
                
            case SUCCEEDED:
                Data outputData = workInfo.getOutputData();
                long documentId = outputData.getLong(PdfProcessorWorker.KEY_DOCUMENT_ID, -1);
                if (documentId != -1) {
                    currentDocumentId = documentId;
                    loadLatestDocument();
                }
                processingStatus.postValue("completed");
                break;
                
            case FAILED:
                Data failureData = workInfo.getOutputData();
                String error = failureData.getString(PdfProcessorWorker.KEY_ERROR_MESSAGE);
                errorMessage.postValue(error != null ? error : "PDF processing failed");
                processingStatus.postValue("error");
                break;
                
            case CANCELLED:
                processingStatus.postValue("error");
                break;
        }
    }
    
    /**
     * Get the current document ID for suggestions
     */
    public long getCurrentDocumentId() {
        return currentDocumentId;
    }
}
