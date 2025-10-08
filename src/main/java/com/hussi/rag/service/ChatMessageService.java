package com.hussi.rag.service;

import com.hussi.rag.dto.ChatMessageRequest;
import com.hussi.rag.entity.ChatMessageEntity;
import com.hussi.rag.exception.ResourceNotFoundException;
import com.hussi.rag.repository.ChatMessageRepository;
import com.hussi.rag.repository.ChatSessionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Service layer handling all business logic for chat sessions and messages.
 * Uses @Transactional for atomic operations (like session deletion).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ChatMessageService {


    private final ChatSessionRepository sessionRepository;
    private final ChatMessageRepository messageRepository;

    public ChatMessageEntity addMessage(UUID sessionId, ChatMessageRequest request) {
        // Check if session exists first
        if (!sessionRepository.existsById(sessionId)) {
            throw new ResourceNotFoundException("Cannot add message: Session not found with ID: " + sessionId);
        }

        log.debug("Adding message to session {}: sender={}", sessionId, request.getSender());
        ChatMessageEntity message = new ChatMessageEntity();
        message.setSessionId(sessionId);
        message.setSender(request.getSender());
        message.setContent(request.getContent());
        message.setContext(request.getContext());

        // Update session's updatedAt timestamp
        sessionRepository.findById(sessionId).ifPresent(session -> {
            session.setUpdatedAt(Instant.now());
            sessionRepository.save(session);
        });

        return messageRepository.save(message);
    }

    public Page<ChatMessageEntity> getMessageHistory(UUID sessionId, Pageable pageable) {
        log.debug("Retrieving message history for session: {}", sessionId);
        // Messages are ordered by timestamp ascending (chronological order)
        return messageRepository.findBySessionIdOrderByTimestampAsc(sessionId, pageable);
    }

    /**
     * Deletes all messages associated with a given session ID.
     * This is intended to be called by ChatSessionService before deleting the session itself.
     * @param sessionId The ID of the session whose messages should be deleted.
     */
    @Transactional
    public void deleteMessagesBySessionId(UUID sessionId) {
        log.info("Deleting all messages for session ID: {}", sessionId);
        messageRepository.deleteBySessionId(sessionId);
    }
}
