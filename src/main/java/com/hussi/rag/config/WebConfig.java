package com.hussi.rag.config;

import com.hussi.rag.filter.ApiKeyInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configuration class to register the ApiKeyInterceptor for security.
 * CORS is configured in application.yml.
 */
@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final ApiKeyInterceptor apiKeyInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // Apply API Key Interceptor to all endpoints under /api/v1
        registry.addInterceptor(apiKeyInterceptor)
                .addPathPatterns("/api/v1/**");
    }
}
