package com.example.pdfchat.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.pdfchat.R;
import com.example.pdfchat.databinding.ActivityDocumentLibraryBinding;

/**
 * Activity for managing uploaded PDF documents
 */
public class DocumentLibraryActivity extends AppCompatActivity {
    
    private static final String TAG = "DocumentLibraryActivity";
    
    private ActivityDocumentLibraryBinding binding;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDocumentLibraryBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        
        setupUI();
        // TODO: Implement document library functionality
        showEmptyState();
    }
    
    private void setupUI() {
        // Setup toolbar
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(getString(R.string.library_title));
        }
    }
    
    private void showEmptyState() {
        // For now, just show empty state
        // This can be implemented later with proper document management
        binding.emptyStateText.setText(getString(R.string.no_documents));
        binding.emptyStateText.setVisibility(View.VISIBLE);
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
