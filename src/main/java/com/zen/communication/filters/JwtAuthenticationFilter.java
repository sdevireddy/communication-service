package com.zen.communication.filters;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zen.communication.dto.ApiResponse;
import com.zen.communication.config.TenantContext;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Component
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

        log.info("📨 Incoming request | path: {} | X-Request-ID: {}", path, requestId);

        try {
            // Skip JWT validation for public endpoints
            if (path.startsWith("/actuator") || 
                path.startsWith("/webhook") ||
                path.startsWith("/health")) {
                filterChain.doFilter(request, response);
                return;
            }

            final String authHeader = request.getHeader("Authorization");
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                log.warn("⛔ Missing/invalid Authorization header | X-Request-ID: {}", requestId);
                writeErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "Missing or invalid Authorization header", path);
                return;
            }

            String jwt = authHeader.substring(7);
            Claims claims = validateToken(jwt);
            
            if (claims == null) {
                log.warn("⛔ Invalid JWT token | X-Request-ID: {}", requestId);
                writeErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "Invalid JWT token", path);
                return;
            }

            String email = claims.getSubject();
            String tenantId = claims.get("tenantId", String.class);
            
            log.info("🔍 JWT Claims: email={}, tenant={}", email, tenantId);

            if (email == null || tenantId == null) {
                log.warn("⛔ JWT missing required claims | email={} tenant={} | X-Request-ID: {}", email, tenantId, requestId);
                writeErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "JWT missing email or tenant claim", path);
                return;
            }

            // Set tenant context for this request
            TenantContext.setCurrentTenant(tenantId);

            // Create authentication token
            List<SimpleGrantedAuthority> authorities = new ArrayList<>();
            authorities.add(new SimpleGrantedAuthority("ROLE_USER"));

            UsernamePasswordAuthenticationToken authToken =
                    new UsernamePasswordAuthenticationToken(email, null, authorities);

            SecurityContextHolder.getContext().setAuthentication(authToken);

            log.info("✅ Authenticated user={} tenant={} | X-Request-ID: {}", email, tenantId, requestId);

            filterChain.doFilter(request, response);

        } catch (Exception ex) {
            log.error("❌ JWT processing failed | X-Request-ID: {} | Reason: {}", requestId, ex.getMessage(), ex);
            writeErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "JWT validation failed: " + ex.getMessage(), path);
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
