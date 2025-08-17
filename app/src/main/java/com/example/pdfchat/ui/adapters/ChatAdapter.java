    package com.example.pdfchat.ui.adapters;

    import android.content.ClipData;
    import android.content.ClipboardManager;
    import android.content.Context;
    import android.content.Intent;
    import android.view.LayoutInflater;
    import android.view.View;
    import android.view.ViewGroup;
    import android.widget.Toast;
    import androidx.annotation.NonNull;
    import androidx.recyclerview.widget.RecyclerView;
    import com.example.pdfchat.databinding.ItemChatMessageBotBinding;
    import com.example.pdfchat.databinding.ItemChatMessageUserBinding;
    import com.example.pdfchat.ui.models.ChatMessage;
    import com.example.pdfchat.ai.RAGService;
    import com.example.pdfchat.ai.EnhancedChatResponse;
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
         * ViewHolder for bot messages with enhanced professional styling
         */
        static class BotMessageViewHolder extends RecyclerView.ViewHolder {
            private final ItemChatMessageBotBinding binding;

            BotMessageViewHolder(ItemChatMessageBotBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }

            void bind(ChatMessage message) {
                // Check if message has enhanced response data
                if (message.getEnhancedResponse() != null) {
                    bindEnhancedResponse(message.getEnhancedResponse());
                } else {
                    bindStandardResponse(message);
                }

                // Common elements
                binding.timestampText.setText(formatTime(message.getTimestamp()));

                // Setup action buttons
                setupActionButtons(message);
            }

            private void bindEnhancedResponse(EnhancedChatResponse enhancedResponse) {
                // Show enhanced response with proper sections
                binding.messageText.setText(enhancedResponse.mainMessage);
                
                // Response type header
                if (enhancedResponse.responseType != null) {
                    binding.responseTypeHeader.setVisibility(View.VISIBLE);
                    binding.responseTypeText.setText(enhancedResponse.responseType.title);
                } else {
                    binding.responseTypeHeader.setVisibility(View.GONE);
                }

                if (!enhancedResponse.hasRelevantContext) {
                    // Show no context section
                    binding.noContextSection.setVisibility(View.VISIBLE);
                    binding.keyPointsSection.setVisibility(View.GONE);
                    binding.summarySection.setVisibility(View.GONE);
                    binding.analysisFooter.setVisibility(View.GONE);
                    
                    // Setup upload button
                    binding.uploadNewDocButton.setOnClickListener(v -> {
                        // TODO: Trigger document upload action
                        Toast.makeText(v.getContext(), "Upload new document feature", Toast.LENGTH_SHORT).show();
                    });
                } else {
                    // Hide no context section
                    binding.noContextSection.setVisibility(View.GONE);
                    
                    // Key points section
                    if (enhancedResponse.keyPoints != null && !enhancedResponse.keyPoints.isEmpty()) {
                        binding.keyPointsSection.setVisibility(View.VISIBLE);
                        StringBuilder keyPointsText = new StringBuilder();
                        for (int i = 0; i < enhancedResponse.keyPoints.size(); i++) {
                            if (i > 0) keyPointsText.append("\n\n");
                            keyPointsText.append("• ").append(enhancedResponse.keyPoints.get(i));
                        }
                        binding.keyPointsText.setText(keyPointsText.toString());
                    } else {
                        binding.keyPointsSection.setVisibility(View.GONE);
                    }

                    // Summary section
                    if (enhancedResponse.summary != null && !enhancedResponse.summary.isEmpty()) {
                        binding.summarySection.setVisibility(View.VISIBLE);
                        binding.summaryText.setText(enhancedResponse.summary);
                    } else {
                        binding.summarySection.setVisibility(View.GONE);
                    }

                    // Analysis footer
                    binding.analysisFooter.setVisibility(View.VISIBLE);
                    
                    // Confidence indicator
                    if (enhancedResponse.confidenceScore > 0) {
                        int confidencePercent = (int) (enhancedResponse.confidenceScore * 100);
                        binding.confidenceText.setText(String.format(Locale.getDefault(), "📊 Confidence: %d%% based on content matching", confidencePercent));
                        binding.confidenceText.setVisibility(View.VISIBLE);
                    } else {
                        binding.confidenceText.setVisibility(View.GONE);
                    }

                    // Source references
                    if (enhancedResponse.sourceReferences != null && !enhancedResponse.sourceReferences.isEmpty()) {
                        binding.sourceLayout.setVisibility(View.VISIBLE);
                        binding.sourceChips.removeAllViews();

                        for (String source : enhancedResponse.sourceReferences) {
                            Chip chip = new Chip(binding.getRoot().getContext());
                            chip.setText(source);
                            chip.setTextSize(12);
                            chip.setClickable(false);
                            chip.setCheckable(false);
                            binding.sourceChips.addView(chip);
                        }
                    } else {
                        binding.sourceLayout.setVisibility(View.GONE);
                    }
                }
            }

            private void bindStandardResponse(ChatMessage message) {
                // Show standard message text and hide enhanced sections
                binding.messageText.setVisibility(View.VISIBLE);
                binding.responseTypeHeader.setVisibility(View.GONE);
                binding.keyPointsSection.setVisibility(View.GONE);
                binding.summarySection.setVisibility(View.GONE);
                binding.analysisFooter.setVisibility(View.GONE);
                binding.noContextSection.setVisibility(View.GONE);
                binding.actionButtons.setVisibility(View.GONE);

                binding.messageText.setText(message.getContent());

                // Show confidence if available
                if (message.getConfidence() > 0) {
                    binding.confidenceText.setText(String.format(Locale.getDefault(),
                        "%.0f%% confidence", message.getConfidence() * 100));
                    binding.confidenceText.setVisibility(View.VISIBLE);
                } else {
                    binding.confidenceText.setVisibility(View.GONE);
                }

                // Show source chips if available
                if (message.hasSourceChunks()) {
                    binding.sourceLayout.setVisibility(View.VISIBLE);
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
                    binding.sourceLayout.setVisibility(View.GONE);
                }
            }

            private void setupActionButtons(ChatMessage message) {
                // Show action buttons
                binding.actionButtons.setVisibility(View.VISIBLE);
                
                // Copy button
                binding.copyButton.setOnClickListener(v -> {
                    String textToCopy = getTextToCopy(message);
                    ClipboardManager clipboard = (ClipboardManager) v.getContext().getSystemService(Context.CLIPBOARD_SERVICE);
                    ClipData clip = ClipData.newPlainText("Chat Response", textToCopy);
                    clipboard.setPrimaryClip(clip);
                    Toast.makeText(v.getContext(), "Response copied to clipboard", Toast.LENGTH_SHORT).show();
                });

                // Share button
                binding.shareButton.setOnClickListener(v -> {
                    String textToShare = getTextToCopy(message);
                    Intent shareIntent = new Intent(Intent.ACTION_SEND);
                    shareIntent.setType("text/plain");
                    shareIntent.putExtra(Intent.EXTRA_TEXT, textToShare);
                    shareIntent.putExtra(Intent.EXTRA_SUBJECT, "PDF Chat Response");
                    v.getContext().startActivity(Intent.createChooser(shareIntent, "Share Response"));
                });
            }

            private String getTextToCopy(ChatMessage message) {
                if (message.getEnhancedResponse() != null) {
                    return message.getEnhancedResponse().getFormattedResponse();
                } else {
                    return message.getContent();
                }
            }

            private String formatTime(long timestamp) {
                return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(timestamp));
            }
        }
    }
