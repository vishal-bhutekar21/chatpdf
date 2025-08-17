package com.example.pdfchat;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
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

import com.example.pdfchat.R;
import com.example.pdfchat.databinding.ActivityMainBinding;
import com.example.pdfchat.ui.DocumentLibraryActivity;
import com.example.pdfchat.ui.SettingsActivity;
import com.example.pdfchat.ui.adapters.ChatAdapter;
import com.example.pdfchat.ui.models.ChatMessage;
import com.example.pdfchat.utils.SecurityHelper;
import com.example.pdfchat.viewmodels.MainViewModel;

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
        
        // Setup click listeners
        binding.uploadButton.setOnClickListener(v -> selectPdfFile());
        binding.fabUpload.setOnClickListener(v -> selectPdfFile());
        binding.sendButton.setOnClickListener(v -> sendMessage());
        
        // Setup EditText listeners
        binding.messageEditText.setOnEditorActionListener((v, actionId, event) -> {
            sendMessage();
            return true;
        });
        
        // Initially show empty state
        showEmptyState();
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
                
                if (chatAdapter.getItemCount() == 0) {
                    showChatView();
                    // Add welcome message
                    ChatMessage welcomeMessage = new ChatMessage(
                        "bot", 
                        "Hello! I've processed your PDF document. You can now ask me questions about its content.",
                        System.currentTimeMillis()
                    );
                    List<ChatMessage> messages = new ArrayList<>();
                    messages.add(welcomeMessage);
                    updateChatMessages(messages);
                }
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
        }
    }
    
    private void showEmptyState() {
        binding.emptyStateLayout.setVisibility(View.VISIBLE);
        binding.processingLayout.setVisibility(View.GONE);
        binding.chatRecyclerView.setVisibility(View.GONE);
        binding.fabUpload.setVisibility(View.GONE);
        binding.messageInputLayout.setEnabled(false);
        binding.sendButton.setEnabled(false);
    }
    
    private void showProcessingState() {
        binding.emptyStateLayout.setVisibility(View.GONE);
        binding.processingLayout.setVisibility(View.VISIBLE);
        binding.chatRecyclerView.setVisibility(View.GONE);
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
        binding.fabUpload.setVisibility(View.VISIBLE);
        binding.messageInputLayout.setEnabled(true);
        binding.sendButton.setEnabled(true);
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
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        
        if (id == R.id.action_upload) {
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
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}