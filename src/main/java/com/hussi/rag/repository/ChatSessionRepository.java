package com.hussi.rag.repository;

import com.hussi.rag.entity.ChatSessionEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.UUID;

/**
 * Repository for ChatSession management.
 * Extends JpaRepository for basic CRUD and PagingAndSorting for pagination.
 */
@Repository
public interface ChatSessionRepository extends JpaRepository<ChatSessionEntity, UUID> {
    /**
     * Finds sessions by user ID, ordered by the latest update time (most recent first).
     * Supports pagination (requirement met).
     */
    Page<ChatSessionEntity> findByUserIdOrderByUpdatedAtDesc(String userId, Pageable pageable);
}
