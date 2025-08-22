package com.example.pdfchat.data.database.dao;

import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Insert;
import androidx.room.Update;
import androidx.room.Delete;
import androidx.lifecycle.LiveData;
import com.example.pdfchat.data.database.entities.TextChunkEntity;
import java.util.List;

/**
 * Data Access Object for TextChunk operations
 */
@Dao
public interface TextChunkDao {
    
    @Insert
    void insert(TextChunkEntity textChunk);
    
    @Insert
    void insertAll(List<TextChunkEntity> textChunks);
    
    @Update
    void update(TextChunkEntity textChunk);
    
    @Delete
    void delete(TextChunkEntity textChunk);
    
    @Query("SELECT * FROM text_chunks WHERE document_id = :documentId ORDER BY chunk_index")
    LiveData<List<TextChunkEntity>> getChunksByDocumentId(long documentId);
    
    @Query("SELECT * FROM text_chunks WHERE document_id = :documentId ORDER BY chunk_index")
    List<TextChunkEntity> getChunksByDocumentIdSync(long documentId);
    
    @Query("SELECT * FROM text_chunks WHERE document_id = :documentId AND embedding_vector IS NOT NULL")
    List<TextChunkEntity> getProcessedChunksByDocumentId(long documentId);
    
    @Query("SELECT * FROM text_chunks WHERE id = :chunkId")
    TextChunkEntity getChunkById(long chunkId);
    
    @Query("UPDATE text_chunks SET embedding_vector = :embeddingVector WHERE id = :chunkId")
    void updateEmbedding(long chunkId, String embeddingVector);
    
    @Query("DELETE FROM text_chunks WHERE document_id = :documentId")
    void deleteChunksByDocumentId(long documentId);
    
    @Query("SELECT COUNT(*) FROM text_chunks WHERE document_id = :documentId")
    int getChunkCount(long documentId);
    
    @Query("SELECT COUNT(*) FROM text_chunks WHERE document_id = :documentId AND embedding_vector IS NOT NULL")
    int getProcessedChunkCount(long documentId);
    
    @Query("SELECT * FROM text_chunks WHERE document_id = :documentId AND page_number = :pageNumber")
    List<TextChunkEntity> getChunksByPage(long documentId, int pageNumber);
    
    @Query("SELECT * FROM text_chunks WHERE document_id = :documentId AND text_content LIKE :searchTerm ORDER BY chunk_index LIMIT 10")
    List<TextChunkEntity> searchChunks(long documentId, String searchTerm);
}
