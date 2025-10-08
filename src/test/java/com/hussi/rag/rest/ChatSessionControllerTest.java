package com.hussi.rag.rest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hussi.rag.dto.ChatSessionRequest;
import com.hussi.rag.dto.FavoriteRequest;
import com.hussi.rag.entity.ChatSessionEntity;
import com.hussi.rag.exception.ResourceNotFoundException;
import com.hussi.rag.filter.ApiKeyInterceptor;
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
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

// We exclude the ApiKeyInterceptor from the context setup to avoid complex mocking
// and focus purely on controller/service interaction, relying on ApiKeyInterceptorTest
// for security logic verification. In a real integration test, you'd load it.
@WebMvcTest(
        controllers = ChatSessionController.class,
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = ApiKeyInterceptor.class))
class ChatSessionControllerTest {

    private static final String BASE_SESSION_URL = "/api/v1/sessions";
    private static final String API_KEY_HEADER = "X-API-KEY";
    private static final String MOCK_API_KEY = "mock-secret-key";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ChatSessionService chatSessionService;

    @MockBean
    private ApiKeyInterceptor apiKeyInterceptor;

    private final UUID testSessionId = UUID.randomUUID();
    private final String testUserId = "user-test-123";
    private ChatSessionEntity mockSession;

    @BeforeEach
    void setUp() throws Exception {
        mockSession = new ChatSessionEntity();
        mockSession.setId(testSessionId);
        mockSession.setUserId(testUserId);
        mockSession.setName("Test Chat");
        mockSession.setUpdatedAt(Instant.now());
        mockSession.setFavorite(false);

        when(apiKeyInterceptor.preHandle(any(), any(), any())).thenReturn(true);
    }

    // -------------------------------------------------------------------------
    // POST /sessions (Create Session)
    // -------------------------------------------------------------------------

