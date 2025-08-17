package com.example.pdfchat;

import android.app.Application;
import androidx.work.Configuration;
import androidx.work.WorkManager;
import androidx.work.Constraints;
import androidx.work.NetworkType;
import com.example.pdfchat.utils.NotificationHelper;
import com.example.pdfchat.utils.ThemeManager;


public class ChatPdfApplication extends Application implements Configuration.Provider {
    
    @Override
    public void onCreate() {
        super.onCreate();
        
        // Initialize theme system early
        ThemeManager.getInstance(this).applyTheme();
        
        // Initialize notification channels
        NotificationHelper.createNotificationChannels(this);
        
        // Initialize WorkManager with custom configuration
        try {
            WorkManager.initialize(this, getWorkManagerConfiguration());
            android.util.Log.d("ChatPdfApplication", "WorkManager initialized successfully");
        } catch (IllegalStateException e) {
            // WorkManager is already initialized, which is fine
            android.util.Log.d("ChatPdfApplication", "WorkManager already initialized: " + e.getMessage());
        }
    }
    
    @Override
    public Configuration getWorkManagerConfiguration() {
        return new Configuration.Builder()
                .setMinimumLoggingLevel(android.util.Log.DEBUG)
                .build();
    }
}
