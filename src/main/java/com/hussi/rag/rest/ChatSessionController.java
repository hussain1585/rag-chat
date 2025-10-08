package com.hussi.rag.rest;

import com.hussi.rag.dto.ChatSessionRequest;
import com.hussi.rag.dto.ChatSessionResponse;
import com.hussi.rag.dto.FavoriteRequest;
import com.hussi.rag.entity.ChatSessionEntity;
import com.hussi.rag.service.ChatSessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
public class ChatSessionController {

    private final ChatSessionService chatSessionService;

    // --- Session Endpoints ---

    @Operation(summary = "Create a new chat session")
    @PostMapping("/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<ChatSessionResponse> createSession(@Valid @RequestBody ChatSessionRequest request) {
        ChatSessionEntity session = chatSessionService.createSession(request);
        ChatSessionResponse chatSessionResponse = ChatSessionResponse.fromEntity(session);
        return ResponseEntity.status(HttpStatus.CREATED).body(chatSessionResponse);
    }

    @Operation(summary = "List all chat sessions for a specific user (Paginated)")
    @GetMapping("/sessions/{userId}")
    public Page<ChatSessionResponse> getSessionsByUserId(@PathVariable String userId, Pageable pageable) {
        // Pageable allows ?page=0&size=10&sort=...
        Page<ChatSessionEntity> sessions = chatSessionService.getSessionsByUserId(userId, pageable);
        return sessions.map(ChatSessionResponse::fromEntity);
    }

    @Operation(summary = "Retrieve a specific chat session by ID")
    @GetMapping("/session/{sessionId}")
    public ChatSessionResponse getSessionById(@PathVariable UUID sessionId) {
        ChatSessionEntity session = chatSessionService.getSessionById(sessionId);
        return ChatSessionResponse.fromEntity(session);
    }

    @Operation(summary = "Rename a chat session")
    @PutMapping("/sessions/{sessionId}/rename")
    public ChatSessionResponse renameSession(@PathVariable UUID sessionId, @Valid @RequestBody ChatSessionRequest request) {
        ChatSessionEntity session = chatSessionService.renameSession(sessionId, request.getName());
        return ChatSessionResponse.fromEntity(session);
    }

    @Operation(summary = "Mark or unmark a session as favorite")
    @PutMapping("/sessions/{sessionId}/favorite")
    public ChatSessionResponse toggleFavorite(@PathVariable UUID sessionId, @Valid @RequestBody FavoriteRequest request) {
        ChatSessionEntity session = chatSessionService.toggleFavorite(sessionId, request.isFavorite());
        return ChatSessionResponse.fromEntity(session);
    }

    @Operation(summary = "Delete a chat session and all associated messages")
    @DeleteMapping("/sessions/{sessionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSession(@PathVariable UUID sessionId) {
        chatSessionService.deleteSession(sessionId);
    }
}