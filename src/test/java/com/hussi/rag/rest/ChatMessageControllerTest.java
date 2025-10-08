package com.hussi.rag.rest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hussi.rag.dto.ChatMessageRequest;
import com.hussi.rag.entity.ChatMessageEntity;
import com.hussi.rag.entity.ChatSessionEntity;
import com.hussi.rag.enums.Sender;
import com.hussi.rag.exception.ResourceNotFoundException;
import com.hussi.rag.filter.ApiKeyInterceptor;
import com.hussi.rag.service.ChatMessageService;
import com.hussi.rag.service.ChatSessionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// We exclude the ApiKeyInterceptor from the context setup to avoid complex mocking
// and focus purely on controller/service interaction, relying on ApiKeyInterceptorTest
// for security logic verification. In a real integration test, you'd load it.
@WebMvcTest(controllers = ChatMessageController.class, excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = ApiKeyInterceptor.class))
class ChatMessageControllerTest {
    private static final String BASE_URL = "/api/v1/sessions/{sessionId}/messages";
    private static final String API_KEY_HEADER = "X-API-KEY";
    private static final String MOCK_API_KEY = "mock-secret-key";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ChatMessageService chatMessageService;

    @MockBean
    private ChatSessionService chatSessionService;

    @MockBean
    private ApiKeyInterceptor apiKeyInterceptor;

    private final UUID testSessionId = UUID.randomUUID();

    @BeforeEach
    void setUp() throws Exception {
        when(apiKeyInterceptor.preHandle(any(), any(), any())).thenReturn(true);
    }

    /**
     * Helper to create a mock message entity.
     */
    private ChatMessageEntity createMockChatMessageEntity(UUID sessionId) {
        ChatMessageEntity entity = new ChatMessageEntity();
        entity.setId(UUID.randomUUID());
        entity.setSessionId(sessionId);
        entity.setSender(Sender.USER);
        entity.setContent("Hello, what is RAG?");
        entity.setTimestamp(Instant.now());
        return entity;
    }

    // -------------------------------------------------------------------------
    // POST /sessions/{sessionId}/messages
    // -------------------------------------------------------------------------

    @Test
    void addMessage_ShouldReturn201CreatedAndChatMessageResponse_OnSuccess() throws Exception {
        // Arrange
        ChatMessageRequest request = ChatMessageRequest.builder()
                .sender(Sender.USER)
                .content("User query")
                .context(null)
                .build();

        ChatMessageEntity mockEntity = createMockChatMessageEntity(testSessionId);

        when(chatMessageService.addMessage(eq(testSessionId), any(ChatMessageRequest.class)))
                .thenReturn(mockEntity);

        // Act & Assert
        mockMvc.perform(post(BASE_URL, testSessionId)
                        .header(API_KEY_HEADER, MOCK_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.sessionId", is(testSessionId.toString())))
                .andExpect(jsonPath("$.sender", is(mockEntity.getSender().toString())))
                .andExpect(jsonPath("$.content", is(mockEntity.getContent())));

    }

    @Test
    void addMessage_ShouldReturn404NotFound_WhenSessionDoesNotExist() throws Exception {
        // Arrange
        ChatMessageRequest request = ChatMessageRequest.builder()
                .sender(Sender.AI)
                .content("AI response")
                .context("Context data")
                .build();

        when(chatMessageService.addMessage(eq(testSessionId), any(ChatMessageRequest.class)))
                .thenThrow(new ResourceNotFoundException("Session not found"));

        // Act & Assert (Should be caught by GlobalExceptionHandler and return 404)
        mockMvc.perform(post(BASE_URL, testSessionId)
                        .header(API_KEY_HEADER, MOCK_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", containsString("Session not found")));
    }

    @Test
    void addMessage_ShouldReturn400BadRequest_WhenContentIsMissing() throws Exception {
        // Arrange
        // Invalid request: content is missing (assuming @NotBlank or @NotNull validation)
        ChatMessageRequest invalidRequest = ChatMessageRequest.builder()
                .sender(Sender.USER)
                .content(null)
                .build();

        // Act & Assert (Spring validation handles this before service call)
        mockMvc.perform(post(BASE_URL, testSessionId)
                        .header(API_KEY_HEADER, MOCK_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", notNullValue()));
    }


    // -------------------------------------------------------------------------
    // GET /sessions/{sessionId}/messages
    // -------------------------------------------------------------------------

    @Test
    void getMessageHistory_ShouldReturn200OkAndPaginatedChatMessageResponses() throws Exception {
        // Arrange
        Pageable pageable = PageRequest.of(0, 5);
        List<ChatMessageEntity> messages = List.of(
                createMockChatMessageEntity(testSessionId),
                createMockChatMessageEntity(testSessionId)
        );
        Page<ChatMessageEntity> mockPage = new PageImpl<>(messages, pageable, 2);

        when(chatMessageService.getMessageHistory(eq(testSessionId), eq(pageable)))
                .thenReturn(mockPage);

        // Act & Assert
        mockMvc.perform(get(BASE_URL, testSessionId)
                        .header(API_KEY_HEADER, MOCK_API_KEY)
                        .param("page", "0")
                        .param("size", "5")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.totalElements", is(2)))
                .andExpect(jsonPath("$.number", is(0)));

        verify(chatMessageService).getMessageHistory(eq(testSessionId), eq(pageable));
    }

    @Test
    void getMessageHistory_ShouldReturnEmptyPage_WhenNoMessagesExist() throws Exception {
        // Arrange
        Pageable pageable = PageRequest.of(0, 5);
        Page<ChatMessageEntity> mockEmptyPage = Page.empty(pageable);

        when(chatMessageService.getMessageHistory(eq(testSessionId), eq(pageable)))
                .thenReturn(mockEmptyPage);

        // Act & Assert
        mockMvc.perform(get(BASE_URL, testSessionId)
                        .header(API_KEY_HEADER, MOCK_API_KEY)
                        .param("page", "0")
                        .param("size", "5")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements", is(0)));
    }
}