package com.visionaid.security;

import com.visionaid.entity.User;
import com.visionaid.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * OncePerRequestFilter that reads the {@code Authorization: Bearer <token>}
 * header, validates the JWT via {@link JwtUtil}, and loads the corresponding
 * {@link User} into the {@link SecurityContextHolder}.
 *
 * <p>Because the JWT subject is the device UUID, no {@code UserDetailsService}
 * lookup by username is needed — the filter itself resolves the user entity
 * directly via {@link UserRepository#findByDeviceId(String)}.
 */
@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtil          jwtUtil;
    private final UserRepository   userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest  request,
                                    HttpServletResponse response,
                                    FilterChain         chain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            chain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);

        if (!jwtUtil.isValid(token)) {
            chain.doFilter(request, response);
            return;
        }

        String deviceId = jwtUtil.extractDeviceId(token);

        // Only set the auth context if not already set
        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            userRepository.findByDeviceId(deviceId).ifPresent(user -> {
                var authToken = new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_USER"))
                );
                authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authToken);
            });
        }

        chain.doFilter(request, response);
    }
}
