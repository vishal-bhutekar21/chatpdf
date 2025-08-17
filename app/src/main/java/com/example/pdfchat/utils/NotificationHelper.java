package com.example.pdfchat.utils;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import com.example.pdfchat.R;

/**
 * Helper class for creating and managing notifications
 */
public class NotificationHelper {
    
    public static final String CHANNEL_PDF_PROCESSING = "pdf_processing";
    public static final String CHANNEL_GENERAL = "general";
    
    public static final int NOTIFICATION_ID_PDF_PROCESSING = 1001;
    public static final int NOTIFICATION_ID_GENERAL = 1002;
    
    /**
     * Creates notification channels for the app
     */
    public static void createNotificationChannels(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager notificationManager = context.getSystemService(NotificationManager.class);
            
            // PDF Processing Channel
            NotificationChannel pdfProcessingChannel = new NotificationChannel(
                    CHANNEL_PDF_PROCESSING,
                    "PDF Processing",
                    NotificationManager.IMPORTANCE_LOW
            );
            pdfProcessingChannel.setDescription("Notifications for PDF processing operations");
            pdfProcessingChannel.setShowBadge(false);
            
            // General Channel
            NotificationChannel generalChannel = new NotificationChannel(
                    CHANNEL_GENERAL,
                    "General",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            generalChannel.setDescription("General app notifications");
            
            notificationManager.createNotificationChannel(pdfProcessingChannel);
            notificationManager.createNotificationChannel(generalChannel);
        }
    }
    
    /**
     * Creates a notification for PDF processing
     */
    public static NotificationCompat.Builder createPdfProcessingNotification(Context context, String title, String text) {
        return new NotificationCompat.Builder(context, CHANNEL_PDF_PROCESSING)
                .setSmallIcon(R.drawable.ic_pdf_processing)
                .setContentTitle(title)
                .setContentText(text)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .setAutoCancel(false);
    }
    
    /**
     * Creates a general notification
     */
    public static NotificationCompat.Builder createGeneralNotification(Context context, String title, String text) {
        return new NotificationCompat.Builder(context, CHANNEL_GENERAL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true);
    }
}
