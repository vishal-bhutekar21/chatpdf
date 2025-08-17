package com.example.pdfchat.data.database.entities;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.ColumnInfo;

/**
 * Entity representing a PDF document in the database
 */
@Entity(tableName = "documents")
public class DocumentEntity {
    
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    public long id;
    
    @ColumnInfo(name = "name")
    public String name;
    
    @ColumnInfo(name = "file_path")
    public String filePath;
    
    @ColumnInfo(name = "file_size")
    public long fileSize;
    
    @ColumnInfo(name = "page_count")
    public int pageCount;
    
    @ColumnInfo(name = "upload_date")
    public long uploadDate;
    
    @ColumnInfo(name = "is_processed")
    public boolean isProcessed;
    
    @ColumnInfo(name = "processing_status")
    public String processingStatus;
    
    @ColumnInfo(name = "chunk_count")
    public int chunkCount;
    
    // Constructors
    public DocumentEntity() {}
    
    public DocumentEntity(String name, String filePath, long fileSize, 
                         int pageCount, long uploadDate, boolean isProcessed) {
        this.name = name;
        this.filePath = filePath;
        this.fileSize = fileSize;
        this.pageCount = pageCount;
        this.uploadDate = uploadDate;
        this.isProcessed = isProcessed;
        this.processingStatus = "pending";
        this.chunkCount = 0;
    }
    
    // Getters and setters
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
    
    public long getFileSize() { return fileSize; }
    public void setFileSize(long fileSize) { this.fileSize = fileSize; }
    
    public int getPageCount() { return pageCount; }
    public void setPageCount(int pageCount) { this.pageCount = pageCount; }
    
    public long getUploadDate() { return uploadDate; }
    public void setUploadDate(long uploadDate) { this.uploadDate = uploadDate; }
    
    public boolean isProcessed() { return isProcessed; }
    public void setProcessed(boolean processed) { this.isProcessed = processed; }
    
    public String getProcessingStatus() { return processingStatus; }
    public void setProcessingStatus(String processingStatus) { this.processingStatus = processingStatus; }
    
    public int getChunkCount() { return chunkCount; }
    public void setChunkCount(int chunkCount) { this.chunkCount = chunkCount; }
}
