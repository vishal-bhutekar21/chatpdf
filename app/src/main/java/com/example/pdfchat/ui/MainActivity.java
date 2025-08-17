package com.example.pdfchat.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;
import androidx.work.Data;
import androidx.work.WorkManager;
import androidx.work.Data;

import com.example.pdfchat.R;
import com.example.pdfchat.databinding.ActivityMainBinding;
import com.example.pdfchat.ui.adapters.ChatAdapter;
import com.example.pdfchat.ui.models.ChatMessage;
import com.example.pdfchat.utils.SecurityHelper;
import com.example.pdfchat.utils.ThemeManager;
import com.example.pdfchat.viewmodels.MainViewModel;
import com.example.pdfchat.workers.PdfProcessorWorker;

import java.util.ArrayList;
import java.util.List;

/**
 * Main activity for the Chat with PDF app
 * Handles PDF upload, chat interactions, and UI state management
 */
public class MainActivity extends AppCompatActivity {
    
    private static final String TAG = "MainActivity";
    
    private ActivityMainBinding binding;
    private MainViewModel viewModel;
    private ChatAdapter chatAdapter;
    private SecurityHelper securityHelper;
    private ThemeManager themeManager;
    
    // File picker launcher
    private final ActivityResultLauncher<String> pdfPickerLauncher = 
        registerForActivityResult(new ActivityResultContracts.GetContent(), this::handlePdfSelection);
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        
        initializeComponents();
        setupUI();
        setupObservers();
        checkApiKeyStatus();
    }
    
    private void initializeComponents() {
        // Initialize Theme Manager
        themeManager = ThemeManager.getInstance(this);
        themeManager.applyTheme();
        
        // Initialize ViewModel
        viewModel = new ViewModelProvider(this).get(MainViewModel.class);
        
        // Initialize SecurityHelper
        securityHelper = new SecurityHelper(this);
        
        // Setup RecyclerView
        chatAdapter = new ChatAdapter(new ArrayList<>());
        binding.chatRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        binding.chatRecyclerView.setAdapter(chatAdapter);
    }
    
    private void setupUI() {
        // Setup toolbar
        setSupportActionBar(binding.toolbar);
        
        // Set up click listeners
        binding.uploadButton.setOnClickListener(v -> selectPdfFile());
        binding.fabUpload.setOnClickListener(v -> selectPdfFile());
        binding.newDocumentButton.setOnClickListener(v -> selectPdfFile());
        binding.sendButton.setOnClickListener(v -> sendMessage());
        
        // Set up quick question chips
        setupQuickQuestionChips();
        
        // Setup EditText listeners
        binding.messageEditText.setOnEditorActionListener((v, actionId, event) -> {
            sendMessage();
            return true;
        });
        
        // Initially show empty state
        showEmptyState();
    }
    
    private void setupQuickQuestionChips() {
        binding.chipSummary.setOnClickListener(v -> askQuickQuestion("Summarize this document and tell me what it's about"));
        binding.chipMainTopics.setOnClickListener(v -> askQuickQuestion("What are the main topics covered in this document?"));
        binding.chipKeyPoints.setOnClickListener(v -> askQuickQuestion("What are the most important points or key takeaways from this document?"));
        binding.chipExplain.setOnClickListener(v -> askQuickQuestion("Explain the main concept or purpose of this document"));
    }
    
    private void askQuickQuestion(String question) {
        binding.messageEditText.setText(question);
        sendMessage();
    }
    
    private void setupObservers() {
        // Observe chat messages
        viewModel.getChatMessages().observe(this, messages -> {
            if (messages != null && !messages.isEmpty()) {
                updateChatMessages(messages);
                showChatView();
            } else {
                showEmptyState();
            }
        });
        
        // Observe current document
        viewModel.getCurrentDocument().observe(this, document -> {
            if (document != null && document.isProcessed()) {
                binding.messageInputLayout.setEnabled(true);
                binding.sendButton.setEnabled(true);
                hideProcessingState();
                showChatView(); // Ensure we switch to chat view
                
                // Update document name in header
                binding.currentDocumentName.setText(document.getName());
                
                if (chatAdapter.getItemCount() == 0) {
                    // Add enhanced welcome message with suggestions
                    ChatMessage welcomeMessage = new ChatMessage(
                        "bot", 
                        "🎉 Hello! I've successfully processed your PDF document \"" + document.getName() + "\".\n\n" +
                        "🤖 **Enhanced AI Capabilities:** I now provide detailed, contextual responses with smart analysis!\n\n" +
                        "✨ **What I can do for you:**\n\n" +
                        "� **Definitions & Concepts:** Get clear explanations of key terms and ideas\n" +
                        "� **Processes & Methods:** Understand step-by-step procedures and methodologies\n" +
                        "� **Explanations & Reasoning:** Learn the 'why' behind concepts and decisions\n" +
                        "� **Data & Examples:** Find specific information, statistics, and real examples\n" +
                        "� **Summaries & Overviews:** Get comprehensive summaries of sections or topics\n" +
                        "🔍 **Deep Analysis:** Ask complex questions and get structured, detailed answers\n\n" +
                        "💬 **Pro tip:** Ask specific questions for the best results - I'll provide well-organized, contextual responses with relevant quotes and page references!",
                        System.currentTimeMillis()
                    );
                    
                    // Add helpful question suggestions based on document type
                    String suggestions = generateQuestionSuggestions(document.getName());
                    if (!suggestions.isEmpty()) {
                        ChatMessage suggestionsMessage = new ChatMessage(
                            "bot",
                            "🤔 **Some specific questions you might want to ask:**\n\n" + suggestions,
                            System.currentTimeMillis() + 1000
                        );
                        
                        List<ChatMessage> messages = new ArrayList<>();
                        messages.add(welcomeMessage);
                        messages.add(suggestionsMessage);
                        updateChatMessages(messages);
                    } else {
                        List<ChatMessage> messages = new ArrayList<>();
                        messages.add(welcomeMessage);
                        updateChatMessages(messages);
                    }
                }
            } else if (document == null) {
                // No document loaded, show empty state
                showEmptyState();
            }
        });
        
        // Observe processing status
        viewModel.getProcessingStatus().observe(this, status -> {
            if (status != null) {
                switch (status) {
                    case "processing":
                        showProcessingState();
                        break;
                    case "completed":
                        hideProcessingState();
                        break;
                    case "error":
                        hideProcessingState();
                        showError("Failed to process PDF. Please try again.");
                        break;
                }
            }
        });
        
        // Observe loading state
        viewModel.getIsLoading().observe(this, isLoading -> {
            if (isLoading != null) {
                binding.typingIndicator.setVisibility(isLoading ? View.VISIBLE : View.GONE);
                binding.sendButton.setEnabled(!isLoading);
            }
        });
        
        // Observe error messages
        viewModel.getErrorMessage().observe(this, error -> {
            if (error != null && !error.isEmpty()) {
                showError(error);
                viewModel.clearError();
            }
        });
        
        // Observe work progress
        viewModel.getCurrentWorkId().observe(this, workId -> {
            if (workId != null && !workId.isEmpty()) {
                try {
                    WorkManager.getInstance(this)
                            .getWorkInfoByIdLiveData(java.util.UUID.fromString(workId))
                            .observe(this, workInfo -> {
                                if (workInfo != null) {
                                    handleWorkProgress(workInfo);
                                }
                            });
                } catch (Exception e) {
                    Log.e("MainActivity", "Error observing work progress", e);
                }
            }
        });
    }
    
    private void checkApiKeyStatus() {
        if (!securityHelper.hasApiKey()) {
            // Show settings activity to configure API key
            startActivity(new Intent(this, SettingsActivity.class));
        }
    }
    
    private void selectPdfFile() {
        if (!securityHelper.hasApiKey()) {
            showError("Please configure your API key in settings first.");
            startActivity(new Intent(this, SettingsActivity.class));
            return;
        }
        
        pdfPickerLauncher.launch("application/pdf");
    }
    
    private void handlePdfSelection(Uri uri) {
        if (uri != null) {
            viewModel.processPdfDocument(uri);
            showProcessingState();
        }
    }
    
    private void sendMessage() {
        String message = binding.messageEditText.getText().toString().trim();
        if (message.isEmpty()) {
            return;
        }
        
        // Clear input
        binding.messageEditText.getText().clear();
        
        // Send message to ViewModel
        viewModel.sendMessage(message);
    }
    
    private void updateChatMessages(List<ChatMessage> messages) {
        chatAdapter.updateMessages(messages);
        if (!messages.isEmpty()) {
            binding.chatRecyclerView.smoothScrollToPosition(messages.size() - 1);
            
            // Hide quick questions when user starts chatting (more than welcome messages)
            if (messages.size() > 2) {
                binding.quickQuestionsLayout.setVisibility(View.GONE);
            }
        }
    }
    
    private void showEmptyState() {
        binding.emptyStateLayout.setVisibility(View.VISIBLE);
        binding.processingLayout.setVisibility(View.GONE);
        binding.chatRecyclerView.setVisibility(View.GONE);
        binding.chatHeaderLayout.setVisibility(View.GONE);
        binding.quickQuestionsLayout.setVisibility(View.GONE);
        binding.fabUpload.setVisibility(View.GONE);
        binding.messageInputLayout.setEnabled(false);
        binding.sendButton.setEnabled(false);
    }
    
    private void showProcessingState() {
        binding.emptyStateLayout.setVisibility(View.GONE);
        binding.processingLayout.setVisibility(View.VISIBLE);
        binding.chatRecyclerView.setVisibility(View.GONE);
        binding.quickQuestionsLayout.setVisibility(View.GONE);
        binding.fabUpload.setVisibility(View.GONE);
        binding.messageInputLayout.setEnabled(false);
        binding.sendButton.setEnabled(false);
        
        // Start progress animation
        binding.processingProgress.setVisibility(View.VISIBLE);
    }
    
    private void hideProcessingState() {
        binding.processingLayout.setVisibility(View.GONE);
        binding.processingProgress.setVisibility(View.GONE);
    }
    
    private void showChatView() {
        binding.emptyStateLayout.setVisibility(View.GONE);
        binding.processingLayout.setVisibility(View.GONE);
        binding.chatRecyclerView.setVisibility(View.VISIBLE);
        binding.chatHeaderLayout.setVisibility(View.VISIBLE);
        binding.fabUpload.setVisibility(View.GONE); // Hide upload button when document is loaded
        binding.messageInputLayout.setEnabled(true);
        binding.sendButton.setEnabled(true);
        
        // Show quick questions if no messages yet
        if (chatAdapter.getItemCount() <= 2) { // Welcome message + suggestions = 2 messages
            binding.quickQuestionsLayout.setVisibility(View.VISIBLE);
        } else {
            binding.quickQuestionsLayout.setVisibility(View.GONE);
        }
    }
    
    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
    
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }
    
    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        MenuItem themeToggle = menu.findItem(R.id.action_theme_toggle);
        if (themeToggle != null) {
            themeToggle.setIcon(themeManager.getThemeToggleIcon());
        }
        return super.onPrepareOptionsMenu(menu);
    }
    
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        
        if (id == R.id.action_theme_toggle) {
            themeManager.toggleTheme();
            // Update the icon
            invalidateOptionsMenu();
            return true;
        } else if (id == R.id.action_upload) {
            selectPdfFile();
            return true;
        } else if (id == R.id.action_clear_chat) {
            viewModel.clearChat();
            return true;
        } else if (id == R.id.action_library) {
            startActivity(new Intent(this, DocumentLibraryActivity.class));
            return true;
        } else if (id == R.id.action_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        }
        
        return super.onOptionsItemSelected(item);
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // Refresh data when returning to activity
        viewModel.refreshData();
    }
    
    private void handleWorkProgress(WorkInfo workInfo) {
        switch (workInfo.getState()) {
            case RUNNING:
                Data progress = workInfo.getProgress();
                String message = progress.getString(PdfProcessorWorker.KEY_PROGRESS_MESSAGE);
                int percent = progress.getInt(PdfProcessorWorker.KEY_PROGRESS_PERCENT, 0);
                
                if (message != null) {
                    updateProcessingProgress(message, percent);
                    Log.d("MainActivity", "Processing: " + message + " (" + percent + "%)");
                }
                showProcessingState();
                break;
                
            case SUCCEEDED:
                hideProcessingState();
                showChatView(); // Automatically switch to chat view
                showError(getString(R.string.pdf_processing_complete));
                break;
                
            case FAILED:
                hideProcessingState();
                showEmptyState(); // Go back to empty state on failure
                Data failureData = workInfo.getOutputData();
                String error = failureData.getString(PdfProcessorWorker.KEY_ERROR_MESSAGE);
                showError(error != null ? error : "Failed to process PDF");
                break;
                
            case CANCELLED:
                hideProcessingState();
                showEmptyState(); // Go back to empty state on cancellation
                showError("PDF processing was cancelled");
                break;
        }
    }
    
    private void updateProcessingProgress(String message, int percent) {
        // Update the progress text
        binding.processingStatusText.setText(message);
        
        // Update progress indicator to be determinate
        if (percent > 0) {
            binding.processingProgress.setIndeterminate(false);
            binding.processingProgress.setProgressCompat(percent, true);
            // Add percentage text
            String progressText = message + " (" + percent + "%)";
            binding.processingStatusText.setText(progressText);
        } else {
            binding.processingProgress.setIndeterminate(true);
        }
        
        // Update subtitle with more detailed info
        if (binding.processingSubtitle != null) {
            if (percent > 0) {
                binding.processingSubtitle.setText("Processing your document... Please wait.");
            } else {
                binding.processingSubtitle.setText("Initializing... Please wait.");
            }
        }
    }
    
    private String generateQuestionSuggestions(String documentName) {
        String lowercaseName = documentName.toLowerCase();
        StringBuilder suggestions = new StringBuilder();
        
        // Generate suggestions based on document name/type
        if (lowercaseName.contains("research") || lowercaseName.contains("paper") || lowercaseName.contains("study")) {
            suggestions.append("📚 \"What is the main research question?\"\n");
            suggestions.append("🔬 \"What methodology was used?\"\n");
            suggestions.append("📊 \"What are the key findings?\"\n");
            suggestions.append("💡 \"What are the conclusions?\"\n");
        } else if (lowercaseName.contains("manual") || lowercaseName.contains("guide") || lowercaseName.contains("instructions")) {
            suggestions.append("📋 \"How do I get started?\"\n");
            suggestions.append("⚙️ \"What are the main steps?\"\n");
            suggestions.append("🛠️ \"What tools do I need?\"\n");
            suggestions.append("❗ \"What are common troubleshooting issues?\"\n");
        } else if (lowercaseName.contains("report") || lowercaseName.contains("analysis")) {
            suggestions.append("📈 \"What are the key metrics?\"\n");
            suggestions.append("🎯 \"What are the main recommendations?\"\n");
            suggestions.append("📊 \"What data was analyzed?\"\n");
            suggestions.append("🔍 \"What trends were identified?\"\n");
        } else if (lowercaseName.contains("policy") || lowercaseName.contains("procedure")) {
            suggestions.append("📜 \"What are the main requirements?\"\n");
            suggestions.append("⚡ \"What are the key procedures?\"\n");
            suggestions.append("🚫 \"What are the restrictions?\"\n");
            suggestions.append("✅ \"What are the compliance requirements?\"\n");
        } else if (lowercaseName.contains("contract") || lowercaseName.contains("agreement")) {
            suggestions.append("📝 \"What are the main terms?\"\n");
            suggestions.append("💰 \"What are the payment conditions?\"\n");
            suggestions.append("📅 \"What are the important dates?\"\n");
            suggestions.append("⚖️ \"What are the obligations?\"\n");
        } else {
            // Generic suggestions for any document
            suggestions.append("📄 \"What is this document about?\"\n");
            suggestions.append("🔑 \"What are the main topics covered?\"\n");
            suggestions.append("📝 \"Give me a summary of the content\"\n");
            suggestions.append("💡 \"What are the most important points?\"\n");
        }
        
        return suggestions.toString();
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
