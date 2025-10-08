package com.hussi.rag.service;

import com.hussi.rag.entity.ChatSessionEntity;
import com.hussi.rag.exception.ResourceNotFoundException;
import com.hussi.rag.repository.ChatMessageRepository;
import com.hussi.rag.repository.ChatSessionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatSessionServiceTest {

    @Mock
    private ChatSessionRepository sessionRepository;

    @Mock
    private ChatMessageRepository messageRepository;

    @Mock
    private ChatMessageService chatMessageService; // Mocked for transactional deletion

    @InjectMocks
    private ChatSessionService chatSessionService; // Target the new dedicated service

    private final UUID testSessionId = UUID.randomUUID();
    private final String testUserId = "user-test-123";

    private ChatSessionEntity createMockChatSessionEntity() {
        ChatSessionEntity session = new ChatSessionEntity();
        session.setId(testSessionId);
        session.setUserId(testUserId);
        session.setName("Initial Session");
        session.setUpdatedAt(Instant.now().minusSeconds(3600));
        return session;
    }

    @Test
    void createSessionEntity_ShouldReturnSavedSession() {
        // Arrange
        ChatSessionEntity mockSession = createMockChatSessionEntity();
        when(sessionRepository.save(any(ChatSessionEntity.class))).thenReturn(mockSession);

        // Act
        ChatSessionEntity result = chatSessionService.createSession(testUserId, "New Chat");

        // Assert
        assertNotNull(result);
        assertEquals(testUserId, result.getUserId());
        verify(sessionRepository, times(1)).save(any(ChatSessionEntity.class));
    }

    @Test
    void getSessionsByUserId_ShouldReturnPaginatedList() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);
        List<ChatSessionEntity> sessionList = List.of(createMockChatSessionEntity());
        Page<ChatSessionEntity> sessionPage = new PageImpl<>(sessionList, pageable, 1);

        when(sessionRepository.findByUserIdOrderByUpdatedAtDesc(testUserId, pageable)).thenReturn(sessionPage);

        // Act
        Page<ChatSessionEntity> result = chatSessionService.getSessionsByUserId(testUserId, pageable);

        // Assert
        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        verify(sessionRepository, times(1)).findByUserIdOrderByUpdatedAtDesc(testUserId, pageable);
    }

    @Test
    void renameSessionEntity_ShouldUpdateNameAndTimestamp() {
        // Arrange
        ChatSessionEntity mockSession = createMockChatSessionEntity();
        Instant old_updatedAt = mockSession.getUpdatedAt();
        String newName = "Renamed Session";
        when(sessionRepository.findById(testSessionId)).thenReturn(Optional.of(mockSession));
        when(sessionRepository.save(any(ChatSessionEntity.class))).thenAnswer(i -> i.getArgument(0));

        // Act
        ChatSessionEntity result = chatSessionService.renameSession(testSessionId, newName);

        // Assert
        assertEquals(newName, result.getName());
        Instant new_updatedAt = result.getUpdatedAt();
        assertTrue(new_updatedAt.isAfter(old_updatedAt)); // Check timestamp update
        verify(sessionRepository, times(1)).save(any(ChatSessionEntity.class));
    }

    @Test
    void renameSessionEntity_ShouldThrowNotFound() {
        // Arrange
        when(sessionRepository.findById(testSessionId)).thenReturn(Optional.empty());

        // Assert & Act
        assertThrows(ResourceNotFoundException.class, () ->
                chatSessionService.renameSession(testSessionId, "New Name"));
    }

    @Test
    void toggleFavorite_ShouldUpdateFavoriteStatus() {
        // Arrange
        ChatSessionEntity mockSession = createMockChatSessionEntity();
        mockSession.setFavorite(false);
        when(sessionRepository.findById(testSessionId)).thenReturn(Optional.of(mockSession));
        when(sessionRepository.save(any(ChatSessionEntity.class))).thenAnswer(i -> i.getArgument(0));

        // Act
        ChatSessionEntity result = chatSessionService.toggleFavorite(testSessionId, true);

        // Assert
        assertTrue(result.isFavorite());
        verify(sessionRepository, times(1)).save(any(ChatSessionEntity.class));
    }

    @Test
    void deleteSessionEntity_ShouldDeleteMessagesAndSessionTransactionally() {
        // Arrange
        when(sessionRepository.existsById(testSessionId)).thenReturn(true);

        // Act
        chatSessionService.deleteSession(testSessionId);

        // Assert
        // Verify that the dedicated message service is called for cleanup
//        verify(chatMessageService, times(1)).deleteMessagesBySessionId(testSessionId);
        verify(messageRepository, times(1)).deleteBySessionId(testSessionId);
        // Verify session deletion
        verify(sessionRepository, times(1)).deleteById(testSessionId);
    }

    @Test
    void deleteSessionEntity_ShouldThrowNotFound() {
        // Arrange
        when(sessionRepository.existsById(testSessionId)).thenReturn(false);

        // Assert & Act
        assertThrows(ResourceNotFoundException.class, () -> chatSessionService.deleteSession(testSessionId));
        verify(chatMessageService, never()).deleteMessagesBySessionId(any());
        verify(sessionRepository, never()).deleteById(any());
    }
}