package com.hussi.rag.dto;

import com.hussi.rag.entity.ChatMessageEntity;
import com.hussi.rag.enums.Sender;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO for the response structure of a ChatMessage.
 */
@Data
@Builder
public class ChatMessageResponse {
    private UUID id;
    private UUID sessionId;
    private Sender sender;
    private String content;
    private String context;
    private Instant timestamp;

    public static ChatMessageResponse fromEntity(ChatMessageEntity message) {
        return ChatMessageResponse.builder()
                .id(message.getId())
                .sessionId(message.getSessionId())
                .sender(message.getSender())
                .content(message.getContent())
                .context(message.getContext())
                .timestamp(message.getTimestamp())
                .build();
    }
}
