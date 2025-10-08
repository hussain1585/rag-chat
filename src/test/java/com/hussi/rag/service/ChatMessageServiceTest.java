package com.hussi.rag.service;

import static org.junit.jupiter.api.Assertions.*;

import com.hussi.rag.dto.ChatMessageRequest;
import com.hussi.rag.entity.ChatMessageEntity;
import com.hussi.rag.entity.ChatSessionEntity;
import com.hussi.rag.enums.Sender;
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

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatMessageServiceTest {

    @Mock
    private ChatSessionRepository sessionRepository;

    @Mock
    private ChatMessageRepository messageRepository;

    @InjectMocks
    private ChatMessageService chatMessageService;

    private final UUID testSessionId = UUID.randomUUID();
    private final String testUserId = "user-test-123";

    private ChatSessionEntity createMockChatSessionEntity() {
        ChatSessionEntity session = new ChatSessionEntity();
        session.setId(testSessionId);
        session.setUserId(testUserId);
        session.setName("Test Session");
        return session;
    }

    private ChatMessageRequest createMockChatMessageRequest() {
        return ChatMessageRequest.builder()
                .sender(Sender.USER)
                .content("What is RAG?")
                .context(null)
                .build();
    }

    // --- Tests for addMessage(UUID sessionId, ChatMessageRequest request) ---

    @Test
    void addMessage_ShouldSaveChatMessageEntityAndUpdatedChatSession() {
        // Arrange
        ChatMessageRequest request = createMockChatMessageRequest();
        ChatSessionEntity mockSession = createMockChatSessionEntity();
        ChatMessageEntity mockSavedMessage = new ChatMessageEntity();
        mockSavedMessage.setId(UUID.randomUUID());

        when(sessionRepository.existsById(testSessionId)).thenReturn(true);
        when(sessionRepository.findById(testSessionId)).thenReturn(Optional.of(mockSession));
        when(messageRepository.save(any(ChatMessageEntity.class))).thenReturn(mockSavedMessage);

        // Act
        ChatMessageEntity result = chatMessageService.addMessage(testSessionId, request);

        // Assert
        assertNotNull(result);

        // Verify Message saving
        verify(messageRepository, times(1)).save(any(ChatMessageEntity.class));

        // Verify Session update (findByID followed by save to update timestamp)
        verify(sessionRepository, times(1)).findById(testSessionId);
        verify(sessionRepository, times(1)).save(eq(mockSession));
    }

    @Test
    void addMessage_ShouldThrowResourceNotFoundException_WhenChatSessionDoesNotExist() {
        // Arrange
        ChatMessageRequest request = createMockChatMessageRequest();
        when(sessionRepository.existsById(testSessionId)).thenReturn(false);

        // Act & Assert
        assertThrows(ResourceNotFoundException.class, () ->
                        chatMessageService.addMessage(testSessionId, request),
                "Should throw exception when session ID is not found."
        );

        // Assert no saves or updates were attempted
        verify(messageRepository, never()).save(any());
        verify(sessionRepository, never()).findById(any());
    }

    // --- Tests for getMessageHistory(UUID sessionId, Pageable pageable) ---

    @Test
    void getMessageHistory_ShouldReturnPaginatedListOfChatMessageEntities() {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);
        List<ChatMessageEntity> messageList = List.of(
                new ChatMessageEntity(), new ChatMessageEntity()
        );
        Page<ChatMessageEntity> mockPage = new PageImpl<>(messageList, pageable, 2);

        when(messageRepository.findBySessionIdOrderByTimestampAsc(testSessionId, pageable)).thenReturn(mockPage);

        // Act
        Page<ChatMessageEntity> result = chatMessageService.getMessageHistory(testSessionId, pageable);

        // Assert
        assertNotNull(result);
        assertEquals(2, result.getTotalElements());
        verify(messageRepository, times(1)).findBySessionIdOrderByTimestampAsc(testSessionId, pageable);
    }

}