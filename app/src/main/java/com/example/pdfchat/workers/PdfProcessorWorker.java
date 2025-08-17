package com.example.pdfchat.workers;

import android.content.Context;
import android.content.pm.ServiceInfo;
import android.net.Uri;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import androidx.work.ForegroundInfo;
import androidx.work.Data;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.example.pdfchat.R;
import com.example.pdfchat.data.database.ChatPdfDatabase;
import com.example.pdfchat.data.database.entities.DocumentEntity;
import com.example.pdfchat.data.database.entities.TextChunkEntity;
import com.example.pdfchat.utils.NotificationHelper;
import com.example.pdfchat.utils.TextUtils;
import com.example.pdfchat.ai.GeminiEmbeddingService;
import com.example.pdfchat.utils.SecurityHelper;
import com.example.pdfchat.utils.VectorUtils;

import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.text.PDFTextStripper;

import java.io.InputStream;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Background worker for processing PDF documents
 * Extracts text, creates chunks, and generates embeddings
 */
public class PdfProcessorWorker extends Worker {
    
    private static final String TAG = "PdfProcessorWorker";
    
    // Input data keys
    public static final String KEY_PDF_URI = "pdf_uri";
    public static final String KEY_DOCUMENT_NAME = "document_name";
    public static final String KEY_FILE_SIZE = "file_size";
    
    // Output data keys
    public static final String KEY_DOCUMENT_ID = "document_id";
    public static final String KEY_SUCCESS = "success";
    public static final String KEY_ERROR_MESSAGE = "error_message";
    public static final String KEY_CHUNK_COUNT = "chunk_count";
    
    // Progress tracking
    public static final String KEY_PROGRESS_PHASE = "progress_phase";
    public static final String KEY_PROGRESS_PERCENT = "progress_percent";
    public static final String KEY_PROGRESS_MESSAGE = "progress_message";
    
    private final ChatPdfDatabase database;
    private final SecurityHelper securityHelper;
    private NotificationCompat.Builder notificationBuilder;
    
    public PdfProcessorWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
        this.database = ChatPdfDatabase.getDatabase(context);
        this.securityHelper = new SecurityHelper(context);
        
