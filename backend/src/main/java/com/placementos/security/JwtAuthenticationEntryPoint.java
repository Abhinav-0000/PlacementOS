package com.placementos.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.placementos.common.ApiErrorResponse;
import com.placementos.common.RequestIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;

/**
 * Writes a consistent JSON 401 envelope whenever an unauthenticated request hits a protected endpoint.
 */
@Component
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    public JwtAuthenticationEntryPoint(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException
    ) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);

        Object reqIdAttr = request.getAttribute(RequestIdFilter.MDC_KEY);
        ApiErrorResponse payload = ApiErrorResponse.of(
                "UNAUTHORIZED",
                "Authentication is required to access this resource",
                List.of(),
                request.getRequestURI(),
                reqIdAttr == null ? null : reqIdAttr.toString()
        );

        objectMapper.writeValue(response.getOutputStream(), payload);
    }
}
