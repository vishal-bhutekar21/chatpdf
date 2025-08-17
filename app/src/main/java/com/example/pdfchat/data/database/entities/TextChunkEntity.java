package com.example.pdfchat.data.database.entities;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.ColumnInfo;
import androidx.room.ForeignKey;
import androidx.room.Index;

/**
 * Entity representing a text chunk from a PDF document
 */
@Entity(
    tableName = "text_chunks",
    foreignKeys = @ForeignKey(
        entity = DocumentEntity.class,
        parentColumns = "id",
        childColumns = "document_id",
        onDelete = ForeignKey.CASCADE
    ),
    indices = @Index("document_id")
)
public class TextChunkEntity {
    
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    public long id;
    
    @ColumnInfo(name = "document_id")
    public long documentId;
    
    @ColumnInfo(name = "chunk_index")
    public int chunkIndex;
    
    @ColumnInfo(name = "text_content")
    public String textContent;
    
    @ColumnInfo(name = "page_number")
    public int pageNumber;
    
    @ColumnInfo(name = "start_position")
    public int startPosition;
    
    @ColumnInfo(name = "end_position")
    public int endPosition;
    
    @ColumnInfo(name = "embedding_vector")
    public String embeddingVector; // JSON string of float array
    
    @ColumnInfo(name = "created_date")
    public long createdDate;
    
    // Constructors
    public TextChunkEntity() {}
    
    public TextChunkEntity(long documentId, int chunkIndex, String textContent,
                          int pageNumber, int startPosition, int endPosition) {
        this.documentId = documentId;
        this.chunkIndex = chunkIndex;
        this.textContent = textContent;
        this.pageNumber = pageNumber;
        this.startPosition = startPosition;
        this.endPosition = endPosition;
        this.createdDate = System.currentTimeMillis();
    }
    
    // Getters and setters
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    
    public long getDocumentId() { return documentId; }
    public void setDocumentId(long documentId) { this.documentId = documentId; }
    
    public int getChunkIndex() { return chunkIndex; }
    public void setChunkIndex(int chunkIndex) { this.chunkIndex = chunkIndex; }
    
    public String getTextContent() { return textContent; }
    public void setTextContent(String textContent) { this.textContent = textContent; }
    
    public int getPageNumber() { return pageNumber; }
    public void setPageNumber(int pageNumber) { this.pageNumber = pageNumber; }
    
    public int getStartPosition() { return startPosition; }
    public void setStartPosition(int startPosition) { this.startPosition = startPosition; }
    
    public int getEndPosition() { return endPosition; }
    public void setEndPosition(int endPosition) { this.endPosition = endPosition; }
    
    public String getEmbeddingVector() { return embeddingVector; }
    public void setEmbeddingVector(String embeddingVector) { this.embeddingVector = embeddingVector; }
    
    public long getCreatedDate() { return createdDate; }
    public void setCreatedDate(long createdDate) { this.createdDate = createdDate; }
}
