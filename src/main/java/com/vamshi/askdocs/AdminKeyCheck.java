package com.vamshi.askdocs;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Anyone may ask a question. Changing the documents, or reading what people asked, needs the admin key.
 *
 * <p>The check looks at the method that is about to run, not at the address, so an oddly written address
 * can't slip past it.
 */
@Configuration
class AdminKeyCheck implements WebMvcConfigurer, HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(AdminKeyCheck.class);
    private static final String HEADER = "X-Admin-Key";

    private final byte[] adminKey;

    AdminKeyCheck(AskDocsProperties properties) {
        String key = properties.adminKey();
        if (key == null || key.isBlank()) {
            key = UUID.randomUUID().toString();
            log.info("No ADMIN_KEY set. Using this one until the next restart: {}", key);
        }
        this.adminKey = key.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this);
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if (!(handler instanceof HandlerMethod method) || !method.hasMethodAnnotation(AdminOnly.class)) {
            return true;
        }
        String given = request.getHeader(HEADER);
        // MessageDigest.isEqual takes the same time for every wrong key, so the key can't be guessed by timing.
        if (given != null && MessageDigest.isEqual(given.getBytes(StandardCharsets.UTF_8), adminKey)) {
            return true;
        }
        response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "A valid " + HEADER + " header is needed");
        return false;
    }
}
