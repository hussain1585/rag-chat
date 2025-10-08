package com.hussi.rag.service;

import com.hussi.rag.dto.ChatSessionRequest;
import com.hussi.rag.entity.ChatSessionEntity;
import com.hussi.rag.exception.ResourceNotFoundException;
import com.hussi.rag.repository.ChatMessageRepository;
import com.hussi.rag.repository.ChatSessionRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

/**
 * Service layer handling all business logic for chat sessions and messages.
 * Uses @Transactional for atomic operations (like session deletion).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ChatSessionService {

    private final ChatSessionRepository sessionRepository;
    private final ChatMessageRepository messageRepository;

    public ChatSessionEntity createSession(ChatSessionRequest request) {
        log.info("Creating new session for user: {}", request.getUserId());
        ChatSessionEntity session = ChatSessionEntity.builder()
                .userId(request.getUserId())
                .name(request.getName())
                .build();
        return sessionRepository.save(session);
    }

    public ChatSessionEntity createSession(String userId,String name) {
        log.info("Creating new session for user: {}", userId);
        ChatSessionEntity session = ChatSessionEntity.builder()
                .userId(userId)
                .name(name)
                .build();
        return sessionRepository.save(session);
    }

    public Page<ChatSessionEntity> getSessionsByUserId(String userId, Pageable pageable) {
        log.debug("Retrieving sessions for user: {}", userId);
        return sessionRepository.findByUserIdOrderByUpdatedAtDesc(userId, pageable);
    }

    public ChatSessionEntity getSessionById(UUID sessionId) {
        log.debug("Retrieving session by ID: {}", sessionId);
        return sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found with ID: " + sessionId));
    }


    public ChatSessionEntity renameSession(UUID sessionId, String newName) {
        log.info("Renaming session {} to: {}", sessionId, newName);
        return sessionRepository.findById(sessionId).map(session -> {
            session.setName(newName);
            session.setUpdatedAt(Instant.now());
            return sessionRepository.save(session);
        }).orElseThrow(() -> new ResourceNotFoundException("Session not found with ID: " + sessionId));
    }

    public ChatSessionEntity toggleFavorite(UUID sessionId, boolean isFavorite) {
        log.info("Toggling favorite status for session {}: {}", sessionId, isFavorite);
        return sessionRepository.findById(sessionId).map(session -> {
            session.setFavorite(isFavorite);
            session.setUpdatedAt(Instant.now());
            return sessionRepository.save(session);
        }).orElseThrow(() -> new ResourceNotFoundException("Session not found with ID: " + sessionId));
    }

    @Transactional
    public void deleteSession(UUID sessionId) {
        log.warn("Attempting to delete session and all associated messages for ID: {}", sessionId);
        if (!sessionRepository.existsById(sessionId)) {
            throw new ResourceNotFoundException("Session not found with ID: " + sessionId);
        }
        messageRepository.deleteBySessionId(sessionId);
        sessionRepository.deleteById(sessionId);
        log.info("Successfully deleted session and {} messages for ID: {}", sessionId, messageRepository.count());
    }
}
