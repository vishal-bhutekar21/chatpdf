package com.example.pdfchat.data.database.entities;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.ColumnInfo;
import androidx.room.ForeignKey;
import androidx.room.Index;

/**
 * Entity representing a chat message
 */
@Entity(
    tableName = "chat_messages",
    foreignKeys = @ForeignKey(
        entity = DocumentEntity.class,
        parentColumns = "id",
        childColumns = "document_id",
        onDelete = ForeignKey.CASCADE
    ),
    indices = @Index("document_id")
)
public class ChatMessageEntity {
    
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    public long id;
    
    @ColumnInfo(name = "document_id")
    public long documentId;
    
    @ColumnInfo(name = "message_type")
    public String messageType; // "user" or "bot"
    
    @ColumnInfo(name = "content")
    public String content;
    
    @ColumnInfo(name = "timestamp")
    public long timestamp;
    
    @ColumnInfo(name = "source_chunks")
    public String sourceChunks; // JSON string of chunk IDs used for this response
    
    @ColumnInfo(name = "confidence_score")
    public double confidenceScore;
    
    // Constructors
    public ChatMessageEntity() {}
    
    public ChatMessageEntity(long documentId, String messageType, String content, long timestamp) {
        this.documentId = documentId;
        this.messageType = messageType;
        this.content = content;
        this.timestamp = timestamp;
        this.confidenceScore = 0.0;
    }
    
    // Getters and setters
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    
    public long getDocumentId() { return documentId; }
    public void setDocumentId(long documentId) { this.documentId = documentId; }
    
    public String getMessageType() { return messageType; }
    public void setMessageType(String messageType) { this.messageType = messageType; }
    
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    
    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    
    public String getSourceChunks() { return sourceChunks; }
    public void setSourceChunks(String sourceChunks) { this.sourceChunks = sourceChunks; }
    
    public double getConfidenceScore() { return confidenceScore; }
    public void setConfidenceScore(double confidenceScore) { this.confidenceScore = confidenceScore; }
}
