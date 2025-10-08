package com.hussi.rag.dto;

import com.hussi.rag.enums.Sender;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

/**
 * DTO for adding a new message to a chat session.
 */
@Data
@Builder
public class ChatMessageRequest {
    @NotNull(message = "Sender must be specified (USER or AI)")
    private Sender sender;

    @NotBlank(message = "Content must not be blank")
    private String content;

    // Optional RAG context/retrieved documents
    private String context; 
}
