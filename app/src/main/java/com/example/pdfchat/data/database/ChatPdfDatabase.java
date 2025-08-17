package com.example.pdfchat.data.database;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import android.content.Context;
import com.example.pdfchat.data.database.entities.DocumentEntity;
import com.example.pdfchat.data.database.entities.TextChunkEntity;
import com.example.pdfchat.data.database.entities.ChatMessageEntity;
import com.example.pdfchat.data.database.dao.DocumentDao;
import com.example.pdfchat.data.database.dao.TextChunkDao;
import com.example.pdfchat.data.database.dao.ChatMessageDao;

/**
 * Room database for the Chat with PDF app
 */
@Database(
    entities = {
        DocumentEntity.class,
        TextChunkEntity.class,
        ChatMessageEntity.class
    },
    version = 1,
    exportSchema = false
)
public abstract class ChatPdfDatabase extends RoomDatabase {
    
    private static volatile ChatPdfDatabase INSTANCE;
    
    public abstract DocumentDao documentDao();
    public abstract TextChunkDao textChunkDao();
    public abstract ChatMessageDao chatMessageDao();
    
    public static ChatPdfDatabase getDatabase(Context context) {
        if (INSTANCE == null) {
            synchronized (ChatPdfDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                        context.getApplicationContext(),
                        ChatPdfDatabase.class,
                        "chat_pdf_database"
                    )
                    .fallbackToDestructiveMigration()
                    .build();
                }
            }
        }
        return INSTANCE;
    }
    
    public static void destroyInstance() {
        INSTANCE = null;
    }
}
