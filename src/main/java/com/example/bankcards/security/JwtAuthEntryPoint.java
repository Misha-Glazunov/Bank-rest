package com.example.bankcards.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import java.io.IOException;

@Component
@Slf4j
public class JwtAuthEntryPoint implements AuthenticationEntryPoint {

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException)
            throws IOException, ServletException {

        log.error("Unauthorized error: {}", authException.getMessage());

        response.setContentType("application/json");
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.getWriter().write(
                String.format("""
                    {
                        "timestamp": "%s",
                        "status": %d,
                        "error": "Unauthorized",
                        "message": "%s",
                        "path": "%s"
                    }
                    """,
                        java.time.LocalDateTime.now(),
                        HttpServletResponse.SC_UNAUTHORIZED,
                        "Authentication failed: " + authException.getMessage(),
                        request.getRequestURI()
                )
        );
    }
}