    @Test
    void createSession_ShouldReturn201CreatedAndChatSessionResponse() throws Exception {
        // Arrange
        ChatSessionRequest chatSessionRequest = ChatSessionRequest.builder()
                .userId(testUserId)
                .name("New Chat Title")
                .build();
        //when(apiKeyInterceptor.preHandle(any(), any(), any())).thenReturn(true);
        when(chatSessionService.createSession(any(ChatSessionRequest.class))).thenReturn(mockSession);

        // Act & Assert
        mockMvc.perform(post(BASE_SESSION_URL)
                        .header(API_KEY_HEADER, MOCK_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(chatSessionRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(testSessionId.toString())))
                .andExpect(jsonPath("$.userId", is(testUserId)))
                .andExpect(jsonPath("$.name", is(mockSession.getName())));

        verify(chatSessionService, times(1)).createSession(any(ChatSessionRequest.class));
    }

    @Test
    void createSession_ShouldReturn400BadRequest_WhenUserIdIsMissing() throws Exception {
        // Arrange
        ChatSessionRequest invalidRequest = ChatSessionRequest.builder()
                .userId(null)
                .name("New Chat Title")
                .build();

        // Act & Assert
        mockMvc.perform(post(BASE_SESSION_URL)
                        .header(API_KEY_HEADER, MOCK_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", notNullValue()));
    }

    // -------------------------------------------------------------------------
    // GET /sessions/{userId} (List Sessions)
    // -------------------------------------------------------------------------

    @Test
    void getSessionsByUserId_ShouldReturn200OkAndPaginatedResponse() throws Exception {
        // Arrange
        Pageable pageable = PageRequest.of(0, 10);
        List<ChatSessionEntity> sessionList = List.of(mockSession);
        Page<ChatSessionEntity> mockPage = new PageImpl<>(sessionList, pageable, 1);

        when(chatSessionService.getSessionsByUserId(eq(testUserId), any(Pageable.class))).thenReturn(mockPage);

        // Act & Assert
        mockMvc.perform(get(BASE_SESSION_URL + "/{userId}", testUserId)
                        .header(API_KEY_HEADER, MOCK_API_KEY)
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].userId", is(testUserId)))
                .andExpect(jsonPath("$.totalElements", is(1)));

        verify(chatSessionService, times(1)).getSessionsByUserId(eq(testUserId), any(Pageable.class));
    }

    @Test
    void getSessionsByUserId_ShouldReturnEmptyPage_WhenNoSessionsFound() throws Exception {
        // Arrange
        Page<ChatSessionEntity> mockEmptyPage = new PageImpl<>(Collections.emptyList(), PageRequest.of(0, 10), 0);
        when(chatSessionService.getSessionsByUserId(eq(testUserId), any(Pageable.class))).thenReturn(mockEmptyPage);

        // Act & Assert
        mockMvc.perform(get(BASE_SESSION_URL + "/{userId}", testUserId)
                        .header(API_KEY_HEADER, MOCK_API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements", is(0)));
    }

    // -------------------------------------------------------------------------
    // GET /session/{sessionId} (Get Session by ID)
    // -------------------------------------------------------------------------

    @Test
    void getSessionById_ShouldReturn200OkAndChatSessionResponse() throws Exception {
        // Arrange
        when(chatSessionService.getSessionById(testSessionId)).thenReturn(mockSession);

        // Act & Assert
        mockMvc.perform(get("/api/v1/session/{sessionId}", testSessionId)
                        .header(API_KEY_HEADER, MOCK_API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(testSessionId.toString())))
                .andExpect(jsonPath("$.name", is(mockSession.getName())));

        verify(chatSessionService, times(1)).getSessionById(testSessionId);
    }

    @Test
    void getSessionById_ShouldReturn404NotFound() throws Exception {
        // Arrange
        when(chatSessionService.getSessionById(testSessionId)).thenThrow(new ResourceNotFoundException("Session not found"));

        // Act & Assert
        mockMvc.perform(get("/api/v1/session/{sessionId}", testSessionId)
                        .header(API_KEY_HEADER, MOCK_API_KEY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", containsString("Session not found")));
    }


    // -------------------------------------------------------------------------
    // PUT /sessions/{sessionId}/rename (Rename Session)
    // -------------------------------------------------------------------------

    @Test
    void renameSession_ShouldReturn200OkAndUpdatedSessionResponse() throws Exception {
        // Arrange
        String newName = "Revised Name";
        ChatSessionRequest chatSessionRequest = ChatSessionRequest.builder().userId(testUserId).name(newName).build();
        ChatSessionEntity updatedSession = new ChatSessionEntity();
        updatedSession.setId(testSessionId);
        updatedSession.setName(newName);

        when(chatSessionService.renameSession(eq(testSessionId), eq(newName))).thenReturn(updatedSession);

        // Act & Assert
        mockMvc.perform(put(BASE_SESSION_URL + "/{sessionId}/rename", testSessionId)
                        .header(API_KEY_HEADER, MOCK_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(chatSessionRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is(newName)));

        verify(chatSessionService, times(1)).renameSession(eq(testSessionId), eq(newName));
    }

    @Test
    void renameSession_ShouldReturn404NotFound_WhenSessionDoesNotExist() throws Exception {
        // Arrange
        ChatSessionRequest chatSessionRequest = ChatSessionRequest.builder()
                .userId(testUserId)
                .name("New Name")
                .build();
        when(chatSessionService.renameSession(eq(testSessionId), anyString()))
                .thenThrow(new ResourceNotFoundException("Session not found"));

        // Act & Assert
        mockMvc.perform(put(BASE_SESSION_URL + "/{sessionId}/rename", testSessionId)
                        .header(API_KEY_HEADER, MOCK_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(chatSessionRequest)))
                .andExpect(status().isNotFound());
    }

    // -------------------------------------------------------------------------
    // PUT /sessions/{sessionId}/favorite (Toggle Favorite)
    // -------------------------------------------------------------------------

    @Test
    void toggleFavorite_ShouldReturn200OkAndUpdatedSessionResponse() throws Exception {
        // Arrange
        FavoriteRequest request = new FavoriteRequest(true);
        ChatSessionEntity favoritedSession = mockSession;
        favoritedSession.setFavorite(true);

        when(chatSessionService.toggleFavorite(eq(testSessionId), eq(true))).thenReturn(favoritedSession);

        // Act & Assert
        mockMvc.perform(put(BASE_SESSION_URL + "/{sessionId}/favorite", testSessionId)
                        .header(API_KEY_HEADER, MOCK_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.favorite", is(true)));

        verify(chatSessionService, times(1)).toggleFavorite(eq(testSessionId), eq(true));
    }

    @Test
    void toggleFavorite_ShouldReturn404NotFound_WhenSessionDoesNotExist() throws Exception {
        // Arrange
        FavoriteRequest request = new FavoriteRequest(false);
        when(chatSessionService.toggleFavorite(eq(testSessionId), eq(false)))
                .thenThrow(new ResourceNotFoundException("Session not found"));

        // Act & Assert
        mockMvc.perform(put(BASE_SESSION_URL + "/{sessionId}/favorite", testSessionId)
                        .header(API_KEY_HEADER, MOCK_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    // -------------------------------------------------------------------------
    // DELETE /sessions/{sessionId} (Delete Session)
    // -------------------------------------------------------------------------

    @Test
    void deleteSession_ShouldReturn204NoContent_OnSuccessfulDelete() throws Exception {
        // Arrange
        doNothing().when(chatSessionService).deleteSession(testSessionId);

        // Act & Assert
        mockMvc.perform(delete(BASE_SESSION_URL + "/{sessionId}", testSessionId)
                        .header(API_KEY_HEADER, MOCK_API_KEY))
                .andExpect(status().isNoContent());

        verify(chatSessionService, times(1)).deleteSession(testSessionId);
    }

    @Test
    void deleteSession_ShouldReturn404NotFound_WhenSessionDoesNotExist() throws Exception {
        // Arrange
        doThrow(new ResourceNotFoundException("Session not found")).when(chatSessionService).deleteSession(testSessionId);

        // Act & Assert
        mockMvc.perform(delete(BASE_SESSION_URL + "/{sessionId}", testSessionId)
                        .header(API_KEY_HEADER, MOCK_API_KEY))
                .andExpect(status().isNotFound());

        verify(chatSessionService, times(1)).deleteSession(testSessionId);
    }
}
