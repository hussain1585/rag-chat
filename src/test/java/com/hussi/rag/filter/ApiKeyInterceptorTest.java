package com.hussi.rag.filter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class ApiKeyInterceptorTest {

    @InjectMocks
    private ApiKeyInterceptor apiKeyInterceptor;

    private static final String VALID_KEY = "rag-secret-development-key-1234567890";
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        // Use reflection to inject the @Value field for the test environment
        ReflectionTestUtils.setField(apiKeyInterceptor, "requiredApiKey", VALID_KEY);

        // Reset the static rate limit constant to its default value (5) before each test
        // to ensure test isolation, as we are modifying a static field in one test.
        // ReflectionTestUtils.setField(ApiKeyInterceptor.class, "MAX_REQUESTS_PER_SECOND", 5);
    }

    @Test
    void preHandle_ShouldAllowRequest_WithValidApiKey() throws Exception {
        // Arrange
        request.addHeader("X-API-KEY", VALID_KEY);
        request.setRequestURI("/api/v1/sessions");

        // Act
        boolean result = apiKeyInterceptor.preHandle(request, response, null);

        // Assert
        assertTrue(result, "Request should pass with a valid API key.");
        assertEquals(200, response.getStatus());
    }

    @Test
    void preHandle_ShouldBlockRequest_WithMissingApiKey() throws Exception {
        // Arrange
        request.setRequestURI("/api/v1/sessions");
        // API key header is missing

        // Act
        boolean result = apiKeyInterceptor.preHandle(request, response, null);

        // Assert
        assertFalse(result, "Request should be blocked with a missing API key.");
        assertEquals(401, response.getStatus());
        assertTrue(response.getErrorMessage().contains("missing X-API-KEY header"));
    }

    @Test
    void preHandle_ShouldBlockRequest_WithInvalidApiKey() throws Exception {
        // Arrange
        request.addHeader("X-API-KEY", "wrong-key");
        request.setRequestURI("/api/v1/sessions");

        // Act
        boolean result = apiKeyInterceptor.preHandle(request, response, null);

        // Assert
        assertFalse(result, "Request should be blocked with an invalid API key.");
        assertEquals(401, response.getStatus());
        assertTrue(response.getErrorMessage().contains("Invalid"));
    }

    @Test
    void preHandle_ShouldAllowActuatorHealthCheck() throws Exception {
        // Arrange
        request.setRequestURI("/actuator/health");
        // No API key header is added

        // Act
        boolean result = apiKeyInterceptor.preHandle(request, response, null);

        // Assert
        assertTrue(result, "Health check should be allowed without an API key.");
        assertEquals(200, response.getStatus());
    }

    @Test
    void preHandle_ShouldBlockRequest_WhenRateLimitExceeded() throws Exception {
        // Arrange: Inject a low limit for easy testing (e.g., allow only 2 requests)
        // ReflectionTestUtils.setField(ApiKeyInterceptor.class, "MAX_REQUESTS_PER_SECOND", 2);
        //ReflectionTestUtils.setField(apiKeyInterceptor, "MAX_REQUESTS_PER_MINUTE", 2);
        request.setRequestURI("/api/v1/sessions");
        request.addHeader("X-API-KEY", VALID_KEY);

        // 1. First request (Pass)
        apiKeyInterceptor.preHandle(request, new MockHttpServletResponse(), null);
        // 2. Second request (Pass)
        apiKeyInterceptor.preHandle(request, new MockHttpServletResponse(), null);
        // 3. third request (Pass)
        apiKeyInterceptor.preHandle(request, new MockHttpServletResponse(), null);
        // 4. fourth request (Pass)
        apiKeyInterceptor.preHandle(request, new MockHttpServletResponse(), null);
        // 5. fifth request (Pass)
        apiKeyInterceptor.preHandle(request, new MockHttpServletResponse(), null);
        // 6. Sixth request (Pass)
        apiKeyInterceptor.preHandle(request, new MockHttpServletResponse(), null);


        // 3. Third request (Act: Should fail)
        MockHttpServletResponse finalResponse = new MockHttpServletResponse();
        boolean result = apiKeyInterceptor.preHandle(request, finalResponse, null);

        // Assert
        assertFalse(result, "Third request should be blocked by rate limiting.");
        assertEquals(429, finalResponse.getStatus());
        assertTrue(finalResponse.getErrorMessage().contains("Rate limit exceeded"));
    }
}
