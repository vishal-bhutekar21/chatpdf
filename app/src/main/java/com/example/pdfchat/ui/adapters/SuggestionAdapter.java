package com.example.pdfchat.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.pdfchat.databinding.ItemSmartSuggestionBinding;
import com.example.pdfchat.services.SmartSuggestion;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * RecyclerView adapter for smart suggestions
 */
public class SuggestionAdapter extends RecyclerView.Adapter<SuggestionAdapter.SuggestionViewHolder> {
    
    private List<SmartSuggestion> suggestions;
    private OnSuggestionClickListener listener;
    
    public interface OnSuggestionClickListener {
        void onSuggestionClick(SmartSuggestion suggestion);
    }
    
    public SuggestionAdapter() {
        this.suggestions = new ArrayList<>();
    }
    
    public void setOnSuggestionClickListener(OnSuggestionClickListener listener) {
        this.listener = listener;
    }
    
    public void updateSuggestions(List<SmartSuggestion> newSuggestions) {
        this.suggestions.clear();
        if (newSuggestions != null) {
            this.suggestions.addAll(newSuggestions);
        }
        notifyDataSetChanged();
    }
    
    public void clearSuggestions() {
        this.suggestions.clear();
        notifyDataSetChanged();
    }
    
    @NonNull
    @Override
    public SuggestionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        ItemSmartSuggestionBinding binding = ItemSmartSuggestionBinding.inflate(inflater, parent, false);
        return new SuggestionViewHolder(binding);
    }
    
    @Override
    public void onBindViewHolder(@NonNull SuggestionViewHolder holder, int position) {
        SmartSuggestion suggestion = suggestions.get(position);
        holder.bind(suggestion);
    }
    
    @Override
    public int getItemCount() {
        return suggestions.size();
    }
    
    class SuggestionViewHolder extends RecyclerView.ViewHolder {
        private final ItemSmartSuggestionBinding binding;
        
        SuggestionViewHolder(ItemSmartSuggestionBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            
            // Setup click listener
            binding.getRoot().setOnClickListener(v -> {
                if (listener != null && getAdapterPosition() != RecyclerView.NO_POSITION) {
                    listener.onSuggestionClick(suggestions.get(getAdapterPosition()));
                }
            });
        }
        
        void bind(SmartSuggestion suggestion) {
            // Set suggestion text
            binding.suggestionText.setText(suggestion.getText());
            
            // Set type icon
            binding.typeIcon.setText(suggestion.getTypeIcon());
            
            // Set source label
            binding.sourceLabel.setText(suggestion.getTypeLabel());
            
            // Set preview text
            if (suggestion.getPreview() != null && !suggestion.getPreview().isEmpty()) {
                binding.previewText.setText(suggestion.getPreview());
                binding.previewText.setVisibility(View.VISIBLE);
            } else {
                binding.previewText.setVisibility(View.GONE);
            }
            
            // Set relevance score (only show for high-relevance suggestions)
            if (suggestion.getRelevanceScore() > 0.6) {
                binding.relevanceLayout.setVisibility(View.VISIBLE);
                int percentage = (int) (suggestion.getRelevanceScore() * 100);
                binding.relevanceScore.setText(String.format(Locale.getDefault(), "%d%%", percentage));
            } else {
                binding.relevanceLayout.setVisibility(View.GONE);
            }
            
            // Add visual distinction for PDF vs Web suggestions
            if (suggestion.isFromPdf()) {
                // Slightly more prominent styling for PDF suggestions
                binding.getRoot().setCardElevation(4f);
                binding.suggestionText.setTextColor(
                    binding.getRoot().getContext().getColor(android.R.color.black)
                );
            } else {
                // Standard styling for web suggestions
                binding.getRoot().setCardElevation(2f);
            }
        }
    }
}
