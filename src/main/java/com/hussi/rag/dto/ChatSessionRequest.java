package com.hussi.rag.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Builder;
import lombok.Data;

/**
 * DTO for creating or renaming a chat session.
 */
@Data
@Builder
public class ChatSessionRequest {
    @NotBlank(message = "User ID must not be blank")
    private String userId;
    
    @NotBlank(message = "Session name must not be blank")
    private String name;
}
