package com.hussi.rag.dto;

import com.hussi.rag.entity.ChatSessionEntity;
import lombok.Builder;
import lombok.Data;
import java.time.Instant;
import java.util.UUID;

/**
 * DTO for the response structure of a ChatSession.
 */
@Data
@Builder
public class ChatSessionResponse {
    private UUID id;
    private String userId;
    private String name;
    private boolean isFavorite;
    private Instant createdAt;
    private Instant updatedAt;

    public static ChatSessionResponse fromEntity(ChatSessionEntity session) {
        return ChatSessionResponse.builder()
                .id(session.getId())
                .userId(session.getUserId())
                .name(session.getName())
                .isFavorite(session.isFavorite())
                .createdAt(session.getCreatedAt())
                .updatedAt(session.getUpdatedAt())
                .build();
    }
}
