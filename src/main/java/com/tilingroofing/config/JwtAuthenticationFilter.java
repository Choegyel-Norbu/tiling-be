package com.tilingroofing.config;

import com.tilingroofing.domain.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * JWT Authentication Filter.
 * Intercepts requests, extracts JWT token, validates it, and sets authentication.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);
    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtTokenProvider jwtTokenProvider;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(JwtTokenProvider jwtTokenProvider, UserRepository userRepository) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        try {
            String token = extractTokenFromRequest(request);

            if (token != null) {
                if (jwtTokenProvider.validateToken(token)) {
                    // Extract user info from token
                    String userId = jwtTokenProvider.getUserIdFromToken(token);
                    String email = jwtTokenProvider.getEmailFromToken(token);

                    if (userId != null && email != null) {
                        // Create authentication object
                        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                                userId, // Principal (user ID as String)
                                null, // Credentials (not needed)
                                authoritiesFor(userId)
                        );
                        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                        // Set authentication in SecurityContext
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                        log.debug("Set authentication for user: {}", email);
                    } else {
                        log.warn("Token validation passed but could not extract user info. UserId: {}, Email: {}", 
                                userId, email);
                    }
                } else {
                    log.debug("Token validation failed for request: {}", request.getRequestURI());
                }
            } else {
                log.debug("No token found in request: {}", request.getRequestURI());
            }
        } catch (Exception e) {
            log.error("Cannot set user authentication for request {}: {}", 
                    request.getRequestURI(), e.getMessage(), e);
            // Continue filter chain - let SecurityConfig handle unauthorized requests
        }

        filterChain.doFilter(request, response);
    }

    private List<SimpleGrantedAuthority> authoritiesFor(String userId) {
        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
        try {
            userRepository.findById(Long.valueOf(userId))
                    .filter(user -> user.getRole() != null && "ADMIN".equals(user.getRole().getName()))
                    .ifPresent(user -> authorities.add(new SimpleGrantedAuthority("ROLE_ADMIN")));
        } catch (NumberFormatException e) {
            log.warn("Token subject is not a numeric user id: {}", userId);
        }
        return authorities;
    }

    /**
     * Extracts JWT token from Authorization header.
     * Format: "Bearer <token>"
     */
    private String extractTokenFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader(AUTHORIZATION_HEADER);
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith(BEARER_PREFIX)) {
            return bearerToken.substring(BEARER_PREFIX.length());
        }
        return null;
    }
}

