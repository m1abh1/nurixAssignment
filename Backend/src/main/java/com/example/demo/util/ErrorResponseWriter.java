package com.example.demo.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Map;

public class ErrorResponseWriter {

    private static final ObjectMapper mapper = new ObjectMapper();

    public static void write(HttpServletResponse response,
                             int status,
                             String message,
                             Object details) throws IOException {

        response.setStatus(status);
        response.setContentType("application/json");

        Map<String, Object> body = Map.of(
                "timestamp", LocalDateTime.now().toString(),
                "status", status,
                "message", message,
                "details", details
        );

        response.getWriter().write(mapper.writeValueAsString(body));
    }
}
