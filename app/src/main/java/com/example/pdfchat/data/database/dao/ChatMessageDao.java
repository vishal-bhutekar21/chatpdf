package com.example.pdfchat.data.database.dao;

import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Insert;
import androidx.room.Update;
import androidx.room.Delete;
import androidx.lifecycle.LiveData;
import com.example.pdfchat.data.database.entities.ChatMessageEntity;
import java.util.List;

/**
 * Data Access Object for ChatMessage operations
 */
@Dao
public interface ChatMessageDao {
    
    @Insert
    long insert(ChatMessageEntity chatMessage);
    
    @Update
    void update(ChatMessageEntity chatMessage);
    
    @Delete
    void delete(ChatMessageEntity chatMessage);
    
    @Query("SELECT * FROM chat_messages WHERE document_id = :documentId ORDER BY timestamp ASC")
    LiveData<List<ChatMessageEntity>> getMessagesByDocumentId(long documentId);
    
    @Query("SELECT * FROM chat_messages WHERE document_id = :documentId ORDER BY timestamp ASC")
    List<ChatMessageEntity> getMessagesByDocumentIdSync(long documentId);
    
    @Query("DELETE FROM chat_messages WHERE document_id = :documentId")
    void deleteMessagesByDocumentId(long documentId);
    
    @Query("DELETE FROM chat_messages WHERE document_id = :documentId AND message_type = 'user'")
    void deleteUserMessagesByDocumentId(long documentId);
    
    @Query("SELECT COUNT(*) FROM chat_messages WHERE document_id = :documentId")
    int getMessageCount(long documentId);
    
    @Query("SELECT * FROM chat_messages WHERE id = :messageId")
    ChatMessageEntity getMessageById(long messageId);
    
    @Query("SELECT * FROM chat_messages WHERE document_id = :documentId ORDER BY timestamp DESC LIMIT 1")
    ChatMessageEntity getLastMessage(long documentId);
}
