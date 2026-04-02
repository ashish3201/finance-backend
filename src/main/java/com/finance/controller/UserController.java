package com.finance.controller;

import com.finance.middleware.AccessControlFilter;
import com.finance.model.User;
import com.finance.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // Helper: get current user from request
    private User getCurrentUser(HttpServletRequest request) {
        return (User) request.getAttribute(AccessControlFilter.CURRENT_USER_ATTR);
    }

    // Helper: check if admin
    private boolean isAdmin(User user) {
        return user.getRole() == User.Role.ADMIN;
    }

    /**
     * GET /api/users
     * Returns list of all users.
     * Access: ADMIN only
     */
    @GetMapping
    public ResponseEntity<?> getAllUsers(HttpServletRequest request) {
        User currentUser = getCurrentUser(request);

        if (!isAdmin(currentUser)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access denied. Only ADMIN can view all users."));
        }

        List<User> users = userService.getAllUsers();
        return ResponseEntity.ok(users);
    }

    /**
     * GET /api/users/{id}
     * Returns a specific user.
     * Access: ADMIN can view anyone; others can view only themselves
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getUserById(@PathVariable Long id, HttpServletRequest request) {
        User currentUser = getCurrentUser(request);

        if (!isAdmin(currentUser) && !currentUser.getId().equals(id)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access denied. You can only view your own profile."));
        }

        Optional<User> user = userService.getUserById(id);
        return user.map(ResponseEntity::ok)
                   .orElse(ResponseEntity.notFound().build());
    }

    /**
     * POST /api/users
     * Create a new user.
     * Access: ADMIN only
     */
    @PostMapping
    public ResponseEntity<?> createUser(@Valid @RequestBody User user, HttpServletRequest request) {
        User currentUser = getCurrentUser(request);

        if (!isAdmin(currentUser)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access denied. Only ADMIN can create users."));
        }

        try {
            User created = userService.createUser(user);
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * PATCH /api/users/{id}
     * Update user role or status.
     * Access: ADMIN only
     */
    @PatchMapping("/{id}")
    public ResponseEntity<?> updateUser(@PathVariable Long id,
                                         @RequestBody Map<String, String> updates,
                                         HttpServletRequest request) {
        User currentUser = getCurrentUser(request);

        if (!isAdmin(currentUser)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access denied. Only ADMIN can update users."));
        }

        try {
            User updated = userService.updateUser(id, updates);
            return ResponseEntity.ok(updated);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * DELETE /api/users/{id}
     * Delete a user.
     * Access: ADMIN only
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable Long id, HttpServletRequest request) {
        User currentUser = getCurrentUser(request);

        if (!isAdmin(currentUser)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access denied. Only ADMIN can delete users."));
        }

        try {
            userService.deleteUser(id);
            return ResponseEntity.ok(Map.of("message", "User deleted successfully."));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        }
    }
}