        // Initialize PDFBox
        PDFBoxResourceLoader.init(getApplicationContext());
    }
    
    @NonNull
    @Override
    public Result doWork() {
        try {
            // Set up foreground notification
            setForegroundAsync(createForegroundInfo("Processing PDF...", 0));
            
            // Get input data
            String pdfUriString = getInputData().getString(KEY_PDF_URI);
            String documentName = getInputData().getString(KEY_DOCUMENT_NAME);
            long fileSize = getInputData().getLong(KEY_FILE_SIZE, 0);
            
            if (pdfUriString == null || documentName == null) {
                return createFailureResult("Invalid input parameters");
            }
            
            Uri pdfUri = Uri.parse(pdfUriString);
            
            // Phase 1: Create document record
            updateProgress("Creating document record", 5);
            DocumentEntity document = new DocumentEntity(
                documentName, 
                pdfUriString, 
                fileSize, 
                0, // Will be updated after text extraction
                System.currentTimeMillis(), 
                false
            );
            long documentId = database.documentDao().insert(document);
            
            // Phase 2: Extract text from PDF
            updateProgress("Extracting text from PDF", 15);
            String extractedText = extractTextFromPdf(pdfUri);
            
            if (extractedText == null || extractedText.trim().isEmpty()) {
                database.documentDao().updateProcessingStatus(documentId, false, "failed", 0);
                return createFailureResult("No text could be extracted from the PDF");
            }
            
            // Phase 3: Clean and chunk the text
            updateProgress("Processing text into chunks", 25);
            String cleanedText = TextUtils.removePdfArtifacts(extractedText);
            List<TextUtils.TextChunk> chunks = TextUtils.splitIntoChunks(cleanedText);
            
            if (chunks.isEmpty()) {
                database.documentDao().updateProcessingStatus(documentId, false, "failed", 0);
                return createFailureResult("No valid text chunks could be created");
            }
            
            // Phase 4: Save text chunks to database
            updateProgress("Saving text chunks", 35);
            saveTextChunks(documentId, chunks);
            
            // Phase 5: Generate embeddings
            updateProgress("Generating embeddings", 45);
            String apiKey = securityHelper.getApiKey();
            
            if (apiKey == null || apiKey.trim().isEmpty()) {
                database.documentDao().updateProcessingStatus(documentId, false, "no_api_key", chunks.size());
                return createFailureResult("No API key found. Please configure your Gemini API key in settings.");
            }
            
            boolean embeddingsSuccess = generateEmbeddings(documentId, apiKey, chunks.size());
            
            if (!embeddingsSuccess) {
                database.documentDao().updateProcessingStatus(documentId, false, "embedding_failed", chunks.size());
                return createFailureResult("Failed to generate embeddings");
            }
            
            // Phase 6: Finalize
            updateProgress("Finalizing", 95);
            
            // Update document with final information
            int maxPageNumber = chunks.stream().mapToInt(chunk -> chunk.pageNumber).max().orElse(1);
            database.documentDao().updateProcessingStatus(documentId, true, "completed", chunks.size());
            
            // Update page count
            DocumentEntity updatedDoc = database.documentDao().getDocumentByIdSync(documentId);
            if (updatedDoc != null) {
                updatedDoc.setPageCount(maxPageNumber);
                database.documentDao().update(updatedDoc);
            }
            
            updateProgress("Processing complete", 100);
            
            // Return success result
            Data outputData = new Data.Builder()
                    .putLong(KEY_DOCUMENT_ID, documentId)
                    .putBoolean(KEY_SUCCESS, true)
                    .putInt(KEY_CHUNK_COUNT, chunks.size())
                    .build();
            
            return Result.success(outputData);
            
        } catch (Exception e) {
            Log.e(TAG, "Error processing PDF", e);
            return createFailureResult("Unexpected error: " + e.getMessage());
        }
    }
    
    /**
     * Extracts text from PDF document
     */
    private String extractTextFromPdf(Uri pdfUri) {
        try (InputStream inputStream = getApplicationContext().getContentResolver().openInputStream(pdfUri);
             PDDocument document = PDDocument.load(inputStream)) {
            
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
            
        } catch (Exception e) {
            Log.e(TAG, "Error extracting text from PDF", e);
            return null;
        }
    }
    
    /**
     * Saves text chunks to the database
     */
    private void saveTextChunks(long documentId, List<TextUtils.TextChunk> chunks) {
        try {
            for (int i = 0; i < chunks.size(); i++) {
                TextUtils.TextChunk chunk = chunks.get(i);
                TextChunkEntity entity = new TextChunkEntity(
                    documentId,
                    i,
                    chunk.text,
                    chunk.pageNumber,
                    chunk.startPosition,
                    chunk.endPosition
                );
                database.textChunkDao().insert(entity);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error saving text chunks", e);
            throw new RuntimeException("Failed to save text chunks", e);
        }
    }
    
    /**
     * Generates embeddings for all text chunks
     */
    private boolean generateEmbeddings(long documentId, String apiKey, int totalChunks) {
        try {
            GeminiEmbeddingService embeddingService = new GeminiEmbeddingService(apiKey);
            List<TextChunkEntity> chunks = database.textChunkDao().getChunksByDocumentIdSync(documentId);
            
            AtomicInteger processed = new AtomicInteger(0);
            int batchSize = 5; // Process in small batches to avoid rate limiting
            
            for (int i = 0; i < chunks.size(); i += batchSize) {
                int endIndex = Math.min(i + batchSize, chunks.size());
                List<TextChunkEntity> batch = chunks.subList(i, endIndex);
                
                for (TextChunkEntity chunk : batch) {
                    try {
                        float[] embedding = embeddingService.generateEmbedding(chunk.getTextContent());
                        if (embedding != null) {
                            String embeddingJson = VectorUtils.vectorToJson(embedding);
                            database.textChunkDao().updateEmbedding(chunk.getId(), embeddingJson);
                        }
                        
                        int currentProgress = processed.incrementAndGet();
                        int progressPercent = 45 + (int) ((currentProgress * 50.0) / totalChunks);
                        updateProgress(
                            String.format("Generating embeddings (%d/%d)", currentProgress, totalChunks),
                            progressPercent
                        );
                        
                        // Small delay to respect rate limits
                        Thread.sleep(100);
                        
                    } catch (Exception e) {
                        Log.w(TAG, "Failed to generate embedding for chunk " + chunk.getId(), e);
                        // Continue with other chunks
                    }
                }
                
                // Longer delay between batches
                if (endIndex < chunks.size()) {
                    Thread.sleep(1000);
                }
            }
            
            return true;
            
        } catch (Exception e) {
            Log.e(TAG, "Error generating embeddings", e);
            return false;
        }
    }
    
    /**
     * Updates progress and notification
     */
    private void updateProgress(String message, int percent) {
        try {
            // Update work progress
            Data progressData = new Data.Builder()
                    .putString(KEY_PROGRESS_MESSAGE, message)
                    .putInt(KEY_PROGRESS_PERCENT, percent)
                    .build();
            setProgressAsync(progressData);
            
            // Update notification
            setForegroundAsync(createForegroundInfo(message, percent));
            
        } catch (Exception e) {
            Log.w(TAG, "Error updating progress", e);
        }
    }
    
    /**
     * Creates foreground info for the notification with proper service type
     */
    private ForegroundInfo createForegroundInfo(String message, int progress) {
        if (notificationBuilder == null) {
            notificationBuilder = NotificationHelper.createPdfProcessingNotification(
                getApplicationContext(),
                "Processing PDF",
                message
            );
        }
        
        notificationBuilder
                .setContentText(message)
                .setProgress(100, progress, false);
        
        // For Android API 29+ (Q) and SDK 36, explicitly specify the foreground service type
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            return new ForegroundInfo(
                NotificationHelper.NOTIFICATION_ID_PDF_PROCESSING,
                notificationBuilder.build(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            );
        } else {
            return new ForegroundInfo(
                NotificationHelper.NOTIFICATION_ID_PDF_PROCESSING,
                notificationBuilder.build()
            );
        }
    }
    
    /**
     * Creates a failure result with error message
     */
    private Result createFailureResult(String errorMessage) {
        Data outputData = new Data.Builder()
                .putBoolean(KEY_SUCCESS, false)
                .putString(KEY_ERROR_MESSAGE, errorMessage)
                .build();
        
        return Result.failure(outputData);
    }
}
