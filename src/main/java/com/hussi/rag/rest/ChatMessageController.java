package com.hussi.rag.rest;

import com.hussi.rag.dto.ChatMessageRequest;
import com.hussi.rag.dto.ChatMessageResponse;
import com.hussi.rag.entity.ChatMessageEntity;
import com.hussi.rag.service.ChatMessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST Controller for managing chat sessions and messages.
 * Uses @SecurityRequirement to denote API key protection in Swagger documentation.
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@SecurityRequirement(name = "X-API-KEY")
public class ChatMessageController {

    private final ChatMessageService chatMessageService;

    // --- Message Endpoints ---

    @Operation(summary = "Add a new message (user or AI) to a chat session")
    @PostMapping("/sessions/{sessionId}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public ChatMessageResponse addMessage(@PathVariable UUID sessionId, @Valid @RequestBody ChatMessageRequest request) {
        ChatMessageEntity message = chatMessageService.addMessage(sessionId, request);
        return ChatMessageResponse.fromEntity(message);
    }

    @Operation(summary = "Retrieve message history for a session (Paginated)")
    @GetMapping("/sessions/{sessionId}/messages")
    public Page<ChatMessageResponse> getMessageHistory(@PathVariable UUID sessionId, Pageable pageable) {
        // Pageable allows ?page=0&size=20
        Page<ChatMessageEntity> messages = chatMessageService.getMessageHistory(sessionId, pageable);
        return messages.map(ChatMessageResponse::fromEntity);
    }
}