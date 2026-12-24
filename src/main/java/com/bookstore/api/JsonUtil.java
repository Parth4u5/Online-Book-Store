package com.bookstore.api;

import com.bookstore.dto.ApiError;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Shared Jackson configuration and JSON response helpers for the REST API. */
public final class JsonUtil {

    private static final Logger log = LoggerFactory.getLogger(JsonUtil.class);

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private JsonUtil() {
    }

    public static ObjectMapper getMapper() {
        return MAPPER;
    }

    public static void writeJson(HttpServletResponse response, int status, Object body) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        if (body != null) {
            MAPPER.writeValue(response.getWriter(), body);
        }
    }

    public static void writeError(HttpServletResponse response, int status, String message) throws IOException {
        writeJson(response, status, ApiError.of(status, message));
    }

    public static void writeException(HttpServletResponse response, int status, String message, Exception cause) {
        log.warn("API error {}: {} ({})", status, message, cause.toString());
        try {
            writeError(response, status, message);
        } catch (IOException ignored) {
            // Response may already be committed; nothing more we can do.
        }
    }
}
