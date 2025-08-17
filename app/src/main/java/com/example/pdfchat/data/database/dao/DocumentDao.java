package com.example.pdfchat.data.database.dao;

import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Insert;
import androidx.room.Update;
import androidx.room.Delete;
import androidx.lifecycle.LiveData;
import com.example.pdfchat.data.database.entities.DocumentEntity;
import java.util.List;

/**
 * Data Access Object for Document operations
 */
@Dao
public interface DocumentDao {
    
    @Insert
    long insert(DocumentEntity document);
    
    @Update
    void update(DocumentEntity document);
    
    @Delete
    void delete(DocumentEntity document);
    
    @Query("SELECT * FROM documents ORDER BY upload_date DESC")
    LiveData<List<DocumentEntity>> getAllDocuments();
    
    @Query("SELECT * FROM documents WHERE id = :documentId")
    LiveData<DocumentEntity> getDocumentById(long documentId);
    
    @Query("SELECT * FROM documents WHERE id = :documentId")
    DocumentEntity getDocumentByIdSync(long documentId);
    
    @Query("SELECT * FROM documents WHERE is_processed = 1 ORDER BY upload_date DESC LIMIT 1")
    LiveData<DocumentEntity> getLatestProcessedDocument();
    
    @Query("SELECT * FROM documents WHERE is_processed = 1 ORDER BY upload_date DESC LIMIT 1")
    DocumentEntity getLatestProcessedDocumentSync();
    
    @Query("UPDATE documents SET is_processed = :isProcessed, processing_status = :status, chunk_count = :chunkCount WHERE id = :documentId")
    void updateProcessingStatus(long documentId, boolean isProcessed, String status, int chunkCount);
    
    @Query("DELETE FROM documents WHERE id = :documentId")
    void deleteById(long documentId);
    
    @Query("SELECT COUNT(*) FROM documents")
    LiveData<Integer> getDocumentCount();
    
    @Query("SELECT * FROM documents WHERE name LIKE :searchQuery OR file_path LIKE :searchQuery")
    LiveData<List<DocumentEntity>> searchDocuments(String searchQuery);
}
