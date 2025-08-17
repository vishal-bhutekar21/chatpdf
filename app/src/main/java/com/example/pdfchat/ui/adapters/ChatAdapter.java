package com.example.pdfchat.ui.adapters;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.pdfchat.databinding.ItemChatMessageBotBinding;
import com.example.pdfchat.databinding.ItemChatMessageUserBinding;
import com.example.pdfchat.ui.models.ChatMessage;
import com.example.pdfchat.ai.RAGService;
import com.google.android.material.chip.Chip;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * RecyclerView adapter for chat messages
 */
public class ChatAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    
    private static final int VIEW_TYPE_USER = 1;
    private static final int VIEW_TYPE_BOT = 2;
    
    private List<ChatMessage> messages;
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
    
    public ChatAdapter(List<ChatMessage> messages) {
        this.messages = messages;
    }
    
    @Override
    public int getItemViewType(int position) {
        ChatMessage message = messages.get(position);
        return message.isUser() ? VIEW_TYPE_USER : VIEW_TYPE_BOT;
    }
    
    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        
        if (viewType == VIEW_TYPE_USER) {
            ItemChatMessageUserBinding binding = ItemChatMessageUserBinding.inflate(inflater, parent, false);
            return new UserMessageViewHolder(binding);
        } else {
            ItemChatMessageBotBinding binding = ItemChatMessageBotBinding.inflate(inflater, parent, false);
            return new BotMessageViewHolder(binding);
        }
    }
    
    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ChatMessage message = messages.get(position);
        
        if (holder instanceof UserMessageViewHolder) {
            ((UserMessageViewHolder) holder).bind(message);
        } else if (holder instanceof BotMessageViewHolder) {
            ((BotMessageViewHolder) holder).bind(message);
        }
    }
    
    @Override
    public int getItemCount() {
        return messages.size();
    }
    
    public void updateMessages(List<ChatMessage> newMessages) {
        this.messages = newMessages;
        notifyDataSetChanged();
    }
    
    public void addMessage(ChatMessage message) {
        messages.add(message);
        notifyItemInserted(messages.size() - 1);
    }
    
    /**
     * ViewHolder for user messages
     */
    static class UserMessageViewHolder extends RecyclerView.ViewHolder {
        private final ItemChatMessageUserBinding binding;
        
        UserMessageViewHolder(ItemChatMessageUserBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
        
        void bind(ChatMessage message) {
            binding.messageText.setText(message.getContent());
            binding.timestampText.setText(formatTime(message.getTimestamp()));
        }
        
        private String formatTime(long timestamp) {
            return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(timestamp));
        }
    }
    
    /**
     * ViewHolder for bot messages
     */
    static class BotMessageViewHolder extends RecyclerView.ViewHolder {
        private final ItemChatMessageBotBinding binding;
        
        BotMessageViewHolder(ItemChatMessageBotBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
        
        void bind(ChatMessage message) {
            binding.messageText.setText(message.getContent());
            binding.timestampText.setText(formatTime(message.getTimestamp()));
            
            // Show confidence if available
            if (message.getConfidence() > 0) {
                binding.confidenceText.setText(String.format(Locale.getDefault(), 
                    "%.0f%% confidence", message.getConfidence() * 100));
                binding.confidenceText.setVisibility(android.view.View.VISIBLE);
            } else {
                binding.confidenceText.setVisibility(android.view.View.GONE);
            }
            
            // Show source chips if available
            if (message.hasSourceChunks()) {
                binding.sourceLayout.setVisibility(android.view.View.VISIBLE);
                binding.sourceChips.removeAllViews();
                
                for (RAGService.SourceChunk source : message.getSourceChunks()) {
                    Chip chip = new Chip(binding.getRoot().getContext());
                    chip.setText("Page " + source.pageNumber);
                    chip.setTextSize(12);
                    chip.setClickable(true);
                    chip.setCheckable(false);
                    
                    // You can add click listener here to show source text
                    chip.setOnClickListener(v -> {
                        // TODO: Show source text in dialog or expand
                    });
                    
                    binding.sourceChips.addView(chip);
                }
            } else {
                binding.sourceLayout.setVisibility(android.view.View.GONE);
            }
        }
        
        private String formatTime(long timestamp) {
            return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(timestamp));
        }
    }
}
