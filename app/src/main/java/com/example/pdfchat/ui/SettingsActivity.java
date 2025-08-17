package com.example.pdfchat.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.pdfchat.R;
import com.example.pdfchat.databinding.ActivitySettingsBinding;
import com.example.pdfchat.utils.SecurityHelper;
import com.example.pdfchat.ai.GeminiEmbeddingService;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Settings activity for configuring API keys and app preferences
 */
public class SettingsActivity extends AppCompatActivity {
    
    private static final String TAG = "SettingsActivity";
    private static final String GEMINI_API_URL = "https://makersuite.google.com/app/apikey";
    
    private ActivitySettingsBinding binding;
    private SecurityHelper securityHelper;
    private final Executor executor = Executors.newSingleThreadExecutor();
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        
        initializeComponents();
        setupUI();
        updateApiKeyStatus();
    }
    
    private void initializeComponents() {
        securityHelper = new SecurityHelper(this);
    }
    
    private void setupUI() {
        // Setup toolbar
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        
        // Setup click listeners
        binding.saveApiKeyButton.setOnClickListener(v -> saveApiKey());
        binding.getApiKeyButton.setOnClickListener(v -> openApiKeyPage());
        binding.testConnectionButton.setOnClickListener(v -> testApiConnection());
        
        // Load existing API key if available
        if (securityHelper.hasApiKey()) {
            // Don't show the actual key for security, just show placeholder
            binding.apiKeyEditText.setText("••••••••••••••••••••••••••••••••");
        }
    }
    
    private void saveApiKey() {
        String apiKey = binding.apiKeyEditText.getText().toString().trim();
        
        if (apiKey.isEmpty()) {
            binding.apiKeyInputLayout.setError("Please enter an API key");
            return;
        }
        
        // Skip validation if it's the placeholder (existing key)
        if (!apiKey.startsWith("••••")) {
            if (!SecurityHelper.isValidApiKey(apiKey)) {
                binding.apiKeyInputLayout.setError("Please enter a valid API key");
                return;
            }
        } else {
            // User didn't change the key
            Toast.makeText(this, "API key is already configured", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Clear error
        binding.apiKeyInputLayout.setError(null);
        
        // Show loading state
        binding.saveApiKeyButton.setEnabled(false);
        binding.saveApiKeyButton.setText("Saving...");
        
        executor.execute(() -> {
            boolean success = securityHelper.saveApiKey(apiKey);
            
            runOnUiThread(() -> {
                binding.saveApiKeyButton.setEnabled(true);
                binding.saveApiKeyButton.setText(getString(R.string.save_api_key));
                
                if (success) {
                    Toast.makeText(this, getString(R.string.api_key_saved), Toast.LENGTH_SHORT).show();
                    binding.apiKeyEditText.setText("••••••••••••••••••••••••••••••••");
                    updateApiKeyStatus();
                } else {
                    binding.apiKeyInputLayout.setError("Failed to save API key securely");
                }
            });
        });
    }
    
    private void openApiKeyPage() {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(GEMINI_API_URL));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Could not open browser", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void testApiConnection() {
        if (!securityHelper.hasApiKey()) {
            Toast.makeText(this, "Please save an API key first", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Show loading state
        binding.testConnectionButton.setEnabled(false);
        binding.testConnectionButton.setText("Testing...");
        
        executor.execute(() -> {
            try {
                String apiKey = securityHelper.getApiKey();
                if (apiKey != null) {
                    GeminiEmbeddingService embeddingService = new GeminiEmbeddingService(apiKey);
                    boolean success = embeddingService.testConnection();
                    
                    runOnUiThread(() -> {
                        binding.testConnectionButton.setEnabled(true);
                        binding.testConnectionButton.setText("Test");
                        
                        if (success) {
                            updateApiKeyStatus(true, "Connection successful", "API key is working correctly");
                            Toast.makeText(this, "API connection test successful!", Toast.LENGTH_SHORT).show();
                        } else {
                            updateApiKeyStatus(false, "Connection failed", "Please check your API key");
                            Toast.makeText(this, "API connection test failed", Toast.LENGTH_SHORT).show();
                        }
                    });
                } else {
                    runOnUiThread(() -> {
                        binding.testConnectionButton.setEnabled(true);
                        binding.testConnectionButton.setText("Test");
                        Toast.makeText(this, "Could not retrieve API key", Toast.LENGTH_SHORT).show();
                    });
                }
            } catch (Exception e) {
                runOnUiThread(() -> {
                    binding.testConnectionButton.setEnabled(true);
                    binding.testConnectionButton.setText("Test");
                    updateApiKeyStatus(false, "Connection error", "Network or API error occurred");
                    Toast.makeText(this, "Connection test failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        });
    }
    
    private void updateApiKeyStatus() {
        boolean hasKey = securityHelper.hasApiKey();
        updateApiKeyStatus(hasKey, 
            hasKey ? "API Key Configured" : "No API Key", 
            hasKey ? "Ready to use AI features" : "Please configure your Gemini API key");
    }
    
    private void updateApiKeyStatus(boolean isValid, String title, String description) {
        binding.statusTitle.setText(title);
        binding.statusDescription.setText(description);
        
        if (isValid) {
            binding.statusIcon.setImageResource(R.drawable.ic_check_circle);
            binding.statusIcon.setColorFilter(getColor(R.color.success_indicator));
            binding.statusCard.setCardBackgroundColor(getColor(R.color.md_theme_light_primaryContainer));
        } else {
            binding.statusIcon.setImageResource(R.drawable.ic_error);
            binding.statusIcon.setColorFilter(getColor(R.color.error_indicator));
            binding.statusCard.setCardBackgroundColor(getColor(R.color.md_theme_light_errorContainer));
        }
    }
    
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
