package com.zen.communication.filters;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import javax.crypto.SecretKey;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zen.communication.config.TenantContext;
import com.zen.communication.dto.ApiResponse;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component // Re-enabled with bypass logic for internal service communication
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String path = request.getRequestURI();
        String requestId = request.getHeader("X-Request-ID");

        log.info("📨 Incoming request | path: {} | X-Request-ID: {} | BYPASSING AUTH FOR INTERNAL SERVICE", path, requestId);

        try {
            // BYPASS ALL AUTHENTICATION FOR INTERNAL SERVICE COMMUNICATION
            // Set a default tenant context if needed
            TenantContext.setCurrentTenant("default");

            // Create a simple authentication token for internal services
            List<SimpleGrantedAuthority> authorities = new ArrayList<>();
            authorities.add(new SimpleGrantedAuthority("ROLE_INTERNAL_SERVICE"));

            UsernamePasswordAuthenticationToken authToken =
                    new UsernamePasswordAuthenticationToken("internal-service", null, authorities);

            SecurityContextHolder.getContext().setAuthentication(authToken);

            log.info("✅ Internal service request allowed | path: {} | X-Request-ID: {}", path, requestId);

            // Continue with the request
            filterChain.doFilter(request, response);

        } catch (Exception ex) {
            log.error("❌ Internal service processing failed | X-Request-ID: {} | Reason: {}", requestId, ex.getMessage(), ex);
            // Even if there's an error, allow the request to continue
            filterChain.doFilter(request, response);
        } finally {
            // Clear tenant context to avoid thread-local leak
            TenantContext.clear();
        }
    }

    private Claims validateToken(String token) {
        try {
            SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
            return Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
        } catch (Exception e) {
            log.error("JWT validation failed: {}", e.getMessage());
            return null;
        }
    }

    private void writeErrorResponse(HttpServletResponse response, int status, String message, String path) throws IOException {
        if (response.isCommitted()) {
            return;
        }
        ApiResponse<String> error = ApiResponse.failure(status, message, path);
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        new ObjectMapper().writeValue(response.getWriter(), error);
    }
}
