package com.hussi.rag.repository;

import com.hussi.rag.entity.ChatMessageEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.UUID;

/**
 * Repository for ChatMessage management.
 */
@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessageEntity, UUID> {
    /**
     * Finds messages within a session, ordered by timestamp (oldest first).
     * Supports pagination (requirement met).
     */
    Page<ChatMessageEntity> findBySessionIdOrderByTimestampAsc(UUID sessionId, Pageable pageable);

    /**
     * Deletes all messages associated with a specific session ID.
     * Used in conjunction with session deletion for transactional integrity.
     */
    void deleteBySessionId(UUID sessionId);
}
