package com.finance.middleware;

import com.finance.model.User;
import com.finance.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

/**
 * Access Control Filter
 *
 * Mock Authentication: Clients pass "X-User-Id" header with user ID.
 * This filter resolves the user, checks active status, and attaches
 * the user object to the request for downstream use.
 *
 * In production, this would validate a JWT token instead.
 */
@Component
public class AccessControlFilter extends OncePerRequestFilter {

    private final UserRepository userRepository;

    public AccessControlFilter(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public static final String CURRENT_USER_ATTR = "currentUser";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String path = request.getRequestURI();

        // Skip filter for H2 console and public endpoints
        if (path.startsWith("/h2-console") || path.equals("/api/health")) {
            filterChain.doFilter(request, response);
            return;
        }

        String userIdHeader = request.getHeader("X-User-Id");

        if (userIdHeader == null || userIdHeader.isBlank()) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "Missing X-User-Id header. Please provide a valid user ID.");
            return;
        }

        Long userId;
        try {
            userId = Long.parseLong(userIdHeader);
        } catch (NumberFormatException e) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                    "Invalid X-User-Id header. Must be a numeric user ID.");
            return;
        }

        Optional<User> userOpt = userRepository.findById(userId);

        if (userOpt.isEmpty()) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "User not found with ID: " + userId);
            return;
        }

        User user = userOpt.get();

        if (user.getStatus() == User.Status.INACTIVE) {
            sendError(response, HttpServletResponse.SC_FORBIDDEN,
                    "Account is inactive. Please contact the administrator.");
            return;
        }

        // Attach user to request for controllers to use
        request.setAttribute(CURRENT_USER_ATTR, user);

        filterChain.doFilter(request, response);
    }

    private void sendError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.getWriter().write("{\"error\": \"" + message + "\"}");
    }
}
